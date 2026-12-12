# SchemaCrawler SHACL

SchemaCrawler can describe your database as a SHACL shapes graph. The shapes graph says what RDF data extracted from the database has to look like, in a form that standard tools can read and enforce.

## What SHACL is, and why it is useful

[SHACL](https://www.w3.org/TR/shacl/), the Shapes Constraint Language, is the W3C standard for describing and validating RDF graphs. A shape is a set of rules for the nodes of a graph: which properties they have, how many values each property may have, and what kind of value it is. A SHACL processor checks a data graph against the shapes and reports every node that breaks a rule.

A database schema already says all of this, in its own language. Tables, columns, `NOT NULL`, primary keys, unique keys and foreign keys are a contract for the data. SchemaCrawler turns that contract into SHACL, so that it is machine-readable, and can be used by any SHACL tool, without a connection to the database.

- **A contract for data extracts.** When rows are extracted from the database as RDF, the shapes say what every table, column and link has to look like.
- **Validation with standard tools.** Check an extract, or a transformed copy of it, with any SHACL processor. Missing required values, values of the wrong datatype, duplicate keys and links to the wrong kind of row are reported.
- **A map of the schema in graph form.** The shapes also carry the names, identifiers, types and descriptions of the schema, so graph tools and SPARQL queries can explore it.

### Shapes help only when the data uses the same IRIs

A shape names its nodes and properties by IRI. It can only check data that uses the same IRIs. Writing your own mapping from rows to RDF would mean agreeing on every IRI with the shapes.

SchemaCrawler avoids that by using the IRIs of the [W3C Direct Mapping of Relational Data to RDF](https://www.w3.org/TR/rdb-direct-mapping/). The table, column and foreign key IRIs of the shapes are the ones that a Direct Mapping run produces, so RDF that comes out of a Direct Mapping processor, with a matching base IRI, validates against the shapes without any further mapping. If your data extract uses other IRIs, the shapes will not match it.

This is the main idea behind the feature, so it is explained in full under [IRIs](#iris).

## Usage

Run a standard SchemaCrawler command line. Connect to a database of your choice, and use the `shacl` command. The default format is Turtle. Use `--info-level=standard` or higher, so that keys, unique indexes and foreign keys are loaded. Give a title with `--title`, which becomes the label of the output.

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=shacl \
  --title "Books Database" \
  --output-file=shapes.ttl
```

> **Windows:** Use `schemacrawler.cmd`, and put the whole command on one line, or use backticks (`` ` ``) in PowerShell for line continuation.

With `--info-level=minimum` there are tables and columns, but no keys or foreign keys. `--info-level=standard` adds primary keys, unique indexes and foreign keys, and `--info-level=maximum` adds CHECK constraints and triggers. You can narrow the schema with the usual options, such as `--schemas`, `--tables` and `--grep-columns`, and the shapes describe only what is in the catalog that results.

The [generated example](snapshot-examples/snapshot.ttl) shows the output for SchemaCrawler's test database.

## Output formats

Choose a format with `--output-format`. Turtle is the default, and it is also used when no format is given. The file extension names are accepted as aliases.

| Format | Alias | Writes |
| --- | --- | --- |
| `turtle` | `ttl` | Turtle, grouped by subject, in the order the nodes were created. The default. |
| `ntriples` | `nt` | N-Triples |
| `rdfxml` | `rdf`, `xml` | RDF/XML |
| `jsonld` | | JSON-LD |
| `rdfjson` | `rj` | RDF/JSON |
| `trig` | | TriG, with the shapes in the default graph |
| `nquads` | `nq` | N-Quads, with the shapes in the default graph |

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=shacl \
  --output-format=jsonld \
  --output-file=shapes.jsonld
```

The output is always UTF-8. The command refuses an output encoding that is not UTF-8, and an output format that it does not know, before writing anything.

## IRIs

The output uses two kinds of IRI, for two different jobs.

**Direct Mapping IRIs identify the nodes that appear in data.** They are built from the base IRI, which you set with `--base-iri`, or with the configuration option `schemacrawler.shacl.base-iri`. The default is `https://example.org/db/`, and a trailing slash is added if it is missing. Use the base IRI that you use when you extract the data. Every name is percent-encoded in the way that the Direct Mapping specifies, so that a table named `Celebrity Updates` becomes `Celebrity%20Updates`.

The schema part is `<catalog>/<schema>` when a schema has both a catalog and a name, the one that exists when it has only one, and `_` when it has neither, as in SQLite.

```sh
schemacrawler.sh \
  --server=sqlite \
  --database=sc.db \
  --info-level=standard \
  --command=shacl \
  --base-iri=https://data.example.com/books/ \
  --output-file=shapes.ttl
```

**SchemaCrawler identifiers identify the description of the schema.** Primary keys, unique constraints, unique indexes, check constraints and triggers are not part of the data, so they have no Direct Mapping IRI. They are named by the `catalog://` identifier that SchemaCrawler gives every database object, such as `catalog://tables/Books/constraints/PK_Books`. The same identifiers are used by [Scribe](scribe.md), so the shapes can be joined to Scribe documentation.

Every table, column, named foreign key and named schema carries both. The node has the Direct Mapping IRI, and has `sc:identifier` and `skos:exactMatch` triples that point to the identifier.

### How closely does this follow the Direct Mapping?

Each schema's IRIs are the IRIs that a Direct Mapping run produces when its base IRI is `<base><schema>/`. The Direct Mapping has no notion of schemas, so adding the schema to the base is the way to keep the IRIs of different schemas apart. A foreign key to a table in another schema is an extension, since the Direct Mapping has no such case. The shapes do not describe the row nodes themselves, only the classes and properties, and do not produce data.

## Annotations

Facts that SHACL cannot validate are written as annotations, in the `sc:` namespace, `https://www.schemacrawler.com/ns/shacl#`. Every database object carries the same ones first, in this order, and then the ones for its kind. A value that is unknown or blank is left out.

| Kind | Annotations |
| --- | --- |
| Every object | `sc:schema`, `sc:parent` (the Direct Mapping IRI of the parent table), `sc:parentIdentifier`, `sc:name`, `sc:fullName`, `sc:identifier`, `sc:simpleTypeName` |
| Table | `sc:tableType`, `sc:checkConstraint`, `sc:trigger` |
| Column | `sc:dataType`, `sc:nullable`, `sc:autoIncremented`, `sc:isSignificant`, `sc:precision`, `sc:scale`. `sc:nullable`, `sc:autoIncremented` and `sc:isSignificant` are always `xsd:boolean`. |
| Key | `sc:keyColumn`, which points to numbered key column nodes with `sc:ordinal` and `sc:column`, in key order |
| Foreign key | `sc:references`, `sc:referencedColumn`, `sc:updateRule`, `sc:deleteRule`, `sc:deferrability` |
| Unique index | `sc:indexType` |
| CHECK constraint | `sc:checkDefinition` |
| Trigger | `sc:triggerEvent`, `sc:triggerTiming` |

Columns, unique indexes and triggers also have `dcterms:isPartOf`, which points to their table.

## Also See

- [SchemaCrawler Scribe](scribe.md)
- [SchemaCrawler Output](output.md)
- [W3C Direct Mapping of Relational Data to RDF](https://www.w3.org/TR/rdb-direct-mapping/)
