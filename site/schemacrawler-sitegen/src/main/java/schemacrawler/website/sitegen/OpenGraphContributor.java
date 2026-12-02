/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

/** Supplies the page-specific Open Graph values: title, description and URL. */
public class OpenGraphContributor implements PageContributor {

  private final PageMetadata metadata;
  private final String baseUrl;

  public OpenGraphContributor(final PageMetadata metadata, final String baseUrl) {
    this.metadata = metadata;
    this.baseUrl = baseUrl;
  }

  @Override
  public void contribute(final Page page, final PageModel model) {
    model.put("ogTitle", metadata.title(page, model.body()));
    model.put("ogDescription", metadata.description(page, model.body()));
    model.put("ogUrl", page.url(baseUrl));
  }
}
