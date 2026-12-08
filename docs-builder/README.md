# SchemaCrawler Website

The "schemacrawler-website" module builds the website at https://www.schemacrawler.com from the Markdown files in the `docs` folder.

## Build the site

From the `docs-builder` directory, build the site into `schemacrawler-website/target/_website`.

```
mvn clean test
```

## Build the search index and try search locally

Search uses [Pagefind](https://pagefind.app), which indexes the generated HTML. It is not part of the Maven build, so the search box stays empty until you build the index, and `mvn clean` deletes the index. You need Node.js (for `npx`) only when you want to try search. Run it from the `docs-builder` directory after the site is built, with the same pinned version that the `publish-website.yml` workflow uses.

```
npx --yes pagefind@1.6.0 --site ./schemacrawler-website/target/_website --output-subdir _pagefind
```

The `--output-subdir _pagefind` option writes the index to `_pagefind`, where the layout expects it.

Search does not work from `file://` URLs, so serve the folder over HTTP, and then open http://localhost:8000 and type in the search box.

```
python -m http.server 8000 --directory ./schemacrawler-website/target/_website
```

## Check the generated site

The workflow runs these checks after the build and the search index. They fail on duplicate titles, a canonical URL that names another page, a sitemap URL with no page, an `llms.txt` link that does not resolve, invalid JSON-LD, and a missing search index.

```
python ../.github/scripts/test_check_site.py
python ../.github/scripts/check_site.py --root ./schemacrawler-website/target/_website
```
