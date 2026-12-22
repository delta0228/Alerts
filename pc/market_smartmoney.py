"""
STOCKY PC Web App — Live Market Data (Yahoo Finance), CFTC COT Nasdaq-100 Futures,
and Live SEC EDGAR 13F-HR Institutional Portfolios (auto-refreshed by CIK).
Zero external dependencies (Python 3 standard library only).
"""

from __future__ import annotations

import json
import math
import re
import time
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from typing import Any, Dict, List, Optional, Tuple

from factcheck_engine import SourceWhitelist

USER_AGENT = "STOCKY-PC/1.0.8 (contact@stocky.local)"

DEFAULT_WATCHLIST = [
    {"symbol": "005930.KS", "display_symbol": "005930", "name": "삼성전자", "market": "KOSPI", "fallback_price": 74800.0, "fallback_rate": 1.45},
    {"symbol": "000660.KS", "display_symbol": "000660", "name": "SK하이닉스", "market": "KOSPI", "fallback_price": 196500.0, "fallback_rate": 2.34},
    {"symbol": "005380.KS", "display_symbol": "005380", "name": "현대차", "market": "KOSPI", "fallback_price": 246000.0, "fallback_rate": 1.03},
    {"symbol": "NVDA", "display_symbol": "NVDA", "name": "엔비디아 (NVIDIA)", "market": "US", "fallback_price": 136.40, "fallback_rate": 3.12},
    {"symbol": "MSFT", "display_symbol": "MSFT", "name": "마이크로소프트 (Microsoft)", "market": "US", "fallback_price": 428.50, "fallback_rate": 1.28},
    {"symbol": "AAPL", "display_symbol": "AAPL", "name": "애플 (Apple)", "market": "US", "fallback_price": 229.80, "fallback_rate": 0.94},
    {"symbol": "TSLA", "display_symbol": "TSLA", "name": "테슬라 (Tesla)", "market": "US", "fallback_price": 258.60, "fallback_rate": -1.62},
    {"symbol": "GOOGL", "display_symbol": "GOOGL", "name": "구글 (Alphabet)", "market": "US", "fallback_price": 174.20, "fallback_rate": 0.65},
    {"symbol": "AMZN", "display_symbol": "AMZN", "name": "아마존 (Amazon)", "market": "US", "fallback_price": 206.90, "fallback_rate": 1.74},
    {"symbol": "SPY", "display_symbol": "SPY", "name": "SPDR S&P 500 ETF", "market": "US", "fallback_price": 598.40, "fallback_rate": 0.55},
    {"symbol": "QQQ", "display_symbol": "QQQ", "name": "Invesco QQQ ETF", "market": "US", "fallback_price": 519.20, "fallback_rate": 0.82},
    {"symbol": "BTC-USD", "display_symbol": "BTC-USD", "name": "비트코인 (BTC)", "market": "CRYPTO", "fallback_price": 96420.0, "fallback_rate": 2.85},
    {"symbol": "ETH-USD", "display_symbol": "ETH-USD", "name": "이더리움 (ETH)", "market": "CRYPTO", "fallback_price": 3420.0, "fallback_rate": 1.92},
    {"symbol": "SOL-USD", "display_symbol": "SOL-USD", "name": "솔라나 (SOL)", "market": "CRYPTO", "fallback_price": 218.40, "fallback_rate": 4.15},
]

KR_ALIASES = {
    "삼성전자": ("005930.KS", "삼성전자", "KOSPI"),
    "삼전": ("005930.KS", "삼성전자", "KOSPI"),
    "하이닉스": ("000660.KS", "SK하이닉스", "KOSPI"),
    "sk하이닉스": ("000660.KS", "SK하이닉스", "KOSPI"),
    "현대차": ("005380.KS", "현대차", "KOSPI"),
    "네이버": ("035420.KS", "NAVER", "KOSPI"),
    "카카오": ("035720.KS", "카카오", "KOSPI"),
    "엔비디아": ("NVDA", "엔비디아 (NVIDIA)", "US"),
    "마소": ("MSFT", "마이크로소프트 (Microsoft)", "US"),
    "마이크로소프트": ("MSFT", "마이크로소프트 (Microsoft)", "US"),
    "애플": ("AAPL", "애플 (Apple)", "US"),
    "테슬라": ("TSLA", "테슬라 (Tesla)", "US"),
    "구글": ("GOOGL", "구글 (Alphabet)", "US"),
    "아마존": ("AMZN", "아마존 (Amazon)", "US"),
    "메타": ("META", "메타 (Meta)", "US"),
    "팔란티어": ("PLTR", "팔란티어 (Palantir)", "US"),
    "비트코인": ("BTC-USD", "비트코인 (BTC)", "CRYPTO"),
    "이더리움": ("ETH-USD", "이더리움 (ETH)", "CRYPTO"),
    "솔라나": ("SOL-USD", "솔라나 (SOL)", "CRYPTO"),
}

