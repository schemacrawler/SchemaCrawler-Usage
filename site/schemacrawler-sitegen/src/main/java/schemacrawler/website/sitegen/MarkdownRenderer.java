/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

/** The only way the generator turns Markdown into HTML, so the engine can be replaced. */
public interface MarkdownRenderer {

  /** Renders Markdown to an HTML fragment, with relative {@code .md} links pointing to pages. */
  String render(String markdown);
}
