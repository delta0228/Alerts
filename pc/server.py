"""
STOCKY PC Web App — Zero-Dependency Local HTTP Server (Python 3 stdlib).
Launch via `start_pc.bat` or `python pc/server.py` (default http://127.0.0.1:8765).
"""

from __future__ import annotations

import argparse
import json
import sys
import threading
import urllib.parse
import webbrowser
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

PC_DIR = Path(__file__).resolve().parent
if str(PC_DIR) not in sys.path:
    sys.path.insert(0, str(PC_DIR))

from factcheck_engine import FactCheckEngine, SourceWhitelist
from market_smartmoney import CURATED_GURUS, MarketSmartMoneyService

STATIC_DIR = PC_DIR / "static"
LOG_DIR = PC_DIR / "logs"


def create_server(host: str = "127.0.0.1", port: int = 8765) -> ThreadingHTTPServer:
    whitelist = SourceWhitelist.load()
    fc_engine = FactCheckEngine(whitelist=whitelist, log_dir=LOG_DIR, max_retained_runs=50)
    market_service = MarketSmartMoneyService(whitelist=whitelist)

    class StockyHandler(BaseHTTPRequestHandler):
        def log_message(self, fmt: str, *args) -> None:  # keep console clean
            pass

        def _send_json(self, payload: object, status: int = HTTPStatus.OK) -> None:
            body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
            self.send_response(status)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.send_header("Cache-Control", "no-store")
            self.end_headers()
            self.wfile.write(body)

        def _send_html(self, path: Path) -> None:
            body = path.read_bytes()
            self.send_response(HTTPStatus.OK)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def do_GET(self) -> None:
            parsed = urllib.parse.urlparse(self.path)
            qs = urllib.parse.parse_qs(parsed.query)
            path = parsed.path

            if path in ("/", "/index.html"):
                self._send_html(STATIC_DIR / "index.html")
                return
            if path == "/api/health":
                self._send_json({"status": "ok", "app": "STOCKY PC", "version": "1.0.8-alpha", "theme": "GLACIAL_NORDIC"})
                return
            if path == "/api/sources":
                self._send_json(whitelist.config)
                return
            if path == "/api/market":
                self._send_json({"stocks": market_service.fetch_watchlist()})
                return
            if path == "/api/chart":
                sym = qs.get("symbol", ["NVDA"])[0]
                rng = qs.get("range", ["3mo"])[0]
                iv = qs.get("interval", ["1d"])[0]
                self._send_json(market_service.fetch_chart(sym, rng, iv))
                return
            if path == "/api/search":
                q = qs.get("q", [""])[0]
                self._send_json({"results": market_service.search_stocks(q)})
                return
            if path == "/api/news":
                sym = qs.get("symbol", ["NVDA"])[0]
                self._send_json({"symbol": sym, "articles": market_service.fetch_stock_news(sym)})
                return
            if path == "/api/smartmoney/cot":
                force = qs.get("force", ["0"])[0] in ("1", "true")
                self._send_json(market_service.fetch_cftc_cot(force=force))
                return
            if path == "/api/smartmoney/gurus":
                self._send_json(
                    {
                        "gurus": [
                            {"id": g["id"], "investor_name": g["investor_name"], "fund_name": g["fund_name"], "cik": g["cik"]}
                            for g in CURATED_GURUS
                        ]
                    }
                )
                return
            if path == "/api/smartmoney/13f":
                gid = qs.get("id", ["berkshire"])[0]
                force = qs.get("force", ["0"])[0] in ("1", "true")
                self._send_json(market_service.fetch_guru_13f(gid, force=force))
                return
            if path == "/api/factcheck/logs":
                LOG_DIR.mkdir(parents=True, exist_ok=True)
                files = sorted(LOG_DIR.glob("excluded-unverified-*.json"), key=lambda p: p.name, reverse=True)[:15]
                self._send_json({"files": [f.name for f in files], "max_retained_runs": fc_engine.max_retained_runs})
                return

            self._send_json({"error": "Not Found"}, status=HTTPStatus.NOT_FOUND)

        def do_POST(self) -> None:
            parsed = urllib.parse.urlparse(self.path)
            if parsed.path != "/api/factcheck":
                self._send_json({"error": "Not Found"}, status=HTTPStatus.NOT_FOUND)
                return
            length = int(self.headers.get("Content-Length", "0"))
            raw = self.rfile.read(length).decode("utf-8", errors="replace") if length > 0 else "{}"
            try:
                body = json.loads(raw)
            except Exception:
                self._send_json({"error": "Invalid JSON"}, status=HTTPStatus.BAD_REQUEST)
                return

            text = str(body.get("source_input", "")).strip()
            if not text:
                self._send_json({"error": "source_input is required"}, status=HTTPStatus.BAD_REQUEST)
                return
            mode = str(body.get("mode", "DEMO_SAMPLE")).upper()
            if mode not in ("DEMO_SAMPLE", "LIVE_ONLY"):
                mode = "DEMO_SAMPLE"
            res = fc_engine.run(
                source_input=text,
                mode=mode,
                tier2_cross=bool(body.get("tier2_cross", False)),
                white_house=bool(body.get("white_house", False)),
            )
            self._send_json(res)

    return ThreadingHTTPServer((host, port), StockyHandler)


def main() -> None:
    parser = argparse.ArgumentParser(description="STOCKY Glacial Nordic PC Web Server")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=8765)
    parser.add_argument("--no-browser", action="store_true")
    args = parser.parse_args()

    server = create_server(args.host, args.port)
    url = f"http://{args.host}:{args.port}"
    print(f"STOCKY PC Web Dashboard (Glacial Nordic) running at {url}")
    print("Press Ctrl+C to stop.")
    if not args.no_browser:
        threading.Timer(0.6, lambda: webbrowser.open(url)).start()
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nShutting down STOCKY PC server...")
        server.server_close()


if __name__ == "__main__":
    main()
