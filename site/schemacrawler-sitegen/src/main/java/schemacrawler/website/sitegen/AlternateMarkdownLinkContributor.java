/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

/**
 * Supplies the link to the page's Markdown source, which is published beside the HTML page with the
 * extension {@code .md}.
 */
public class AlternateMarkdownLinkContributor implements PageContributor {

  @Override
  public void contribute(final Page page, final PageModel model) {
    requireNonNull(page, "Page is not provided");
    requireNonNull(model, "Page model is not provided");
    final String relativePath = page.relativePath();
    model.put("alternateMarkdown", relativePath.substring(relativePath.lastIndexOf('/') + 1));
  }
}
