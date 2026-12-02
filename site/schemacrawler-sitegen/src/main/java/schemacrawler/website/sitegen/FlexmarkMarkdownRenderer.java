/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

import com.vladsch.flexmark.ext.anchorlink.AnchorLinkExtension;
import com.vladsch.flexmark.ext.autolink.AutolinkExtension;
import com.vladsch.flexmark.ext.tables.TablesExtension;
import com.vladsch.flexmark.ext.typographic.TypographicExtension;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.Node;
import com.vladsch.flexmark.util.data.MutableDataSet;
import java.util.List;

/** Markdown rendering with Flexmark, using explicit extensions rather than the Pegdown profile. */
public class FlexmarkMarkdownRenderer implements MarkdownRenderer {

  private final Parser parser;
  private final HtmlRenderer renderer;

  public FlexmarkMarkdownRenderer() {
    final MutableDataSet options = new MutableDataSet();
    options.set(
        Parser.EXTENSIONS,
        List.of(
            TablesExtension.create(),
            AnchorLinkExtension.create(),
            AutolinkExtension.create(),
            TypographicExtension.create()));
    // Heading markup is <h2><a href="#slug" id="slug"></a>Text</h2>
    options.set(AnchorLinkExtension.ANCHORLINKS_WRAP_TEXT, false);
    options.set(AnchorLinkExtension.ANCHORLINKS_SET_ID, true);
    options.set(AnchorLinkExtension.ANCHORLINKS_SET_NAME, false);
    // Soft line breaks render as a space, and ids do not repeat dashes, as in the earlier build
    options.set(HtmlRenderer.SOFT_BREAK, " ");
    options.set(HtmlRenderer.HEADER_ID_GENERATOR_NO_DUPED_DASHES, true);
    // Inline tags such as <a> and <img> at the start of a line stay inside the paragraph
    options.set(Parser.HTML_BLOCK_START_ONLY_ON_BLOCK_TAGS, true);
    parser = Parser.builder(options).build();
    renderer = HtmlRenderer.builder(options).build();
  }

  @Override
  public String render(final String markdown) {
    requireNonNull(markdown, "Markdown is not provided");
    final Node document = parser.parse(markdown);
    return MarkdownLinkRewriter.rewrite(renderer.render(document));
  }
}
