"""
STOCKY PC Web App — Trusted-Source 4-Stage Fact-Check Engine.
Directly shares `app/src/main/resources/factcheck/sources.json` with the Android app.
Zero external dependencies (Python 3 standard library only).
"""

from __future__ import annotations

import json
import os
import re
import urllib.parse
import urllib.request
from dataclasses import dataclass, field
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

USER_AGENT = "STOCKY-PC/1.0.8 (contact@stocky.local)"
DEFAULT_SOURCES_PATH = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "resources" / "factcheck" / "sources.json"


def _http_get(url: str, timeout: int = 10) -> Optional[str]:
    req = urllib.request.Request(
        url,
        headers={
            "User-Agent": USER_AGENT,
            "Accept": "application/json, application/xml, text/xml, text/csv, */*",
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            if resp.status != 200:
                return None
            return resp.read().decode("utf-8", errors="replace")
    except Exception:
        return None


class SourceWhitelist:
    """Loads and evaluates the shared `sources.json` whitelist and tiering policy."""

    def __init__(self, config: Dict[str, Any]):
        self.config = config
        self.tier2_min = max(2, int(config.get("tier2_min_distinct_sources", 2)))
        self.tier1 = config.get("tiers", {}).get("TIER_1", [])
        self.tier2 = config.get("tiers", {}).get("TIER_2", [])
        self.excluded = config.get("excluded", [])
        self.state_media_keywords = [
            k.lower() for k in config.get("state_media_attribution_keywords", []) if k
        ]

    @classmethod
    def load(cls, custom_path: Optional[str] = None) -> "SourceWhitelist":
        env_path = custom_path or os.environ.get("FACT_CHECK_SOURCES_PATH", "").strip()
        path = Path(env_path) if env_path else DEFAULT_SOURCES_PATH
        with path.open("r", encoding="utf-8") as f:
            return cls(json.load(f))

    @staticmethod
    def normalize_host(raw_url: Optional[str]) -> str:
        s = (raw_url or "").strip()
        if not s:
            return ""
        if "://" not in s:
            s = "https://" + s
        try:
            host = (urllib.parse.urlparse(s).hostname or "").lower()
            return host[4:] if host.startswith("www.") else host
        except Exception:
            return ""

    @staticmethod
    def _domain_matches(host: str, allowed: str) -> bool:
        a = allowed.strip().lower()
        if a.startswith("www."):
            a = a[4:]
        return bool(a) and (host == a or host.endswith("." + a))

    def classify_url(self, url: Optional[str]) -> Dict[str, Any]:
        host = self.normalize_host(url)
        if not host:
            return {
                "host": "",
                "tier": "NONE",
                "is_whitelisted": False,
                "is_excluded": True,
                "is_state_media": False,
                "is_official_party": False,
                "name": None,
                "reason": "유효하지 않은 URL",
            }
        for group in self.excluded:
            if any(self._domain_matches(host, d) for d in group.get("domains", [])):
                cat = group.get("category", "EXCLUDED")
                return {
                    "host": host,
                    "tier": "NONE",
                    "is_whitelisted": False,
                    "is_excluded": True,
                    "is_state_media": cat.upper() == "STATE_MEDIA",
                    "is_official_party": False,
                    "name": cat,
                    "reason": group.get("reason", "제외 출처"),
                }
        for entry in self.tier1:
            if any(self._domain_matches(host, d) for d in entry.get("domains", [])):
                return {
                    "host": host,
                    "tier": "TIER_1",
                    "is_whitelisted": True,
                    "is_excluded": False,
                    "is_state_media": False,
                    "is_official_party": bool(entry.get("official_party_authority", False)),
                    "name": entry.get("name"),
                    "reason": None,
                }
        for entry in self.tier2:
            if any(self._domain_matches(host, d) for d in entry.get("domains", [])):
                return {
                    "host": host,
                    "tier": "TIER_2",
                    "is_whitelisted": True,
                    "is_excluded": False,
                    "is_state_media": False,
                    "is_official_party": False,
                    "name": entry.get("name"),
                    "reason": None,
                }
        return {
            "host": host,
            "tier": "NONE",
            "is_whitelisted": False,
            "is_excluded": True,
            "is_state_media": False,
            "is_official_party": False,
            "name": None,
            "reason": "화이트리스트(Tier 1/Tier 2)에 등록되지 않은 출처",
        }

    def classify_url_or_publisher(self, url: Optional[str], publisher: Optional[str]) -> Dict[str, Any]:
        res = self.classify_url(url)
        if res["is_whitelisted"] or res["is_state_media"] or (res["name"] and res["is_excluded"]):
            return res
        pub = (publisher or "").strip()
        if not pub:
            return res
        lower = pub.lower()
        if self.has_state_media_attribution(pub):
            return {**res, "is_state_media": True, "name": "STATE_MEDIA", "reason": "상대국 관영매체 단독 보도"}
        if any(k in lower for k in ["youtube", "유튜브", "substack", "medium", "tistory", "블로그", "blog", "reddit", "seeking alpha"]):
            return {**res, "is_excluded": True, "name": "EXCLUDED_COMMENTARY", "reason": "블로그·영상·커뮤니티 출처"}
        t1_aliases = {
            "federal reserve": "Board of Governors of the Federal Reserve System (FOMC)",
            "연준": "Board of Governors of the Federal Reserve System (FOMC)",
            "new york fed": "Federal Reserve Bank of New York",
            "뉴욕 연은": "Federal Reserve Bank of New York",
            "treasury": "U.S. Department of the Treasury",
            "white house": "The White House",
            "백악관": "The White House",
            "sec": "SEC EDGAR",
            "cboe": "Cboe Global Markets",
            "bank of japan": "Bank of Japan (BOJ)",
            "fred": "FRED (St. Louis Fed)",
        }
        for k, name in t1_aliases.items():
            if k in lower:
                return {**res, "tier": "TIER_1", "is_whitelisted": True, "is_excluded": False, "is_official_party": True, "name": name, "reason": None}
        t2_aliases = {
            "reuters": "Reuters",
            "로이터": "Reuters",
            "ap news": "Associated Press (AP News)",
            "associated press": "Associated Press (AP News)",
            "bloomberg": "Bloomberg",
            "블룸버그": "Bloomberg",
            "afp": "AFP",
            "financial times": "Financial Times",
            "wall street journal": "The Wall Street Journal",
            "wsj": "The Wall Street Journal",
        }
        for k, name in t2_aliases.items():
            if k in lower:
                return {**res, "tier": "TIER_2", "is_whitelisted": True, "is_excluded": False, "name": name, "reason": None}
        return res

    def has_state_media_attribution(self, text: Optional[str]) -> bool:
        if not text:
            return False
        low = text.lower()
        return any(k in low for k in self.state_media_keywords)


@dataclass
class EvidenceDoc:
    url: str
    source_name: str
    title: str
    excerpt: str
    published_date: str
    entity: str = ""
    metric_or_value: Optional[str] = None
    market_data_basis: str = "UNSPECIFIED"
    timezone: Optional[str] = None
    is_enacted_law: Optional[bool] = None
    is_official_party_confirmation: bool = False
    covers_full_portfolio_strategy: Optional[bool] = None
    keywords: List[str] = field(default_factory=list)
    origin: str = "DEMO"  # LIVE | DEMO


def build_demo_evidence(tier2_cross: bool = False, white_house: bool = False) -> List[EvidenceDoc]:
    docs = [
        EvidenceDoc(
            url="https://www.federalreserve.gov/newsevents/pressreleases/monetary20251210a.htm",
            source_name="Board of Governors of the Federal Reserve System",
            title="Federal Reserve issues FOMC statement",
            excerpt="The Committee decided to lower the target range for the federal funds rate by 25 bps to 3.50%-3.75%; median SEP dot plot projects 1 cut in 2026.",
            published_date="2025-12-10",
            entity="FOMC / Federal Reserve",
            metric_or_value="3.50%-3.75%, 25bp, 1 cut",
            is_official_party_confirmation=True,
            keywords=["fomc", "연준", "금리", "점도표", "dot plot", "25bp"],
            origin="DEMO",
        ),
        EvidenceDoc(
            url="https://www.newyorkfed.org/markets/opolicy/operating_policy_251210",
            source_name="Federal Reserve Bank of New York",
            title="Statement Regarding Reserve Management Purchases (RMP)",
            excerpt="Beginning December 12, 2025, the Desk will conduct Reserve Management Purchases (RMP) of Treasury bills at an initial pace of $40 billion per month.",
            published_date="2025-12-12",
            entity="Federal Reserve Bank of New York",
            metric_or_value="$40 billion",
            is_official_party_confirmation=True,
            keywords=["뉴욕 연은", "rmp", "단기국채", "400억", "treasury bills"],
            origin="DEMO",
        ),
        EvidenceDoc(
            url="https://cdn.cboe.com/api/global/us_indices/daily_prices/VIX_History.csv",
            source_name="Cboe Global Markets",
            title="Cboe VIX Historical Daily Close",
            excerpt="Cboe VIX official close on 2025-12-18 (16:15 EST): 15.87",
            published_date="2025-12-18 16:15 EST",
            entity="Cboe VIX",
            metric_or_value="15.87",
            market_data_basis="CLOSE",
            timezone="EST",
            is_official_party_confirmation=True,
            keywords=["vix", "cboe", "종가", "15.87"],
            origin="DEMO",
        ),
        EvidenceDoc(
            url="https://www.congress.gov/bill/119th-congress/senate-resolution/42",
            source_name="U.S. Congress",
            title="Senate Non-Binding Policy Principle Resolution on AI",
            excerpt="A non-binding policy principle resolution outlining AI oversight guidelines; not enacted into law.",
            published_date="2025-12-15",
            entity="Policy / Legislation",
            is_enacted_law=False,
            is_official_party_confirmation=True,
            keywords=["결의안", "정책 원칙", "ai", "의회", "법률", "법제화"],
            origin="DEMO",
        ),
        EvidenceDoc(
            url="https://www.sec.gov/Archives/edgar/data/0001649339/13f-q4.xml",
            source_name="SEC EDGAR",
            title="Form 13F Quarterly Holdings Report",
            excerpt="Filing reflects closure of a single semiconductor short position while maintaining short exposure in other sectors.",
            published_date="2025-12-16",
            entity="Institutional Position / Strategy",
            covers_full_portfolio_strategy=False,
            is_official_party_confirmation=True,
            keywords=["헤지펀드", "숏", "포지션", "청산", "전략", "13f"],
            origin="DEMO",
        ),
        EvidenceDoc(
            url="https://www.reuters.com/markets/asia/boj-holds-rate-2025-12-19/",
            source_name="Reuters",
            title="BOJ keeps interest rate steady at 0.50%",
            excerpt="The Bank of Japan kept its short-term policy rate unchanged at 0.50% in December 2025.",
            published_date="2025-12-19",
            entity="Bank of Japan",
            metric_or_value="0.50%",
            keywords=["boj", "일본은행", "0.50%"],
            origin="DEMO",
        ),
        # Excluded sources intentionally included to verify strict Stage 2 blocking:
        EvidenceDoc(
            url="https://english.news.cn/20251218/us-china-tariff.htm",
            source_name="Xinhua News Agency",
            title="China-US leaders reach sweeping tariff consensus",
            excerpt="Xinhua reports leaders agreed to abolish all tariffs.",
            published_date="2025-12-18",
            entity="White House / Diplomatic Statement",
            keywords=["신화통신", "관세", "정상", "합의"],
            origin="DEMO",
        ),
        EvidenceDoc(
            url="https://www.youtube.com/watch?v=santarally2025",
            source_name="Market Commentary YouTube",
            title="Santa Rally guaranteed!",
            excerpt="S&P 500 will surge into year-end!",
            published_date="2025-12-18",
            entity="Equity Market Index",
            keywords=["산타 랠리", "s&p", "연말"],
            origin="DEMO",
        ),
    ]
    if tier2_cross:
        docs.append(
            EvidenceDoc(
                url="https://apnews.com/article/bank-of-japan-rate-hold-dec-2025",
                source_name="Associated Press (AP News)",
                title="Bank of Japan holds benchmark rate at 0.50%",
                excerpt="Japan's central bank held its benchmark interest rate at 0.50% on Dec. 19, 2025.",
                published_date="2025-12-19",
                entity="Bank of Japan",
                metric_or_value="0.50%",
                keywords=["boj", "일본은행", "0.50%"],
                origin="DEMO",
            )
        )
    if white_house:
        docs.append(
            EvidenceDoc(
                url="https://www.whitehouse.gov/briefing-room/statements-releases/2025/12/18/tariff-pause/",
                source_name="The White House",
                title="Statement on Tariff Pause Agreement",
                excerpt="The White House officially confirmed the tariff pause agreement on December 18, 2025.",
                published_date="2025-12-18",
                entity="White House / Diplomatic Statement",
                is_official_party_confirmation=True,
                keywords=["백악관", "관세", "유예", "합의", "정상"],
                origin="DEMO",
            )
        )
    return docs


def _extract_xml_tag(block: str, tag: str) -> str:
    m = re.search(rf"<{tag}[^>]*>(.*?)</{tag}>", block, flags=re.IGNORECASE | re.DOTALL)
    if not m:
        return ""
    val = m.group(1).strip()
    if val.startswith("<![CDATA[") and val.endswith("]]>"):
        val = val[9:-3].strip()
    return re.sub(r"<[^>]+>", " ", val).strip()


def fetch_live_official_evidence(claim: Dict[str, Any], whitelist: SourceWhitelist) -> List[EvidenceDoc]:
    """Fetches live Tier 1 & Tier 2 evidence strictly through whitelisted official feeds."""
    lower = f"{claim['entity']} {claim['claim_text']}".lower()
    docs: List[EvidenceDoc] = []

    def fetch_rss(url: str, source_name: str, entity: str) -> None:
        xml = _http_get(url, timeout=8)
        if not xml:
            return
        for m in list(re.finditer(r"<item>(.*?)</item>", xml, flags=re.IGNORECASE | re.DOTALL))[:8]:
            blk = m.group(1)
            title = _extract_xml_tag(blk, "title")
            link = _extract_xml_tag(blk, "link")
            desc = _extract_xml_tag(blk, "description") or title
            pub = _extract_xml_tag(blk, "pubDate") or _extract_xml_tag(blk, "dc:date") or "latest"
            if link and desc and whitelist.classify_url(link)["is_whitelisted"]:
                docs.append(
                    EvidenceDoc(
                        url=link,
                        source_name=source_name,
                        title=title,
                        excerpt=re.sub(r"\s+", " ", desc)[:360],
                        published_date=pub,
                        entity=entity,
                        is_official_party_confirmation=True,
                        origin="LIVE",
                    )
                )

    def fetch_fred(series_id: str, title: str, entity: str) -> None:
        csv_text = _http_get(f"https://fred.stlouisfed.org/graph/fredgraph.csv?id={series_id}", timeout=8)
        if not csv_text:
            return
        lines = [ln.strip() for ln in csv_text.splitlines() if ln.strip() and not ln.strip().endswith(",.")]
        if len(lines) < 2:
            return
        parts = lines[-1].split(",")
        if len(parts) < 2:
            return
        d_raw, val = parts[0].strip(), parts[1].strip()
        suffix = "%" if series_id in {"DFEDTARU", "DFEDTARL", "DFF", "DGS10"} else ""
        docs.append(
            EvidenceDoc(
                url=f"https://fred.stlouisfed.org/series/{series_id}",
                source_name="FRED (Federal Reserve Bank of St. Louis)",
                title=title,
                excerpt=f"FRED {series_id} official closing value on {d_raw} (EST): {val}{suffix}",
                published_date=f"{d_raw} EST",
                entity=entity,
                metric_or_value=f"{val}{suffix}",
                market_data_basis="CLOSE",
                timezone="EST",
                is_official_party_confirmation=True,
                keywords=[series_id.lower(), "fred", "close"],
                origin="LIVE",
            )
        )

    if "vix" in lower or "변동성" in lower:
        cboe_csv = _http_get("https://cdn.cboe.com/api/global/us_indices/daily_prices/VIX_History.csv", timeout=8)
        if cboe_csv:
            lines = [ln.strip() for ln in cboe_csv.splitlines() if ln.strip()]
            if len(lines) >= 2:
                cols = lines[-1].split(",")
                if len(cols) >= 5:
                    docs.append(
                        EvidenceDoc(
                            url="https://cdn.cboe.com/api/global/us_indices/daily_prices/VIX_History.csv",
                            source_name="Cboe Global Markets",
                            title="Cboe VIX Historical Daily Close",
                            excerpt=f"Cboe VIX official close on {cols[0].strip()} (16:15 EST): {cols[4].strip()}",
                            published_date=f"{cols[0].strip()} 16:15 EST",
                            entity="Cboe VIX",
                            metric_or_value=cols[4].strip(),
                            market_data_basis="CLOSE",
                            timezone="EST",
                            is_official_party_confirmation=True,
                            keywords=["vix", "cboe", "close"],
                            origin="LIVE",
                        )
                    )
        fetch_fred("VIXCLS", "FRED VIX Close (VIXCLS)", "Cboe VIX")

    if any(k in lower for k in ["fomc", "연준", "federal reserve", "금리", "점도표"]):
        fetch_rss("https://www.federalreserve.gov/feeds/press_monetary.xml", "Federal Reserve", "FOMC / Federal Reserve")
        fetch_fred("DFEDTARU", "FRED Fed Funds Target Upper", "FOMC / Federal Reserve")
        fetch_fred("DFEDTARL", "FRED Fed Funds Target Lower", "FOMC / Federal Reserve")

    if any(k in lower for k in ["뉴욕 연은", "new york fed", "ny fed", "rmp"]):
        fetch_rss("https://www.newyorkfed.org/rss/feeds/pressreleases.xml", "Federal Reserve Bank of New York", "Federal Reserve Bank of New York")

    if any(k in lower for k in ["국채", "treasury", "재무부", "10년물"]):
        fetch_fred("DGS10", "FRED 10Y Treasury Yield", "U.S. Treasury")
        fetch_rss("https://home.treasury.gov/system/files/136/treasury-press-releases.xml", "U.S. Treasury", "U.S. Treasury")

    if any(k in lower for k in ["cpi", "물가", "인플레이션"]):
        fetch_fred("CPIAUCSL", "FRED CPI (CPIAUCSL)", "U.S. Macro / BLS")

    if any(k in lower for k in ["백악관", "white house", "관세", "외교", "정상"]):
        fetch_rss("https://www.whitehouse.gov/feed/", "The White House", "White House / Diplomatic Statement")
        fetch_rss("https://www.state.gov/rss-feed/press-releases/feed/", "U.S. Dept. of State", "White House / Diplomatic Statement")

    if any(k in lower for k in ["boj", "일본은행", "bank of japan"]):
        fetch_rss("https://www.boj.or.jp/en/rss/whatsnew.xml", "Bank of Japan", "Bank of Japan")

    if any(k in lower for k in ["sec", "13f", "8-k", "헤지펀드", "포지션", "청산"]):
        atom = _http_get("https://www.sec.gov/cgi-bin/browse-edgar?action=getcurrent&type=13F-HR&count=8&output=atom", timeout=8)
        if atom:
            for m in list(re.finditer(r"<entry[^>]*>(.*?)</entry>", atom, flags=re.IGNORECASE | re.DOTALL))[:6]:
                blk = m.group(1)
                title = _extract_xml_tag(blk, "title")
                lm = re.search(r'<link[^>]*href="([^"]+)"', blk, flags=re.IGNORECASE)
                link = lm.group(1).strip() if lm else ""
                summary = _extract_xml_tag(blk, "summary") or title
                updated = _extract_xml_tag(blk, "updated") or "latest"
                if link and whitelist.classify_url(link)["is_whitelisted"]:
                    docs.append(
                        EvidenceDoc(
                            url=link,
                            source_name="SEC EDGAR",
                            title=title,
                            excerpt=re.sub(r"\s+", " ", summary)[:360],
                            published_date=updated,
                            entity="Institutional Position / Strategy",
                            is_official_party_confirmation=True,
                            covers_full_portfolio_strategy=False if "13f" in title.lower() else None,
                            origin="LIVE",
                        )
                    )

    # Tier 2 wire agency scoped feeds (strictly verified against whitelist)
    query_seed = re.sub(r"[/]+", " ", claim["entity"]).strip()[:36]
    if query_seed:
        for domain in ("reuters.com", "apnews.com", "bloomberg.com"):
            q = urllib.parse.quote(f"{query_seed} site:{domain}")
            xml = _http_get(f"https://news.google.com/rss/search?q={q}&hl=en-US&gl=US&ceid=US:en", timeout=6)
            if not xml:
                continue
            for m in list(re.finditer(r"<item>(.*?)</item>", xml, flags=re.IGNORECASE | re.DOTALL))[:2]:
                blk = m.group(1)
                title = _extract_xml_tag(blk, "title").rsplit(" - ", 1)[0].strip()
                pub = _extract_xml_tag(blk, "pubDate") or "latest"
                sm = re.search(r'<source[^>]*url="([^"]+)"[^>]*>(.*?)</source>', blk, flags=re.IGNORECASE | re.DOTALL)
                if not sm:
                    continue
                src_url, src_name = sm.group(1).strip(), sm.group(2).strip()
                cls = whitelist.classify_url(src_url)
                if cls["tier"] == "TIER_2" and cls["is_whitelisted"] and title:
                    docs.append(
                        EvidenceDoc(
                            url=src_url,
                            source_name=cls["name"] or src_name,
                            title=title,
                            excerpt=title,
                            published_date=pub,
                            entity=claim["entity"],
                            is_official_party_confirmation=False,
                            origin="LIVE",
                        )
                    )

    return [d for d in docs if whitelist.classify_url(d.url)["is_whitelisted"]]


class FactCheckEngine:
    """4-Stage Trusted-Source Fact-Check Pipeline mirroring the Android Kotlin implementation."""

    def __init__(self, whitelist: Optional[SourceWhitelist] = None, log_dir: Optional[Path] = None, max_retained_runs: int = 50):
        self.whitelist = whitelist or SourceWhitelist.load()
        self.log_dir = log_dir
        self.max_retained_runs = max(1, max_retained_runs)

    def detect_entity(self, sentence: str) -> str:
        l = sentence.lower()
        if any(k in l for k in ["뉴욕 연은", "뉴욕연은", "new york fed", "ny fed"]) or re.search(r"\brmp\b", sentence, re.I):
            return "Federal Reserve Bank of New York"
        if any(k in l for k in ["fomc", "연준", "federal reserve", "점도표", "dot plot"]):
            return "FOMC / Federal Reserve"
        if re.search(r"\bvix\b", sentence, re.I) or "변동성 지수" in l or "cboe" in l:
            return "Cboe VIX"
        if any(k in l for k in ["미 재무부", "재무부", "treasury", "국채", "10년물"]):
            return "U.S. Treasury"
        if "일본은행" in l or re.search(r"\bboj\b", sentence, re.I) or "bank of japan" in l:
            return "Bank of Japan"
        if any(k in l for k in ["백악관", "white house", "국무부", "미·중", "미중", "외교", "정상"]) or self.whitelist.has_state_media_attribution(sentence):
            return "White House / Diplomatic Statement"
        if any(k in l for k in ["헤지펀드", "버리", "포지션", "숏", "청산", "short position"]):
            return "Institutional Position / Strategy"
        if any(k in l for k in ["법률", "법안", "결의안", "정책 원칙", "의회", "congress", "resolution"]):
            return "Policy / Legislation"
        if any(k in l for k in ["s&p", "나스닥", "nasdaq", "증시", "코스피"]):
            return "Equity Market Index"
        return " ".join(sentence.split()[:2]) or "General Market"

    def split_compound_clauses(self, sentence: str) -> List[Tuple[str, bool]]:
        delimiters = [
            re.compile(r",\s*(?:이에\s*따라|반면|그러나|한편)\s+"),
            re.compile(r"\s+(?:이에\s*따라|반면|그러나|한편)\s+"),
            re.compile(r"(?<=했고|지만),\s+"),
            re.compile(r"(?<=했으며|했으나|했지만|하지만),\s+"),
            re.compile(r",\s*(?:while|whereas|and\s+analysts\s+expect)\s+", re.I),
        ]
        forecast_cue = ["전망", "예상", "랠리", "급등할", "상승할", "하락할", "본격화될", "불가피", "forecast", "expected", "rally"]
        current: List[Tuple[str, bool]] = [(sentence.strip(), False)]
        for delim in delimiters:
            next_list: List[Tuple[str, bool]] = []
            for seg, was_split in current:
                parts = [p.strip().rstrip(",") for p in delim.split(seg) if p.strip()]
                if len(parts) >= 2 and all(len(p) >= 8 for p in parts):
                    has_f = any(any(k in p.lower() for k in forecast_cue) and "점도표" not in p for p in parts)
                    has_nf = any(not any(k in p.lower() for k in forecast_cue) or "점도표" in p for p in parts)
                    distinct_ent = len({self.detect_entity(p) for p in parts})
                    if (has_f and has_nf) or distinct_ent >= 2:
                        next_list.extend((p, True) for p in parts)
                        continue
                next_list.append((seg, was_split))
            current = next_list
        return current

    def extract_claims(self, raw_text: str) -> List[Dict[str, Any]]:
        lines = [ln.strip() for ln in raw_text.splitlines() if ln.strip()]
        claims: List[Dict[str, Any]] = []
        for line in lines:
            parts = [p.strip() for p in re.split(r"(?<!\d)\.(?!\d|[a-zA-Z])(?=\s|$)|[!?]+(?=\s|$)", line) if p.strip()]
            for part in parts:
                for clause, was_split in self.split_compound_clauses(part):
                    cleaned = re.sub(r"^(?:[-*•▪▸]|\d+[.)]|\[\d+\])\s+", "", clause).strip()
                    if len(cleaned) < 6:
                        continue
                    if cleaned[-1] not in ".!?":
                        cleaned += "."
                    claims.append(self._build_claim(cleaned, was_split))
        return claims

    def _build_claim(self, sentence: str, was_split: bool) -> Dict[str, Any]:
        l = sentence.lower()
        entity = self.detect_entity(sentence)

        metrics: List[str] = []
        for pat, grp in [
            (r"\d+(?:\.\d+)?%\s*(?:~|-|–|to)\s*\d+(?:\.\d+)?%", 0),
            (r"\d+(?:\.\d+)?\s*(?:bps?|%p)", 0),
            (r"(?:월\s*)?\d+(?:,\d{3})*(?:\.\d+)?\s*(?:조|억)\s*(?:달러|원|엔)", 0),
            (r"\$\d+(?:,\d{3})*(?:\.\d+)?\s*(?:trillion|billion|million|[TBM]\b)?", 0),
            (r"\d+\s*(?:회\s*(?:인하|인상|동결)|(?:rate\s*)?(?:cuts?|hikes?))", 0),
            (r"\d+(?:\.\d+)?%", 0),
            (r"(?:VIX|종가|장중|선물|지수|수준)\s*(?:은|는|가|이|:)?\s*(\d+(?:\.\d+)?)", 1),
        ]:
            for m in re.finditer(pat, sentence, re.I):
                val = (m.group(grp) or "").strip()
                if val and not any(val in x for x in metrics):
                    metrics.append(val)
        metric_str = ", ".join(metrics[:3]) or None

        dm = re.search(
            r"\d{4}-\d{2}-\d{2}|\d{4}년\s*\d{1,2}월\s*\d{1,2}일|\d{4}년\s*\d{1,2}월|\d{1,2}월\s*FOMC|연말|장중|현재|전일\s*종가",
            sentence,
            re.I,
        )
        date_or_period = dm.group(0) if dm else None

        basis = (
            "FUTURES" if ("선물" in l or "futures" in l) else
            "CLOSE" if ("종가" in l or re.search(r"\bclose\b", l)) else
            "INTRADAY" if any(k in l for k in ["장중", "intraday", "현재", "발언"]) else
            "UNSPECIFIED"
        )
        tzm = re.search(r"\b(EST|EDT|ET|UTC|GMT|KST|JST)\b", sentence)
        tz = tzm.group(1) if tzm else None

        forecast_markers = ["전망", "예상", "산타 랠리", "연말 랠리", "급등할", "급반등할", "본격화될", "불가피", "기대감", "유력", "forecast", "rally", "expected to"]
        is_forecast = any(k in l for k in forecast_markers) and "점도표" not in l and "dot plot" not in l and "fomc" not in l
        is_diplomacy = (any(k in l for k in ["외교", "정상", "합의했다고"]) or self.whitelist.has_state_media_attribution(sentence)) and "fomc" not in l and "결의안" not in l
        is_market = (any(k in l for k in ["vix", "종가", "장중", "선물", "수익률", "숏", "포지션", "청산"]) or basis != "UNSPECIFIED") and not is_forecast
        is_policy = any(k in l for k in ["fomc", "금리", "점도표", "rmp", "매입", "일본은행", "boj", "결의안", "법률", "법제화", "정책 원칙"])

        claim_type = "forecast" if is_forecast else "fact" if is_diplomacy else "market_data" if is_market else "policy" if is_policy else "fact"
        asserts_law = any(k in l for k in ["확정 법률", "법률로 확정", "법제화 완료", "입법 완료", "enacted into law", "binding law"])
        asserts_full_strategy = any(k in l for k in ["청산", "숏", "포지션", "short"]) and any(k in l for k in ["전체 전략", "전면 전환", "모든 숏", "전량 청산", "entire strategy"])

        return {
            "claim_text": sentence,
            "entity": entity,
            "metric_or_value": metric_str,
            "date_or_period": date_or_period,
            "claim_type": claim_type,
            "market_data_basis": basis,
            "timezone": tz,
            "asserts_enacted_law": asserts_law,
            "asserts_full_strategy": asserts_full_strategy,
            "was_clause_split": was_split,
        }

    @staticmethod
    def _extract_numbers(text: str) -> Dict[str, List[float]]:
        out: Dict[str, List[float]] = {"pct": [], "bp": [], "bn": [], "cnt": [], "idx": []}
        for m in re.finditer(r"(\d+(?:\.\d+)?)%(?!p)", text, re.I):
            out["pct"].append(float(m.group(1)))
        for m in re.finditer(r"(\d+(?:\.\d+)?)\s*bps?", text, re.I):
            out["bp"].append(float(m.group(1)))
        for m in re.finditer(r"(\d+(?:,\d{3})*(?:\.\d+)?)\s*억\s*달러", text):
            out["bn"].append(float(m.group(1).replace(",", "")) / 10.0)
        for m in re.finditer(r"\$?(\d+(?:,\d{3})*(?:\.\d+)?)\s*(?:billion|bn|B\b)", text, re.I):
            out["bn"].append(float(m.group(1).replace(",", "")))
        for m in re.finditer(r"(\d+)\s*(?:회\s*(?:인하|인상)|cuts?|hikes?)", text, re.I):
            out["cnt"].append(float(m.group(1)))
        stripped = re.sub(r"\d{4}-\d{2}-\d{2}|\d{2}:\d{2}|\d+(?:\.\d+)?%p?|\d+(?:\.\d+)?\s*bps?|\$?\d+(?:,\d{3})*(?:\.\d+)?\s*(?:billion|bn|B\b|억\s*달러)", " ", text, flags=re.I)
        for m in re.finditer(r"\b(\d+\.\d+)\b", stripped):
            out["idx"].append(float(m.group(1)))
        return out

    def _compare_metrics(self, claim: Dict[str, Any], doc: EvidenceDoc) -> Tuple[bool, Optional[str]]:
        c = self._extract_numbers(f"{claim['metric_or_value'] or ''} {claim['claim_text']}")
        d = self._extract_numbers(f"{doc.metric_or_value or ''} {doc.excerpt}")
        tols = {"pct": 0.02, "bp": 0.5, "bn": 0.5, "cnt": 0.01, "idx": 0.05}
        for k, tol in tols.items():
            if not c[k] or not d[k]:
                continue
            bad = [cv for cv in c[k] if not any(abs(cv - dv) <= tol for dv in d[k])]
            if bad:
                return False, f"수치 불일치(주장: {claim['metric_or_value'] or bad[0]} vs 원문: {doc.metric_or_value or d[k][0]})"
        return True, None

    def run(
        self,
        source_input: str,
        mode: str = "DEMO_SAMPLE",
        tier2_cross: bool = False,
        white_house: bool = False,
        custom_docs: Optional[List[EvidenceDoc]] = None,
    ) -> Dict[str, Any]:
        checked_at = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
        claims = self.extract_claims(source_input)
        basis_ko = {"CLOSE": "종가", "INTRADAY": "장중", "FUTURES": "선물", "UNSPECIFIED": "기준 미명시"}

        demo_pool = custom_docs if custom_docs is not None else (
            build_demo_evidence(tier2_cross=tier2_cross, white_house=white_house) if mode == "DEMO_SAMPLE" else []
        )

        evaluated_items: List[Dict[str, Any]] = []
        blocked_sources: List[Dict[str, Any]] = []

        for claim in claims:
            candidates = demo_pool if mode == "DEMO_SAMPLE" else fetch_live_official_evidence(claim, self.whitelist)
            accepted = []
            for doc in candidates:
                doc_corpus = f"{doc.entity} {doc.title} {doc.excerpt} {' '.join(doc.keywords)}".lower()
                ent_match = (doc.entity.lower() == claim["entity"].lower()) or any(k.lower() in claim["claim_text"].lower() for k in doc.keywords)
                if not ent_match:
                    continue
                cls = self.whitelist.classify_url(doc.url)
                if not cls["is_whitelisted"] or cls["is_excluded"] or not doc.url.strip() or not doc.excerpt.strip():
                    blocked_sources.append({"url": doc.url, "source_name": doc.source_name, "reason": cls["reason"]})
                    continue
                m_ok, m_detail = self._compare_metrics(claim, doc)
                accepted.append({"doc": doc, "cls": cls, "metric_ok": m_ok, "metric_detail": m_detail})

            accepted.sort(key=lambda x: (0 if x["cls"]["tier"] == "TIER_1" else 1, 0 if x["metric_ok"] else 1))
            evaluated_items.append(self._classify_claim(claim, accepted, basis_ko, mode))

        report = {
            "source_input": source_input,
            "checked_at": checked_at,
            "results": [e["result"] for e in evaluated_items],
        }
        verified = [e for e in evaluated_items if e["result"]["status"] == "VERIFIED"]
        discrepancies = [e for e in evaluated_items if e["result"]["status"] == "DISCREPANCY"]
        excluded = [e for e in evaluated_items if e["result"]["status"] == "UNVERIFIED_OR_OPINION"]

        saved_log_info = self._persist_logs(report, [e["result"] for e in excluded]) if self.log_dir else None

        return {
            "mode": mode,
            "checked_at": checked_at,
            "should_dispatch_main_alert": len(verified) > 0,
            "main_alert_title": f"[팩트체크 요약] 확인된 사실 {len(verified)}건" if verified else "[팩트체크] 공식 근거 확인 항목 없음",
            "verified_count": len(verified),
            "discrepancy_count": len(discrepancies),
            "excluded_count": len(excluded),
            "evaluated": evaluated_items,
            "blocked_sources": blocked_sources,
            "saved_logs": saved_log_info,
            "report": report,
        }

    def _classify_claim(
        self,
        claim: Dict[str, Any],
        accepted: List[Dict[str, Any]],
        basis_ko: Dict[str, str],
        mode: str,
    ) -> Dict[str, Any]:
        guardrails: List[str] = []
        if claim["was_clause_split"]:
            guardrails.append("복합 문장 절 단위 분리 적용")

        default_origin = "LIVE" if mode == "LIVE_ONLY" else "DEMO"

        if claim["claim_type"] == "forecast":
            guardrails.append("시장 전망·주관적 해석 제외")
            return self._pack(claim, "UNVERIFIED_OR_OPINION", "NONE", None, None, "시장 전망·해석 또는 주관적 평가(검증 가능한 확정 사실 아님)", default_origin, None, None, None, guardrails)

        is_state = self.whitelist.has_state_media_attribution(claim["claim_text"])
        official_t1 = [a for a in accepted if a["cls"]["tier"] == "TIER_1" and (a["doc"].is_official_party_confirmation or a["cls"]["is_official_party"])]
        if is_state and not official_t1:
            guardrails.append("가드레일 ②: 상대국 관영매체 단독 보도 차단")
            return self._pack(claim, "UNVERIFIED_OR_OPINION", "NONE", None, None, "상대국 관영매체 단독 보도이며 당사자(백악관·관계부처) 공식 확인 없음", default_origin, None, None, None, guardrails)

        if not accepted:
            note = "실시간 공식 피드에서 일치 원문 미확인(샘플 DB 미혼입)" if mode == "LIVE_ONLY" else "화이트리스트(Tier 1/Tier 2) 원문 근거 미확인"
            return self._pack(claim, "UNVERIFIED_OR_OPINION", "NONE", None, None, note, default_origin, None, None, None, guardrails)

        best = accepted[0]
        doc: EvidenceDoc = best["doc"]
        basis_note = f"{basis_ko[doc.market_data_basis]} 기준 · {doc.published_date}" if doc.market_data_basis != "UNSPECIFIED" else None

        if claim["asserts_enacted_law"] and doc.is_enacted_law is False:
            guardrails.append("가드레일 ①: 정책 원칙·결의안과 확정 법률 구분")
            return self._pack(claim, "UNVERIFIED_OR_OPINION", "NONE", None, None, f"입법 전 정책 원칙·결의안 문서를 확정 법률로 과잉 해석함(확정 법률 아님; 참고: {doc.url})", doc.origin, None, None, None, guardrails)

        if claim["asserts_full_strategy"] and doc.covers_full_portfolio_strategy is False:
            guardrails.append("가드레일 ④: 일부 청산·전환으로 전체 전략 방향 단정 금지")
            return self._pack(claim, "DISCREPANCY", best["cls"]["tier"], doc.url, doc.excerpt, f"원문({doc.source_name})은 일부 포지션 청산·전환만 확인하며 전체 전략 방향은 단정 불가", doc.origin, doc.published_date, doc.source_name, basis_note, guardrails)

        if claim["claim_type"] == "market_data" and (
            not best["metric_ok"]
            or (claim["market_data_basis"] != "UNSPECIFIED" and doc.market_data_basis != "UNSPECIFIED" and claim["market_data_basis"] != doc.market_data_basis)
        ):
            guardrails.append("가드레일 ③: 시장 데이터 기준(종가/장중/선물) 및 타임존 대조")
            note = f"원문({doc.source_name} {basis_ko[doc.market_data_basis]} 기준 {doc.published_date}: {doc.metric_or_value}) 대비 입력 주장({basis_ko[claim['market_data_basis']]} 수치: {claim['metric_or_value'] or '미상'}) 차이 존재"
            return self._pack(claim, "DISCREPANCY", best["cls"]["tier"], doc.url, doc.excerpt, note, doc.origin, doc.published_date, doc.source_name, basis_note, guardrails)

        if not best["metric_ok"]:
            return self._pack(claim, "DISCREPANCY", best["cls"]["tier"], doc.url, doc.excerpt, f"원문({doc.source_name}) 대비 {best['metric_detail']}", doc.origin, doc.published_date, doc.source_name, basis_note, guardrails)

        t1_ok = [a for a in accepted if a["cls"]["tier"] == "TIER_1" and a["metric_ok"]]
        if t1_ok:
            p = t1_ok[0]["doc"]
            if claim["claim_type"] == "market_data":
                guardrails.append("가드레일 ③: 종가 기준·타임존 명시 확인")
            return self._pack(claim, "VERIFIED", "TIER_1", p.url, p.excerpt, None, p.origin, p.published_date, p.source_name, basis_note, guardrails)

        t2_ok = [a for a in accepted if a["cls"]["tier"] == "TIER_2" and a["metric_ok"]]
        distinct_t2: Dict[str, Dict[str, Any]] = {}
        for item in t2_ok:
            key = (item["cls"]["name"] or item["cls"]["host"]).lower()
            distinct_t2.setdefault(key, item)
        if len(distinct_t2) >= self.whitelist.tier2_min:
            items = list(distinct_t2.values())
            p = items[0]["doc"]
            names = " · ".join(x["doc"].source_name for x in items)
            guardrails.append(f"Tier 2 복수 통신사 교차 확인 ({names})")
            return self._pack(claim, "VERIFIED", "TIER_2", p.url, p.excerpt, None, p.origin, p.published_date, names, basis_note, guardrails)

        guardrails.append("Tier 2 단독 보도 보류 (2개 이상 교차 확인 필요)")
        return self._pack(claim, "UNVERIFIED_OR_OPINION", "NONE", None, None, f"단일 Tier 2 매체({doc.source_name}) 보도만 존재 — 복수 교차 확인 필요", doc.origin, None, None, None, guardrails)

    @staticmethod
    def _pack(
        claim: Dict[str, Any],
        status: str,
        tier: str,
        url: Optional[str],
        excerpt: Optional[str],
        note: Optional[str],
        origin: str,
        ref_date: Optional[str],
        ref_source: Optional[str],
        basis_note: Optional[str],
        guardrails: List[str],
    ) -> Dict[str, Any]:
        return {
            "claim": claim,
            "origin": origin,
            "reference_date": ref_date,
            "reference_source": ref_source,
            "market_basis_note": basis_note,
            "guardrails": guardrails,
            "result": {
                "claim_text": claim["claim_text"],
                "claim_type": claim["claim_type"],
                "status": status,
                "evidence_tier": tier,
                "evidence_url": url,
                "evidence_excerpt": excerpt,
                "discrepancy_note": note,
            },
        }

    def _persist_logs(self, report: Dict[str, Any], excluded_results: List[Dict[str, Any]]) -> Dict[str, Any]:
        assert self.log_dir is not None
        self.log_dir.mkdir(parents=True, exist_ok=True)
        stamp = datetime.now(timezone.utc).strftime("%Y%m%d-%H%M%S-%f")[:19]
        full_file = self.log_dir / f"factcheck-report-{stamp}.json"
        full_file.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")

        excluded_file = None
        if excluded_results:
            excluded_file = self.log_dir / f"excluded-unverified-{stamp}.json"
            ex_report = {
                "source_input": report["source_input"],
                "checked_at": report["checked_at"],
                "results": excluded_results,
            }
            excluded_file.write_text(json.dumps(ex_report, ensure_ascii=False, indent=2), encoding="utf-8")

        pruned = 0
        for prefix in ("factcheck-report-", "excluded-unverified-"):
            files = sorted(self.log_dir.glob(f"{prefix}*.json"), key=lambda p: p.name, reverse=True)
            for old in files[self.max_retained_runs :]:
                try:
                    old.unlink()
                    pruned += 1
                except Exception:
                    pass

        return {
            "full_report_file": full_file.name,
            "excluded_log_file": excluded_file.name if excluded_file else None,
            "retained_reports": len(list(self.log_dir.glob("factcheck-report-*.json"))),
            "max_retained_runs": self.max_retained_runs,
            "pruned_count": pruned,
        }
