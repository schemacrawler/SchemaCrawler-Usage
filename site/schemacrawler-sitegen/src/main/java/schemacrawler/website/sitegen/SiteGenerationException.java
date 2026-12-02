/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

/** Signals a failure to generate the site; the message names the offending page or path. */
public class SiteGenerationException extends RuntimeException {

  private static final long serialVersionUID = 6313441130409415870L;

  public SiteGenerationException(final String message) {
    super(message);
  }

  public SiteGenerationException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
