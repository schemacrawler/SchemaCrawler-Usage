/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public class PageContributorsTest {

  private static final String BASE_URL = "https://www.schemacrawler.com";

  @TempDir private Path tempDirectory;

  private PageModel model(final Page page) {
    return new PageModel(page.basePath(), "<h1>Heading</h1><p>Text</p>", "18.0.4");
  }

  @Test
  public void canonicalAndOpenGraphUrlEqualThePageUrl() {
    final PageMetadata metadata = new PageMetadata(new Properties());
    final List<Page> pages =
        List.of(
            new Page("index.md", Path.of("index.md")),
            new Page("faq.md", Path.of("faq.md")),
            new Page("examples/diagram.md", Path.of("diagram.md")));
    final List<String> expected =
        List.of(
            "https://www.schemacrawler.com/",
            "https://www.schemacrawler.com/faq.html",
            "https://www.schemacrawler.com/examples/diagram.html");

    for (int i = 0; i < pages.size(); i++) {
      final PageModel model = model(pages.get(i));
      new CanonicalUrlContributor(BASE_URL).contribute(pages.get(i), model);
      new OpenGraphContributor(metadata, BASE_URL).contribute(pages.get(i), model);

      assertThat(model.get("canonicalUrl"), is(expected.get(i)));
      assertThat(model.get("ogUrl"), is(expected.get(i)));
    }
  }

  @Test
  public void trailingSlashOnBaseUrlIsIgnored() {
    final Page page = new Page("faq.md", Path.of("faq.md"));
    assertThat(page.url(BASE_URL + "/"), is("https://www.schemacrawler.com/faq.html"));
  }

  @Test
  public void titleAndDescriptionContributorAndOpenGraphAgree() {
    final Page page = new Page("faq.md", Path.of("faq.md"));
    final PageMetadata metadata = new PageMetadata(new Properties());
    final PageModel model = model(page);

    new TitleAndDescriptionContributor(metadata).contribute(page, model);
    new OpenGraphContributor(metadata, BASE_URL).contribute(page, model);

    assertThat(model.get("title"), is("Heading | SchemaCrawler"));
    assertThat(model.get("description"), is("Text"));
    assertThat(model.get("ogTitle"), is("Heading | SchemaCrawler"));
    assertThat(model.get("ogDescription"), is("Text"));
  }

  @Test
  public void alternateMarkdownLinkIsTheSourceFileName() {
    final Page nested = new Page("examples/diagram.md", Path.of("examples/diagram.md"));
    final PageModel model = model(nested);

    new AlternateMarkdownLinkContributor().contribute(nested, model);

    assertThat(model.get("alternateMarkdown"), is("diagram.md"));
  }

  @Test
  public void structuredDataVersionIsTheBuildVersion() throws IOException {
    Files.writeString(
        tempDirectory.resolve("mcpserver.json"),
        """
        {"@type": "SoftwareApplication", "name": "MCP", "softwareVersion": "stale"}
        """,
        UTF_8);
    final Page page = new Page("mcpserver.md", Path.of("mcpserver.md"));
    final PageModel model = model(page);

    new StructuredDataContributor(tempDirectory, "18.0.4").contribute(page, model);

    final JsonNode json =
        JsonMapper.builder().build().readTree((String) model.get("structuredData"));
    assertThat(json.path("name").asString(), is("MCP"));
    assertThat(json.path("softwareVersion").asString(), is("18.0.4"));
  }

  @Test
  public void pageWithoutStructuredDataHasNone() {
    final Page page = new Page("faq.md", Path.of("faq.md"));
    final PageModel model = model(page);

    new StructuredDataContributor(tempDirectory, "18.0.4").contribute(page, model);

    assertThat(model.get("structuredData"), is(nullValue()));
  }

  @Test
  public void structuredDataIsSafeInsideAScriptElement() throws IOException {
    Files.writeString(
        tempDirectory.resolve("faq.json"),
        "{\"@type\": \"Thing\", \"name\": \"</script><b>\"}",
        UTF_8);
    final Page page = new Page("faq.md", Path.of("faq.md"));
    final PageModel model = model(page);

    new StructuredDataContributor(tempDirectory, "1").contribute(page, model);

    final String data = (String) model.get("structuredData");
    assertThat(data.contains("</"), is(false));
    assertThat(
        JsonMapper.builder().build().readTree(data).path("name").asString(), is("</script><b>"));
  }

  @Test
  public void malformedStructuredDataFailsNamingThePage() throws IOException {
    Files.writeString(tempDirectory.resolve("faq.json"), "{not json", UTF_8);
    final Page page = new Page("faq.md", Path.of("faq.md"));

    final SiteGenerationException e =
        assertThrows(
            SiteGenerationException.class,
            () -> new StructuredDataContributor(tempDirectory, "1").contribute(page, model(page)));
    assertThat(e.getMessage(), containsString("faq.md"));
  }
}
