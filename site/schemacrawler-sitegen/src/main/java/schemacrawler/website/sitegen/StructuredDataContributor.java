/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Supplies JSON-LD structured data for pages that have a {@code <slug>.json} file in the structured
 * data directory. For {@code SoftwareApplication} data the {@code softwareVersion} is always set to
 * the project version, so that it cannot go stale. The data is parsed and written back by Jackson,
 * so the output is valid JSON and a malformed file fails the build.
 */
public class StructuredDataContributor implements PageContributor {

  private static final String SOFTWARE_APPLICATION = "SoftwareApplication";

  private final Path structuredDataDirectory;
  private final String version;
  private final ObjectMapper mapper = JsonMapper.builder().build();

  /**
   * @param structuredDataDirectory Directory of {@code <slug>.json} files, or null for none.
   * @param version Project version.
   */
  public StructuredDataContributor(final Path structuredDataDirectory, final String version) {
    this.structuredDataDirectory = structuredDataDirectory;
    this.version = requireNonNull(version, "Project version is not provided");
  }

  @Override
  public void contribute(final Page page, final PageModel model) {
    requireNonNull(page, "Page is not provided");
    requireNonNull(model, "Page model is not provided");
    if (structuredDataDirectory == null) {
      return;
    }
    final Path file = structuredDataDirectory.resolve(page.slug() + ".json");
    if (!Files.isRegularFile(file)) {
      return;
    }
    try {
      final JsonNode data = mapper.readTree(Files.readString(file, UTF_8));
      if (data instanceof final ObjectNode object
          && SOFTWARE_APPLICATION.equals(object.path("@type").asString())) {
        object.put("softwareVersion", version);
      }
      // Keep the data from closing the script element that carries it
      model.put("structuredData", mapper.writeValueAsString(data).replace("</", "<\\/"));
    } catch (final IOException | JacksonException e) {
      throw new SiteGenerationException(
          "Invalid structured data <%s> for page <%s>".formatted(file, page.relativePath()), e);
    }
  }
}
