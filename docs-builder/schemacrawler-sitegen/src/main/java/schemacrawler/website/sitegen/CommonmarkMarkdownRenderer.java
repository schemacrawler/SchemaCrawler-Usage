/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.commonmark.Extension;
import org.commonmark.ext.autolink.AutolinkExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Code;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Heading;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.Text;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.NodeRenderer;
import org.commonmark.renderer.html.HtmlNodeRendererContext;
import org.commonmark.renderer.html.HtmlRenderer;
import org.commonmark.renderer.html.HtmlWriter;

/**
 * Markdown rendering with commonmark-java. Tables and autolinks use the standard extensions.
 * commonmark-java has no typographic extension, and its heading anchor extension puts the id on the
 * heading instead of in an anchor before the text, with different id rules, so both are handled by
 * small renderers in this class.
 */
public class CommonmarkMarkdownRenderer implements MarkdownRenderer {

  /**
   * Generates heading ids by the rules of the earlier build, because existing links target them:
   * lowercase letters and digits are kept, spaces, hyphens and underscores become one dash, other
   * punctuation is dropped, and a repeated id gets a numeric suffix.
   */
  static final class HeadingIdGenerator {

    private final Map<String, Integer> used = new HashMap<>();

    String generateId(final String headingText) {
      final StringBuilder id = new StringBuilder();
      boolean lastWasDash = true;
      for (final char c : headingText.toCharArray()) {
        if (Character.isLetterOrDigit(c)) {
          id.append(Character.toLowerCase(c));
          lastWasDash = false;
        } else if ((Character.isWhitespace(c) || c == '-' || c == '_') && !lastWasDash) {
          id.append('-');
          lastWasDash = true;
        }
      }
      if (lastWasDash && id.length() > 0) {
        id.setLength(id.length() - 1);
      }
      final String base = id.length() == 0 ? "section" : id.toString();
      final int count = used.merge(base, 1, Integer::sum);
      return count == 1 ? base : base + "-" + (count - 1);
    }
  }

  /** Heading markup is {@code <h2><a href="#slug" id="slug"></a>Text</h2>}. */
  private static final class AnchoredHeadingRenderer implements NodeRenderer {

    private static String headingText(final Heading heading) {
      final StringBuilder text = new StringBuilder();
      heading.accept(
          new AbstractVisitor() {
            @Override
            public void visit(final Code node) {
              text.append(node.getLiteral());
            }

            @Override
            public void visit(final Text node) {
              text.append(node.getLiteral());
            }
          });
      return text.toString();
    }

    private final HtmlNodeRendererContext context;

    private final HeadingIdGenerator idGenerator = new HeadingIdGenerator();

    AnchoredHeadingRenderer(final HtmlNodeRendererContext context) {
      this.context = context;
    }

    @Override
    public Set<Class<? extends Node>> getNodeTypes() {
      return Set.of(Heading.class);
    }

    @Override
    public void render(final Node node) {
      final Heading heading = (Heading) node;
      final String tag = "h" + heading.getLevel();
      final String id = idGenerator.generateId(headingText(heading));
      final HtmlWriter writer = context.getWriter();
      writer.line();
      writer.tag(tag);
      writer.raw("<a href=\"#" + id + "\" id=\"" + id + "\"></a>");
      for (Node child = heading.getFirstChild(); child != null; child = child.getNext()) {
        context.render(child);
      }
      writer.tag("/" + tag);
      writer.line();
    }
  }

  /**
   * A line that starts with an inline tag, such as {@code <a>} or {@code <img>}, belongs in a
   * paragraph, as it did in the earlier build. commonmark-java treats it as a raw HTML block, which
   * has no paragraph around it.
   */
  private static final class InlineHtmlParagraphs extends AbstractVisitor {

    private static final Pattern INLINE_TAG =
        Pattern.compile("^<(a|img|span|em|strong|b|i|code|abbr|small|sup|sub|kbd|mark)[\\s/>]");