CUSIP_TO_TICKER: Dict[str, Tuple[str, str]] = {
    "037833100": ("AAPL", "애플 (Apple)"),
    "025816109": ("AXP", "아메리칸 익스프레스"),
    "060505104": ("BAC", "뱅크오브아메리카"),
    "191216100": ("KO", "코카콜라 (Coca-Cola)"),
    "166764100": ("CVX", "셰브론 (Chevron)"),
    "674599105": ("OXY", "옥시덴탈 페트롤리움"),
    "615369105": ("MCO", "무디스 (Moody's)"),
    "H1467J104": ("CB", "처브 (Chubb)"),
    "500754106": ("KHC", "크래프트 하인즈"),
    "88160R101": ("TSLA", "테슬라 (Tesla)"),
    "19260Q107": ("COIN", "코인베이스 (Coinbase)"),
    "69608A108": ("PLTR", "팔란티어 (Palantir)"),
    "77543R102": ("ROKU", "로쿠 (Roku)"),
    "771049103": ("RBLX", "로블록스 (Roblox)"),
    "770700102": ("HOOD", "로빈후드 (Robinhood)"),
    "30303M102": ("META", "메타 (Meta)"),
    "02079K305": ("GOOGL", "구글 (Alphabet)"),
    "02079K107": ("GOOG", "구글 (Alphabet C)"),
    "594918104": ("MSFT", "마이크로소프트 (Microsoft)"),
    "67066G104": ("NVDA", "엔비디아 (NVIDIA)"),
    "023135106": ("AMZN", "아마존 (Amazon)"),
    "874039100": ("TSM", "TSMC"),
    "90353T100": ("UBER", "우버 (Uber)"),
    "11271J107": ("BN", "브룩필드 (Brookfield)"),
    "43300A203": ("HLT", "힐튼 (Hilton)"),
    "169656105": ("CMG", "치폴레 (Chipotle)"),
    "76131D103": ("QSR", "레스토랑 브랜즈"),
    "01609W102": ("BABA", "알리바바 (Alibaba)"),
    "47215P106": ("JD", "징둥닷컴 (JD.com)"),
    "056752108": ("BIDU", "바이두 (Baidu)"),
    "722304102": ("PDD", "핀둬둬 (PDD Holdings)"),
    "78462F103": ("SPY", "SPDR S&P 500 ETF"),
    "931142103": ("WMT", "월마트 (Walmart)"),
    "632307104": ("NTRA", "나테라 (Natera)"),
    "19247G107": ("COHR", "코히런트 (Coherent)"),
    "22266T109": ("CPNG", "쿠팡 (Coupang)"),
    "881624209": ("TEVA", "테바 제약 (Teva)"),
}

