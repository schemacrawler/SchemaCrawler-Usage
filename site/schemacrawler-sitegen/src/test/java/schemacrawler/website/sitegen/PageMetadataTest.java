/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;

import java.nio.file.Path;
import java.util.Properties;
import org.junit.jupiter.api.Test;

public class PageMetadataTest {

  private static final String BODY =
      "<h1><a href=\"#lint\" id=\"lint\"></a>Lint &amp; &ldquo;Checks&rdquo;</h1>\n"
          + "<p>First <em>paragraph</em> text.</p>\n<p>Second paragraph.</p>";

  private final Page page = new Page("lint.md", Path.of("lint.md"));

  private PageMetadata metadata(final String... keyValues) {
    final Properties properties = new Properties();
    for (int i = 0; i < keyValues.length; i += 2) {
      properties.setProperty(keyValues[i], keyValues[i + 1]);
    }
    return new PageMetadata(properties);
  }

  @Test
  public void titleFromFirstHeadingWithSuffix() {
    assertThat(metadata().title(page, BODY), is("Lint & “Checks” | SchemaCrawler"));
  }

  @Test
  public void titleWithoutHeading() {
    assertThat(metadata().title(page, "<p>Text</p>"), is("SchemaCrawler"));
  }

  @Test
  public void descriptionFromFirstParagraph() {
    assertThat(metadata().description(page, BODY), is("First paragraph text."));
  }

  @Test
  public void descriptionWithoutParagraph() {
    assertThat(
        metadata().description(page, "<h1>Only a heading</h1>"),
        is("Free database schema discovery and comprehension tool"));
  }

  @Test
  public void descriptionIsTruncatedAtAWordBoundary() {
    final String words = "word ".repeat(100);
    final String description = metadata().description(page, "<p>" + words + "</p>");

    assertThat(description.length(), lessThanOrEqualTo(PageMetadata.MAX_DESCRIPTION_LENGTH));
    assertThat(description, endsWith("word…"));
  }

  @Test
  public void overrideWinsForTitleAndDescription() {
    final PageMetadata metadata =
        metadata("lint.title", "Custom Title | SchemaCrawler", "lint.description", "Custom text.");

    assertThat(metadata.title(page, BODY), is("Custom Title | SchemaCrawler"));
    assertThat(metadata.description(page, BODY), is("Custom text."));
  }

  @Test
  public void overrideAppliesOnlyToItsOwnPage() {
    final PageMetadata metadata = metadata("faq.title", "FAQ Title");
    assertThat(metadata.title(page, BODY), is("Lint & “Checks” | SchemaCrawler"));
  }
}
