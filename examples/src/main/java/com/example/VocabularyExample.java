/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package com.example;

import java.util.List;
import java.util.logging.Level;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.LimitOptionsBuilder;
import schemacrawler.schemacrawler.LoadOptionsBuilder;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaCrawlerOptionsBuilder;
import schemacrawler.schemacrawler.SchemaInfoLevelBuilder;
import schemacrawler.tools.utility.SchemaCrawlerUtility;
import schemacrawler.vocabulary.CatalogVocabularyAnalyzer;
import schemacrawler.vocabulary.Vocabulary;
import schemacrawler.vocabulary.VocabularyTerm;
import us.fatehi.utility.datasource.DatabaseConnectionSource;
import us.fatehi.utility.datasource.DatabaseConnectionSources;
import us.fatehi.utility.datasource.MultiUseUserCredentials;
import us.fatehi.utility.logging.LoggingConfig;

/**
 * Demonstrates how to build the vocabulary of a database, which is the ranked list of words that
 * are used in the names of its tables, columns and other objects. The vocabulary is built from the
 * names in a loaded {@link Catalog} alone, with no dictionary and no knowledge of any language.
 */
public final class VocabularyExample {

  public static void main(final String[] args) throws Exception {

    // Set log level
    new LoggingConfig(Level.OFF);

    // Create the options - the vocabulary is built from names, so the minimum schema detail is
    // enough, but it needs every table, so that it can see the whole database
    final LimitOptionsBuilder limitOptionsBuilder =
        LimitOptionsBuilder.builder().includeAllTables();
    final LoadOptionsBuilder loadOptionsBuilder =
        LoadOptionsBuilder.builder().withSchemaInfoLevel(SchemaInfoLevelBuilder.standard());
    final SchemaCrawlerOptions options =
        SchemaCrawlerOptionsBuilder.newSchemaCrawlerOptions()
            .withLimitOptions(limitOptionsBuilder.toOptions())
            .withLoadOptions(loadOptionsBuilder.toOptions());

    // Get the schema definition
    final DatabaseConnectionSource dataSource = getDataSource();
    final Catalog catalog = SchemaCrawlerUtility.getCatalog(dataSource, options);

    // Build the vocabulary from the names of the objects in the catalog
    final Vocabulary vocabulary = CatalogVocabularyAnalyzer.analyze(catalog);

    // A vocabulary is only trusted when enough words survive the filters, and they cover enough of
    // the tables. A vocabulary that is not trusted has no terms.
    System.out.println("vocabulary");
    System.out.printf("- trusted: %b%n", vocabulary.isTrusted());
    System.out.println("- terms");
    final List<VocabularyTerm> terms = vocabulary.topTerms(10);
    for (final VocabularyTerm term : terms) {
      System.out.printf("  - %s (from %d objects)%n", term.word(), term.objectCount());
    }
  }

  private static DatabaseConnectionSource getDataSource() {
    final String connectionUrl = "jdbc:sqlite::resource:test.db";
    return DatabaseConnectionSources.newDatabaseConnectionSource(
        connectionUrl, new MultiUseUserCredentials("", ""));
  }
}