CURATED_GURUS: List[Dict[str, Any]] = [
    {
        "id": "berkshire",
        "investor_name": "그렉 아벨",
        "fund_name": "Berkshire Hathaway",
        "cik": "0001067983",
        "style_tag": "가치 · 경제적 해자 · 현 CEO",
        "philosophy": "워렌 버핏(2026년 별세)의 가치투자 철학을 계승해 현금흐름 우량 기업을 장기 집중 보유",
        "latest_filing_date": "SEC 13F 오프라인 캐시",
        "aum_label": "$267B",
        "is_live_sec_filing": False,
        "holdings": [
            {"symbol": "AAPL", "name": "애플 (Apple)", "weight_pct": 24.8, "action_tag": "HOLD", "quarter_change": "핵심 1위"},
            {"symbol": "AXP", "name": "아메리칸 익스프레스", "weight_pct": 16.4, "action_tag": "HOLD", "quarter_change": "장기 보유"},
            {"symbol": "BAC", "name": "뱅크오브아메리카", "weight_pct": 11.2, "action_tag": "TRIM", "quarter_change": "-8.2% 축소"},
            {"symbol": "KO", "name": "코카콜라 (Coca-Cola)", "weight_pct": 9.8, "action_tag": "HOLD", "quarter_change": "배당 핵심"},
            {"symbol": "CVX", "name": "셰브론 (Chevron)", "weight_pct": 6.5, "action_tag": "HOLD", "quarter_change": "에너지 방어"},
            {"symbol": "OXY", "name": "옥시덴탈 페트롤리움", "weight_pct": 4.9, "action_tag": "ADD", "quarter_change": "+2.4% 확대"},
        ],
    },
    {
        "id": "cathie",
        "investor_name": "캐시 우드",
        "fund_name": "ARK Invest (ARKK)",
        "cik": "0001697748",
        "style_tag": "파괴적 혁신 · AI · 크립토",
        "philosophy": "자율주행·AI·디지털 자산·바이오 혁신 성장주에 고베타 집중 투자",
        "latest_filing_date": "SEC 13F 오프라인 캐시",
        "aum_label": "$11.8B",
        "is_live_sec_filing": False,
        "holdings": [
            {"symbol": "TSLA", "name": "테슬라 (Tesla)", "weight_pct": 13.6, "action_tag": "ADD", "quarter_change": "로보택시 핵심"},
            {"symbol": "COIN", "name": "코인베이스 (Coinbase)", "weight_pct": 9.4, "action_tag": "HOLD", "quarter_change": "크립토 거래소"},
            {"symbol": "PLTR", "name": "팔란티어 (Palantir)", "weight_pct": 7.8, "action_tag": "TRIM", "quarter_change": "일부 차익실현"},
            {"symbol": "ROKU", "name": "로쿠 (Roku)", "weight_pct": 7.2, "action_tag": "ADD", "quarter_change": "+4.1% 확대"},
            {"symbol": "HOOD", "name": "로빈후드 (Robinhood)", "weight_pct": 5.9, "action_tag": "ADD", "quarter_change": "+6.5% 확대"},
        ],
    },
    {
        "id": "burry",
        "investor_name": "마이클 버리",
        "fund_name": "Scion Asset Management",
        "cik": "0001649339",
        "style_tag": "역발상 · 딥밸류",
        "philosophy": "시장 컨센서스와 반대되는 극단적 저평가 구간을 집중 공략",
        "latest_filing_date": "SEC 13F 오프라인 캐시",
        "aum_label": "$135M",
        "is_live_sec_filing": False,
        "holdings": [
            {"symbol": "BABA", "name": "알리바바 (Alibaba)", "weight_pct": 19.5, "action_tag": "HOLD", "quarter_change": "중국 빅테크 1위"},
            {"symbol": "JD", "name": "징둥닷컴 (JD.com)", "weight_pct": 15.8, "action_tag": "ADD", "quarter_change": "+12.0% 확대"},
            {"symbol": "BIDU", "name": "바이두 (Baidu)", "weight_pct": 12.6, "action_tag": "HOLD", "quarter_change": "AI 저평가"},
            {"symbol": "PDD", "name": "핀둬둬 (PDD Holdings)", "weight_pct": 11.4, "action_tag": "NEW", "quarter_change": "신규 편입"},
        ],
    },
    {
        "id": "ackman",
        "investor_name": "빌 애크먼",
        "fund_name": "Pershing Square Capital",
        "cik": "0001336528",
        "style_tag": "초집중 퀄리티 · 행동주의",
        "philosophy": "10개 내외 예측 가능한 프랜차이즈·플랫폼 우량주에 초집중 투자",
        "latest_filing_date": "SEC 13F 오프라인 캐시",
        "aum_label": "$13.2B",
        "is_live_sec_filing": False,
        "holdings": [
            {"symbol": "UBER", "name": "우버 (Uber)", "weight_pct": 18.6, "action_tag": "NEW", "quarter_change": "신규 대형 편입"},
            {"symbol": "BN", "name": "브룩필드 (Brookfield)", "weight_pct": 16.2, "action_tag": "ADD", "quarter_change": "+5.4% 확대"},
            {"symbol": "GOOGL", "name": "구글 (Alphabet)", "weight_pct": 15.1, "action_tag": "HOLD", "quarter_change": "AI 검색·클라우드"},
            {"symbol": "HLT", "name": "힐튼 (Hilton)", "weight_pct": 13.8, "action_tag": "HOLD", "quarter_change": "유지"},
        ],
    },
    {
        "id": "dalio",
        "investor_name": "브리지워터",
        "fund_name": "Bridgewater Associates",
        "cik": "0001350694",
        "style_tag": "올웨더 · 매크로 리스크 패리티",
        "philosophy": "레이 달리오 설립 기관으로 경기·인플레이션 국면 변화에 견디는 ETF·빅테크 분산 운용",
        "latest_filing_date": "SEC 13F 오프라인 캐시",
        "aum_label": "$21.8B",
        "is_live_sec_filing": False,
        "holdings": [
            {"symbol": "SPY", "name": "SPDR S&P 500 ETF", "weight_pct": 22.1, "action_tag": "ADD", "quarter_change": "+9.0% 확대"},
            {"symbol": "GOOGL", "name": "구글 (Alphabet)", "weight_pct": 6.4, "action_tag": "HOLD", "quarter_change": "핵심 테크"},
            {"symbol": "NVDA", "name": "엔비디아 (NVIDIA)", "weight_pct": 5.8, "action_tag": "TRIM", "quarter_change": "일부 비중 조절"},
            {"symbol": "MSFT", "name": "마이크로소프트 (Microsoft)", "weight_pct": 5.2, "action_tag": "ADD", "quarter_change": "+3.5% 확대"},
        ],
    },
    {
        "id": "druckenmiller",
        "investor_name": "스탠리 드러켄밀러",
        "fund_name": "Duquesne Family Office",
        "cik": "0001536411",
        "style_tag": "글로벌 매크로 · AI 인프라",
        "philosophy": "유동성과 실적 변곡점을 포착해 핵심 주도 섹터에 기민하게 집중",
        "latest_filing_date": "SEC 13F 오프라인 캐시",
        "aum_label": "$3.7B",
        "is_live_sec_filing": False,
        "holdings": [
            {"symbol": "NTRA", "name": "나테라 (Natera)", "weight_pct": 14.2, "action_tag": "HOLD", "quarter_change": "바이오 1위"},
            {"symbol": "COHR", "name": "코히런트 (Coherent)", "weight_pct": 9.8, "action_tag": "ADD", "quarter_change": "AI 광통신"},
            {"symbol": "TSM", "name": "TSMC", "weight_pct": 8.6, "action_tag": "ADD", "quarter_change": "+14.0% 확대"},
            {"symbol": "CPNG", "name": "쿠팡 (Coupang)", "weight_pct": 8.1, "action_tag": "HOLD", "quarter_change": "이커머스"},
        ],
    },
]


