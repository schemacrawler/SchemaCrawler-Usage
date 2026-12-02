/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

/** Supplies the canonical URL, which is the page's own public URL. */
public class CanonicalUrlContributor implements PageContributor {

  private final String baseUrl;

  public CanonicalUrlContributor(final String baseUrl) {
    this.baseUrl = requireNonNull(baseUrl, "Base URL is not provided");
  }

  @Override
  public void contribute(final Page page, final PageModel model) {
    requireNonNull(page, "Page is not provided");
    requireNonNull(model, "Page model is not provided");
    model.put("canonicalUrl", page.url(baseUrl));
  }
}
