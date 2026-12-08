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
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class PageSourceTest {

  @TempDir private Path sourceDirectory;

  @Test
  public void discoverNestedSources() throws IOException {
    Files.writeString(sourceDirectory.resolve("index.md"), "# Home", UTF_8);
    Files.writeString(sourceDirectory.resolve("notes.txt"), "not a page", UTF_8);
    Files.createDirectories(sourceDirectory.resolve("examples"));
    Files.writeString(sourceDirectory.resolve("examples/examples-index.md"), "# Examples", UTF_8);

    final List<Page> pages = new PageSource(sourceDirectory).discover();

    assertThat(
        pages.stream().map(Page::relativePath).toList(),
        contains("examples/examples-index.md", "index.md"));
  }

  @Test
  public void slugsAndPaths() {
    final Page root = new Page("faq.md", Path.of("faq.md"));
    final Page nested = new Page("examples/examples-index.md", Path.of("x"));

    assertThat(root.slug(), is("faq"));
    assertThat(root.outputPath(), is("faq.html"));
    assertThat(root.basePath(), is(""));
    assertThat(nested.slug(), is("examples/examples-index"));
    assertThat(nested.outputPath(), is("examples/examples-index.html"));
    assertThat(nested.basePath(), is("../"));
  }

  @Test
  public void missingSourceDirectory() {
    final Path missing = sourceDirectory.resolve("missing");
    final SiteGenerationException e =
        assertThrows(SiteGenerationException.class, () -> new PageSource(missing).discover());
    assertThat(e.getMessage(), containsString(missing.toString()));
  }
}
