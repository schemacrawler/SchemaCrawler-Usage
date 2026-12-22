# The dbcatalog URN Namespace

**Status:** Draft. The namespace identifier `dbcatalog` is **not registered** with IANA.  
**Version:** `v1`, draft 1, 2026-12-21  
**Public URL:** <https://www.schemacrawler.com/dbcatalog-urn.html>  
**Registrant and change controller:** Sualeh Fatehi <sualeh@hotmail.com>, [SchemaCrawler](https://www.schemacrawler.com/)  
**License:** [Eclipse Public License 2.0](https://www.eclipse.org/legal/epl-2.0/) (`EPL-2.0`)

## 1. Scope

This document defines Uniform Resource Names (URNs) for the objects that relational database metadata describes, such as schemas, tables, columns, constraints and routines. It is independent of any database product or tool.

The object model follows the SQL standard, ISO/IEC 9075, where the standard has the concept (section 4.1). This document does not require a database to conform to that standard.

A `dbcatalog` URN names an object by its database, its kind and its position by name. It does not locate the object, grant access to it, or describe it.

Not covered by `v1`: routine parameters, user-defined types, domains, privileges, users and roles, database packages, and rows or values.

## 2. Terms and conformance

The key words MUST, MUST NOT, SHOULD, SHOULD NOT and MAY are to be interpreted as described in BCP 14 (RFC 2119 and RFC 8174) when, and only when, they appear in all capitals.

| Term | Meaning |
| --- | --- |
| Stored name | The name of an object as the database catalog holds it, without quoting delimiters. In ISO/IEC 9075 terms, the value of the identifier, as the Information Schema (ISO/IEC 9075-11) shows it |
| Metadata interface | The means by which a name is read, such as a system view or a driver |
| Scope | The part of a URN that says which database the object belongs to |
| Placeholder | A single underscore, `_`, standing for a value that is not there |
| Unavailable | Unknown, unspecified, not supported by the database, empty, or only white space |
| Producer | Software that creates these URNs |
| Consumer | Software that stores, compares or interprets them |

A conforming producer creates only URNs that follow sections 3 to 6. A conforming consumer compares URNs as section 7 says.

## 3. Syntax

```text
urn:dbcatalog:v1:<scope>:<type>:<path>
```

The ABNF below follows RFC 5234, with the case-sensitive strings of RFC 7405. `ALPHA`, `DIGIT` and `HEXDIG` are the core rules of RFC 5234. The scheme `urn` and the namespace identifier `dbcatalog` match in any case, as RFC 8141 requires. Everything after them is case-sensitive.

```abnf
dbcatalog-urn = "urn:dbcatalog:" %s"v1:" scope ":" object

scope         = "_" / uuid-scope / domain-scope
uuid-scope    = 8lchex "-" 4lchex "-" 4lchex "-" 4lchex "-" 12lchex
domain-scope  = label 1*("." label) "/" name
label         = 1*(lcalpha / DIGIT / "-")
lcalpha       = %x61-7A
lchex         = DIGIT / %x61-66

object        = %s"catalog:" name
              / %s"schema:" optional "/" name
              / schema-type ":" schema-path "/" name
              / routine-type ":" schema-path "/" name "/" optional
              / table-type ":" schema-path "/" name "/" name
              / key-type %s":key_column:" schema-path "/" name "/" name "/" name

schema-path   = optional "/" optional      ; catalog, then schema
schema-type   = %s"table" / %s"sequence" / %s"synonym"
routine-type  = %s"procedure" / %s"function" / %s"routine"
table-type    = %s"column" / %s"trigger" / key-type
key-type      = %s"primary_key" / %s"unique_key" / %s"foreign_key"
              / %s"check_constraint" / %s"table_constraint" / %s"index"

optional      = "_" / name
name          = 1*(unreserved / pct-encoded)   ; see section 5
unreserved    = ALPHA / DIGIT / "-" / "." / "_" / "~"
pct-encoded   = "%" HEXDIG HEXDIG
```

In a path, `/` separates names. Outside names, `:` separates the parts of the URN. Neither character ever appears unencoded inside a name.

A `name` is never the single character `_`. An underscore standing alone is always the placeholder (section 5.3).

r-components, q-components and f-components (RFC 8141, section 2.3) have no meaning in this namespace. Producers MUST NOT add them.

## 4. Object types and paths

`C` is the catalog name and `S` the schema name. Either is `_` when unavailable.

| Type | Path | Names the |
| --- | --- | --- |
| `catalog` | `catalog` | Catalog |
| `schema` | `C/schema` | Schema |
| `table` | `C/S/table` | Table or view of any kind |
| `column` | `C/S/table/column` | Column of a table or view |
| `primary_key` | `C/S/table/constraint` | Primary key |
| `unique_key` | `C/S/table/constraint` | Unique or alternate key constraint |
| `foreign_key` | `C/S/table/constraint` | Foreign key, on the referencing table |
| `check_constraint` | `C/S/table/constraint` | CHECK constraint |
| `table_constraint` | `C/S/table/constraint` | Constraint of any other or unknown kind |
| `index` | `C/S/table/index` | Index |
| `trigger` | `C/S/table/trigger` | Trigger |
| `<key type>:key_column` | `C/S/table/key/column` | Column within a key or index |
| `procedure` | `C/S/routine/specific` | Procedure |
| `function` | `C/S/routine/specific` | Function |
| `routine` | `C/S/routine/specific` | Routine whose kind is unknown |
| `sequence` | `C/S/sequence` | Sequence |
| `synonym` | `C/S/synonym` | Synonym or alias |

Rules:

1. Every path has the number of segments that its type shows. A producer MUST NOT leave out a segment.
2. Views, materialized views and other table-like objects have the type `table`, so a URN survives a change between them.
3. Procedures and functions have separate types, because some databases allow one of each with the same name.
4. The last segment of a routine path is the **specific name**, which tells overloaded routines apart. It is `_` when unavailable. A specific name equal to the routine name is still written.
5. In a `key_column` type, the key type is that of the key's own URN. For a foreign key, the column is the referencing column. The position of the column in the key is not part of the URN.
6. An object whose own name is unavailable has no URN. The placeholder stands only for the scope, a catalog, a schema or a specific name. This covers unnamed constraints, index expressions, and a catalog or schema that has no name of its own.
7. A foreign key reference, a view dependency and a similar link are relationships between URNs. They are not expressed in a path.

### 4.1 Relationship to ISO/IEC 9075

| Type | ISO/IEC 9075-2 concept |
| --- | --- |
| `catalog` | Catalog |
| `schema` | SQL-schema |
| `table` | Table: base table or viewed table |
| `column` | Column |
| `primary_key`, `unique_key` | Unique constraint, with or without `PRIMARY KEY` |
| `foreign_key` | Referential constraint |
| `check_constraint` | Table check constraint |
| `table_constraint` | Table constraint |
| `trigger` | Trigger |
| `procedure`, `function`, `routine` | SQL-invoked routine. The specific name is that of the standard |
| `sequence` | Sequence generator |
| `index`, `synonym` | None. These are common in database products but are not part of the standard |

`key_column` types correspond to the columns that a constraint names, and for indexes have no counterpart.

ISO/IEC 9075 identifies a trigger and a constraint by a name within a schema. This namespace places them below their table, because many database products require their names to be unique only there, or not at all.

### 4.2 Versions of this object model

The types are those of this document. A later edition of ISO/IEC 9075 does not change them.

## 5. Names

### 5.1 Which name

A producer MUST use the stored name.

- **Case MUST be kept as the database holds it.** A producer MUST NOT fold case. ISO/IEC 9075 folds a regular (unquoted) identifier to upper case and keeps the case of a delimited (quoted) one, but products differ. PostgreSQL, for example, stores an unquoted `Books` as `books`, Oracle stores it as `BOOKS`, and a quoted `"Books"` is stored as `Books`. Where a database matches names without regard to case, the case in its catalog is used, not the case typed in a query.
- **Quoting delimiters MUST NOT be added.** `"`, `` ` `` and `[ ]` around a name in SQL are syntax, not part of the name. A producer MUST remove delimiters that a metadata interface adds. A character that is part of the stored name, including a quote or bracket, MUST be kept.
- **Qualified names MUST NOT be used as one name.** The catalog, schema and object each have their own segment. A dot in a segment is part of that name.
- **White space MUST be kept**, including leading and trailing spaces that are part of the stored name. Padding that a metadata interface adds, and that is not part of the stored name, is not part of the name.
- **Unicode normalization MUST NOT be applied.** Two names that differ only in normalization form are different names, because a database can hold both.

A name that is not well-formed Unicode, such as one with an unpaired surrogate, has no URN. Replacing characters would let two names share a URN.

### 5.2 Encoding

To encode a name:

1. Take the characters of the stored name as UTF-8 bytes.
2. Write each byte that is an `unreserved` character (`A-Z`, `a-z`, `0-9`, `-`, `.`, `_`, `~`) as itself.
3. Write every other byte as `%` followed by two uppercase hexadecimal digits.

This gives exactly one encoding for each name. A producer MUST NOT percent-encode an unreserved character, except as section 5.3 requires. So a space is `%20` (never `+`), a slash `%2F`, a colon `%3A`, a percent sign `%25`, `$` is `%24` and `#` is `%23`.

The URN is ASCII. A string with unencoded non-ASCII characters is not a `dbcatalog` URN. Software MAY show a decoded form to people, but MUST NOT exchange or compare it as the identifier.

### 5.3 Names that must be encoded in full

| Stored name | Written as | Reason |
| --- | --- | --- |
| `_` | `%5F` | An unencoded `_` is the placeholder |
| `.` | `%2E` | Software may read it as a path step |
| `..` | `%2E%2E` | Software may read it as a path step |

Longer names that contain these characters, such as `_id`, `a.b` or `...`, are not affected.

Generic URI software may decode these three forms, because it treats `_` and `.` as unreserved (RFC 3986, section 6.2.2.2). That would change the object named. Consumers MUST NOT do so.

## 6. Scope

The scope says which **logical database** the object belongs to. It does not identify a server, a connection or a moment in time.

| Form | Example | Use |
| --- | --- | --- |
| Domain and database | `example.com/books` | The assigner controls the domain |
| UUID | `0b9f4c1e-6a2d-4f7b-9c31-5e8a2d4b7f10` | No suitable domain |
| Placeholder | `_` | Scope unavailable |

- A domain MUST be a DNS name in lower case, with internationalized labels as A-labels, and without a trailing dot. The assigner MUST control it when assigning the scope.
- The database part is chosen by the assigner and encoded as section 5 says. It need not be the catalog name.
- A UUID (RFC 9562) MUST be written in lower case, generated once, and kept with the database.
- An assigner MUST NOT reuse a scope for an unrelated database, including after a domain changes hands.
- Copies of one logical database, such as test and production, MAY share a scope if the assigner intends their objects to have the same names.
- A scope MUST NOT contain a password, a user name, or a connection string.

A URN with the scope `_` is **local**. It is unique only within the description that contains it. It MUST NOT be presented as globally unique or persistent, and a consumer MUST NOT conclude that equal local URNs from different sources name the same object. Giving a database a scope later creates new URNs.

## 7. Equivalence

URN-equivalence follows RFC 8141, section 3, with no further rules:

| Part | Case |
| --- | --- |
| `urn` and `dbcatalog` | Not significant |
| Hexadecimal digits in `%XX` | Not significant |
| Everything else, including `v1`, scope, type and names | **Significant** |

Percent-encoding is not decoded before comparison. To compare two URNs, lower the case of `urn:dbcatalog`, raise the case of the hexadecimal digits, and compare the strings exactly.

So `...:table:_/PUBLIC/Books` and `...:table:_/PUBLIC/BOOKS` are different URNs, even for a database that ignores case. The canonical form, which producers MUST write, has `urn:dbcatalog` in lower case and uppercase hexadecimal digits.

## 8. Uniqueness, persistence and limits

A URN identifies a **named position**: a kind of object, under these names, in this scope. A renamed or moved object has a new URN. An object dropped and created again under the same name has the same URN.

A producer MUST NOT assign a scope and path to an object other than the one that the database holds under those names.

Limits:

- Constraint, index and specific names that a database generates can change when a database is rebuilt, and so can their URNs.
- Where the specific name is unavailable, overloaded routines of one kind share a URN.
- Where a database allows two objects of one type and name under one parent, they share a URN.
- A column listed twice in one key has one key column URN.
- A routine inside a package is named by the routine name and specific name that the metadata interface reports. Package routines that report the same pair share a URN.
- Local URNs carry no uniqueness guarantee (section 6).
- Tools that read through different metadata interfaces produce the same URN only if the interfaces report the same names, including which part is the catalog.

## 9. Versions and new types

`v1` is the version of this syntax. New object types MAY be added to `v1` by a revision of this document, if no existing URN changes its meaning or form. A change to the syntax, the encoding or the meaning of an existing type MUST use a new version. A consumer MUST NOT guess the meaning of a version or type that it does not know.

## 10. Security and privacy

- A URN discloses names. Names can reveal what a system holds, such as a table of medical records. Treat URNs with the same care as the schema.
- Names are untrusted input. A consumer that decodes a name MUST NOT put it into SQL, a file path, HTML or a command without the escaping that the use requires.
- Different names can look alike (confusable characters) and decoded names can contain invisible or right-to-left control characters. A display of decoded names SHOULD make these visible.
- A URN grants no access and proves nothing about the object or its source.

## 11. Resolution

No resolution service is defined. A consumer resolves a URN, if it needs to, against metadata that it already holds.

## 12. References

Normative: RFC 8141 (URNs), RFC 3986 (URIs), RFC 3629 (UTF-8), RFC 5234 and RFC 7405 (ABNF), RFC 9562 (UUIDs), BCP 14.

Informative:

- ISO/IEC 9075-1:2023, Database languages SQL, Part 1: Framework (SQL/Framework)
- ISO/IEC 9075-2:2023, Part 2: Foundation (SQL/Foundation)
- ISO/IEC 9075-11:2023, Part 11: Information and Definition Schemas (SQL/Schemata)

## Appendix: Examples (informative)

Which part a database reports as the catalog or the schema depends on the database and the metadata interface.

### By database style

| Style | Object | URN |
| --- | --- | --- |
| Schema only (such as Oracle) | Table `BOOKS` in `LIBRARY` | `urn:dbcatalog:v1:example.com/books:table:_/LIBRARY/BOOKS` |
| Catalog and schema (such as PostgreSQL, SQL Server) | Table `books` in `shop.public` | `urn:dbcatalog:v1:example.com/books:table:shop/public/books` |
| Catalog only (such as MySQL) | Table `books` in `shop` | `urn:dbcatalog:v1:example.com/books:table:shop/_/books` |
| Neither (such as SQLite) | Table `books` | `urn:dbcatalog:v1:_:table:_/_/books` |

### By object type

For a database with the scope `example.com/books`, schema `PUBLIC` and no catalog. Each URN starts with `urn:dbcatalog:v1:example.com/books:`.

| Object | Rest of the URN |
| --- | --- |
| Schema | `schema:_/PUBLIC` |
| Table or view | `table:_/PUBLIC/BOOKS` |
| Column | `column:_/PUBLIC/BOOKS/TITLE` |
| Primary key | `primary_key:_/PUBLIC/BOOKS/PK_BOOKS` |
| Column of the primary key | `primary_key:key_column:_/PUBLIC/BOOKS/PK_BOOKS/ID` |
| Foreign key | `foreign_key:_/PUBLIC/BOOKS/FK_PUBLISHER` |
| Index | `index:_/PUBLIC/BOOKS/PK_BOOKS` |
| Trigger | `trigger:_/PUBLIC/BOOKS/TRG_AUDIT` |
| Function with a specific name | `function:_/PUBLIC/TOTAL/TOTAL_16423` |
| Procedure without a specific name | `procedure:_/PUBLIC/TOTAL/_` |
| Sequence | `sequence:_/PUBLIC/BOOK_ID_SEQ` |

### Names with special characters

| Stored name | Segment |
| --- | --- |
| `Order Details` | `Order%20Details` |
| ` padded ` | `%20padded%20` |
| `a/b` | `a%2Fb` |
| `a:b` | `a%3Ab` |
| `a.b` | `a.b` |
| `100%?#` | `100%25%3F%23` |
| `ORDER$ITEMS` | `ORDER%24ITEMS` |
| `"quoted"` (quotes are part of the name) | `%22quoted%22` |
| `[x]` (brackets are part of the name) | `%5Bx%5D` |
| `注文` | `%E6%B3%A8%E6%96%87` |
| `_` | `%5F` |
| `__` | `__` |
| `.` | `%2E` |
| `..` | `%2E%2E` |
