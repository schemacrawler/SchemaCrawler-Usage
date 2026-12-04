/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Discovers the Markdown sources of the site, including those in subdirectories. */
public class PageSource {

  private final Path sourceDirectory;

  public PageSource(final Path sourceDirectory) {
    this.sourceDirectory =
        requireNonNull(sourceDirectory, "Markdown source directory is not provided");
  }

  public List<Page> discover() {
    if (!Files.isDirectory(sourceDirectory)) {
      throw new SiteGenerationException(
          "Markdown source directory <%s> does not exist".formatted(sourceDirectory));
    }
    try (final Stream<Path> files = Files.walk(sourceDirectory)) {
      return files
          .filter(Files::isRegularFile)
          .filter(path -> path.getFileName().toString().endsWith(".md"))
          .map(path -> new Page(toRelativePath(path), path))
          .sorted(Comparator.comparing(Page::relativePath))
          .toList();
    } catch (final IOException e) {
      throw new SiteGenerationException(
          "Cannot list Markdown sources in <%s>".formatted(sourceDirectory), e);
    }
  }

  private String toRelativePath(final Path path) {
    return sourceDirectory.relativize(path).toString().replace('\\', '/');
  }
}