def _http_get(url: str, timeout: int = 10) -> Optional[str]:
    req = urllib.request.Request(
        url,
        headers={
            "User-Agent": USER_AGENT,
            "Accept": "application/json, application/xml, text/xml, */*",
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            if resp.status != 200:
                return None
            return resp.read().decode("utf-8", errors="replace")
    except Exception:
        return None


def _extract_ns_xml_tag(block: str, tag: str) -> str:
    m = re.search(rf"<(?:[a-zA-Z0-9_]+:)?{tag}\b[^>]*>(.*?)</(?:[a-zA-Z0-9_]+:)?{tag}>", block, flags=re.I | re.S)
    return m.group(1).strip() if m else ""


def parse_sec_submissions_for_13f(raw_json: str) -> List[Dict[str, str]]:
    try:
        root = json.loads(raw_json)
        recent = root.get("filings", {}).get("recent", {})
        forms = recent.get("form", [])
        accs = recent.get("accessionNumber", [])
        fdates = recent.get("filingDate", [])
        rdates = recent.get("reportDate", [])
        found = []
        for i, form in enumerate(forms):
            if str(form).strip().upper() == "13F-HR":
                acc = str(accs[i]).strip() if i < len(accs) else ""
                fd = str(fdates[i]).strip() if i < len(fdates) else ""
                rd = str(rdates[i]).strip() if i < len(rdates) else fd
                if acc and fd:
                    found.append({"accession_number": acc, "filing_date": fd, "report_date": rd or fd})
                    if len(found) >= 2:
                        break
        return found
    except Exception:
        return []


def parse_sec_filing_index_for_infotable(index_json: str) -> Optional[str]:
    try:
        items = json.loads(index_json).get("directory", {}).get("item", [])
        fallback: Optional[Tuple[str, int]] = None
        for obj in items:
            name = str(obj.get("name", "")).strip()
            low = name.lower()
            if not low.endswith(".xml") or low == "primary_doc.xml" or "xsl" in low:
                continue
            size = int(obj.get("size") or 0)
            if "infotable" in low or "13f" in low:
                return name
            if fallback is None or size > fallback[1]:
                fallback = (name, size)
        return fallback[0] if fallback else None
    except Exception:
        return None


def parse_sec_13f_infotable_xml(xml: str) -> List[Dict[str, Any]]:
    by_cusip: Dict[str, Dict[str, Any]] = {}
    for m in re.finditer(r"<(?:[a-zA-Z0-9_]+:)?infoTable\b[^>]*>(.*?)</(?:[a-zA-Z0-9_]+:)?infoTable>", xml, flags=re.I | re.S):
        blk = m.group(1)
        if _extract_ns_xml_tag(blk, "putCall"):
            continue
        cusip = _extract_ns_xml_tag(blk, "cusip").upper()
        issuer = _extract_ns_xml_tag(blk, "nameOfIssuer").strip()
        try:
            val = float(_extract_ns_xml_tag(blk, "value").replace(",", ""))
        except ValueError:
            val = 0.0
        try:
            shares = int(_extract_ns_xml_tag(blk, "sshPrnamt").replace(",", ""))
        except ValueError:
            shares = 0
        if not cusip or not issuer or val <= 0:
            continue
        if cusip not in by_cusip:
            by_cusip[cusip] = {"cusip": cusip, "issuer": issuer, "value": val, "shares": shares}
        else:
            by_cusip[cusip]["value"] += val
            by_cusip[cusip]["shares"] += shares
    return sorted(by_cusip.values(), key=lambda x: x["value"], reverse=True)


def _resolve_issuer(cusip: str, issuer: str) -> Tuple[str, str]:
    if cusip in CUSIP_TO_TICKER:
        return CUSIP_TO_TICKER[cusip]
    up = issuer.upper().replace(".", " ").replace(",", " ")
    for kw, pair in [
        ("APPLE INC", ("AAPL", "애플 (Apple)")),
        ("AMERICAN EXPRESS", ("AXP", "아메리칸 익스프레스")),
        ("BANK OF AMERICA", ("BAC", "뱅크오브아메리카")),
        ("BANK AMERICA", ("BAC", "뱅크오브아메리카")),
        ("COCA COLA", ("KO", "코카콜라 (Coca-Cola)")),
        ("CHEVRON", ("CVX", "셰브론 (Chevron)")),
        ("OCCIDENTAL", ("OXY", "옥시덴탈 페트롤리움")),
        ("MOODYS", ("MCO", "무디스 (Moody's)")),
        ("CHUBB", ("CB", "처브 (Chubb)")),
        ("ALPHABET", ("GOOGL", "구글 (Alphabet)")),
        ("MICROSOFT", ("MSFT", "마이크로소프트 (Microsoft)")),
        ("NVIDIA", ("NVDA", "엔비디아 (NVIDIA)")),
        ("TESLA", ("TSLA", "테슬라 (Tesla)")),
        ("AMAZON", ("AMZN", "아마존 (Amazon)")),
        ("META PLATFORMS", ("META", "메타 (Meta)")),
        ("COINBASE", ("COIN", "코인베이스 (Coinbase)")),
        ("PALANTIR", ("PLTR", "팔란티어 (Palantir)")),
        ("UBER", ("UBER", "우버 (Uber)")),
        ("ALIBABA", ("BABA", "알리바바 (Alibaba)")),
        ("SPDR S&P 500", ("SPY", "SPDR S&P 500 ETF")),
        ("TAIWAN SEMICONDUCTOR", ("TSM", "TSMC")),
        ("COUPANG", ("CPNG", "쿠팡 (Coupang)")),
    ]:
        if kw in up:
            return pair
    tok = next((t for t in up.split() if 2 <= len(t) <= 5 and t.isalpha()), issuer[:5].upper())
    return tok, issuer


def build_live_portfolio_from_13f_xml(
    base: Dict[str, Any],
    latest_meta: Dict[str, str],
    latest_xml: str,
    prev_xml: Optional[str],
) -> Optional[Dict[str, Any]]:
    curr = parse_sec_13f_infotable_xml(latest_xml)
    if not curr:
        return None
    prev_map = {e["cusip"]: e for e in parse_sec_13f_infotable_xml(prev_xml)} if prev_xml else {}
    total_val = max(1.0, sum(e["value"] for e in curr))
    total_dollars = total_val * 1000.0 if total_val < 5_000_000.0 else total_val

    holdings = []
    for e in curr[:8]:
        sym, name = _resolve_issuer(e["cusip"], e["issuer"])
        w = round((e["value"] / total_val) * 100.0, 1)
        if not prev_map:
            tag, q_lbl = "HOLD", "최신 13F 보유"
        else:
            prev = prev_map.get(e["cusip"])
            if not prev or prev["shares"] <= 0:
                tag, q_lbl = "NEW", "신규 편입"
            else:
                delta = ((e["shares"] - prev["shares"]) / prev["shares"]) * 100.0
                if delta >= 1.0:
                    tag, q_lbl = "ADD", f"+{delta:.1f}% 확대"
                elif delta <= -1.0:
                    tag, q_lbl = "TRIM", f"-{abs(delta):.1f}% 축소"
                else:
                    tag, q_lbl = "HOLD", "비중 유지"
        holdings.append(
            {
                "symbol": sym,
                "name": name,
                "weight_pct": w,
                "action_tag": tag,
                "quarter_change": q_lbl,
                "live_price": 0.0,
                "live_change_rate": 0.0,
            }
        )

    aum = (
        f"${total_dollars / 1e9:.1f}B" if total_dollars >= 1e9 else
        f"${total_dollars / 1e6:.0f}M" if total_dollars >= 1e6 else
        f"${total_dollars:,.0f}"
    )
    updated = dict(base)
    updated.update(
        {
            "latest_filing_date": f"SEC 13F-HR · {latest_meta['filing_date']} (기준 {latest_meta['report_date']})",
            "aum_label": aum,
            "is_live_sec_filing": True,
            "holdings": holdings,
        }
    )
    return updated


def parse_cftc_cot_json(raw_json: str, futures_price: float = 21480.0, futures_rate: float = 0.0) -> Optional[Dict[str, Any]]:
    try:
        rows = json.loads(raw_json)
        if not rows:
            return None
        latest = rows[0]
        prev = rows[1] if len(rows) > 1 else None

        def iv(row: Dict[str, Any], key: str) -> int:
            try:
                return int(float(row.get(key) or 0))
            except Exception:
                return 0

        def group(gid: str, label: str, sub: str, lk: str, sk: str) -> Dict[str, Any]:
            l_val = iv(latest, lk)
            s_val = iv(latest, sk)
            tot = max(1, l_val + s_val)
            p_net = (iv(prev, lk) - iv(prev, sk)) if prev else None
            net = l_val - s_val
            return {
                "id": gid,
                "label": label,
                "subtitle": sub,
                "long": l_val,
                "short": s_val,
                "net": net,
                "long_pct": round((l_val / tot) * 100.0, 1),
                "short_pct": round((s_val / tot) * 100.0, 1),
                "wow_delta": (net - p_net) if p_net is not None else None,
            }

        lev = group("leveraged", "헤지펀드 (Leveraged Funds)", "모멘텀 · CTA · 퀀트", "lev_money_positions_long", "lev_money_positions_short")
        am = group("asset_mgr", "기관 자산운용 (Asset Managers)", "연기금 · 뮤추얼펀드 · ETF", "asset_mgr_positions_long", "asset_mgr_positions_short")
        dlr = group("dealer", "딜러 · 은행 (Dealer/Intermediary)", "유동성 공급 · 헤지 북", "dealer_positions_long_all", "dealer_positions_short_all")
        ret = group("retail", "소규모 투기 (Non-Reportable)", "개인 · 소형 트레이더", "nonrept_positions_long_all", "nonrept_positions_short_all")

        inst_l = lev["long"] + am["long"]
        inst_s = lev["short"] + am["short"]
        inst_long_pct = round((inst_l / max(1, inst_l + inst_s)) * 100.0, 1)

        history = []
        for r in reversed(rows[:12]):
            dt = str(r.get("report_date_as_yyyy_mm_dd", ""))[:10]
            l_net = iv(r, "lev_money_positions_long") - iv(r, "lev_money_positions_short")
            a_net = iv(r, "asset_mgr_positions_long") - iv(r, "asset_mgr_positions_short")
            history.append({"date": dt, "leveraged_net": l_net, "asset_mgr_net": a_net})

        return {
            "futures_price": round(futures_price, 2),
            "futures_change_rate": round(futures_rate, 2),
            "report_date": str(latest.get("report_date_as_yyyy_mm_dd", ""))[:10],
            "open_interest": iv(latest, "open_interest_all"),
            "institutional_long_pct": inst_long_pct,
            "institutional_short_pct": round(100.0 - inst_long_pct, 1),
            "groups": [lev, am, dlr, ret],
            "history_12w": history,
            "is_live_cftc": True,
        }
    except Exception:
        return None


class MarketSmartMoneyService:
    """Fetches and caches live Yahoo Finance quotes/candles/news, CFTC COT, and SEC EDGAR 13F-HR."""

    def __init__(self, whitelist: SourceWhitelist):
        self.whitelist = whitelist
        self._sec_cache: Dict[str, Tuple[float, Dict[str, Any]]] = {}
        self._cot_cache: Optional[Tuple[float, Dict[str, Any]]] = None
        self._quote_cache: Dict[str, Tuple[float, Dict[str, Any]]] = {}

    def fetch_quote(self, yahoo_symbol: str, fallback_price: float = 0.0, fallback_rate: float = 0.0) -> Dict[str, Any]:
        now = time.time()
        cached = self._quote_cache.get(yahoo_symbol)
        if cached and (now - cached[0]) < 45:
            return cached[1]
        url = f"https://query1.finance.yahoo.com/v8/finance/chart/{urllib.parse.quote(yahoo_symbol)}?range=5d&interval=1d"
        raw = _http_get(url, timeout=8)
        if raw:
            try:
                res = json.loads(raw)["chart"]["result"][0]
                meta = res["meta"]
                price = float(meta.get("regularMarketPrice") or 0.0)
                prev = float(meta.get("chartPreviousClose") or meta.get("previousClose") or price)
                rate = ((price - prev) / prev * 100.0) if prev > 0 else 0.0
                closes = [c for c in res.get("indicators", {}).get("quote", [{}])[0].get("close", []) if c is not None]
                data = {"price": round(price, 4), "prev_close": round(prev, 4), "change_rate": round(rate, 2), "sparkline": closes[-12:], "is_live": True}
                self._quote_cache[yahoo_symbol] = (now, data)
                return data
            except Exception:
                pass
        return {"price": fallback_price, "prev_close": fallback_price, "change_rate": fallback_rate, "sparkline": [], "is_live": False}

    def fetch_watchlist(self) -> List[Dict[str, Any]]:
        def hydrate(item: Dict[str, Any]) -> Dict[str, Any]:
            q = self.fetch_quote(item["symbol"], item["fallback_price"], item["fallback_rate"])
            return {
                "symbol": item["symbol"],
                "display_symbol": item["display_symbol"],
                "name": item["name"],
                "market": item["market"],
                "price": q["price"],
                "change_rate": q["change_rate"],
                "sparkline": q["sparkline"],
                "is_live": q["is_live"],
            }

        with ThreadPoolExecutor(max_workers=6) as pool:
            return list(pool.map(hydrate, DEFAULT_WATCHLIST))

    def fetch_chart(self, symbol: str, range_str: str = "3mo", interval: str = "1d") -> Dict[str, Any]:
        sym = symbol.strip()
        if sym.isdigit() and len(sym) == 6:
            sym = f"{sym}.KS"
        url = f"https://query1.finance.yahoo.com/v8/finance/chart/{urllib.parse.quote(sym)}?range={range_str}&interval={interval}"
        raw = _http_get(url, timeout=10)
        candles = []
        meta_price, meta_rate = 0.0, 0.0
        is_live = False
        if raw:
            try:
                res = json.loads(raw)["chart"]["result"][0]
                meta = res["meta"]
                ts = res.get("timestamp", [])
                q = res["indicators"]["quote"][0]
                opens, highs, lows, closes, vols = q.get("open", []), q.get("high", []), q.get("low", []), q.get("close", []), q.get("volume", [])
                for i in range(len(ts)):
                    c = closes[i] if i < len(closes) else None
                    o = opens[i] if i < len(opens) else c
                    h = highs[i] if i < len(highs) else c
                    l = lows[i] if i < len(lows) else c
                    v = vols[i] if i < len(vols) else 0
                    if c is None or o is None or h is None or l is None:
                        continue
                    candles.append({"ts": ts[i], "open": float(o), "high": float(h), "low": float(l), "close": float(c), "volume": int(v or 0)})
                meta_price = float(meta.get("regularMarketPrice") or (candles[-1]["close"] if candles else 0.0))
                prev = float(meta.get("chartPreviousClose") or (candles[0]["open"] if candles else meta_price))
                meta_rate = ((meta_price - prev) / prev * 100.0) if prev > 0 else 0.0
                is_live = len(candles) > 0
            except Exception:
                pass
        if not candles:
            # Deterministic offline synthetic candles
            base = 100.0
            now_s = int(time.time())
            for i in range(60):
                base = max(10.0, base + math.sin(i * 0.35) * 2.2 + 0.15)
                candles.append({"ts": now_s - (60 - i) * 86400, "open": round(base - 0.8, 2), "high": round(base + 1.6, 2), "low": round(base - 1.5, 2), "close": round(base, 2), "volume": 12_000_000})
            meta_price = candles[-1]["close"]

        # Compute SMA5, SMA20, RSI14
        closes_list = [c["close"] for c in candles]
        for i, c in enumerate(candles):
            c["sma5"] = round(sum(closes_list[i - 4 : i + 1]) / 5.0, 2) if i >= 4 else None
            c["sma20"] = round(sum(closes_list[i - 19 : i + 1]) / 20.0, 2) if i >= 19 else None

        rsi = self._calc_rsi(closes_list, 14)
        return {"symbol": sym, "price": round(meta_price, 2), "change_rate": round(meta_rate, 2), "rsi14": rsi, "is_live": is_live, "candles": candles}

    @staticmethod
    def _calc_rsi(closes: List[float], period: int = 14) -> Optional[float]:
        if len(closes) <= period:
            return None
        gains, losses = [], []
        for i in range(-period, 0):
            diff = closes[i] - closes[i - 1]
            gains.append(max(0.0, diff))
            losses.append(max(0.0, -diff))
        avg_g = sum(gains) / period
        avg_l = sum(losses) / period
        if avg_l == 0:
            return 100.0
        rs = avg_g / avg_l
        return round(100.0 - (100.0 / (1.0 + rs)), 1)

    def search_stocks(self, query: str) -> List[Dict[str, str]]:
        q = query.strip()
        if not q:
            return []
        alias = KR_ALIASES.get(q.lower())
        results = []
        if alias:
            results.append({"symbol": alias[0], "name": alias[1], "market": alias[2]})
        raw = _http_get(f"https://query1.finance.yahoo.com/v1/finance/search?q={urllib.parse.quote(q)}&quotesCount=6&newsCount=0", timeout=6)
        if raw:
            try:
                for item in json.loads(raw).get("quotes", [])[:6]:
                    sym = item.get("symbol", "")
                    name = item.get("shortname") or item.get("longname") or sym
                    exch = item.get("exchDisp") or item.get("exchange") or "US"
                    if sym and not any(r["symbol"] == sym for r in results):
                        results.append({"symbol": sym, "name": name, "market": exch})
            except Exception:
                pass
        return results[:8]

    def fetch_stock_news(self, symbol: str) -> List[Dict[str, Any]]:
        clean = symbol.strip()
        q = urllib.parse.quote(f"{clean} stock")
        xml = _http_get(f"https://news.google.com/rss/search?q={q}&hl=ko&gl=KR&ceid=KR:ko", timeout=8)
        items = []
        if xml:
            for m in list(re.finditer(r"<item>(.*?)</item>", xml, flags=re.I | re.S))[:8]:
                blk = m.group(1)
                tm = re.search(r"<title>(.*?)</title>", blk, flags=re.I | re.S)
                lm = re.search(r"<link>(.*?)</link>", blk, flags=re.I | re.S)
                pm = re.search(r"<pubDate>(.*?)</pubDate>", blk, flags=re.I | re.S)
                sm = re.search(r'<source[^>]*url="([^"]*)"[^>]*>(.*?)</source>', blk, flags=re.I | re.S)
                raw_title = (tm.group(1) if tm else "").replace("<![CDATA[", "").replace("]]>", "").strip()
                title = raw_title.rsplit(" - ", 1)[0].strip()
                link = (lm.group(1) if lm else "").strip()
                src_url = sm.group(1).strip() if sm else link
                pub = sm.group(2).strip() if sm else "News"
                cls = self.whitelist.classify_url_or_publisher(src_url, pub)
                tier_label = (
                    "TIER 1" if cls["tier"] == "TIER_1" else
                    "TIER 2" if cls["tier"] == "TIER_2" else
                    "관영매체" if cls["is_state_media"] else
                    "주의·비공식" if (cls["name"] and cls["is_excluded"]) else
                    "일반 매체"
                )
                if title:
                    items.append({
                        "title": title,
                        "publisher": pub,
                        "link": link,
                        "published": (pm.group(1) if pm else "").strip(),
                        "tier": cls["tier"],
                        "tier_label": tier_label,
                    })
        return items

    def fetch_cftc_cot(self, force: bool = False) -> Dict[str, Any]:
        now = time.time()
        if not force and self._cot_cache and (now - self._cot_cache[0]) < 1800:
            return self._cot_cache[1]
        nq = self.fetch_quote("NQ=F", 21480.0, 0.42)
        url = (
            "https://publicreporting.cftc.gov/resource/gpe5-46if.json"
            "?$where=cftc_contract_market_code='209742'&$order=report_date_as_yyyy_mm_dd%20DESC&$limit=12"
        )
        raw = _http_get(url, timeout=10)
        parsed = parse_cftc_cot_json(raw, nq["price"], nq["change_rate"]) if raw else None
        if parsed:
            self._cot_cache = (now, parsed)
            return parsed
        return {
            "futures_price": nq["price"],
            "futures_change_rate": nq["change_rate"],
            "report_date": "오프라인 폴백",
            "open_interest": 293296,
            "institutional_long_pct": 66.4,
            "institutional_short_pct": 33.6,
            "groups": [
                {"id": "leveraged", "label": "헤지펀드 (Leveraged Funds)", "subtitle": "모멘텀 · CTA · 퀀트", "long": 49340, "short": 50170, "net": -830, "long_pct": 49.6, "short_pct": 50.4, "wow_delta": 2170},
                {"id": "asset_mgr", "label": "기관 자산운용 (Asset Managers)", "subtitle": "연기금 · 뮤추얼펀드 · ETF", "long": 114430, "short": 32786, "net": 81644, "long_pct": 77.7, "short_pct": 22.3, "wow_delta": 3644},
            ],
            "history_12w": [],
            "is_live_cftc": False,
        }

    def fetch_guru_13f(self, guru_id: str, force: bool = False) -> Dict[str, Any]:
        base = next((g for g in CURATED_GURUS if g["id"] == guru_id), CURATED_GURUS[0])
        now = time.time()
        cached = self._sec_cache.get(base["id"])
        if not force and cached and (now - cached[0]) < 6 * 3600:
            return cached[1]

        padded_cik = base["cik"].zfill(10)
        numeric_cik = base["cik"].lstrip("0") or "0"
        result = dict(base)
        sub_json = _http_get(f"https://data.sec.gov/submissions/CIK{padded_cik}.json", timeout=10)
        if sub_json:
            filings = parse_sec_submissions_for_13f(sub_json)
            if filings:
                latest_meta = filings[0]
                acc_clean = latest_meta["accession_number"].replace("-", "")
                idx_json = _http_get(f"https://www.sec.gov/Archives/edgar/data/{numeric_cik}/{acc_clean}/index.json", timeout=10)
                xml_name = parse_sec_filing_index_for_infotable(idx_json) if idx_json else None
                latest_xml = _http_get(f"https://www.sec.gov/Archives/edgar/data/{numeric_cik}/{acc_clean}/{xml_name}", timeout=12) if xml_name else None

                prev_xml = None
                if len(filings) > 1:
                    p_acc = filings[1]["accession_number"].replace("-", "")
                    p_idx = _http_get(f"https://www.sec.gov/Archives/edgar/data/{numeric_cik}/{p_acc}/index.json", timeout=10)
                    p_xml_name = parse_sec_filing_index_for_infotable(p_idx) if p_idx else None
                    if p_xml_name:
                        prev_xml = _http_get(f"https://www.sec.gov/Archives/edgar/data/{numeric_cik}/{p_acc}/{p_xml_name}", timeout=12)

                if latest_xml:
                    built = build_live_portfolio_from_13f_xml(base, latest_meta, latest_xml, prev_xml)
                    if built:
                        result = built

        # Hydrate live Yahoo Finance quotes in parallel for top holdings
        def hydrate_holding(h: Dict[str, Any]) -> Dict[str, Any]:
            q = self.fetch_quote(h["symbol"])
            return {**h, "live_price": q["price"], "live_change_rate": q["change_rate"]}

        with ThreadPoolExecutor(max_workers=4) as pool:
            result["holdings"] = list(pool.map(hydrate_holding, result["holdings"]))

        if result.get("is_live_sec_filing"):
            self._sec_cache[base["id"]] = (now, result)
        return result
