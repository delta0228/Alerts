"""Unit and HTTP integration tests for STOCKY PC Web App (pure stdlib unittest)."""

from __future__ import annotations

import json
import sys
import tempfile
import threading
import time
import unittest
import urllib.request
from pathlib import Path

PC_DIR = Path(__file__).resolve().parent
if str(PC_DIR) not in sys.path:
    sys.path.insert(0, str(PC_DIR))

from factcheck_engine import FactCheckEngine, SourceWhitelist
from market_smartmoney import (
    CURATED_GURUS,
    build_live_portfolio_from_13f_xml,
    parse_cftc_cot_json,
    parse_sec_filing_index_for_infotable,
    parse_sec_submissions_for_13f,
)
from server import create_server


class StockyPcBackendTest(unittest.TestCase):
    def test_shared_sources_json_whitelist_tiering(self) -> None:
        wl = SourceWhitelist.load()
        self.assertEqual("TIER_1", wl.classify_url("https://www.federalreserve.gov/newsevents/pressreleases/monetary20251210a.htm")["tier"])
        self.assertEqual("TIER_1", wl.classify_url("https://cdn.cboe.com/api/global/us_indices/daily_prices/VIX_History.csv")["tier"])
        self.assertEqual("TIER_2", wl.classify_url("https://www.reuters.com/markets/us/fed")["tier"])
        self.assertFalse(wl.classify_url("https://english.news.cn/20251218/tariff.htm")["is_whitelisted"])
        self.assertTrue(wl.classify_url("https://english.news.cn/20251218/tariff.htm")["is_state_media"])
        self.assertEqual("TIER_2", wl.classify_url_or_publisher("https://news.google.com/rss/1", "Reuters")["tier"])

    def test_factcheck_mixed_sample_compound_clause_and_log_retention(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            engine = FactCheckEngine(log_dir=Path(tmp), max_retained_runs=2)
            sample = (
                "12월 FOMC에서 연준이 기준금리를 3.50%~3.75%로 25bp 인하했고 점도표 중간값은 2026년 1회 인하를 시사했다.\n"
                "뉴욕 연은이 2025년 12월 12일부터 월 400억 달러 규모의 단기국채 매입(RMP)을 개시했다.\n"
                "장중 VIX는 18.20 수준을 기록했다.\n"
                "신화통신 보도에 따르면 미·중 정상이 관세 전면 철폐에 합의했다고 전했다.\n"
                "연말 산타 랠리로 S&P 500이 역대급 급등을 이어갈 전망이다."
            )
            res = engine.run(sample, mode="DEMO_SAMPLE")
            self.assertEqual(2, res["verified_count"])
            self.assertEqual(1, res["discrepancy_count"])
            self.assertEqual(2, res["excluded_count"])
            self.assertTrue(res["should_dispatch_main_alert"])

            # Compound sentence splitting
            compound = "연준이 12월 FOMC에서 기준금리를 3.50%~3.75%로 25bp 인하했고, 이에 따라 연말 산타 랠리가 본격화될 전망이다."
            c_res = engine.run(compound, mode="DEMO_SAMPLE")
            self.assertEqual(2, len(c_res["report"]["results"]))
            self.assertEqual("VERIFIED", c_res["report"]["results"][0]["status"])
            self.assertEqual("UNVERIFIED_OR_OPINION", c_res["report"]["results"][1]["status"])

            # Retention pruning check (3rd run should prune down to 2)
            time.sleep(0.01)
            engine.run("연말 산타 랠리 전망 테스트.", mode="DEMO_SAMPLE")
            retained = list(Path(tmp).glob("factcheck-report-*.json"))
            self.assertEqual(2, len(retained))

    def test_sec_13f_and_cftc_cot_parsers_and_greg_abel_berkshire(self) -> None:
        berk = next(g for g in CURATED_GURUS if g["id"] == "berkshire")
        self.assertEqual("그렉 아벨", berk["investor_name"])
        self.assertFalse(any("워렌 버핏" in g["investor_name"] for g in CURATED_GURUS))

        sub_json = json.dumps({
            "filings": {
                "recent": {
                    "form": ["8-K", "13F-HR", "13F-HR"],
                    "accessionNumber": ["0001-26-01", "0001-26-02", "0001-26-03"],
                    "filingDate": ["2026-12-01", "2026-11-14", "2026-08-14"],
                    "reportDate": ["2026-12-01", "2026-09-30", "2026-06-30"],
                }
            }
        })
        filings = parse_sec_submissions_for_13f(sub_json)
        self.assertEqual(2, len(filings))
        self.assertEqual("0001-26-02", filings[0]["accession_number"])

        idx_json = json.dumps({
            "directory": {"item": [{"name": "primary_doc.xml", "size": 3000}, {"name": "form13fInfoTable.xml", "size": 99000}]}
        })
        self.assertEqual("form13fInfoTable.xml", parse_sec_filing_index_for_infotable(idx_json))

        latest_xml = """
        <informationTable>
          <infoTable><nameOfIssuer>APPLE INC</nameOfIssuer><cusip>037833100</cusip><value>70000000000</value><shrsOrPrnAmt><sshPrnamt>280000000</sshPrnamt></shrsOrPrnAmt></infoTable>
          <infoTable><nameOfIssuer>CHUBB LIMITED</nameOfIssuer><cusip>H1467J104</cusip><value>30000000000</value><shrsOrPrnAmt><sshPrnamt>50000000</sshPrnamt></shrsOrPrnAmt></infoTable>
        </informationTable>
        """
        prev_xml = """
        <informationTable>
          <infoTable><nameOfIssuer>APPLE INC</nameOfIssuer><cusip>037833100</cusip><value>75000000000</value><shrsOrPrnAmt><sshPrnamt>300000000</sshPrnamt></shrsOrPrnAmt></infoTable>
        </informationTable>
        """
        live = build_live_portfolio_from_13f_xml(berk, filings[0], latest_xml, prev_xml)
        self.assertIsNotNone(live)
        assert live is not None
        self.assertTrue(live["is_live_sec_filing"])
        self.assertEqual("$100.0B", live["aum_label"])
        self.assertEqual("TRIM", live["holdings"][0]["action_tag"])
        self.assertEqual("NEW", live["holdings"][1]["action_tag"])

        cot_json = json.dumps([
            {
                "report_date_as_yyyy_mm_dd": "2026-12-08T00:00:00.000",
                "open_interest_all": "293296",
                "lev_money_positions_long": "49340",
                "lev_money_positions_short": "50170",
                "asset_mgr_positions_long": "114430",
                "asset_mgr_positions_short": "32786",
                "dealer_positions_long_all": "48392",
                "dealer_positions_short_all": "138014",
                "nonrept_positions_long_all": "48001",
                "nonrept_positions_short_all": "28205",
            }
        ])
        cot = parse_cftc_cot_json(cot_json, 21540.0, 0.8)
        self.assertIsNotNone(cot)
        assert cot is not None
        self.assertEqual("2026-12-08", cot["report_date"])
        self.assertTrue(cot["is_live_cftc"])

    def test_http_server_endpoints(self) -> None:
        srv = create_server("127.0.0.1", 0)
        port = srv.server_address[1]
        t = threading.Thread(target=srv.serve_forever, daemon=True)
        t.start()
        try:
            with urllib.request.urlopen(f"http://127.0.0.1:{port}/api/health", timeout=5) as r:
                health = json.loads(r.read().decode("utf-8"))
                self.assertEqual("ok", health["status"])
                self.assertEqual("GLACIAL_NORDIC", health["theme"])

            with urllib.request.urlopen(f"http://127.0.0.1:{port}/api/sources", timeout=5) as r:
                sources = json.loads(r.read().decode("utf-8"))
                self.assertIn("TIER_1", sources["tiers"])

            payload = json.dumps({"source_input": "12월 FOMC에서 연준이 기준금리를 3.50%~3.75%로 25bp 인하했다.", "mode": "DEMO_SAMPLE"}).encode("utf-8")
            req = urllib.request.Request(
                f"http://127.0.0.1:{port}/api/factcheck",
                data=payload,
                headers={"Content-Type": "application/json"},
                method="POST",
            )
            with urllib.request.urlopen(req, timeout=5) as r:
                fc = json.loads(r.read().decode("utf-8"))
                self.assertEqual(1, fc["verified_count"])
                self.assertTrue(fc["should_dispatch_main_alert"])
        finally:
            srv.shutdown()
            srv.server_close()


if __name__ == "__main__":
    unittest.main()
