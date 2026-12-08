/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class SitemapGeneratorTest {

  private static final String BASE_URL = "https://www.example.com";

  @TempDir private Path tempDirectory;

  @Test
  public void oneUrlPerPageWithCanonicalRule() throws IOException {
    final List<Page> pages =
        List.of(
            new Page("index.md", Path.of("index.md")),
            new Page("faq.md", Path.of("faq.md")),
            new Page("examples/examples-index.md", Path.of("examples/examples-index.md")));

    final Path sitemap = new SitemapGenerator(BASE_URL).write(pages, tempDirectory);

    final String xml = Files.readString(sitemap, UTF_8);
    assertThat(sitemap.getFileName().toString(), is("sitemap.xml"));
    assertThat(xml, containsString("<loc>https://www.example.com/</loc>"));
    assertThat(xml, containsString("<loc>https://www.example.com/faq.html</loc>"));
    assertThat(
        xml, containsString("<loc>https://www.example.com/examples/examples-index.html</loc>"));
    assertThat(xml.split("<loc>", -1).length - 1, is(3));
    for (final Page page : pages) {
      assertThat(xml, containsString("<loc>" + page.url(BASE_URL) + "</loc>"));
    }
  }

  @Test
  public void noLastmodAndNoUrlWithoutSource() throws IOException {
    final List<Page> pages = List.of(new Page("faq.md", Path.of("faq.md")));

    final String xml =
        Files.readString(new SitemapGenerator(BASE_URL).write(pages, tempDirectory), UTF_8);

    assertThat(xml, not(containsString("lastmod")));
    assertThat(xml, not(containsString("missing.html")));
  }

  @Test
  public void escapesXmlCharacters() {
    final List<Page> pages = List.of(new Page("a&b.md", Path.of("a&b.md")));

    final String xml = new SitemapGenerator(BASE_URL).render(pages);

    assertThat(xml, containsString("a&amp;b.html"));
  }
}
