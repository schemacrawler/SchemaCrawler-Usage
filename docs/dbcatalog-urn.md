# The `dbcatalog` URN Namespace

**Status:** Draft for IANA community review. Not registered.  
**Specification:** `v0` (provisional), draft 6, 2026-12-31  
**Namespace identifier:** `dbcatalog` (registration pending)  
**Public URL:** <https://www.schemacrawler.com/dbcatalog-urn.html>  
**Registrant and change controller:** Sualeh Fatehi, [SchemaCrawler](https://www.schemacrawler.com/), <sualeh@hotmail.com>  
**License:** [Creative Commons Attribution 4.0 International](https://creativecommons.org/licenses/by/4.0/) (`CC-BY-4.0`)

## Abstract

This document defines the `dbcatalog` Uniform Resource Name (URN) namespace, which provides location-independent identifiers for named positions in relational database metadata, such as schemas, tables, columns, constraints and routines. The identifiers are independent of any database product or metadata tool.

## Status of This Document

This is a draft offered for IANA community review. `dbcatalog` is not a registered URN namespace, and these URNs should not be presented as registered. This document may change before registration.

Until the registration review is complete, the syntax has the version `v0`. A `v0` URN may change, and carries no promise of stability. The version becomes `v1` when the review is complete (section 9).

## 1. Introduction

This document defines Uniform Resource Names (URNs) for the objects that relational database metadata describes, such as schemas, tables, columns, constraints and routines. It is independent of any database product or tool.

The object model follows the SQL standard, ISO/IEC 9075, where the standard has the concept (section 4.2). This document does not require a database to conform to that standard.

A `dbcatalog` URN names an object by its database, its kind and its position by name. It does not locate the object, grant access to it, or describe it.

Not covered by this version: routine parameters, user-defined types, domains, privileges, users and roles, database packages, and rows or values.

## 2. Conventions and Terminology

The key words MUST, MUST NOT, SHOULD, SHOULD NOT and MAY are to be interpreted as described in BCP 14 (RFC 2119 and RFC 8174) when, and only when, they appear in all capitals.

| Term | Meaning |
| --- | --- |
| Stored name | The name of an object as the database catalog holds it, without quoting delimiters. In ISO/IEC 9075 terms, the value of the identifier, as the Information Schema (ISO/IEC 9075-11) shows it |
| Metadata interface | The means by which a name is read, such as a system view or a driver |
| Scope | The part of a URN that says which database the object belongs to |
| Unavailable | Said of a name or a scope that a producer cannot use. A name is unavailable when the database does not support it; when the metadata interface does not report it, or reports an empty value or only white space; or when it does not distinguish the object, as with a routine specific name that is exactly the same as the routine name, including case. A scope is unavailable when none is assigned. A name that the database generated is not unavailable (section 4.1) |
| Placeholder | A single asterisk, `*`, which stands for an unavailable scope, catalog name, schema name, routine specific name, or constraint, key or index name |
| Producer | Software that creates these URNs |
| Consumer | Software that stores, compares or interprets them |

A conforming producer creates only URNs that follow sections 3 to 6. A conforming consumer compares URNs as section 7 says.

A `dbcatalog` URN identifies a named position in a logical database, not the lifetime or physical identity of a database object. That position is the resource that the URN names. Distinct objects may receive the same URN where their names, and the metadata available to the producer, do not tell them apart. Section 8 describes the limits.

## 3. Syntax

```text
urn:dbcatalog:v0:<scope>:<type>:<path>
```

The ABNF below follows RFC 5234, with the case-sensitive strings of RFC 7405. `ALPHA`, `DIGIT` and `HEXDIG` are the core rules of RFC 5234. The scheme `urn` and the namespace identifier `dbcatalog` match in any case, as RFC 8141 requires. Everything after them is case-sensitive, except for the hexadecimal digits in percent-encoding. The grammar describes canonical producer output; the semantic restrictions below also apply.

```abnf
dbcatalog-urn = "urn:dbcatalog:" %s"v0:" scope ":" object
scope = "*" / uuid-scope / domain-scope
uuid-scope = 8lchex "-" 4lchex "-" 4lchex "-" 4lchex "-" 12lchex
domain-scope = dns-name "/" name
dns-name = dns-label 1*("." dns-label)
dns-label = lcalnum / (lcalnum *61(lcalnum / "-") lcalnum)
lcalnum = lcalpha / DIGIT
lcalpha = %x61-7A
lchex = DIGIT / %x61-66

object = %s"catalog:" name
       / %s"schema:" optional "/" optional
       / simple-type ":" schema-path "/" name
       / routine-type ":" schema-path "/" name "/" optional
       / table-child-type ":" schema-path "/" name "/" name
       / key-type ":" schema-path "/" name "/" key-name
       / key-type %s":key_column:" schema-path
         "/" name "/" key-name "/" name
schema-path = optional "/" optional
simple-type = %s"table" / %s"sequence" / %s"synonym"
routine-type = %s"procedure" / %s"function" / %s"routine"
table-child-type = %s"column" / %s"trigger"
key-type = %s"primary_key" / %s"unique_key" / %s"foreign_key"
         / %s"check_constraint" / %s"table_constraint" / %s"index"
optional = "*" / name
key-name = "*" / name
name = 1*(unreserved / pct-encoded)
unreserved = ALPHA / DIGIT / "-" / "." / "_" / "~"
pct-encoded = "%" HEXDIG HEXDIG
```

In a path, `/` separates names. Outside names, `:` separates the parts of the URN. Neither character ever appears unencoded inside a name.

The grammar alone does not validate DNS or IDNA names, RFC 9562 UUIDs, or canonical name encoding. A canonical `name` is never literally `.` or `..`; section 5.3 gives their encodings. An asterisk is not a character of a `name`, so an unencoded `*` is always a placeholder, and a name `*` is written `%2A`. In the scope, `*` stands for an unavailable scope, and the identifier is not considered a URN (section 6). In the path, `*` stands for an unavailable catalog name, schema name, routine specific name, or constraint, key or index name. A producer SHOULD NOT create a URN for an object with a system-generated name (section 4.1). Path placeholders do not by themselves make a URN local. Percent triplets use uppercase hexadecimal.

r-components, q-components and f-components (RFC 8141, section 2.3) have no meaning in this namespace. Producers MUST NOT add them.

## 4. Object types and paths

`C` is the catalog name and `S` the schema name. Either is `*` when it is unavailable.

| Type | Path | Names the |
| --- | --- | --- |
| `catalog` | `catalog` | Catalog |
| `schema` | `C/S` | Schema, named or not |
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
2. Views, materialized views and other table-like objects have the type `table`.
3. Procedures and functions have separate types, because some databases allow one of each with the same name.
4. The last segment of a routine path is the **specific name**, which distinguishes overloaded routines when the metadata interface provides one. It is written as `*` when it is unavailable. Distinct overloaded routines of one kind and name, whose specific names are unavailable, receive the same URN.
5. In a `key_column` type, the key type is that of the key's own URN. For a foreign key, the column is the referencing column. The position of a column within a key or index is metadata about its membership, and is not part of the URN.
6. A foreign key reference, a view dependency and a similar link are relationships between URNs. They are not expressed in a path.

### 4.1 Catalogs and schemas by database

A path keeps a catalog segment and a schema segment for every database. Where the catalog name or the schema name is unavailable, its segment is `*`.

| Database | Catalogs | Schemas | Catalog segment | Schema segment |
| --- | --- | --- | --- | --- |
| PostgreSQL | No | Yes | `*` | Schema |
| MySQL, MariaDB | Yes | No | Database | `*` |
| Microsoft SQL Server | Yes | Yes | Database | Schema |
| Oracle | No | Yes | `*` | Schema |
| IBM Db2 | No | Yes | `*` | Schema |
| SQLite | No | No | `*` | `*` |
| H2, HyperSQL | Yes | Yes | Catalog | Schema |

A PostgreSQL connection sees only one database, so the scope names it. The catalog name is unavailable, and its segment is `*`.

A producer SHOULD use these segments, whatever its metadata interface reports. For a database that is not listed, a producer follows what the database supports.

An object whose own name is unavailable has no URN, **except a schema**. So an index expression has none, and a catalog whose name is unavailable has no `catalog` URN. A schema whose name is unavailable has a `schema` URN, because it can hold objects. Its name is written as `*`, as in `schema:shop/*` or `schema:*/*`. The other exception is a constraint, key or index whose name is unavailable only because it does not distinguish the object, for which a producer MAY write `*`.

A producer SHOULD NOT create a URN for an object whose name is known to have been generated by the database. This applies to any object type, including schemas, and includes automatically named constraints and indexes. A producer SHOULD NOT create a key-column membership URN if its path would use a generated key or index name. A producer MUST NOT write `*` as a substitute for a system-generated name.

### 4.2 Relationship to ISO/IEC 9075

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
| `index`, `synonym` | None. These are common database concepts but are not part of the standard |

`key_column` types correspond to the columns that a constraint names, and for indexes have no counterpart.

ISO/IEC 9075 identifies a trigger and a constraint by a name within a schema. This namespace places them below their table, because many database products require their names to be unique only there, or not at all.

### 4.3 Versions of this object model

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
| `.` | `%2E` | Software may read it as a path step |
| `..` | `%2E%2E` | Software may read it as a path step |

Longer names that contain these characters, such as `a.b` or `...`, are not affected.

Generic URI software may decode these two forms, because it treats `.` as unreserved (RFC 3986, section 6.2.2.2). That would change the object named. Consumers MUST NOT do so.

## 6. Scope

The scope says which **logical database** the object belongs to. It does not identify a server, a connection or a moment in time.

| Form | Example | Use |
| --- | --- | --- |
| Domain and database | `example.com/books` | The assigner controls the domain |
| UUID | `0b9f4c1e-6a2d-4f7b-9c31-5e8a2d4b7f10` | No suitable domain |
| Placeholder | `*` | Unavailable scope, reserved for tools that need local scopes. The result is not considered a URN |

- A domain MUST be a DNS name of at least two labels, in lower case, with internationalized labels as A-labels, and without a trailing dot. No label may start or end with a hyphen. The assigner MUST control the domain when assigning the scope.
- The database part is chosen by the assigner and encoded as section 5 says. It need not be the catalog name.
- A UUID (RFC 9562) MUST be written in lower case, generated once, and kept with the database.
- An assigner MUST NOT reuse a scope for an unrelated database, including after a domain changes hands. Assigners SHOULD record where a scope came from, for exchange.
- Copies of one logical database, such as test and production, MAY share a scope if the assigner intends their objects to have the same names. Where the database name is part of the path, copies share names only if their database names are the same.
- A scope MUST NOT contain a password, a user name, or a connection string.

> **Note:** An identifier with the scope `*` is **not considered a URN**. The value `*` is reserved for tools that need to use local scopes.

Such a **local identifier** is written with the syntax of this document, but it is not a name in the `dbcatalog` namespace, and it makes no claim to the uniqueness or persistence of a URN. It is unique only within the description that contains it. It MUST NOT be presented as globally unique or persistent, and a consumer MUST NOT conclude that equal local identifiers from different sources name the same object. Giving a database a scope later creates its URNs, which differ from the local identifiers.

Only a `*` in the scope makes an identifier local. In a path, `*` has a different, legitimate use, and does **not** make an identifier local. It stands for an unavailable:

- catalog name or schema name (section 4.1);
- routine specific name (section 4);
- constraint, key or index name (section 4.1).

| Identifier | Local? |
| --- | --- |
| `urn:dbcatalog:v0:example.com/books:index:*/PUBLIC/BOOKS/*` | No. The scope is given |
| `urn:dbcatalog:v0:*:table:shop/dbo/books` | Yes. The scope is `*`, so it is not a URN |

A name that really is `*` is written `%2A`, so it is never read as a placeholder.

## 7. Equivalence

URN-equivalence follows RFC 8141, section 3, with no further rules:

| Part | Case |
| --- | --- |
| `urn` and `dbcatalog` | Not significant |
| Hexadecimal digits in `%XX` | Not significant |
| Everything else, including `v0`, scope, type and names | **Significant** |

Percent-encoding is not decoded before comparison. To compare two URNs, remove any r-component, q-component and f-component, lower the case of `urn:dbcatalog`, raise the case of the hexadecimal digits, and compare the strings exactly. A consumer MUST NOT apply database collation or Unicode normalization.

So `...:table:*/PUBLIC/Books` and `...:table:*/PUBLIC/BOOKS` are different URNs, even for a database that ignores case. Producers MUST write `urn:dbcatalog` in lower case and uppercase hexadecimal digits.

Only the canonical form (section 3) may be written to an RDF graph, because RDF compares IRIs character by character.

## 8. Uniqueness, persistence and limits

A URN identifies a **named position**: a kind of object, under these names, in this scope. A renamed or moved object has a new URN. An object dropped and created again under the same name has the same URN.

A producer MUST NOT assign a scope and path to an object other than the one that the database holds under those names.

Limits:

- Producers SHOULD NOT create URNs for objects with system-generated names (section 4.1), since those names can change when a database is rebuilt.
- When `*` stands for an unavailable constraint, key or index name, distinct objects may receive the same URN.
- Distinct database objects that have the same type and names in the same scope receive the same URN. This can happen to overloaded routines when the metadata interface does not give enough information to tell them apart.
- A key column URN identifies the membership of a named column in a named key or index, not an ordinal position, repeated occurrences or the referenced column. For example, in a foreign key `(a, a)` that references `(x, y)`, both memberships have the URN of column `a` in that key, so the pairing with `x` and `y` is not recorded.
- A producer that cannot determine the kind of a constraint or routine writes `table_constraint` or `routine`. The same object can then have a different URN from a better-informed producer. A producer SHOULD use the specific type whenever it can determine it.
- A routine inside a package is named by the routine name and specific name that the metadata interface reports. Package routines that report the same pair share a URN.
- Producers SHOULD report known collisions in accompanying metadata, and MUST NOT invent names to hide them.
- Local identifiers are not URNs, and carry no uniqueness guarantee (section 6).
- Generic URI software may decode `%2E` and `%2E%2E`, which changes the object named (section 5.3).
- Tools that read through different metadata interfaces produce the same URN only if the interfaces report the same names, including which part is the catalog.

## 9. Versions and new types

`v0` is the version of this syntax while the registration review is under way. It is provisional: a revision of this document MAY change the syntax, the encoding or the meaning of a type without a new version. When the review is complete, the version becomes `v1`.

From `v1` on, new object types MAY be added by a revision of this document, if no existing URN changes its meaning or form. A change to the syntax, the encoding or the meaning of an existing type MUST use a new version. A consumer MUST NOT guess the meaning of a version or type that it does not know.

## 10. Security and Privacy Considerations

- A URN discloses names. Names can reveal what a system holds, such as a table of medical records. Treat URNs with the same care as the schema.
- Names are untrusted input. A consumer that decodes a name MUST NOT put it into SQL, a file path, HTML or a command without the escaping that the use requires.
- Different names can look alike (confusable characters) and decoded names can contain invisible or right-to-left control characters. A display of decoded names SHOULD make these visible.
- A URN grants no access and proves nothing about the object or its source.

## 11. Resolution

No resolution service is defined. A consumer resolves a URN, if it needs to, against metadata that it already holds. Resolution can fail when the database cannot be reached, the object no longer exists, names have changed, or the metadata is ambiguous.

## 12. References

### 12.1 Normative References

- [RFC 2119](https://www.rfc-editor.org/rfc/rfc2119.html), Key words for use in RFCs to Indicate Requirement Levels
- [RFC 3629](https://www.rfc-editor.org/rfc/rfc3629.html), UTF-8, a transformation format of ISO 10646
- [RFC 3986](https://www.rfc-editor.org/rfc/rfc3986.html), Uniform Resource Identifier (URI): Generic Syntax
- [RFC 5234](https://www.rfc-editor.org/rfc/rfc5234.html), Augmented BNF for Syntax Specifications: ABNF
- [RFC 7405](https://www.rfc-editor.org/rfc/rfc7405.html), Case-Sensitive String Support in ABNF
- [RFC 8141](https://www.rfc-editor.org/rfc/rfc8141.html), Uniform Resource Names (URNs)
- [RFC 8174](https://www.rfc-editor.org/rfc/rfc8174.html), Ambiguity of Uppercase vs Lowercase in RFC 2119 Key Words
- [RFC 9562](https://www.rfc-editor.org/rfc/rfc9562.html), Universally Unique IDentifiers (UUIDs)

### 12.2 Informative References

- ISO/IEC 9075-1:2023, Database languages SQL, Part 1: Framework (SQL/Framework)
- ISO/IEC 9075-2:2023, Part 2: Foundation (SQL/Foundation)
- ISO/IEC 9075-11:2023, Part 11: Information and Definition Schemas (SQL/Schemata)

## Appendix A. Examples (Informative)

Which part a database reports as the catalog or the schema depends on the database and the metadata interface. Examples with the scope `*` are local identifiers, not URNs (section 6).

### By database style

| Style | Object | URN |
| --- | --- | --- |
| Schema only (such as Oracle, PostgreSQL) | Table `BOOKS` in `LIBRARY` | `urn:dbcatalog:v0:example.com/books:table:*/LIBRARY/BOOKS` |
| Catalog and schema (such as SQL Server) | Table `books` in `shop.dbo` | `urn:dbcatalog:v0:example.com/books:table:shop/dbo/books` |
| Catalog only (such as MySQL) | Table `books` in `shop` | `urn:dbcatalog:v0:example.com/books:table:shop/*/books` |
| Catalog only (such as MySQL) | Schema whose name is unavailable | `urn:dbcatalog:v0:example.com/books:schema:shop/*` |
| Neither (such as SQLite) | Table `books` | `urn:dbcatalog:v0:*:table:*/*/books` |
| Neither (such as SQLite) | Schema whose name is unavailable | `urn:dbcatalog:v0:*:schema:*/*` |

### By object type

For a database with the scope `example.com/books`, schema `PUBLIC` and no catalog. Each URN starts with `urn:dbcatalog:v0:example.com/books:`.

| Object | Rest of the URN |
| --- | --- |
| Schema | `schema:*/PUBLIC` |
| Table or view | `table:*/PUBLIC/BOOKS` |
| Column | `column:*/PUBLIC/BOOKS/TITLE` |
| Primary key | `primary_key:*/PUBLIC/BOOKS/PK_BOOKS` |
| Column of the primary key | `primary_key:key_column:*/PUBLIC/BOOKS/PK_BOOKS/ID` |
| Foreign key | `foreign_key:*/PUBLIC/BOOKS/FK_PUBLISHER` |
| Index with an explicit name | `index:*/PUBLIC/BOOKS/PK_BOOKS` |
| Constraint with a system-generated name | No URN |
| Index with a system-generated name | No URN |
| Trigger | `trigger:*/PUBLIC/BOOKS/TRG_AUDIT` |
| Function with a specific name | `function:*/PUBLIC/TOTAL/TOTAL_16423` |
| Procedure whose specific name is unavailable | `procedure:*/PUBLIC/TOTAL/*` |
| Sequence | `sequence:*/PUBLIC/BOOK_ID_SEQ` |

### Scopes and other forms

```text
urn:dbcatalog:v0:0b9f4c1e-6a2d-4f7b-9c31-5e8a2d4b7f10:catalog:shop
urn:dbcatalog:v0:example.com/books:table:*/PUBLIC/Caf%C3%A9
```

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
| `_` | `_` |
| `*` | `%2A` |
| `.` | `%2E` |
| `..` | `%2E%2E` |
