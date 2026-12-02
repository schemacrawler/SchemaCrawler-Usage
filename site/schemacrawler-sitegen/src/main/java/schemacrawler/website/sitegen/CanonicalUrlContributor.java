/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

/** Supplies the canonical URL, which is the page's own public URL. */
public class CanonicalUrlContributor implements PageContributor {

  private final String baseUrl;

  public CanonicalUrlContributor(final String baseUrl) {
    this.baseUrl = baseUrl;
  }

  @Override
  public void contribute(final Page page, final PageModel model) {
    model.put("canonicalUrl", page.url(baseUrl));
  }
}
