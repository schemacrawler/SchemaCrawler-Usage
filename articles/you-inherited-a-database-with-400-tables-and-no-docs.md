# You Inherited a Database With 400 Tables and No Docs. Here Is a First-Day Plan.

Someone hands you a database. There is no data dictionary, the person who designed it left years ago, and the schema has no foreign keys, because the application enforced everything in code. You need to be useful by the end of the day.

Opening tables one at a time in a SQL client does not scale. This article is a first-day plan in five steps, each with a command you can copy and the real output it produced. It uses the AdventureWorks sample database on PostgreSQL. Use the latest version of SchemaCrawler: the vocabulary in step 5 and the `importance` options depend on recent releases, and the Docker image in the setup is always the latest one.

Two notes on the worked example before we start:

- AdventureWorks has 80 tables and views, not 400. It is the largest well-known sample with a recognisable domain, and every command here is the same on a bigger schema.
- AdventureWorks ships with 90 declared foreign keys. Inference only has something to find when the keys are missing, so I dropped all of them first. Everything below runs against that stripped copy. On your own undocumented database, skip that part.

Inference and ranking are heuristics. They give you a map to verify, not a verdict.

## Setup

The files for this example are in [`SchemaCrawler-Usage/explore-adventureworks`](https://github.com/schemacrawler/SchemaCrawler-Usage/tree/main/explore-adventureworks). The compose file starts AdventureWorks and a SchemaCrawler container next to it:

```shell
docker compose -f adventureworks.yaml up -d
docker exec -it schemacrawler bash
```

To drop the foreign keys (optional, see above), run this from your host shell:

```shell
docker exec adventureworks psql -U schemacrawler -d postgres -At -c \
  "select format('alter table %I.%I drop constraint %I;', table_schema, table_name, constraint_name)
   from information_schema.table_constraints where constraint_type='FOREIGN KEY'" \
  | docker exec -i adventureworks psql -U schemacrawler -d postgres -q
```

The commands below are run inside the SchemaCrawler container, with these connection options abbreviated as `$DB`:

```shell
DB="--server postgresql --host adventureworks --database postgres --user schemacrawler --password schemacrawler"
```

## Step 1: Crawl once and save a snapshot

Reading catalog metadata from a live database is the slow and sensitive part. Do it once, save the result, and do the rest of the day's work from the file.

```shell
schemacrawler $DB \
  --info-level maximum \
  --command serialize \
  --output-format ser \
  --output-file share/adventureworks.ser
```

This took about 4 seconds here and produced a file of about 250 KB. From now on, point SchemaCrawler at the file instead of the database:

```shell
schemacrawler --server offline --database share/adventureworks.ser \
  --info-level maximum --command list
```

A snapshot uses Java serialization, so load only snapshots you created yourself or trust completely. See the [security considerations](https://www.schemacrawler.com/security-considerations.html).

## Step 2: Infer the foreign keys nobody declared

SchemaCrawler can infer likely foreign keys from names: a column named `ProductID` that matches the primary key of a table named `Product` is probably a reference. Naming style does not matter, so `customer_id`, `CustomerID` and `CUSTOMERID` all work. Inference runs when the snapshot is loaded, so you can use it on the offline file and do not need to crawl again.

```shell
schemacrawler --server offline --database share/adventureworks.ser \
  --info-level maximum \
  --implicit-associations \
  --table-types table \
  --command schema \
  --output-format scdot \
  --output-file share/inferred.dot
```

This finds 29 associations, drawn as dashed lines in the diagram. A sample of them:

```text
salesorderheader.customerid          -> customer.customerid
salesorderheader.creditcardid        -> creditcard.creditcardid
salesorderheader.shipmethodid        -> shipmethod.shipmethodid
salesorderdetail.specialofferid      -> specialoffer.specialofferid
product.productsubcategoryid         -> productsubcategory.productsubcategoryid
productsubcategory.productcategoryid -> productcategory.productcategoryid
address.stateprovinceid              -> stateprovince.stateprovinceid
```

These are real relationships, and they are the ones a person would have drawn. Some are plausible but need checking. For example, `jobcandidate.businessentityid` matched seven tables that all have a `businessentityid` key, and only one of them is the real parent. A shared key name across many tables is where inference needs a human.

A generic column name such as `rowguid` is the classic source of false positives, because many tables have one with the same name and type. SchemaCrawler did not infer any associations from it here. If your database has a generic column that does produce noise, exclude it with `--exclude-columns '.*\.rowguid'`.

## Step 3: Rank the tables by importance

Row counts and column counts are poor guides to which tables matter. The `importance` command builds a graph of the schema and scores each table from 0 to 100 using centrality, reachability and data-modeling signals. The [rank article](rank-your-database-tables-by-importance-with-schemacrawler.md) explains the formula. The output is YAML.

First, without the inferred associations:

```shell
schemacrawler --server offline --database share/adventureworks.ser \
  --info-level maximum \
  --command importance \
  --max-important-tables=5
```

There are no foreign keys, so the graph is built from what remains: views and the routines that read tables. A table that no view mentions is invisible to this ranking.

| Score | Table | Incoming links | Role |
|------:|-------|---------------:|------|
| 74 | `Person.Person` | 7 | strong entity |
| 41 | `Sales.vSalesPerson` | 0 | view |
| 41 | `HumanResources.Employee` | 4 | strong entity |
| 40 | `Person.Address` | 5 | strong entity |
| 40 | `Person.StateProvince` | 5 | strong entity |

Now add the associations from step 2 by repeating the command with `--implicit-associations`:

```shell
schemacrawler --server offline --database share/adventureworks.ser \
  --info-level maximum \
  --implicit-associations \
  --command importance \
  --max-important-tables=5
```

| Score | Table | Incoming links | Role |
|------:|-------|---------------:|------|
| 72 | `Sales.SalesTerritory` | 5 | strong entity |
| 61 | `Sales.SalesOrderHeader` | 0 | strong entity |
| 58 | `HumanResources.Employee` | 14 | strong entity |
| 58 | `Person.Person` | 17 | strong entity |
| 58 | `Production.Product` | 7 | strong entity |

The ranking changes a lot. The sales and production tables, which link to each other only through the missing foreign keys, now appear, and the views drop out. `SalesTerritory` leads because customers, salespeople, state provinces and orders all point at it. Note that `Employee` and `Person` are inflated by the seven-way `jobcandidate.businessentityid` guess from step 2, which is one more reason to check the inferred keys before you trust the ranking.

## Step 4: Cluster the tables into subject areas

The same command reports clusters: groups of tables that are tightly connected, each with an anchor table that represents it.

```shell
schemacrawler --server offline --database share/adventureworks.ser \
  --info-level maximum \
  --implicit-associations \
  --command importance \
  --max-clusters=-1 \
  --max-cluster-size=5
```

With the inferred associations, it found three clusters:

| Size | Anchor table |
|-----:|--------------|
| 33 | `Sales.SalesTerritory` |
| 12 | `Production.Product` |
| 5 | `Sales.SalesOrderHeader` |

The `--max-cluster-size=5` option only limits how many member tables are listed for each cluster; the size column is the full cluster. Without the inferred associations, the same command finds two clusters instead (23 tables around `Person.Person`, and 6 around `HumanResources.Employee`), so the associations change the map. Tables outside the clusters are not strongly connected by anything SchemaCrawler can see. That is a finding too: they are the ones to look at next.

## Step 5: Read the schema vocabulary

Names carry meaning even when constraints are missing. SchemaCrawler splits every table, column, index, constraint, trigger and routine name into words at underscores, case changes and digits, and counts how many objects use each word. Two words that sit next to each other in names, and almost always occur together, are also counted as one term, such as `business entity` or `postal code`. A pair has to be used by at least five objects. It does all this without a dictionary or a language model, so it works for any language.

The vocabulary is part of the `importance` output. Each table and each cluster lists its most-used terms with the number of objects that use each one. A word that never occurs outside a pair is not listed on its own. Words that say nothing about the domain are also left out: generated names such as `not_null` and `pkey`, columns that the database engine adds such as `rowguid`, and class words from data-modeling standards such as `number`, `code`, `type`, `date` and `name`. They can still be part of a pair, such as `phone number` or `first name`. A pair that is only an audit column in many tables, such as `modified date`, is left out too. For the `Sales.SalesTerritory` cluster:

| Term | Objects using it |
|------|-----------------:|
| business entity | 22 |
| addresses | 11 |
| last | 10 |
| title | 9 |
| country region | 8 |
| state | 8 |
| first name | 8 |
| middle name | 8 |
| state province | 8 |
| person | 7 |

Three things to read from this. First, `business entity` is used by 22 objects, which points to a `BusinessEntity` concept that the application treats as a root. Second, `title`, `first name`, `middle name` and `last` point to a person's name, and `country region` and `state province` to a place. Third, `state` is listed beside `state province` because some objects outside this pair use it. The words are shown as written, so `addresses` is plural. Treat the list as a prompt for questions to ask, not as a glossary. A class word is hidden on its own even where it carries meaning: `account_number` is in too few objects to make a pair, so only `account` can appear. The class-word list is in English.

## Do the same with your AI assistant

If you use the SchemaCrawler [MCP server](https://github.com/schemacrawler/SchemaCrawler-AI-MCP-Server-Usage), you can ask for this directly. A prompt that works: "Start with `about_database`, then show me the five most important tables." The server exposes the same importance, clusters and terms, so your assistant works from the schema itself instead of guessing from table names.

## What you have after an hour

- A snapshot file you can analyse anywhere, without touching the production database again.
- A list of candidate foreign keys, with the ambiguous ones identified.
- A ranked list of the tables to read first, and the clusters they belong to.
- A vocabulary of the concepts the original designers used.

Inference and ranking are heuristics. They give you a map to verify, not a verdict.

## Try it

```shell
docker run \
  --mount type=bind,source="$(pwd)",target=/home/schcrwlr/share \
  --rm -it \
  schemacrawler/schemacrawler \
  /opt/schemacrawler/bin/schemacrawler.sh \
  --server sqlite \
  --database share/your-database.db \
  --info-level maximum \
  --command importance
```

- SchemaCrawler on GitHub: https://github.com/schemacrawler/SchemaCrawler
- Docker image: https://hub.docker.com/r/schemacrawler/schemacrawler
- Interactive tutorial, nothing to install: https://killercoda.com/schemacrawler
