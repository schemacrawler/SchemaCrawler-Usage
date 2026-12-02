/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

/**
 * Supplies one page-level feature, such as the title or the canonical URL, by writing values into
 * the page model. Contributors do not depend on one another.
 */
public interface PageContributor {

  void contribute(Page page, PageModel model);
}
