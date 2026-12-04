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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class SiteGeneratorTest {

  @TempDir private Path tempDirectory;

  private Path sourceDirectory;
  private Path outputDirectory;
  private ByteArrayOutputStream outBytes;
  private ByteArrayOutputStream errBytes;

  @BeforeEach
  public void setup() throws IOException {
    sourceDirectory = tempDirectory.resolve("docs");
    outputDirectory = tempDirectory.resolve("site");
    Files.createDirectories(sourceDirectory.resolve("examples"));
    Files.writeString(sourceDirectory.resolve("index.md"), "# Home\n\nSee [faq](faq.md).", UTF_8);
    Files.writeString(
        sourceDirectory.resolve("examples/examples-index.md"), "# Examples\n\nText", UTF_8);
    outBytes = new ByteArrayOutputStream();
    errBytes = new ByteArrayOutputStream();
  }

  private int run(final String... args) {
    return SiteGenerator.run(
        args, new PrintStream(outBytes, true, UTF_8), new PrintStream(errBytes, true, UTF_8));
  }

  private String err() {
    return errBytes.toString(UTF_8);
  }

  @Test
  public void rootAndNestedPages() throws IOException {
    final int result =
        run(sourceDirectory.toString(), "--output", outputDirectory.toString(), "--version", "9.9");
    assertThat(result, is(0));

    final String root = Files.readString(outputDirectory.resolve("index.html"), UTF_8);
    assertThat(root, containsString("href=\"css/style.css\""));
    assertThat(root, containsString("href=\"examples/examples-index.html\""));
    assertThat(root, containsString("href=\"faq.html\""));
    assertThat(root, containsString("Version 9.9"));

    final String nested =
        Files.readString(outputDirectory.resolve("examples/examples-index.html"), UTF_8);
    assertThat(nested, containsString("href=\"../css/style.css\""));
    assertThat(nested, containsString("href=\"../index.html\""));
    assertThat(
        nested, containsString("<h1><a href=\"#examples\" id=\"examples\"></a>Examples</h1>"));
  }

  @Test
  public void layoutDirectoryIsUsed() throws IOException {
    final Path layoutDirectory = tempDirectory.resolve("layout");
    Files.createDirectories(layoutDirectory);
    Files.writeString(
        layoutDirectory.resolve("layout.html"),
        "<html><body><p th:text=\"|custom ${basePath}|\"></p>"
            + "<th:block th:utext=\"${body}\"></th:block></body></html>",
        UTF_8);

    final int result =
        run(
            sourceDirectory.toString(),
            "--output",
            outputDirectory.toString(),
            "--layout",
            layoutDirectory.toString());
    assertThat(result, is(0));
    final String nested =
        Files.readString(outputDirectory.resolve("examples/examples-index.html"), UTF_8);
    assertThat(nested, containsString("custom ../"));
  }

  @Test
  public void sitemapListsExactlyTheGeneratedPages() throws IOException {
    final int result = run(sourceDirectory.toString(), "--output", outputDirectory.toString());
    assertThat(result, is(0));

    final String sitemap = Files.readString(outputDirectory.resolve("sitemap.xml"), UTF_8);
    assertThat(sitemap, containsString("<loc>https://www.schemacrawler.com/</loc>"));
    assertThat(
        sitemap,
        containsString("<loc>https://www.schemacrawler.com/examples/examples-index.html</loc>"));
    assertThat(sitemap.split("<loc>", -1).length - 1, is(2));
  }

  @Test
  public void unreadableSourceNamesTheFile() throws IOException {
    // Invalid UTF-8 cannot be read as text
    Files.write(sourceDirectory.resolve("broken.md"), new byte[] {(byte) 0xC3, (byte) 0x28});

    final int result = run(sourceDirectory.toString(), "--output", outputDirectory.toString());

    assertThat(result, is(1));
    assertThat(err(), containsString("broken.md"));
  }

  @Test
  public void missingSourceDirectory() {
    final Path missing = tempDirectory.resolve("nothing-here");
    final int result = run(missing.toString(), "--output", outputDirectory.toString());

    assertThat(result, is(1));
    assertThat(err(), containsString(missing.toString()));
  }

  @Test
  public void noSourceDirectoryPrintsUsage() {
    final int result = run("--output", outputDirectory.toString());

    assertThat(result, is(2));
    assertThat(err(), containsString("Usage: SiteGenerator <markdown-source-dir>"));
    assertThat(Files.exists(outputDirectory), is(false));
  }
}
