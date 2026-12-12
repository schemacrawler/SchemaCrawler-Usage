# SchemaCrawler Output

SchemaCrawler generates clean [plain
text,](snapshot-examples/snapshot.txt) 
[HTML5,](snapshot-examples/snapshot.md) [HTML5 with embedded
diagrams,](snapshot-examples/snapshot.svg.md) or [JavaScript object
notation (JSON)](snapshot-examples/snapshot.json) output. The HTML5
output is a combination of valid XML (that can be manipulated by XML
tools or XSLT), and HTML that can be viewed in a browser. The output
serves for database documentation, and is designed to be
[diff-ed](https://en.wikipedia.org/wiki/Diff) against other database
schemas.

For RDF tools, the `shacl` command writes your schema as [SHACL shapes in Turtle](snapshot-examples/snapshot.ttl), and in other RDF formats; see [SchemaCrawler SHACL](shacl.md).

Use text or HTML output for readable, diffable schema snapshots. Use JSON or YAML when another tool needs structured metadata; these formats are version-specific and are not intended for diffs. For navigable Markdown documentation designed for people and AI tools, use [SchemaCrawler Scribe](scribe.md).

SchemaCrawler is unique among database documentation tools in that you
do not need to know the table names or column names that you are
interested in. All you need is a search expression, in the form of a
regular expression. SchemaCrawler has powerful command-line options to
match tables, and then find other related tables, whether they are
parent or child tables. If your schema changes, you can simply
regenerate the diagram, without having to know the exact changes that
were made.

## Text Output Options

SchemaCrawler outputs complete details of your database schema [(see
HTML output)](html-examples/html.md), and in addition offers several
options to change what you see on the database diagram. Here are a few
variations, with examples in SchemaCrawler's HTML output format:

- Suppress schema names and foreign key names, using the
  `--portable=names` command-line option [(see
  HTML output)](html-examples/html_2_portablenames.md).
- Show significant columns, such as primary and foreign key columns,
  and columns that are part of unique indexes. Use the
  `--info-level=standard --command=brief` command-line option [(see
  HTML output)](html-examples/html_3_important_columns.md).
- Show column ordinals, by setting configuration option
  `schemacrawler.format.show_ordinal_numbers=true` in the
  configuration file [(see
  HTML output)](html-examples/html_4_ordinals.md).
- Display columns in alphabetical order, using the `-sortcolumns`
  command-line option [(see
  HTML output)](html-examples/html_5_alphabetical.md).
- Grep for columns, and also display outgoing relationships, using
  `--grep-columns=.*\\.BOOKS\\..*\\.ID` as a command-line option, with
  an appropriate regular expression [(see
  HTML output)](html-examples/html_6_grep.md).
