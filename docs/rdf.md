# SchemaCrawler RDF

SchemaCrawler can describe your database as RDF, the standard format for linked data and knowledge graphs. The main part of the output is a set of [SHACL](https://www.w3.org/TR/shacl/) shapes, which say what data extracted from your database has to look like. Standard tools can read and enforce them, and no database connection is needed.

## Why use it

A database schema is already a contract for the data: tables, columns, `NOT NULL`, primary keys, unique keys and foreign keys. SchemaCrawler turns that contract into a form that graph tools understand.

- **Validate data extracts.** When rows from your database are converted to RDF, check them with any SHACL processor. Missing required values, values of the wrong datatype, duplicate keys and links to the wrong kind of row are all reported.
- **Share the schema as a graph.** The output carries the names, types, keys and descriptions of the schema, so you can load it into a triple store and explore it with SPARQL, or join it to other linked data.
- **Stay in step with the database.** Generate the shapes from the live schema whenever it changes, instead of maintaining them by hand.

### Shapes work with the W3C Direct Mapping

Shapes can only check data that uses the same IRIs as they do. SchemaCrawler uses the IRIs of the [W3C Direct Mapping of Relational Data to RDF](https://www.w3.org/TR/rdb-direct-mapping/), so RDF produced by a Direct Mapping tool, with a matching base IRI, validates against the shapes with no further mapping. If your extract uses other IRIs, the shapes will not match it. See [Base IRI](#base-iri).

## Usage

Connect to a database as usual, and use the `rdf` command. Use `--info-level=standard` or higher, so that keys, unique indexes and foreign keys are included. `--title` gives the output a label.

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=rdf \
  --title "Books Database" \
  --output-file=shapes.ttl
```

> **Windows:** Use `schemacrawler.cmd`, and put the whole command on one line, or use backticks (`` ` ``) in PowerShell for line continuation.

The shapes describe only what is in the catalog that you load, so you can narrow the schema with the usual options, such as `--schemas`, `--tables` and `--grep-columns`. A foreign key to a table that you left out still has a shape, which names the referenced table.

The [generated example](snapshot-examples/snapshot.ttl) shows the output for SchemaCrawler's test database.

## Output formats

Choose a format with `--output-format`. The default is Turtle. File extensions are accepted as aliases.

| Format | Alias | Writes |
| --- | --- | --- |
| `turtle` | `ttl` | Turtle. The default. |
| `ntriples` | `nt` | N-Triples |
| `rdfxml` | `rdf`, `xml` | RDF/XML |
| `jsonld` | | JSON-LD |
| `rdfjson` | `rj` | RDF/JSON |
| `trig` | | TriG |
| `nquads` | `nq` | N-Quads |

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=rdf \
  --output-format=jsonld \
  --output-file=shapes.jsonld
```

Formats that allow comments start with a short header that records the SchemaCrawler version, database, driver and time of the run. RDF tools ignore it. The output is always UTF-8.

## Base IRI

Tables, columns and foreign keys are identified by IRIs that are built from a base IRI. Set it with `--base-iri`, to the same value that you use when you convert your data to RDF. The default is `https://example.org/db/`.

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=rdf \
  --base-iri=https://data.example.com/books/ \
  --output-file=shapes.ttl
```

Names are encoded as the Direct Mapping specifies, so a table named `Celebrity Updates` becomes `Celebrity%20Updates`. Each schema is added to the base IRI, which keeps the IRIs of different schemas apart.

Elements that are not part of the data, such as primary keys, unique constraints, CHECK constraints and triggers, are named with the same `urn:dbcatalog:` identifiers that [Scribe](scribe.md) uses, so the shapes can be joined to Scribe documentation. Their syntax is defined by the draft [dbcatalog URN Namespace](dbcatalog-urn.md) specification.

## Choosing what to write

The output has two parts, which you can write together or separately with `--facets`, a comma-separated list. The default is both.

| Facet | Writes |
| --- | --- |
| `concepts` | A glossary of the kinds of database object, such as table, view and foreign key, with a definition for each. It is the same for every database. |
| `shapes` | The database itself, with its title and product, and the SHACL shapes of its schemas, tables, columns, keys, uniqueness constraints, CHECK constraints and triggers. |

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=rdf \
  --facets=shapes \
  --output-file=shapes.ttl
```

With `shapes` alone, the output still refers to the glossary terms by IRI, but does not include the glossary. A name that is not a facet is an error that lists the valid names, and nothing is written.

## What the shapes describe

- **Tables and views**, with their columns.
- **Columns**, with their datatype, and whether a value is required.
- **Primary keys and unique keys**, as uniqueness rules.
- **Foreign keys**, as links to the referenced table.
- **CHECK constraints and triggers**, recorded as descriptions, since SHACL cannot enforce them.

Each element also carries descriptive facts, such as its name, its full name, its type and its position in a key, so the output is useful for exploring the schema as well as for validation.

## Also See

- [SchemaCrawler Scribe](scribe.md)
- [SchemaCrawler Output](output.md)
- [dbcatalog URN Namespace](dbcatalog-urn.md)
- [W3C Direct Mapping of Relational Data to RDF](https://www.w3.org/TR/rdb-direct-mapping/)
