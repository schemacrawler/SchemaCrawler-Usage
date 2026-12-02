/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

/** Supplies the page title and meta description. */
public class TitleAndDescriptionContributor implements PageContributor {

  private final PageMetadata metadata;

  public TitleAndDescriptionContributor(final PageMetadata metadata) {
    this.metadata = metadata;
  }

  @Override
  public void contribute(final Page page, final PageModel model) {
    model.put("title", metadata.title(page, model.body()));
    model.put("description", metadata.description(page, model.body()));
  }
}
