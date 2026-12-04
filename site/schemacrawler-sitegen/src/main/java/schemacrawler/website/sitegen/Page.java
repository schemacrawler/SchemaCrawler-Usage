/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A Markdown source file and the page generated from it.
 *
 * @param relativePath Path of the source relative to the source directory, with forward slashes,
 *     for example {@code examples/examples-index.md}.
 * @param source Location of the source file.
 */
public record Page(String relativePath, Path source) {

  public Page {
    requireNonNull(relativePath, "Page relative path is not provided");
    requireNonNull(source, "Page source path is not provided");
  }

  private static final String MARKDOWN_EXTENSION = ".md";

  /**
   * The slug is the relative path without the extension, for example {@code
   * examples/examples-index}. It is the single rule used for output paths, canonical URLs and the
   * sitemap.
   */
  public String slug() {
    if (relativePath.endsWith(MARKDOWN_EXTENSION)) {
      return relativePath.substring(0, relativePath.length() - MARKDOWN_EXTENSION.length());
    }
    return relativePath;
  }

  /**
   * Public URL of the page. The home page is the site root; every other page is its slug plus
   * {@code .html}. The canonical URL and the sitemap both use this rule.
   */
  public String url(final String baseUrl) {
    requireNonNull(baseUrl, "Base URL is not provided");
    final String base =
        baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    if ("index".equals(slug())) {
      return base + "/";
    }
    return base + "/" + outputPath();
  }

  /** Path of the generated page relative to the output directory. */
  public String outputPath() {
    return slug() + ".html";
  }

  /** Relative prefix that leads from this page back to the site root, such as {@code ../}. */
  public String basePath() {
    final StringBuilder prefix = new StringBuilder();
    for (final char c : relativePath.toCharArray()) {
      if (c == '/') {
        prefix.append("../");
      }
    }
    return prefix.toString();
  }

  public String readMarkdown() {
    try {
      return Files.readString(source, UTF_8);
    } catch (final IOException e) {
      throw new SiteGenerationException("Cannot read page source <%s>".formatted(source), e);
    }
  }
}
