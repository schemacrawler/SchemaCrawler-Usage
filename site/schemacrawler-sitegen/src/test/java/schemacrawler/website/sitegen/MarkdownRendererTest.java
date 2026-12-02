/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

import org.junit.jupiter.api.Test;

public class MarkdownRendererTest {

  private final MarkdownRenderer renderer = new CommonmarkMarkdownRenderer();

  @Test
  public void relativeMarkdownLinkWithFragment() {
    final String html = renderer.render("See [the FAQ](faq.md#section) and [more](how-to.md).");
    assertThat(html, containsString("href=\"faq.html#section\""));
    assertThat(html, containsString("href=\"how-to.html\""));
    assertThat(html, not(containsString(".md")));
  }

  @Test
  public void externalMarkdownLinkUnchanged() {
    final String html = renderer.render("[spec](https://example.com/docs/SPEC.md)");
    assertThat(html, containsString("href=\"https://example.com/docs/SPEC.md\""));
  }

  @Test
  public void headingAnchors() {
    final String html = renderer.render("## Supported Platforms");
    assertThat(
        html,
        containsString(
            "<h2><a href=\"#supported-platforms\" id=\"supported-platforms\"></a>Supported"
                + " Platforms</h2>"));
  }

  @Test
  public void table() {
    final String html = renderer.render("| a | b |\n|---|---|\n| 1 | 2 |\n");
    assertThat(html, containsString("<table>"));
    assertThat(html, containsString("<td>1</td>"));
  }

  @Test
  public void fencedCodeBlock() {
    final String html = renderer.render("```sql\nselect * from t where a < 1;\n```\n");
    assertThat(html, containsString("<pre><code class=\"language-sql\">"));
    assertThat(html, containsString("select * from t where a &lt; 1;"));
  }

  @Test
  public void autolinkAndTypographic() {
    final String html = renderer.render("Visit https://www.schemacrawler.com now -- \"quoted\"");
    assertThat(html, containsString("<a href=\"https://www.schemacrawler.com\">"));
    assertThat(html, containsString("&ndash;"));
    assertThat(html, containsString("&ldquo;quoted&rdquo;"));
  }

  @Test
  public void headingIdsFollowTheEarlierRules() {
    final String html = renderer.render("# A - B_c: D.E\n\n## Same\n\n## Same\n");
    assertThat(html, containsString("id=\"a-b-c-de\""));
    assertThat(html, containsString("id=\"same\""));
    assertThat(html, containsString("id=\"same-1\""));
  }

  @Test
  public void inlineTagAtLineStartStaysInAParagraph() {
    final String html = renderer.render("<a href=\"x.html\"><img src=\"y.png\" /></a>\n");
    assertThat(html, containsString("<p><a href=\"x.html\">"));
  }

  @Test
  public void quotesAroundLinksAndLoneQuotes() {
    final String html =
        renderer.render("[Adrien](https://x.org)'s talk, \"\" and a \"lone , one");
    assertThat(html, containsString("</a>&rsquo;s talk"));
    assertThat(html, containsString("&quot;&quot;"));
  }
}
