# Schema Vocabulary

## Overview

Every database has its own vocabulary. The names of tables, columns, constraints, indexes, routines and other objects repeat a small set of words, such as `customer`, `order`, `invoice` and `shipment`, and those words say what the database is about. SchemaCrawler builds this vocabulary from the names in a loaded catalog, and ranks the words by the number of objects that use them. It needs no dictionary and no language model, and makes no assumptions about the language of the names, so it works for databases whose names are not in English.

The vocabulary is a compact summary of what a database is about. The [SchemaCrawler AI MCP Server](mcpserver.md) shows the top terms to AI agents in the `about_database` result and in its instructions, so that an agent can use real words from your schema in name patterns instead of guessing.

## How the Vocabulary Is Built

SchemaCrawler reads the names of tables and views, columns, triggers, routines, routine parameters, constraints, indexes, sequences and synonyms. It does not use the names of schemas. It then builds the vocabulary by splitting names into words at underscores, hyphens, spaces, camelCase boundaries and acronym boundaries. Each word is a run of letters, lowercased. Singular and plural forms are treated as one word. Then, we drop naming prefixes and generic column words. Rare words are dropped, and finally, the vocabulary is ranked by distinct objects.

## When the Vocabulary Is Trusted

A vocabulary is shown only when SchemaCrawler can trust it. It is trusted when enough words survive the filters, and when those words cover enough of the tables. For a small schema, or a schema with cryptic names such as `kna1` or `SYS_C0012345`, the vocabulary is not trusted, and it provides no terms at all. The thresholds are conservative, so that the vocabulary is left out when there is doubt.

## Building a Vocabulary with the API

The vocabulary is built from a catalog that has already been loaded, using the `schemacrawler-importance` module. Once built, a vocabulary is immutable and serializable, and it holds only words and counts, with no reference to the catalog.

```java
Vocabulary vocabulary = CatalogVocabularyAnalyzer.analyze(catalog);

if (vocabulary.isTrusted()) {
  for (VocabularyTerm term : vocabulary.topTerms(10)) {
    System.out.printf("%s: %d objects%n", term.word(), term.objectCount());
  }
}
```

Each `VocabularyTerm` has the `word` to show, its singular `stem`, and the `objectCount`. Call `topTerms` with the number of terms you want, and the terms come back in rank order. An untrusted vocabulary returns an empty list.

See the [complete vocabulary example](https://github.com/schemacrawler/SchemaCrawler-Usage/blob/main/examples/src/main/java/com/example/VocabularyExample.java) for how to load a catalog and build its vocabulary, and the other [code examples](code-examples.md).

## Related Features

- [Graph metrics and table importance](importance.md) rank tables by how central they are in the schema, while the vocabulary ranks the words that name them.
- [Implicit associations](implicit-associations.md) find foreign keys that were never declared, from the names of columns.
