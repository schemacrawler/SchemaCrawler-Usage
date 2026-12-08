# Schema Vocabulary

## Overview

Every database has its own vocabulary. The names of tables, columns, constraints, indexes, routines and other objects repeat a small set of words, such as `customer`, `order`, `invoice` and `shipment`, and those words say what the database is about. SchemaCrawler builds this vocabulary from the names in a loaded catalog, and ranks the words by the number of objects that use them. It needs no dictionary and no language model, and makes no assumptions about the language of the names, so it works for databases whose names are not in English.

The vocabulary is a compact summary of what a database is about. The [SchemaCrawler AI MCP Server](mcpserver.md) shows the top terms to AI agents in the `about_database` result and in its instructions, so that an agent can use real words from your schema in name patterns instead of guessing. The [importance report](importance.md) also shows the terms that each table uses.

## How the Vocabulary Is Built

SchemaCrawler reads the names of tables and views, columns, triggers, routines, routine parameters, constraints, indexes, sequences and synonyms. It does not use the names of schemas. It then builds the vocabulary by splitting names into words at underscores, hyphens, spaces, camelCase boundaries and acronym boundaries. Each word is a run of letters, lowercased. Singular and plural forms are treated as one word. Then, we drop naming prefixes and generic column words. Rare words are dropped, and finally, the vocabulary is ranked by distinct objects.

## When the Vocabulary Is Trusted

A vocabulary is shown only when SchemaCrawler can trust it. It is trusted when enough words survive the filters, and when those words cover enough of the tables. For a small schema, or a schema with cryptic names such as `kna1` or `SYS_C0012345`, the vocabulary is not trusted. The thresholds are conservative, so that the vocabulary is left out of reports and AI agent instructions when there is doubt. An untrusted vocabulary still has its terms, but it is up to your code to check `isTrusted()` before showing them.

## Building a Vocabulary with the API

The vocabulary is built from a catalog that has already been loaded, using the `schemacrawler-importance` module. Once built, a vocabulary is immutable and serializable, and it holds only words and counts, with no reference to the catalog.

```java
Vocabulary vocabulary = CatalogVocabularyAnalyzer.analyze(catalog);

if (vocabulary.isTrusted()) {
  List<VocabularyTerm> terms = vocabulary.terms();
  for (VocabularyTerm term : terms.subList(0, Math.min(10, terms.size()))) {
    System.out.printf("%s: %d objects%n", term.word(), term.objectCount());
  }

  for (Table table : catalog.getTables()) {
    for (VocabularyTerm term : vocabulary.termsOf(table.key())) {
      System.out.printf("%s uses %s%n", table.getFullName(), term.word());
    }
  }
}
```

Each `VocabularyTerm` has the `word` to show, its singular `stem`, and the `objectCount`. The `terms()` method returns all the terms in rank order, with no limit, so take as many as you need. The `termsOf` method returns the terms that one object uses, which are the terms in the name of a table, and in the names of its columns, indexes, constraints and triggers, in the same rank order. It returns an empty list for an object that is unknown or that has no terms. Both methods return unmodifiable lists.

Neither method checks whether the vocabulary is trusted, so an untrusted vocabulary still returns its terms. Call `isTrusted()` first, and show the terms only when it is true. The importance report and the MCP server do the same.

See the [complete vocabulary example](https://github.com/schemacrawler/SchemaCrawler-Usage/blob/main/examples/src/main/java/com/example/VocabularyExample.java) for how to load a catalog and build its vocabulary, and the other [code examples](code-examples.md).

## Related Features

- [Graph metrics and table importance](importance.md) rank tables by how central they are in the schema, while the vocabulary ranks the words that name them.
- [Implicit associations](implicit-associations.md) find foreign keys that were never declared, from the names of columns.
