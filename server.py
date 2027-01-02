"""
Clone Detector — chhota web server (sirf Python stdlib).

Chalane ka tareeka:
    python3 server.py
Phir browser mein http://localhost:8000 kholo, site ka URL daalo,
Analyze dabao — report aa jayegi.

Port badalna hai to: PORT=9000 python3 server.py
"""

import json
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

from analyzer import analyze_url

INDEX_HTML = (Path(__file__).parent / "index.html").read_bytes()


class Handler(BaseHTTPRequestHandler):
    def _send(self, code, body, content_type):
        self.send_response(code)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if self.path in ("/", "/index.html"):
            self._send(200, INDEX_HTML, "text/html; charset=utf-8")
        else:
            self._send(404, b"Not found", "text/plain; charset=utf-8")

    def do_POST(self):
        if self.path != "/analyze":
            self._send(404, b"Not found", "text/plain; charset=utf-8")
            return
        try:
            length = int(self.headers.get("Content-Length", "0"))
            payload = json.loads(self.rfile.read(length).decode("utf-8"))
            url = str(payload.get("url", "")).strip()
        except Exception:
            body = json.dumps({"error": "Request samajh nahi aaya"}).encode()
            self._send(400, body, "application/json; charset=utf-8")
            return
        if not url:
            body = json.dumps({"error": "Pehle URL daalo"}).encode()
            self._send(400, body, "application/json; charset=utf-8")
            return
        try:
            result = analyze_url(url)
        except Exception as e:
            body = json.dumps({"error": str(e)}).encode()
            self._send(400, body, "application/json; charset=utf-8")
            return
        body = json.dumps(result, ensure_ascii=False).encode("utf-8")
        self._send(200, body, "application/json; charset=utf-8")

    def log_message(self, fmt, *args):
        pass  # clean output rakho


def main():
    port = int(os.environ.get("PORT", "8000"))
    server = ThreadingHTTPServer(("0.0.0.0", port), Handler)
    print(f"Clone Detector chalu hai: http://localhost:{port}")
    print("Band karne ke liye Ctrl+C dabao.")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
