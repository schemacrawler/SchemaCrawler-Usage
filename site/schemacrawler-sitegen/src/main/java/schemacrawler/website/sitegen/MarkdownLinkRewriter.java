/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Rewrites relative links to Markdown files so that they point to the generated pages. */
public final class MarkdownLinkRewriter {

  // A relative href (no scheme, not protocol-relative) ending in .md, optionally
  // with a fragment
  private static final Pattern MARKDOWN_LINK =
      Pattern.compile("(href=\")(?!/)([^\":#]+)\\.md(#[^\"]*)?\"");

  public static String rewrite(final String html) {
    requireNonNull(html, "HTML is not provided");
    final Matcher matcher = MARKDOWN_LINK.matcher(html);
    return matcher.replaceAll(
        result -> {
          final String fragment = result.group(3) == null ? "" : result.group(3);
          return Matcher.quoteReplacement(
              result.group(1) + result.group(2) + ".html" + fragment + "\"");
        });
  }

  private MarkdownLinkRewriter() {
    // Utility class
  }
}
