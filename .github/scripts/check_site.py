#!/usr/bin/env python3
"""Check the discoverability of the built SchemaCrawler website, or smoke test the deployed site.

Build check (exit 1 on any problem; each message names the page):

    check_site.py --root docs-builder/schemacrawler-website/target/_website

Post-deployment smoke test (exit 1 if any URL is not served):

    check_site.py --smoke https://www.schemacrawler.com
"""

from __future__ import annotations

import argparse
import html.parser
import json
import pathlib
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from typing import Dict, List, Optional, Sequence

DEFAULT_BASE_URL = "https://www.schemacrawler.com"
SMOKE_PATHS = (
    "robots.txt",
    "sitemap.xml",
    "llms.txt",
    "mcpserver.html",
    "importance.html",
    "_pagefind/pagefind.js",
)
SEARCH_INDEX_ENTRY_POINT = "_pagefind/pagefind.js"
PRODUCT_PAGES = ("index.html", "mcpserver.html", "scribe.html")
SITEMAP_NAMESPACE = "{http://www.sitemaps.org/schemas/sitemap/0.9}"
LLMS_LINK_RE = re.compile(r"\[[^\]]*\]\(([^)\s]+)\)")


class _HeadParser(html.parser.HTMLParser):
    """Collect the title, canonical link and JSON-LD blocks of an HTML page."""

    def __init__(self) -> None:
        super().__init__()
        self.title: Optional[str] = None
        self.canonical: Optional[str] = None
        self.json_ld: List[str] = []
        self._in_title = False
        self._in_json_ld = False
        self._title_parts: List[str] = []
        self._json_parts: List[str] = []

    def handle_starttag(self, tag: str, attrs: list) -> None:
        attr_dict = {name.lower(): value for name, value in attrs}
        if tag == "title":
            self._in_title = True
            self._title_parts = []
        elif tag == "link" and (attr_dict.get("rel") or "").lower() == "canonical":
            self.canonical = attr_dict.get("href")
        elif tag == "script" and attr_dict.get("type") == "application/ld+json":
            self._in_json_ld = True
            self._json_parts = []

    def handle_endtag(self, tag: str) -> None:
        if tag == "title" and self._in_title:
            self._in_title = False
            self.title = "".join(self._title_parts).strip()
        elif tag == "script" and self._in_json_ld:
            self._in_json_ld = False
            self.json_ld.append("".join(self._json_parts))

    def handle_data(self, data: str) -> None:
        if self._in_title:
            self._title_parts.append(data)
        elif self._in_json_ld:
            self._json_parts.append(data)


def _parse_page(path: pathlib.Path) -> _HeadParser:
    parser = _HeadParser()
    parser.feed(path.read_text(encoding="utf-8"))
    parser.close()
    return parser


def generated_pages(root: pathlib.Path) -> List[pathlib.Path]:
    """Generated pages are the HTML files that have their Markdown source published beside them."""
    return sorted(
        path for path in root.rglob("*.html") if path.with_suffix(".md").is_file()
    )


def expected_url(root: pathlib.Path, page: pathlib.Path, base_url: str) -> str:
    relative = page.relative_to(root).as_posix()
    base = base_url.rstrip("/")
    if relative == "index.html":
        return base + "/"
    return base + "/" + relative


def check_titles_and_canonicals(
    root: pathlib.Path, pages: Sequence[pathlib.Path], base_url: str
) -> List[str]:
    problems: List[str] = []
    titles: Dict[str, List[str]] = {}
    for page in pages:
        name = page.relative_to(root).as_posix()
        parsed = _parse_page(page)
        if not parsed.title:
            problems.append(f"{name}: page has no title")
        else:
            titles.setdefault(parsed.title, []).append(name)
        expected = expected_url(root, page, base_url)
        if not parsed.canonical:
            problems.append(f"{name}: page has no canonical URL")
        elif parsed.canonical != expected:
            problems.append(
                f"{name}: canonical URL <{parsed.canonical}> is not the page's own URL <{expected}>"
            )
    for title, names in titles.items():
        if len(names) > 1:
            problems.append(f"Duplicate title <{title}> on pages: {', '.join(names)}")
    return problems


def check_json_ld(root: pathlib.Path, pages: Sequence[pathlib.Path]) -> List[str]:
    problems: List[str] = []
    for page in pages:
        name = page.relative_to(root).as_posix()
        for block in _parse_page(page).json_ld:
            try:
                json.loads(block)
            except json.JSONDecodeError as error:
                problems.append(f"{name}: structured data is not valid JSON ({error})")
    return problems


