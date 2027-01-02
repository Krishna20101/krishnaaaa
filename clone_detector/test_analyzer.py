"""
Clone Detector ke tests — bina internet ke chalte hain.

Run:  python3 -m unittest test_analyzer -v
"""

import threading
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import analyzer


FIXTURE_HTML = """
<html><head>
<title>Free Movies HD — Clone Wala Naam</title>
<meta name="generator" content="WordPress 6.0">
<link rel="icon" href="/favicon.ico">
<script src="https://cdnjs.cloudflare.com/ajax/libs/jquery/3.6.0/jquery.min.js"></script>
<script src="/assets/app.js"></script>
</head><body>
<img src="https://storage.original-site.com/poster1.jpg">
<script>const API = "https://api.original-site.com/v1/feed";</script>
<script async src="https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=ca-pub-1234567890123456"></script>
<script>gtag('config', 'G-ABC123XYZ9');</script>
</body></html>
"""


class TestPureFunctions(unittest.TestCase):
    def test_registrable(self):
        self.assertEqual(analyzer.registrable("api.original-site.com"), "original-site.com")
        self.assertEqual(analyzer.registrable("www.example.com"), "example.com")
        self.assertEqual(analyzer.registrable("127.0.0.1"), "127.0.0.1")
        self.assertEqual(analyzer.registrable("localhost"), "localhost")

    def test_is_cdn(self):
        self.assertTrue(analyzer.is_cdn("cdnjs.cloudflare.com"))
        self.assertTrue(analyzer.is_cdn("www.google-analytics.com"))
        self.assertFalse(analyzer.is_cdn("api.original-site.com"))

    def test_analyze_html_fixture(self):
        page = analyzer.analyze_html(FIXTURE_HTML, "https://mysite-clone.com/")
        self.assertIn("Free Movies HD", page["title"])
        self.assertEqual(page["generator"], "WordPress 6.0")
        self.assertTrue(page["favicon"].endswith("/favicon.ico"))
        self.assertTrue(any("/assets/app.js" in a for a in page["assets"]))

    def test_find_ids_fixture(self):
        ids = analyzer.find_ids(FIXTURE_HTML)
        self.assertIn("ca-pub-1234567890123456", ids["adsense"])
        self.assertIn("G-ABC123XYZ9", ids["analytics_ga"])

    def test_scan_domains_fixture(self):
        from collections import Counter, defaultdict

        counter = Counter()
        sources = defaultdict(set)
        analyzer.scan_domains(FIXTURE_HTML, counter, sources, "html")
        self.assertIn("api.original-site.com", counter)
        self.assertIn("storage.original-site.com", counter)
        self.assertEqual(sources["api.original-site.com"], {"html"})


class _Handler(BaseHTTPRequestHandler):
    routes = {}

    def do_GET(self):
        body, ctype = self.routes.get(self.path, (b"not found", "text/plain"))
        self.send_response(200)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *args):
        pass


class TestEndToEndLocalhost(unittest.TestCase):
    """Do local servers: 'clone' (localhost) aur 'original' (127.0.0.1).
    Clone ka data original se aata hai — detector ko wahi pakadna hai."""

    def setUp(self):
        self.servers = []

    def tearDown(self):
        for srv in self.servers:
            srv.shutdown()
            srv.server_close()

    def _start(self, routes):
        handler = type("H", (_Handler,), {"routes": routes})
        srv = ThreadingHTTPServer(("127.0.0.1", 0), handler)
        port = srv.server_address[1]
        t = threading.Thread(target=srv.serve_forever, daemon=True)
        t.start()
        self.servers.append(srv)
        return port

    def test_detects_original_backend(self):
        orig_port = self._start(
            {"/api/feed.json": (b'{"ok": true}', "application/json"), "/poster.jpg": (b"\xff\xd8fakejpg", "image/jpeg")}
        )
        clone_html = f"""
        <html><head><title>Clone Site</title></head><body>
        <img src="http://127.0.0.1:{orig_port}/poster.jpg">
        <script src="/app.js"></script>
        <script>var adClient = "ca-pub-1234567890123456";</script>
        </body></html>
        """.encode()
        clone_js = f'const API = "http://127.0.0.1:{orig_port}/api/feed.json";'.encode()
        clone_port = self._start(
            {
                "/": (clone_html, "text/html"),
                "/app.js": (clone_js, "application/javascript"),
            }
        )

        result = analyzer.analyze_url(f"http://localhost:{clone_port}/", do_crt=False)

        self.assertEqual(result["candidate_original"], "127.0.0.1")
        self.assertTrue(result["verdict"].startswith("Pakka clone signal"))
        ext = {e["domain"]: e for e in result["external_domains"]}
        self.assertIn("127.0.0.1", ext)
        self.assertTrue(ext["127.0.0.1"]["same_ip"])  # dono 127.0.0.1 hi hain
        self.assertIn("ca-pub-1234567890123456", result["ids"]["adsense"])
        self.assertEqual(result["scanned_assets"], 1)

    def test_empty_url_rejected(self):
        with self.assertRaises(ValueError):
            analyzer.analyze_url("   ", do_crt=False)


if __name__ == "__main__":
    unittest.main()
