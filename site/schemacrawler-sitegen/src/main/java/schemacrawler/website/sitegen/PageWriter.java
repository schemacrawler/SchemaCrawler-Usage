/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Writes generated pages to the output directory. */
public class PageWriter {

  private final Path outputDirectory;

  public PageWriter(final Path outputDirectory) {
    this.outputDirectory = outputDirectory;
  }

  public Path write(final Page page, final String html) {
    final Path outputFile = outputDirectory.resolve(page.outputPath());
    try {
      Files.createDirectories(outputFile.getParent());
      Files.writeString(outputFile, html, UTF_8);
    } catch (final IOException e) {
      throw new SiteGenerationException(
          "Cannot write page <%s> to <%s>".formatted(page.relativePath(), outputFile), e);
    }
    return outputFile;
  }
}
