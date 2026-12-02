/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

import java.util.HashMap;
import java.util.Map;
import org.thymeleaf.context.Context;

/** Values that the layout uses to render one page. Contributors write into it. */
public class PageModel {

  private final Map<String, Object> attributes = new HashMap<>();

  public PageModel(final String basePath, final String body, final String version) {
    requireNonNull(basePath, "Page base path is not provided");
    requireNonNull(body, "Page body is not provided");
    requireNonNull(version, "Project version is not provided");
    put("basePath", basePath);
    put("body", body);
    put("version", version);
  }

  public String body() {
    return (String) get("body");
  }

  public Object get(final String name) {
    requireNonNull(name, "Page model attribute name is not provided");
    return attributes.get(name);
  }

  public void put(final String name, final Object value) {
    requireNonNull(name, "Page model attribute name is not provided");
    requireNonNull(value, "No value provided for page model attribute <" + name + ">");
    attributes.put(name, value);
  }

  Context toContext() {
    final Context context = new Context();
    context.setVariables(attributes);
    return context;
  }
}
