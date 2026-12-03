/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.website.sitegen;

import static java.util.Objects.requireNonNull;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;

/** Generates the website from a directory of Markdown sources. */
public class SiteGenerator {

  /**
   * Command-line options.
   *
   * @param sourceDirectory Directory of Markdown sources (required).
   * @param outputDirectory Directory to write the generated site to.
   * @param layoutDirectory Directory holding {@code layout.html}, or null for the bundled layout.
   * @param metadataFile Page metadata properties file, or null.
   * @param baseUrl Base URL of the published site.
   * @param version Project version.
   */
  record Options(
      Path sourceDirectory,
      Path outputDirectory,
      Path layoutDirectory,
      Path metadataFile,
      String baseUrl,
      String version) {}

  static final String DEFAULT_BASE_URL = "https://www.schemacrawler.com";

  static final String DEFAULT_VERSION = "dev";

  private static final String USAGE =
      """
      Usage: SiteGenerator <markdown-source-dir> [options]
        --output <dir>        generated site (default: ./_site)
        --layout <dir>        directory holding layout.html (default: bundled test layout)
        --metadata <file>     page-metadata.properties
        --base-url <url>      default %s
        --version <version>   project version for structured data (default: %s)
      """
          .formatted(DEFAULT_BASE_URL, DEFAULT_VERSION);

  public static void main(final String[] args) {
    requireNonNull(args, "Command-line arguments are not provided");
    System.exit(run(args, System.out, System.err));
  }

  static Options parse(final String[] args) {
    Path sourceDirectory = null;
    Path outputDirectory = Path.of("_site");
    Path layoutDirectory = null;
    Path metadataFile = null;
    String baseUrl = DEFAULT_BASE_URL;
    String version = DEFAULT_VERSION;

    for (int i = 0; i < args.length; i++) {
      final String arg = args[i];
      if (arg.startsWith("--")) {
        if (i + 1 >= args.length) {
          throw new IllegalArgumentException("Option <%s> needs a value".formatted(arg));
        }
        i++;
        final String value = args[i];
        switch (arg) {
          case "--output" -> outputDirectory = Path.of(value);
          case "--layout" -> layoutDirectory = Path.of(value);
          case "--metadata" -> metadataFile = Path.of(value);
          case "--base-url" -> baseUrl = value;
          case "--version" -> version = value;
          default -> throw new IllegalArgumentException("Unknown option <%s>".formatted(arg));
        }
      } else if (sourceDirectory == null) {
        sourceDirectory = Path.of(arg);
      } else {
        throw new IllegalArgumentException("Unexpected argument <%s>".formatted(arg));
      }
    }

    if (sourceDirectory == null) {
      throw new IllegalArgumentException("A Markdown source directory is required");
    }
    return new Options(
        sourceDirectory, outputDirectory, layoutDirectory, metadataFile, baseUrl, version);
  }

  static int run(final String[] args, final PrintStream out, final PrintStream err) {
    final Options options;
    try {
      options = parse(args);
    } catch (final IllegalArgumentException e) {
      err.println("Error: " + e.getMessage());
      err.println(USAGE);
      return 2;
    }

    try {
      final int count = new SiteGenerator(options).generate().size();
      out.printf("Generated %d pages in <%s>%n", count, options.outputDirectory());
      return 0;
    } catch (final SiteGenerationException e) {
      err.println("Error: " + e.getMessage());
      if (e.getCause() != null) {
        err.println("Cause: " + e.getCause());
      }
      return 1;
    }
  }

  /** Structured data lives beside the layout, in a {@code structured-data} directory. */
  private static List<PageContributor> createContributors(final Options options) {
    final PageMetadata metadata = PageMetadata.load(options.metadataFile());
    final Path structuredData =
        options.layoutDirectory() == null
            ? null
            : options.layoutDirectory().resolve("structured-data");
    return List.of(
        new TitleAndDescriptionContributor(metadata),
        new CanonicalUrlContributor(options.baseUrl()),
        new OpenGraphContributor(metadata, options.baseUrl()),
        new AlternateMarkdownLinkContributor(),
        new StructuredDataContributor(structuredData, options.version()));
  }

  private final Options options;
  private final MarkdownRenderer markdownRenderer;
  private final LayoutRenderer layoutRenderer;
  private final PageWriter pageWriter;

  private final List<PageContributor> contributors;

  SiteGenerator(final Options options) {
    this.options = options;
    markdownRenderer = new CommonmarkMarkdownRenderer();
    layoutRenderer =
        options.layoutDirectory() == null
            ? new LayoutRenderer()
            : new LayoutRenderer(options.layoutDirectory());
    pageWriter = new PageWriter(options.outputDirectory());
    contributors = createContributors(options);
  }

  /** Generates every page, and returns the pages that were generated. */
  List<Page> generate() {
    final List<Page> pages = new PageSource(options.sourceDirectory()).discover();
    for (final Page page : pages) {
      try {
        generatePage(page);
      } catch (final SiteGenerationException e) {
        throw e;
      } catch (final RuntimeException e) {
        throw new SiteGenerationException(
            "Cannot generate page <%s>".formatted(page.relativePath()), e);
      }
    }
    new SitemapGenerator(options.baseUrl()).write(pages, options.outputDirectory());
    return pages;
  }

  private void generatePage(final Page page) {
    final String body = markdownRenderer.render(page.readMarkdown());
    final PageModel model = new PageModel(page.basePath(), body, options.version());
    for (final PageContributor contributor : contributors) {
      contributor.contribute(page, model);
    }
    pageWriter.write(page, layoutRenderer.render(model));
  }
}
