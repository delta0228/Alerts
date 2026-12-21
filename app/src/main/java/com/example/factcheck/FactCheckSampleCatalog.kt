package com.example.factcheck

data class FactCheckPreset(
    val id: String,
    val label: String,
    val inputText: String,
    val defaultTier2CrossCheck: Boolean = false,
    val defaultWhiteHouseConfirm: Boolean = false
)

/**
 * Built-in presets and curated official reference documents so users can immediately
 * test all 4 stages and 4 guardrails inside the STOCKY Gemini Hub on-device.
 */
object FactCheckSampleCatalog {

    val presets: List<FactCheckPreset> = listOf(
        FactCheckPreset(
            id = "mixed",
            label = "혼합 샘플 (5건)",
            inputText = """
                12월 FOMC에서 연준이 기준금리를 3.50%~3.75%로 25bp 인하했고 점도표 중간값은 2026년 1회 인하를 시사했다.
                뉴욕 연은이 2025년 12월 12일부터 월 400억 달러 규모의 단기국채 매입(RMP)을 개시했다.
                장중 VIX는 18.20 수준을 기록했다.
                신화통신 보도에 따르면 미·중 정상이 관세 전면 철폐에 합의했다고 전했다.
                연말 산타 랠리로 S&P 500이 역대급 급등을 이어갈 전망이다.
            """.trimIndent(),
            defaultTier2CrossCheck = false,
            defaultWhiteHouseConfirm = false
        ),
        FactCheckPreset(
            id = "guardrails",
            label = "법률·포지션 가드레일",
            inputText = """
                미 의회가 AI 규제 정책 원칙 결의안을 확정 법률로 법제화 완료했다.
                특정 헤지펀드가 반도체 종목 일부 숏 포지션을 청산하면서 전체 전략을 강세장으로 전면 전환했다.
                2025년 12월 18일 Cboe VIX 종가는 15.87(EST 기준)이었다.
            """.trimIndent(),
            defaultTier2CrossCheck = false,
            defaultWhiteHouseConfirm = false
        ),
        FactCheckPreset(
            id = "tier2_boj",
            label = "Tier 2 교차확인 (BOJ)",
            inputText = """
                일본은행(BOJ)이 2025년 12월 기준금리를 0.50%로 유지했다.
                유튜브 해설에 따르면 엔화가 연말까지 급반등할 전망이다.
            """.trimIndent(),
            defaultTier2CrossCheck = true,
            defaultWhiteHouseConfirm = false
        ),
        FactCheckPreset(
            id = "compound_clause",
            label = "복합 문장 절 분리",
            inputText = "연준이 12월 FOMC에서 기준금리를 3.50%~3.75%로 25bp 인하했고, 이에 따라 연말 산타 랠리가 본격화될 전망이다.",
            defaultTier2CrossCheck = false,
            defaultWhiteHouseConfirm = false
        )
    )

