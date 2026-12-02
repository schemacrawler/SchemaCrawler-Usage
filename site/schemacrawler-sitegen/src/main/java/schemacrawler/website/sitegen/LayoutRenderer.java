/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.AbstractConfigurableTemplateResolver;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.templateresolver.FileTemplateResolver;

/** Thymeleaf wrapper that renders a page model through the one shared {@code layout.html}. */
public class LayoutRenderer {

  private static final String LAYOUT_TEMPLATE = "layout";

  private final TemplateEngine engine;

  /** Uses the layout bundled with the generator. */
  public LayoutRenderer() {
    this(new ClassLoaderTemplateResolver(), "default-layout/");
  }

  /** Uses {@code layout.html} from the given directory. */
  public LayoutRenderer(final Path layoutDirectory) {
    this(new FileTemplateResolver(), layoutDirectory.toAbsolutePath() + "/");
  }

  private LayoutRenderer(final AbstractConfigurableTemplateResolver resolver, final String prefix) {
    resolver.setPrefix(prefix);
    resolver.setSuffix(".html");
    resolver.setTemplateMode(TemplateMode.HTML);
    resolver.setCharacterEncoding(StandardCharsets.UTF_8.name());
    resolver.setCacheable(true);
    engine = new TemplateEngine();
    engine.setTemplateResolver(resolver);
  }

  public String render(final PageModel model) {
    return engine.process(LAYOUT_TEMPLATE, model.toContext());
  }
}
