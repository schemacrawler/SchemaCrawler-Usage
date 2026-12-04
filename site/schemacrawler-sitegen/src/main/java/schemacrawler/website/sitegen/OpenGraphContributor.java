/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

/** Supplies the page-specific Open Graph values: title, description and URL. */
public class OpenGraphContributor implements PageContributor {

  private final PageMetadata metadata;
  private final String baseUrl;

  public OpenGraphContributor(final PageMetadata metadata, final String baseUrl) {
    this.metadata = requireNonNull(metadata, "Page metadata is not provided");
    this.baseUrl = requireNonNull(baseUrl, "Base URL is not provided");
  }

  @Override
  public void contribute(final Page page, final PageModel model) {
    requireNonNull(page, "Page is not provided");
    requireNonNull(model, "Page model is not provided");
    model.put("ogTitle", metadata.title(page, model.body()));
    model.put("ogDescription", metadata.description(page, model.body()));
    model.put("ogUrl", page.url(baseUrl));
  }
}
