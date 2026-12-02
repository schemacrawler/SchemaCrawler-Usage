#!/usr/bin/env python3
"""Tests for check_site.py, against a known-good tree and deliberately broken trees."""

from __future__ import annotations

import contextlib
import http.server
import io
import pathlib
import tempfile
import threading
import unittest

import check_site

BASE = "https://www.example.com"


def page(title: str, canonical: str, json_ld: str = "") -> str:
    script = f'<script type="application/ld+json">{json_ld}</script>' if json_ld else ""
    return (
        f"<html><head><title>{title}</title>"
        f'<link rel="canonical" href="{canonical}" />{script}</head><body></body></html>'
    )


def write(root: pathlib.Path, name: str, text: str) -> None:
    path = root / name
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def good_tree(root: pathlib.Path) -> None:
    write(root, "index.html", page("Home", BASE + "/", '{"@type": "SoftwareApplication"}'))
    write(root, "index.md", "# Home")
    ld = '{"@type": "SoftwareApplication"}'
    write(root, "mcpserver.html", page("MCP", BASE + "/mcpserver.html", ld))
    write(root, "mcpserver.md", "# MCP")
    write(root, "scribe.html", page("Scribe", BASE + "/scribe.html", ld))
    write(root, "scribe.md", "# Scribe")
    write(root, "faq.html", page("FAQ", BASE + "/faq.html"))
    write(root, "faq.md", "# FAQ")
    write(root, "examples/demo.html", page("Demo", BASE + "/examples/demo.html"))
    write(root, "examples/demo.md", "# Demo")
    # Not a generated page: has no Markdown source, so it is not checked
    write(root, "html-examples/report.html", "<html><head><title>FAQ</title></head></html>")
    write(
        root,
        "sitemap.xml",
        '<?xml version="1.0"?><urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">'
        f"<url><loc>{BASE}/</loc></url><url><loc>{BASE}/faq.html</loc></url>"
        f"<url><loc>{BASE}/examples/demo.html</loc></url>"
        f"<url><loc>{BASE}/mcpserver.html</loc></url><url><loc>{BASE}/scribe.html</loc></url></urlset>",
    )
    write(root, "_pagefind/pagefind.js", "// index")
    write(root, "llms.txt", f"# Site\n\n- [FAQ]({BASE}/faq.html): questions\n- [Ext](https://other.org/x)\n")


class CheckSiteTest(unittest.TestCase):
    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self._tmp.cleanup)
        self.root = pathlib.Path(self._tmp.name)
        good_tree(self.root)

    def problems(self) -> list[str]:
        return check_site.check_site(self.root, BASE)

    def test_known_good_tree_passes(self) -> None:
        self.assertEqual(self.problems(), [])

    def test_duplicate_title_names_both_pages(self) -> None:
        write(self.root, "faq.html", page("Home", BASE + "/faq.html"))
        problems = self.problems()
        self.assertEqual(len(problems), 1)
        self.assertIn("Duplicate title <Home>", problems[0])
        self.assertIn("faq.html", problems[0])
        self.assertIn("index.html", problems[0])

    def test_canonical_naming_another_page(self) -> None:
        write(self.root, "faq.html", page("FAQ", BASE + "/"))
        problems = self.problems()
        self.assertEqual(len(problems), 1)
        self.assertTrue(problems[0].startswith("faq.html:"))
        self.assertIn("canonical", problems[0])

    def test_missing_canonical(self) -> None:
        write(self.root, "faq.html", "<html><head><title>FAQ</title></head></html>")
        self.assertIn("faq.html: page has no canonical URL", self.problems())

    def test_sitemap_url_without_page(self) -> None:
        text = (self.root / "sitemap.xml").read_text(encoding="utf-8")
        write(self.root, "sitemap.xml", text.replace("</urlset>", f"<url><loc>{BASE}/gone.html</loc></url></urlset>"))
        problems = self.problems()
        self.assertEqual(len(problems), 1)
        self.assertIn("gone.html", problems[0])

    def test_missing_sitemap(self) -> None:
        (self.root / "sitemap.xml").unlink()
        self.assertEqual(self.problems(), ["sitemap.xml: file is missing"])

    def test_broken_llms_link(self) -> None:
        write(self.root, "llms.txt", f"- [Gone]({BASE}/gone.html): missing\n")
        problems = self.problems()
        self.assertEqual(len(problems), 1)
        self.assertIn("llms.txt", problems[0])
        self.assertIn("gone.html", problems[0])

    def test_invalid_json_ld_names_page(self) -> None:
        write(self.root, "index.html", page("Home", BASE + "/", "{not json"))
        problems = self.problems()
        self.assertEqual(len(problems), 1)
        self.assertTrue(problems[0].startswith("index.html:"))
        self.assertIn("structured data", problems[0])

    def test_product_page_without_structured_data(self) -> None:
        write(self.root, "scribe.html", page("Scribe", BASE + "/scribe.html"))
        self.assertEqual(
            self.problems(), ["scribe.html: page has no SoftwareApplication structured data"]
        )

    def test_missing_search_index(self) -> None:
        (self.root / "_pagefind" / "pagefind.js").unlink()
        problems = self.problems()
        self.assertEqual(len(problems), 1)
        self.assertIn("search index is missing", problems[0])

    def test_main_exit_codes(self) -> None:
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(check_site.main(["--root", str(self.root), "--base-url", BASE]), 0)
        write(self.root, "faq.html", page("Home", BASE + "/faq.html"))
        err = io.StringIO()
        with contextlib.redirect_stderr(err):
            self.assertEqual(check_site.main(["--root", str(self.root), "--base-url", BASE]), 1)
        self.assertIn("faq.html", err.getvalue())


class _Handler(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *args: object) -> None:
        pass


class SmokeTest(unittest.TestCase):
    def test_smoke_reports_the_missing_url(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = pathlib.Path(tmp)
            for name in check_site.SMOKE_PATHS:
                write(root, name, "ok")
            (root / "importance.html").unlink()
            handler = lambda *a, **k: _Handler(*a, directory=str(root), **k)  # noqa: E731
            with http.server.ThreadingHTTPServer(("127.0.0.1", 0), handler) as server:
                threading.Thread(target=server.serve_forever, daemon=True).start()
                try:
                    problems = check_site.smoke_test(f"http://127.0.0.1:{server.server_port}")
                finally:
                    server.shutdown()
        self.assertEqual(len(problems), 1)
        self.assertIn("importance.html", problems[0])


if __name__ == "__main__":
    unittest.main()
