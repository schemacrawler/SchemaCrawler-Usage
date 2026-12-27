# Turn Your Database Schema into SHACL Shapes with One Command

Your database already says what its data must look like: which columns are required, what is unique, what refers to what. SchemaCrawler can write that down as SHACL shapes, so that any SHACL tool can check RDF data against it.

## What is SHACL?

[SHACL](https://www.w3.org/TR/shacl/), the Shapes Constraint Language, is the W3C standard for validating RDF graphs. A shape is a set of rules for a kind of node: which properties it has, how many values each may have, and what type they are. A SHACL processor checks your data against the shapes, and reports every node that breaks a rule.

Databases have had these rules for decades: `NOT NULL`, primary keys, unique keys, foreign keys and column types. The `rdf` command of SchemaCrawler turns them into SHACL.

## The one thing that makes shapes useful

A shape names its nodes and properties by IRI, and it only checks data that uses the same IRIs. So shapes for a database help only if the data uses the IRIs that the shapes expect.

SchemaCrawler uses the IRIs of the [W3C Direct Mapping of relational data to RDF](https://www.w3.org/TR/rdb-direct-mapping/): `<base>/<schema>/<table>` for a table, `<table>#<column>` for a column, and `<table>#ref-<columns>` for a foreign key. If your data is produced by a Direct Mapping, with the same base IRI, it uses the same IRIs, and the shapes apply without any mapping on your side.

## Generate the shapes

Run SchemaCrawler with the `rdf` command. Here is an example for a SQLite database, with output to a Turtle file:

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=rdf \
  --title "Books Database" \
  --output-file=shapes.ttl
```

On Windows, use `schemacrawler.cmd`, and put the command on one line. With PowerShell, replace each trailing backslash with a backtick.

Use `--info-level=standard` or higher, so that keys, unique indexes and foreign keys are loaded. Turtle is the default format. Other choices for `--output-format` are `ntriples` (`nt`), `rdfxml` (`rdf`), `jsonld`, `rdfjson` (`rj`), `trig` and `nquads` (`nq`). Use `--base-iri` to set the base of the IRIs to the one that your data uses, and `--facets=shapes` to write only the shapes, without the ontology header and the concept scheme:

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=rdf \
  --base-iri=https://data.example.com/books/ \
  --output-file=shapes.ttl
```

## What you get

- **A shape for each table.** The table is both an `rdfs:Class` and an `sh:NodeShape`, so every row of the table is checked against it.
- **A property shape for each column.** It has the datatype from the SQL column type (`xsd:integer`, `xsd:decimal`, `xsd:date`, and so on), `sh:maxLength` for character columns, and `sh:minCount 1` for `NOT NULL` and primary key columns.
- **Uniqueness.** Primary keys, unique constraints and unique indexes are checked with SHACL-SPARQL, so a key with several columns works too.
- **Foreign keys.** A link from one row to another must point at a row of the referenced table, and a foreign key to a table that you left out of the catalog is still described.
- **Names for the kinds of object.** Every node points to a concept, such as `scc:primary_key` or `scc:view`, in a small SKOS concept scheme that is written into the output with a definition for each concept. Tables, columns and foreign keys also get an `sh:codeIdentifier` when their name is a valid identifier.
- **A header you can trace.** Turtle, N-Triples, N-Quads and TriG files begin with the usual SchemaCrawler comment lines, which say which version, database and driver produced them, and when. The header is a comment, so it is not part of the graph.
- **Annotations for the rest.** Facts that SHACL cannot validate, such as auto-increment columns, foreign key rules, CHECK constraints and triggers, are written as annotations, with the `urn:dbcatalog:` identifiers that SchemaCrawler uses everywhere. These identifiers are provisional, since the `dbcatalog` namespace is not yet registered.

SchemaCrawler checks that the graph it generates is valid SHACL before it writes anything. Problems that do not stop it, such as a column type with no XSD datatype, are logged as warnings.

## Use the shapes

Load the shapes and your data into any SHACL processor, such as [Apache Jena](https://jena.apache.org/documentation/shacl/), [TopBraid SHACL](https://github.com/TopQuadrant/shacl) or [pySHACL](https://github.com/RDFLib/pySHACL). You will get a report of rows that have a missing required value, a value of the wrong type or too long, a link to the wrong kind of row, or a duplicate key. Uniqueness checks use SHACL-SPARQL, so use a processor that supports it, and expect them to cost more on big data sets.

You can also read the shapes as a description of your schema in graph form, and query them with SPARQL.

## Java requirements

SchemaCrawler is built with Java 25, and every command except `rdf` still runs on Java 17 or later. The `rdf` command uses Apache Jena 6, which needs Java 21 or later.

## Help wanted

The part I am least sure of is the data side. I know of no tool that is verified to produce data with the Direct Mapping IRIs that these shapes expect, so if you extract your relational data to RDF, I would like to hear which tool you use, and whether the shapes fit. Please [open an issue](https://github.com/schemacrawler/SchemaCrawler/issues), or leave a comment here.

## Also see

- [SchemaCrawler RDF documentation](https://www.schemacrawler.com/rdf.html)
- [SchemaCrawler Scribe + Google OKF](https://dev.to/sualeh/schemacrawler-scribe-google-okf-ai-ready-database-docs-you-can-keep-in-git-2off)
- [W3C Direct Mapping of Relational Data to RDF](https://www.w3.org/TR/rdb-direct-mapping/)
