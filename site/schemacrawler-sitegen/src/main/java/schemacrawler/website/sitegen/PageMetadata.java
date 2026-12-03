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
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.unbescape.html.HtmlEscape;

/**
 * Looks up the title and description of a page: an entry in the page metadata file wins, otherwise
 * the title comes from the first heading and the description from the first paragraph.
 *
 * <p>Entries are named {@code <slug>.title} and {@code <slug>.description}, for example {@code
 * mcpserver.title} or {@code examples/diagram.description}.
 */
public class PageMetadata {

  static final String TITLE_SUFFIX = " | SchemaCrawler";
  static final String DEFAULT_TITLE = "SchemaCrawler";
  static final String DEFAULT_DESCRIPTION = "Free database schema discovery and comprehension tool";
  static final int MAX_DESCRIPTION_LENGTH = 155;

  private static final Pattern HEADING =
      Pattern.compile("<h[1-6][^>]*>(.*?)</h[1-6]>", Pattern.DOTALL);
  private static final Pattern PARAGRAPH = Pattern.compile("<p>(.*?)</p>", Pattern.DOTALL);
  private static final Pattern TAG = Pattern.compile("<[^>]*>");

  /** Loads the metadata file, or returns empty metadata if the path is null. */
  public static PageMetadata load(final Path metadataFile) {
    final Properties overrides = new Properties();
    if (metadataFile != null) {
      try (final Reader reader = Files.newBufferedReader(metadataFile, UTF_8)) {
        overrides.load(reader);
      } catch (final IOException e) {
        throw new SiteGenerationException(
            "Cannot read page metadata file <%s>".formatted(metadataFile), e);
      }
    }
    return new PageMetadata(overrides);
  }

  private static String firstMatchText(final Pattern pattern, final String html) {
    final Matcher matcher = pattern.matcher(html);
    if (!matcher.find()) {
      return "";
    }
    final String text = HtmlEscape.unescapeHtml(TAG.matcher(matcher.group(1)).replaceAll(""));
    return text.replaceAll("\\s+", " ").strip();
  }

  private static String truncate(final String text) {
    if (text.length() <= MAX_DESCRIPTION_LENGTH) {
      return text;
    }
    final int lastSpace = text.lastIndexOf(' ', MAX_DESCRIPTION_LENGTH - 1);
    final int end = lastSpace > 0 ? lastSpace : MAX_DESCRIPTION_LENGTH - 1;
    return text.substring(0, end).replaceAll("[\\s.,;:]+$", "") + "…";
  }

  private final Properties overrides;

  public PageMetadata(final Properties overrides) {
    this.overrides = requireNonNull(overrides, "Page metadata overrides are not provided");
  }

  public String description(final Page page, final String bodyHtml) {
    requireNonNull(page, "Page is not provided");
    requireNonNull(bodyHtml, "Page body HTML is not provided");
    final String override = overrides.getProperty(page.slug() + ".description");
    if (override != null) {
      return override.strip();
    }
    final String paragraph = firstMatchText(PARAGRAPH, bodyHtml);
    if (paragraph.isEmpty()) {
      return DEFAULT_DESCRIPTION;
    }
    return truncate(paragraph);
  }

  public String title(final Page page, final String bodyHtml) {
    requireNonNull(page, "Page is not provided");
    requireNonNull(bodyHtml, "Page body HTML is not provided");
    final String override = overrides.getProperty(page.slug() + ".title");
    if (override != null) {
      return override.strip();
    }
    final String heading = firstMatchText(HEADING, bodyHtml);
    if (heading.isEmpty()) {
      return DEFAULT_TITLE;
    }
    return heading + TITLE_SUFFIX;
  }
}