def check_product_structured_data(root: pathlib.Path) -> List[str]:
    """The home page and the product pages each carry their own SoftwareApplication data."""
    problems: List[str] = []
    for name in PRODUCT_PAGES:
        page = root / name
        if not page.is_file():
            problems.append(f"{name}: product page is missing")
            continue
        types = []
        for block in _parse_page(page).json_ld:
            try:
                types.append(json.loads(block).get("@type"))
            except json.JSONDecodeError:
                # Reported by check_json_ld; do not report the page twice
                types.append("SoftwareApplication")
            except AttributeError:
                pass
        if "SoftwareApplication" not in types:
            problems.append(f"{name}: page has no SoftwareApplication structured data")
    return problems


def _local_path(root: pathlib.Path, url: str, base_url: str) -> Optional[pathlib.Path]:
    """Map a URL on this site to a file under root, or None for a URL on another site."""
    base = base_url.rstrip("/")
    if url.startswith(base + "/") or url == base:
        relative = url[len(base) :].lstrip("/")
    elif urllib.parse.urlparse(url).scheme:
        return None
    else:
        relative = url
    relative = urllib.parse.urlparse(relative).path
    if relative == "" or relative.endswith("/"):
        relative += "index.html"
    return root / relative


def check_sitemap(root: pathlib.Path, base_url: str) -> List[str]:
    sitemap = root / "sitemap.xml"
    if not sitemap.is_file():
        return ["sitemap.xml: file is missing"]
    problems: List[str] = []
    try:
        tree = ET.parse(sitemap)
    except ET.ParseError as error:
        return [f"sitemap.xml: not valid XML ({error})"]
    for loc in tree.getroot().iter(SITEMAP_NAMESPACE + "loc"):
        url = (loc.text or "").strip()
        target = _local_path(root, url, base_url)
        if target is None:
            problems.append(f"sitemap.xml: URL <{url}> is not on this site")
        elif not target.is_file():
            problems.append(f"sitemap.xml: URL <{url}> has no generated page")
    return problems


def check_llms_txt(root: pathlib.Path, base_url: str) -> List[str]:
    llms = root / "llms.txt"
    if not llms.is_file():
        return ["llms.txt: file is missing"]
    problems: List[str] = []
    for url in LLMS_LINK_RE.findall(llms.read_text(encoding="utf-8")):
        target = _local_path(root, url, base_url)
        if target is not None and not target.is_file():
            problems.append(f"llms.txt: link <{url}> does not resolve to a generated page")
    return problems


def check_search_index(root: pathlib.Path) -> List[str]:
    if not (root / SEARCH_INDEX_ENTRY_POINT).is_file():
        return [f"{SEARCH_INDEX_ENTRY_POINT}: search index is missing (run Pagefind on the site)"]
    return []


def check_site(root: pathlib.Path, base_url: str) -> List[str]:
    if not root.is_dir():
        return [f"{root}: site directory does not exist"]
    pages = generated_pages(root)
    if not pages:
        return [f"{root}: no generated pages found"]
    return (
        check_titles_and_canonicals(root, pages, base_url)
        + check_json_ld(root, pages)
        + check_product_structured_data(root)
        + check_sitemap(root, base_url)
        + check_llms_txt(root, base_url)
        + check_search_index(root)
    )


def smoke_test(base_url: str, paths: Sequence[str] = SMOKE_PATHS) -> List[str]:
    problems: List[str] = []
    for path in paths:
        url = base_url.rstrip("/") + "/" + path
        try:
            request = urllib.request.Request(url, headers={"User-Agent": "schemacrawler-site-check"})
            with urllib.request.urlopen(request, timeout=30) as response:
                if response.status != 200:
                    problems.append(f"{url}: HTTP {response.status}")
        except urllib.error.HTTPError as error:
            problems.append(f"{url}: HTTP {error.code}")
        except (urllib.error.URLError, TimeoutError) as error:
            problems.append(f"{url}: not reachable ({error})")
    return problems


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--root", type=pathlib.Path, help="Built site directory to check.")
    mode.add_argument("--smoke", metavar="BASE_URL", help="Deployed site to smoke test.")
    parser.add_argument(
        "--base-url", default=DEFAULT_BASE_URL, help="Public base URL of the site (build check)."
    )
    args = parser.parse_args(argv)

    if args.smoke:
        problems = smoke_test(args.smoke)
    else:
        problems = check_site(args.root, args.base_url)

    for problem in problems:
        print(f"ERROR: {problem}", file=sys.stderr)
    if problems:
        print(f"{len(problems)} problem(s) found", file=sys.stderr)
        return 1
    print("Site checks passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