    fun buildReferenceDocuments(
        includeTier2CrossCheck: Boolean = false,
        includeWhiteHouseConfirmation: Boolean = false
    ): List<EvidenceDocument> {
        val docs = mutableListOf(
            EvidenceDocument(
                url = "https://www.federalreserve.gov/newsevents/pressreleases/monetary20251210a.htm",
                sourceName = "Board of Governors of the Federal Reserve System",
                title = "Federal Reserve issues FOMC statement",
                excerpt = "The Committee decided to lower the target range for the federal funds rate by 25 bps to 3.50%-3.75%; median SEP dot plot projects 1 cut in 2026.",
                publishedDate = "2025-12-10",
                entity = "FOMC / Federal Reserve",
                metricOrValue = "3.50%-3.75%, 25bp, 1 cut",
                isOfficialPartyConfirmation = true,
                keywords = listOf("fomc", "federal reserve", "dot plot", "금리", "점도표")
            ),
            EvidenceDocument(
                url = "https://www.newyorkfed.org/markets/opolicy/operating_policy_251210",
                sourceName = "Federal Reserve Bank of New York",
                title = "Statement Regarding Reserve Management Purchases (RMP)",
                excerpt = "Beginning December 12, 2025, the Desk will conduct Reserve Management Purchases (RMP) of Treasury bills at an initial pace of $40 billion per month.",
                publishedDate = "2025-12-12",
                entity = "Federal Reserve Bank of New York",
                metricOrValue = "$40 billion",
                isOfficialPartyConfirmation = true,
                keywords = listOf("rmp", "new york fed", "treasury bills", "단기국채")
            ),
            EvidenceDocument(
                url = "https://cdn.cboe.com/api/global/us_indices/daily_prices/VIX_History.csv",
                sourceName = "Cboe Global Markets",
                title = "Cboe VIX Historical Daily Close",
                excerpt = "Cboe VIX official close on 2025-12-18 (16:15 EST): 15.87",
                publishedDate = "2025-12-18 16:15 EST",
                entity = "Cboe VIX",
                metricOrValue = "15.87",
                marketDataBasis = MarketDataBasis.CLOSE,
                timezone = "EST",
                isOfficialPartyConfirmation = true,
                keywords = listOf("vix", "cboe", "close", "종가")
            ),
            EvidenceDocument(
                url = "https://www.congress.gov/bill/119th-congress/senate-resolution/42",
                sourceName = "U.S. Congress",
                title = "Senate Non-Binding Policy Principle Resolution on AI",
                excerpt = "A non-binding policy principle resolution outlining AI oversight guidelines; not enacted into law.",
                publishedDate = "2025-12-15",
                entity = "Policy / Legislation",
                isEnactedLaw = false,
                isOfficialPartyConfirmation = true,
                keywords = listOf("policy", "resolution", "ai", "결의안", "정책 원칙")
            ),
            EvidenceDocument(
                url = "https://www.sec.gov/Archives/edgar/data/0001649339/13f-q4.xml",
                sourceName = "SEC EDGAR",
                title = "Form 13F Quarterly Holdings Report",
                excerpt = "Filing reflects closure of a single semiconductor short position while maintaining short exposure in other sectors.",
                publishedDate = "2025-12-16",
                entity = "Institutional Position / Strategy",
                isOfficialPartyConfirmation = true,
                coversFullPortfolioStrategy = false,
                keywords = listOf("13f", "short", "position", "청산", "숏", "포지션")
            ),
            EvidenceDocument(
                url = "https://www.reuters.com/markets/asia/boj-holds-rate-2025-12-19/",
                sourceName = "Reuters",
                title = "BOJ keeps interest rate steady at 0.50%",
                excerpt = "The Bank of Japan kept its short-term policy rate unchanged at 0.50% in December 2025.",
                publishedDate = "2025-12-19",
                entity = "Bank of Japan",
                metricOrValue = "0.50%",
                keywords = listOf("boj", "일본은행", "0.50%")
            ),
            // Excluded sources intentionally present so the whitelist actively blocks them:
            EvidenceDocument(
                url = "https://english.news.cn/20251218/us-china-tariff.htm",
                sourceName = "Xinhua News Agency",
                title = "China-US leaders reach sweeping tariff consensus",
                excerpt = "Xinhua reports leaders agreed to abolish all tariffs.",
                publishedDate = "2025-12-18",
                entity = "White House / Diplomatic Statement",
                isOfficialPartyConfirmation = false,
                keywords = listOf("tariff", "관세", "정상")
            ),
            EvidenceDocument(
                url = "https://www.youtube.com/watch?v=santarally2025",
                sourceName = "Market Commentary YouTube",
                title = "Santa Rally guaranteed!",
                excerpt = "S&P 500 will surge into year-end!",
                publishedDate = "2025-12-18",
                entity = "Equity Market Index",
                keywords = listOf("s&p", "rally", "연말")
            )
        )

        if (includeTier2CrossCheck) {
            docs.add(
                EvidenceDocument(
                    url = "https://apnews.com/article/bank-of-japan-rate-hold-dec-2025",
                    sourceName = "Associated Press (AP News)",
                    title = "Bank of Japan holds benchmark rate at 0.50%",
                    excerpt = "Japan's central bank held its benchmark interest rate at 0.50% on Dec. 19, 2025.",
                    publishedDate = "2025-12-19",
                    entity = "Bank of Japan",
                    metricOrValue = "0.50%",
                    keywords = listOf("boj", "bank of japan", "0.50%")
                )
            )
        }

        if (includeWhiteHouseConfirmation) {
            docs.add(
                EvidenceDocument(
                    url = "https://www.whitehouse.gov/briefing-room/statements-releases/2025/12/18/tariff-pause/",
                    sourceName = "The White House",
                    title = "Statement on Tariff Pause Agreement",
                    excerpt = "The White House officially confirmed the tariff pause agreement on December 18, 2025.",
                    publishedDate = "2025-12-18",
                    entity = "White House / Diplomatic Statement",
                    isOfficialPartyConfirmation = true,
                    keywords = listOf("white house", "백악관", "tariff", "관세", "합의", "정상")
                )
            )
        }

        return docs
    }
}