    @Override
    public void visit(final HtmlBlock htmlBlock) {
      final String literal = htmlBlock.getLiteral().stripTrailing();
      if (INLINE_TAG.matcher(literal).find()) {
        final Paragraph paragraph = new Paragraph();
        final HtmlInline inlineHtml = new HtmlInline();
        inlineHtml.setLiteral(literal);
        paragraph.appendChild(inlineHtml);
        htmlBlock.insertBefore(paragraph);
        htmlBlock.unlink();
      }
    }
  }

  /** Escapes text, and turns quotes, dashes and ellipses into typographic characters. */
  private static final class TypographicTextRenderer implements NodeRenderer {

    static String typographic(
        final String text, final boolean continuesBefore, final boolean continuesAfter) {
      final String replaced =
          text.replace("---", "&mdash;").replace("--", "&ndash;").replace("...", "&hellip;");
      final StringBuilder out = new StringBuilder(replaced.length());
      for (int i = 0; i < replaced.length(); i++) {
        final char c = replaced.charAt(i);
        if (c == '"') {
          out.append(
              quote(replaced, i, continuesBefore, continuesAfter, "&ldquo;", "&rdquo;", "&quot;"));
        } else if (c == '\'') {
          out.append(
              quote(replaced, i, continuesBefore, continuesAfter, "&lsquo;", "&rsquo;", "'"));
        } else {
          out.append(c);
        }
      }
      return out.toString();
    }

    /** Text continues across a neighboring inline node, such as a link, but not across a break. */
    private static boolean continuesText(final Node neighbor) {
      return neighbor != null
          && !(neighbor instanceof SoftLineBreak)
          && !(neighbor instanceof HardLineBreak);
    }

    private static String escape(final String text) {
      return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** A quote opens before a word, closes after one, and otherwise stays straight. */
    private static String quote(
        final String text,
        final int index,
        final boolean continuesBefore,
        final boolean continuesAfter,
        final String open,
        final String close,
        final String straight) {
      final char quote = text.charAt(index);
      final char before = index > 0 ? text.charAt(index - 1) : continuesBefore ? 'x' : ' ';
      final char after =
          index < text.length() - 1 ? text.charAt(index + 1) : continuesAfter ? 'x' : ' ';
      if (before == quote || after == quote) {
        // Doubled quotes, such as an empty pair, stay straight
        return straight;
      }
      final boolean afterIsWord = !Character.isWhitespace(after) && ",.;:!?)]".indexOf(after) < 0;
      final boolean beforeOpens = Character.isWhitespace(before) || "([;".indexOf(before) >= 0;
      if (beforeOpens && afterIsWord) {
        return open;
      }
      if (!beforeOpens) {
        return close;
      }
      return straight;
    }

    private final HtmlNodeRendererContext context;

    TypographicTextRenderer(final HtmlNodeRendererContext context) {
      this.context = context;
    }

    @Override
    public Set<Class<? extends Node>> getNodeTypes() {
      return Set.of(Text.class);
    }

    @Override
    public void render(final Node node) {
      final String text = escape(((Text) node).getLiteral());
      context
          .getWriter()
          .raw(typographic(text, continuesText(node.getPrevious()), continuesText(node.getNext())));
    }
  }

  private final Parser parser;

  private final HtmlRenderer renderer;

  public CommonmarkMarkdownRenderer() {
    final List<Extension> extensions =
        List.of(TablesExtension.create(), AutolinkExtension.create());
    parser = Parser.builder().extensions(extensions).build();
    renderer =
        HtmlRenderer.builder()
            .extensions(extensions)
            // Soft line breaks render as a space, as in the earlier build
            .softbreak(" ")
            // Each render gets new renderers, so heading ids do not repeat across pages
            .nodeRendererFactory(AnchoredHeadingRenderer::new)
            .nodeRendererFactory(TypographicTextRenderer::new)
            .build();
  }

  @Override
  public String render(final String markdown) {
    requireNonNull(markdown, "Markdown is not provided");
    final Node document = parser.parse(markdown);
    document.accept(new InlineHtmlParagraphs());
    return MarkdownLinkRewriter.rewrite(renderer.render(document));
  }
}
