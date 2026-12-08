/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package com.example;

import static java.util.stream.Collectors.joining;

import java.util.List;
import java.util.logging.Level;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Table;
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
    // the tables. The vocabulary always has its terms, so check that it is trusted before showing
    // them to a reader. They are printed here either way, so that the example shows something.
    System.out.println("vocabulary");
    System.out.printf("- trusted: %b%n", vocabulary.isTrusted());
    System.out.println("- terms");
    final List<VocabularyTerm> terms = vocabulary.terms();
    for (final VocabularyTerm term : terms.subList(0, Math.min(10, terms.size()))) {
      System.out.printf("  - %s (from %d objects)%n", term.word(), term.objectCount());
    }

    // The terms of a table are the terms used in its name, and in the names of its columns,
    // indexes, constraints and triggers, in the same rank order as the vocabulary
    System.out.println("- tables");
    for (final Table table : catalog.getTables()) {
      final List<VocabularyTerm> tableTerms = vocabulary.termsOf(table.key());
      System.out.printf(
          "  - %s: %s%n",
          table.getFullName(),
          tableTerms.stream().map(VocabularyTerm::word).collect(joining(", ")));
    }
  }

  private static DatabaseConnectionSource getDataSource() {
    final String connectionUrl = "jdbc:sqlite::resource:test.db";
    return DatabaseConnectionSources.newDatabaseConnectionSource(
        connectionUrl, new MultiUseUserCredentials("", ""));
  }
}
