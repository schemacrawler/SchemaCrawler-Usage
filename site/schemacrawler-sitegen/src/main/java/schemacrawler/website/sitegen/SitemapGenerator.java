/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Writes {@code sitemap.xml} from the list of generated pages. It uses {@link Page#url(String)},
 * the same rule as the canonical URL, so the sitemap and the canonical URLs cannot disagree. It
 * writes no {@code lastmod}, because a CI checkout gives every file the same date.
 */
public class SitemapGenerator {

  static final String SITEMAP_FILE_NAME = "sitemap.xml";

  private final String baseUrl;

  public SitemapGenerator(final String baseUrl) {
    this.baseUrl = requireNonNull(baseUrl, "Base URL is not provided");
  }

  /** Writes the sitemap to the output directory, and returns the file. */
  public Path write(final List<Page> pages, final Path outputDirectory) {
    requireNonNull(pages, "Pages are not provided");
    requireNonNull(outputDirectory, "Output directory is not provided");
    final Path sitemapFile = outputDirectory.resolve(SITEMAP_FILE_NAME);
    try {
      Files.createDirectories(outputDirectory);
      Files.writeString(sitemapFile, render(pages), UTF_8);
    } catch (final IOException e) {
      throw new SiteGenerationException("Cannot write sitemap <%s>".formatted(sitemapFile), e);
    }
    return sitemapFile;
  }

  String render(final List<Page> pages) {
    final StringBuilder xml = new StringBuilder();
    xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
    xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
    for (final Page page : pages) {
      xml.append("  <url><loc>").append(escape(page.url(baseUrl))).append("</loc></url>\n");
    }
    xml.append("</urlset>\n");
    return xml.toString();
  }

  private static String escape(final String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
