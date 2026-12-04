/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

/** Supplies the page title and meta description. */
public class TitleAndDescriptionContributor implements PageContributor {

  private final PageMetadata metadata;

  public TitleAndDescriptionContributor(final PageMetadata metadata) {
    this.metadata = requireNonNull(metadata, "Page metadata is not provided");
  }

  @Override
  public void contribute(final Page page, final PageModel model) {
    requireNonNull(page, "Page is not provided");
    requireNonNull(model, "Page model is not provided");
    model.put("title", metadata.title(page, model.body()));
    model.put("description", metadata.description(page, model.body()));
  }
}
