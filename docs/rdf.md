# SchemaCrawler RDF

SchemaCrawler can describe your database as RDF, the standard format for linked data and knowledge graphs. The main part of the output is a set of [SHACL](https://www.w3.org/TR/shacl/) shapes, which say what data extracted from your database has to look like. Standard tools can read and enforce them, and no database connection is needed.

> *NOTE:* SchemaCrawler RDF is experimental, and in the process of being finalized.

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

Tables, and the predicates for columns and foreign keys, are identified by IRIs that are built from a base IRI. Set it with `--base-iri`, to the same value that you use when you convert your data to RDF. The default is `https://example.org/db/`.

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

Check constraints, triggers and the columns of keys are named with the same `urn:dbcatalog:` identifiers that [Scribe](scribe.md) uses, so the shapes can be joined to Scribe documentation, as long as you do not set a [database scope](#database-scope). Their syntax is defined by the draft [dbcatalog URN Namespace](dbcatalog-urn.md) specification. The `dbcatalog` namespace is not yet registered, and these identifiers are provisional: they have the version `v0` until the registration review is complete, and may change.

## Database scope

The `urn:dbcatalog:` identifiers have the scope `*` by default, which makes them local: they do not say which database an object belongs to, so two databases can give their objects the same identifiers. The [specification](dbcatalog-urn.md) does not consider these to be URNs. SchemaCrawler logs a warning when it writes identifiers with this scope, and still writes the RDF. Set a scope with `--database-scope`, or with the configuration key `schemacrawler.rdf.database-scope`, to combine the RDF of several databases. The command-line option wins over the configuration key.

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=rdf \
  --database-scope=example.com/books \
  --output-file=shapes.ttl
```

A column is then identified as `urn:dbcatalog:v0:example.com/books:column:...`. The scope is one of:

| Form | Example |
| --- | --- |
| A domain that you control, and a name for the database | `example.com/books` |
| A lower-case UUID that you generate once and keep with the database | `0b9f4c1e-6a2d-4f7b-9c31-5e8a2d4b7f10` |
| The placeholder, which is the default | `*` |

The domain has to be in lower case, and special characters in the name have to be percent-encoded, so `My Books` is written as `My%20Books`. Any other value is an error, and nothing is written. SchemaCrawler does not generate a scope, and does not check who owns it or whether another database uses it. The rules are in the [dbcatalog URN Namespace](dbcatalog-urn.md) specification.

The scope changes only the `urn:dbcatalog:` identifiers, not the IRIs that are built from the [base IRI](#base-iri). [Scribe](scribe.md) has no scope option, so identifiers with a scope do not match those in Scribe output, and the two can no longer be joined on `sc:identifier`.

## Shape IRIs

A column appears in the output under three IRIs, one for each thing that it names. These are for the column `TITLE` of the table `BOOKS` in the test database:

| What it names | IRI |
| --- | --- |
| The predicate in your data (`sh:path`) | `https://example.org/db/PUBLIC/BOOKS/BOOKS#TITLE` |
| The validation rule (the shape) | `https://example.org/db/PUBLIC/BOOKS/BOOKS#shape:TITLE` |
| The column itself (`sc:identifier`) | `urn:dbcatalog:v0:*:column:PUBLIC/BOOKS/BOOKS/TITLE` |

The first two change with the [base IRI](#base-iri). The third does not, so with a [database scope](#database-scope) you can match the same column across shapes generated for test and production.

The shape of a table has the table's IRI, which is also the class of its rows. Every other shape is named from the Direct Mapping IRI that it describes, as the column shape is:

| Shape | Name |
| --- | --- |
| Foreign key | `https://example.org/db/PUBLIC/BOOKS/BOOKAUTHORS#shape:ref-BOOKID` |
| Primary key, unique constraint or unique index | `https://example.org/db/PUBLIC/BOOKS/BOOKAUTHORS#unique:BOOKID;AUTHORID` |

Each shape points to its database object with `sc:identifier`. A key or foreign key with no name, or with a name that the database generated, still has a shape name, but no identifier. A validation report names the shape in `sh:sourceShape`, and the predicate of your data in `sh:resultPath`, such as `https://example.org/db/PUBLIC/BOOKS/BOOKS#TITLE`. SchemaCrawler v18.1.0 used other values for `sh:sourceShape`, and `sh:resultPath` has not changed, so it is the safer value to filter on.

One limit comes from the Direct Mapping: a column named `ref-X`, in a table with a foreign key on `X`, has the same predicate as the foreign key, so the two become one shape.

Shapes that were written with different base IRIs have different names, so their graphs can be combined. Runs with the same base IRI, such as two snapshots of one database, give their shapes the same names, so keep each in its own named graph. The nodes that are named by `urn:dbcatalog:` identifiers are shared between combined graphs unless each run has its own [database scope](#database-scope).

## Choosing what to write

The output has two parts, which you can write together or separately with `--facets`, a comma-separated list. The default is both.

| Facet | Writes |
| --- | --- |
| `concepts` | A glossary of the kinds of database object, such as table, view and foreign key, with a definition for each. It is the same for every database. |
| `shapes` | The database itself, with its title and product, and the SHACL shapes of its schemas, tables, columns, keys, uniqueness constraints, check constraints and triggers. |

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
- **Check constraints and triggers**, recorded as descriptions, since SHACL cannot enforce them.

Each element also carries descriptive facts, such as its name, its full name, its type and its position in a key, so the output is useful for exploring the schema as well as for validation.

### Enumerated column values

For MySQL and PostgreSQL enum columns, `--info-level=maximum` loads the declared values and writes them as an ordered `sh:in` list of string literals. Below maximum, enum values are not loaded, so no `sh:in` constraint is written.

For example, with a MySQL column `mood ENUM('sad', 'ok', 'happy')`, use:

```sh
schemacrawler.sh \
  --server=mysql \
  --host=localhost \
  --database=shop \
  --info-level=maximum \
  --command=rdf \
  --output-file=shapes.ttl
```

Its property shape includes `sh:in ("sad" "ok" "happy")`.

## Also See

- [SchemaCrawler Scribe](scribe.md)
- [SchemaCrawler Output](output.md)
- [dbcatalog URN Namespace](dbcatalog-urn.md)
- [W3C Direct Mapping of Relational Data to RDF](https://www.w3.org/TR/rdb-direct-mapping/)
