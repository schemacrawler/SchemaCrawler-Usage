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
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.not;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Renders pages through the real website layout. */
public class WebsiteLayoutTest {

  @TempDir private Path tempDirectory;

  private Path outputDirectory;

  @BeforeEach
  public void generate() throws IOException {
    final Path sourceDirectory = tempDirectory.resolve("docs");
    outputDirectory = tempDirectory.resolve("site");
    Files.createDirectories(sourceDirectory.resolve("examples"));
    Files.writeString(sourceDirectory.resolve("index.md"), "# Home\n\nText", UTF_8);
    Files.writeString(sourceDirectory.resolve("examples/demo.md"), "# Demo\n\nText", UTF_8);

    final Path layoutDirectory = Path.of("src", "site").toAbsolutePath();
    final ByteArrayOutputStream err = new ByteArrayOutputStream();
    final int result =
        SiteGenerator.run(
            new String[] {
              sourceDirectory.toString(),
              "--output",
              outputDirectory.toString(),
              "--layout",
              layoutDirectory.toString()
            },
            new PrintStream(new ByteArrayOutputStream(), true, UTF_8),
            new PrintStream(err, true, UTF_8));
    assertThat(err.toString(UTF_8), result, is(0));
  }

  private String page(final String relativePath) throws IOException {
    return Files.readString(outputDirectory.resolve(relativePath), UTF_8);
  }

  @Test
  public void everyPageHasTheSearchBox() throws IOException {
    for (final String relativePath : new String[] {"index.html", "examples/demo.html"}) {
      final String html = page(relativePath);
      assertThat(relativePath, html, containsString("<div id=\"search\""));
      assertThat(relativePath, html, containsString("href=\"/_pagefind/pagefind-ui.css\""));
      assertThat(relativePath, html, containsString("src=\"/_pagefind/pagefind-ui.js\""));
      assertThat(relativePath, html, containsString("new PagefindUI("));
    }
  }

  @Test
  public void bootstrapIsPinnedWithIntegrityHashes() throws IOException {
    for (final String relativePath : new String[] {"index.html", "examples/demo.html"}) {
      final String html = page(relativePath);
      assertThat(relativePath, html, containsString("bootstrap@5.3.9/dist/css/bootstrap.min.css"));
      assertThat(
          relativePath,
          html,
          containsString(
              "sha384-yEPZ7jP9S0QKiUQ0m3jjsO4ProIW7wvR9gXkI7JOGa2XVsw53Yke2bsdkBbjmmiX"));
      assertThat(
          relativePath, html, containsString("bootstrap@5.3.9/dist/js/bootstrap.bundle.min.js"));
      assertThat(
          relativePath,
          html,
          containsString(
              "sha384-WyOxWvTyr1QaMPfiPJSv76iReVthorl5uWlFtZPyK0IEB0hGzo9y5Bp9mYanr8Bu"));
      assertThat(relativePath, html, not(containsString("bootstrap@5.3.7")));
    }
  }

  @Test
  public void searchBoxIsInItsOwnRowBelowTheJumbotron() throws IOException {
    for (final String relativePath : new String[] {"index.html", "examples/demo.html"}) {
      final String html = page(relativePath);
      final int jumbotron =
          html.indexOf("Free database schema discovery and comprehension tool</p>");
      final int search = html.indexOf("<div id=\"search\"");
      assertThat("Search is after the navigation", search, greaterThan(html.indexOf("</nav>")));
      assertThat("Search is after the jumbotron", search, greaterThan(jumbotron));
      assertThat("Search is in the header", search, lessThan(html.indexOf("</header>")));
      assertThat(
          "Search is right-aligned in its own row",
          html.substring(jumbotron, search),
          containsString("row g-0 justify-content-end"));
      assertThat(html, containsString("resetStyles: false"));
      assertThat(
          "No gutter, so the right edge lines up with the jumbotron",
          html.substring(jumbotron, search),
          not(containsString("container-fluid mb-3")));
    }
  }

  @Test
  public void onlyTheContentRegionIsIndexed() throws IOException {
    for (final String relativePath : new String[] {"index.html", "examples/demo.html"}) {
      final String html = page(relativePath);
      final int body = html.indexOf("data-pagefind-body");
      assertThat(relativePath, body, greaterThan(0));
      assertThat("Only one region is marked", html.indexOf("data-pagefind-body", body + 1), is(-1));
      assertThat("Navigation is before the region", html.indexOf("</nav>"), lessThan(body));
      assertThat("Footer is after the region", html.indexOf("<footer"), greaterThan(body));
    }
  }
}
