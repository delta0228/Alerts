package com.example

import com.example.factcheck.ClaimType
import com.example.factcheck.ClaimVerificationEngine
import com.example.factcheck.DeterministicClaimExtractor
import com.example.factcheck.EvidenceDocument
import com.example.factcheck.EvidenceOrigin
import com.example.factcheck.FactCheckJsonCodec
import com.example.factcheck.FactCheckPipeline
import com.example.factcheck.FactCheckSampleCatalog
import com.example.factcheck.GuardrailFlag
import com.example.factcheck.InMemoryEvidenceProvider
import com.example.factcheck.LiveOfficialEvidenceProvider
import com.example.factcheck.MarketDataBasis
import com.example.factcheck.SourceTier
import com.example.factcheck.SourceWhitelistRegistry
import com.example.factcheck.UnverifiedAuditLogger
import com.example.factcheck.VerificationStatus
import com.example.factcheck.WhitelistedEvidenceRetriever
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FactCheckPipelineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun whitelistLoadsFromSourcesJsonAndEnforcesTieringAndExclusions() {
        val registry = SourceWhitelistRegistry.loadDefault()

        // Tier 1 official primary institutions (including subdomains)
        assertEquals(SourceTier.TIER_1, registry.classifyUrl("https://www.federalreserve.gov/newsevents/pressreleases/monetary20251210a.htm").tier)
        assertEquals(SourceTier.TIER_1, registry.classifyUrl("https://markets.newyorkfed.org/markets/domestic-market-operations").tier)
        assertEquals(SourceTier.TIER_1, registry.classifyUrl("https://home.treasury.gov/news/press-releases").tier)
        assertEquals(SourceTier.TIER_1, registry.classifyUrl("https://www.sec.gov/edgar/browse/?CIK=0001649339").tier)
        assertEquals(SourceTier.TIER_1, registry.classifyUrl("https://cdn.cboe.com/api/global/us_indices/daily_prices/VIX_History.csv").tier)
        assertEquals(SourceTier.TIER_1, registry.classifyUrl("https://www.boj.or.jp/en/mopo/mpmdeci/index.htm").tier)
        assertEquals(SourceTier.TIER_1, registry.classifyUrl("https://fred.stlouisfed.org/series/VIXCLS").tier)

        // Tier 2 major wire agencies
        assertEquals(SourceTier.TIER_2, registry.classifyUrl("https://www.reuters.com/markets/us/fed-decision-2025").tier)
        assertEquals(SourceTier.TIER_2, registry.classifyUrl("https://apnews.com/article/fed-rate-decision").tier)
        assertEquals(SourceTier.TIER_2, registry.classifyUrl("https://www.bloomberg.com/news/articles/2025-12-10/fed").tier)
        assertEquals(2, registry.tier2MinDistinctSources)

        // Excluded sources: blogs, YouTube, anonymous communities, counterpart state media
        val excludedUrls = listOf(
            "https://macroblog.substack.com/p/fomc-commentary",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://www.reddit.com/r/wallstreetbets/comments/abc123",
            "https://english.news.cn/20251218/tariff-deal.htm",
            "https://www.globaltimes.cn/page/202512/12345.shtml",
            "https://blog.naver.com/trader123/22334455"
        )
        excludedUrls.forEach { url ->
            val result = registry.classifyUrl(url)
            assertFalse("Expected excluded URL to be rejected: $url", result.isWhitelisted)
            assertEquals(SourceTier.NONE, result.tier)
        }
        assertTrue(registry.classifyUrl("https://english.news.cn/20251218/tariff-deal.htm").isStateMedia)
    }

    @Test
    fun endToEndMixedSampleInputVerifiesClassifiesFormatsAndLogsExcludedArtifacts() = runTest {
        val registry = SourceWhitelistRegistry.loadDefault()
        val sampleInput = """
            12월 FOMC에서 연준이 기준금리를 3.50%~3.75%로 25bp 인하했고 점도표 중간값은 2026년 1회 인하를 시사했다.
            뉴욕 연은이 2025년 12월 12일부터 월 400억 달러 규모의 단기국채 매입(RMP)을 개시했다.
            장중 VIX는 18.20 수준을 기록했다.
            신화통신 보도에 따르면 미·중 정상이 관세 전면 철폐에 합의했다고 전했다.
            연말 산타 랠리로 S&P 500이 역대급 급등을 이어갈 전망이다.
        """.trimIndent()

        val officialEvidence = listOf(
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
                title = "Cboe VIX Daily Close",
                excerpt = "Cboe VIX official close on 2025-12-18 (16:15 EST): 15.87",
                publishedDate = "2025-12-18 16:15 EST",
                entity = "Cboe VIX",
                metricOrValue = "15.87",
                marketDataBasis = MarketDataBasis.CLOSE,
                timezone = "EST",
                isOfficialPartyConfirmation = true,
                keywords = listOf("vix", "cboe", "close")
            ),
            // Excluded sources injected intentionally to prove Stage 2 drops them completely:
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

        val logDir = tempFolder.newFolder("factcheck_logs")
        val pipeline = FactCheckPipeline(
            whitelist = registry,
            claimExtractor = DeterministicClaimExtractor(registry),
            evidenceRetriever = WhitelistedEvidenceRetriever(
                whitelist = registry,
                providers = listOf(InMemoryEvidenceProvider(officialEvidence))
            ),
            verificationEngine = ClaimVerificationEngine(registry),
            auditLogger = UnverifiedAuditLogger(logDir),
            clockIsoProvider = { "2025-12-19T00:00:00Z" }
        )

        val execution = pipeline.run(sampleInput)
        val alert = execution.alert

        // 1. Check status breakdown: 2 VERIFIED (FOMC, NY Fed RMP), 1 DISCREPANCY (VIX), 2 UNVERIFIED_OR_OPINION (Xinhua diplomacy, Santa rally forecast)
        assertEquals(5, alert.report.results.size)
        assertEquals(2, alert.verifiedItems.size)
        assertEquals(1, alert.discrepancyItems.size)
        assertEquals(2, alert.excludedItems.size)

        val fomcResult = alert.report.results[0]
        assertEquals("policy", fomcResult.claimType)
        assertEquals("VERIFIED", fomcResult.status)
        assertEquals("TIER_1", fomcResult.evidenceTier)
        assertEquals("https://www.federalreserve.gov/newsevents/pressreleases/monetary20251210a.htm", fomcResult.evidenceUrl)
        assertNotNull(fomcResult.evidenceExcerpt)
        assertNull(fomcResult.discrepancyNote)

        val rmpResult = alert.report.results[1]
        assertEquals("policy", rmpResult.claimType)
        assertEquals("VERIFIED", rmpResult.status)
        assertEquals("TIER_1", rmpResult.evidenceTier)
        assertEquals("https://www.newyorkfed.org/markets/opolicy/operating_policy_251210", rmpResult.evidenceUrl)
        assertNull(rmpResult.discrepancyNote)

        val vixResult = alert.report.results[2]
        assertEquals("market_data", vixResult.claimType)
        assertEquals("DISCREPANCY", vixResult.status)
        assertEquals("TIER_1", vixResult.evidenceTier)
        assertEquals("https://cdn.cboe.com/api/global/us_indices/daily_prices/VIX_History.csv", vixResult.evidenceUrl)
        assertNotNull(vixResult.discrepancyNote)
        assertTrue(vixResult.discrepancyNote!!.contains("종가 기준"))
        assertTrue(vixResult.discrepancyNote!!.contains("EST"))
        assertTrue(vixResult.discrepancyNote!!.contains("15.87"))

        val diplomacyResult = alert.report.results[3]
        assertEquals("fact", diplomacyResult.claimType)
        assertEquals("UNVERIFIED_OR_OPINION", diplomacyResult.status)
        assertEquals("NONE", diplomacyResult.evidenceTier)
        assertNull(diplomacyResult.evidenceUrl)
        assertNull(diplomacyResult.evidenceExcerpt)
        assertTrue(diplomacyResult.discrepancyNote!!.contains("관영매체"))

        val rallyResult = alert.report.results[4]
        assertEquals("forecast", rallyResult.claimType)
        assertEquals("UNVERIFIED_OR_OPINION", rallyResult.status)
        assertEquals("NONE", rallyResult.evidenceTier)
        assertNull(rallyResult.evidenceUrl)
        assertNull(rallyResult.evidenceExcerpt)

        // 2. Check Stage 4 Main Alert contains ONLY VERIFIED claims + URL + reference date
        assertTrue(alert.shouldDispatchMainAlert)
        assertTrue(alert.mainAlertBody.contains("federalreserve.gov"))
        assertTrue(alert.mainAlertBody.contains("newyorkfed.org"))
        assertTrue(alert.mainAlertBody.contains("2025-12-10"))
        assertTrue(alert.mainAlertBody.contains("2025-12-12"))
        assertFalse("VIX discrepancy must not be in main verified alert", alert.mainAlertBody.contains("18.20"))
        assertFalse("Unverified diplomacy must not be in main verified alert", alert.mainAlertBody.contains("신화통신"))
        assertFalse("Forecast must not be in main verified alert", alert.mainAlertBody.contains("산타 랠리"))

        // 3. Check Stage 4 Collapsible Discrepancy Section has 1-line 원문 대비 차이점
        assertNotNull(alert.discrepancySection)
        assertTrue(alert.discrepancySection!!.contains("<details>"))
        assertTrue(alert.discrepancySection!!.contains("원문 대비 차이점:"))
        assertTrue(alert.discrepancySection!!.contains("15.87"))

        // 4. Check Stage 4 Excluded Audit Log Artifact written separately
        assertNotNull(execution.savedArtifacts)
        assertNotNull(execution.savedArtifacts!!.excludedLogFile)
        assertTrue(execution.savedArtifacts!!.excludedLogFile!!.exists())
        val excludedLogJson = execution.savedArtifacts!!.excludedLogFile!!.readText(Charsets.UTF_8)
        val parsedExcluded = FactCheckJsonCodec.fromJson(excludedLogJson)
        assertNotNull(parsedExcluded)
        assertEquals(2, parsedExcluded!!.results.size)
        assertTrue(parsedExcluded.results.all { it.status == "UNVERIFIED_OR_OPINION" })

        // 5. Check strict Section 5 JSON output schema serialization (including explicit nulls)
        assertTrue(alert.reportJson.contains("\"source_input\""))
        assertTrue(alert.reportJson.contains("\"checked_at\": \"2025-12-19T00:00:00Z\""))
        assertTrue(alert.reportJson.contains("\"claim_text\""))
        assertTrue(alert.reportJson.contains("\"claim_type\": \"policy\""))
        assertTrue(alert.reportJson.contains("\"evidence_url\": null"))
        assertTrue(alert.reportJson.contains("\"discrepancy_note\": null"))
    }

    @Test
    fun tier2RequiresCrossCheckFromMultipleDistinctWireAgencies() = runTest {
        val registry = SourceWhitelistRegistry.loadDefault()
        val input = "일본은행(BOJ)이 2025년 12월 기준금리를 0.50%로 유지했다."

        val reutersOnly = listOf(
            EvidenceDocument(
                url = "https://www.reuters.com/markets/asia/boj-holds-rate-2025-12-19/",
                sourceName = "Reuters",
                title = "BOJ keeps interest rate steady at 0.50%",
                excerpt = "The Bank of Japan kept its short-term policy rate unchanged at 0.50% in December 2025.",
                publishedDate = "2025-12-19",
                entity = "Bank of Japan",
                metricOrValue = "0.50%",
                keywords = listOf("boj", "일본은행", "0.50%")
            )
        )
        val apCorroboration = EvidenceDocument(
            url = "https://apnews.com/article/bank-of-japan-rate-hold-dec-2025",
            sourceName = "Associated Press (AP News)",
            title = "Bank of Japan holds benchmark rate at 0.50%",
            excerpt = "Japan's central bank held its benchmark interest rate at 0.50% on Dec. 19, 2025.",
            publishedDate = "2025-12-19",
            entity = "Bank of Japan",
            metricOrValue = "0.50%",
            keywords = listOf("boj", "bank of japan", "0.50%")
        )

        // Single Tier 2 -> UNVERIFIED_OR_OPINION (cannot verify without cross-check)
        val singlePipeline = FactCheckPipeline(
            whitelist = registry,
            claimExtractor = DeterministicClaimExtractor(registry),
            evidenceRetriever = WhitelistedEvidenceRetriever(registry, listOf(InMemoryEvidenceProvider(reutersOnly))),
            verificationEngine = ClaimVerificationEngine(registry)
        )
        val singleRun = singlePipeline.run(input)
        assertEquals(VerificationStatus.UNVERIFIED_OR_OPINION, singleRun.alert.excludedItems.single().statusEnum)
        assertFalse(singleRun.alert.shouldDispatchMainAlert)

        // Two distinct Tier 2 agencies (Reuters + AP News) -> VERIFIED (TIER_2)
        val crossCheckedPipeline = FactCheckPipeline(
            whitelist = registry,
            claimExtractor = DeterministicClaimExtractor(registry),
            evidenceRetriever = WhitelistedEvidenceRetriever(
                registry,
                listOf(InMemoryEvidenceProvider(reutersOnly + apCorroboration))
            ),
            verificationEngine = ClaimVerificationEngine(registry)
        )
        val verifiedRun = crossCheckedPipeline.run(input)
        assertEquals(1, verifiedRun.alert.verifiedItems.size)
        val verified = verifiedRun.alert.verifiedItems.single()
        assertEquals("VERIFIED", verified.result.status)
        assertEquals("TIER_2", verified.result.evidenceTier)
        assertEquals(2, verified.corroboratingUrls.size)
        assertTrue(verifiedRun.alert.shouldDispatchMainAlert)
    }

    @Test
    fun guardrailsEnforceLawVsPrincipleAndPartialPositionNonOvergeneralization() = runTest {
        val registry = SourceWhitelistRegistry.loadDefault()
        val input = """
            미 의회가 AI 규제 정책 원칙 결의안을 확정 법률로 법제화 완료했다.
            특정 헤지펀드가 반도체 종목 일부 숏 포지션을 청산하면서 전체 전략을 강세장으로 전면 전환했다.
        """.trimIndent()

        val docs = listOf(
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
            )
        )

        val pipeline = FactCheckPipeline(
            whitelist = registry,
            claimExtractor = DeterministicClaimExtractor(registry),
            evidenceRetriever = WhitelistedEvidenceRetriever(registry, listOf(InMemoryEvidenceProvider(docs))),
            verificationEngine = ClaimVerificationEngine(registry)
        )

        val run = pipeline.run(input)
        assertEquals(2, run.alert.report.results.size)

        // Guardrail 1: Pre-legislation resolution overstated as enacted law -> UNVERIFIED_OR_OPINION
        val lawItem = run.alert.excludedItems.single()
        assertEquals(VerificationStatus.UNVERIFIED_OR_OPINION, lawItem.statusEnum)
        assertTrue(lawItem.triggeredGuardrails.contains(GuardrailFlag.POLICY_PRINCIPLE_NOT_LAW))
        assertTrue(lawItem.result.discrepancyNote!!.contains("확정 법률 아님"))

        // Guardrail 4: Partial short liquidation extrapolated to entire strategy -> DISCREPANCY (not VERIFIED)
        val posItem = run.alert.discrepancyItems.single()
        assertEquals(VerificationStatus.DISCREPANCY, posItem.statusEnum)
        assertTrue(posItem.triggeredGuardrails.contains(GuardrailFlag.PARTIAL_POSITION_OVERGENERALIZATION))
        assertTrue(posItem.result.discrepancyNote!!.contains("일부 포지션"))
        assertTrue(posItem.result.discrepancyNote!!.contains("단정 불가"))

        // Neither should enter the verified-only main alert
        assertFalse(run.alert.shouldDispatchMainAlert)
    }

    @Test
    fun marketDataVerifiedIncludesCloseBasisAndTimezoneMetadata() = runTest {
        val registry = SourceWhitelistRegistry.loadDefault()
        val input = "2025년 12월 18일 Cboe VIX 종가는 15.87(EST 기준)이었다."

        val cboeClose = listOf(
            EvidenceDocument(
                url = "https://cdn.cboe.com/api/global/us_indices/daily_prices/VIX_History.csv",
                sourceName = "Cboe Global Markets",
                title = "Cboe VIX Daily Close",
                excerpt = "Cboe VIX official close on 2025-12-18 (16:15 EST): 15.87",
                publishedDate = "2025-12-18 16:15 EST",
                entity = "Cboe VIX",
                metricOrValue = "15.87",
                marketDataBasis = MarketDataBasis.CLOSE,
                timezone = "EST",
                isOfficialPartyConfirmation = true,
                keywords = listOf("vix", "cboe", "close")
            )
        )

        val pipeline = FactCheckPipeline(
            whitelist = registry,
            claimExtractor = DeterministicClaimExtractor(registry),
            evidenceRetriever = WhitelistedEvidenceRetriever(registry, listOf(InMemoryEvidenceProvider(cboeClose))),
            verificationEngine = ClaimVerificationEngine(registry)
        )
        val run = pipeline.run(input)
        assertEquals(1, run.alert.verifiedItems.size)
        val verified = run.alert.verifiedItems.single()
        assertEquals(ClaimType.MARKET_DATA.wireValue, verified.result.claimType)
        assertEquals("VERIFIED", verified.result.status)
        assertNotNull(verified.marketDataBasisNote)
        assertTrue(verified.marketDataBasisNote!!.contains("종가 기준"))
        assertTrue(verified.marketDataBasisNote!!.contains("EST"))
        assertTrue(run.alert.mainAlertBody.contains("종가 기준"))
        assertTrue(run.alert.mainAlertBody.contains("EST"))
    }

    @Test
    fun officialPartyConfirmationDistinguishesWhiteHouseReleaseFromStateMediaOnly() = runTest {
        val registry = SourceWhitelistRegistry.loadDefault()
        val input = "백악관이 2025년 12월 18일 공식 발표를 통해 관세 유예 합의를 확인했다."

        val whiteHouseDoc = listOf(
            EvidenceDocument(
                url = "https://www.whitehouse.gov/briefing-room/statements-releases/2025/12/18/tariff-pause/",
                sourceName = "The White House",
                title = "Statement on Tariff Pause Agreement",
                excerpt = "The White House officially confirmed the tariff pause agreement on December 18, 2025.",
                publishedDate = "2025-12-18",
                entity = "White House / Diplomatic Statement",
                isOfficialPartyConfirmation = true,
                keywords = listOf("white house", "백악관", "tariff", "관세", "합의")
            )
        )

        val pipeline = FactCheckPipeline(
            whitelist = registry,
            claimExtractor = DeterministicClaimExtractor(registry),
            evidenceRetriever = WhitelistedEvidenceRetriever(registry, listOf(InMemoryEvidenceProvider(whiteHouseDoc))),
            verificationEngine = ClaimVerificationEngine(registry)
        )
        val run = pipeline.run(input)
        assertEquals(1, run.alert.verifiedItems.size)
        assertEquals("TIER_1", run.alert.verifiedItems.single().result.evidenceTier)
        assertTrue(run.alert.shouldDispatchMainAlert)
    }

    @Test
    fun geminiHubBuiltInPresetsRunCleanlyEndToEnd() = runTest {
        val registry = SourceWhitelistRegistry.loadDefault()
        assertEquals(4, FactCheckSampleCatalog.presets.size)

        for (preset in FactCheckSampleCatalog.presets) {
            val docs = FactCheckSampleCatalog.buildReferenceDocuments(
                includeTier2CrossCheck = preset.defaultTier2CrossCheck,
                includeWhiteHouseConfirmation = preset.defaultWhiteHouseConfirm
            )
            val pipeline = FactCheckPipeline(
                whitelist = registry,
                claimExtractor = DeterministicClaimExtractor(registry),
                evidenceRetriever = WhitelistedEvidenceRetriever(registry, listOf(InMemoryEvidenceProvider(docs))),
                verificationEngine = ClaimVerificationEngine(registry)
            )
            val run = pipeline.run(preset.inputText)
            assertTrue("Preset ${preset.id} should extract at least 2 claims", run.alert.report.results.size >= 2)
            assertTrue("Preset ${preset.id} should produce at least 1 VERIFIED item", run.alert.verifiedItems.isNotEmpty())
        }
    }

    @Test
    fun compoundSentenceSplitsMixedFactAndForecastIntoDistinctAtomicClaims() = runTest {
        val registry = SourceWhitelistRegistry.loadDefault()
        val compound = "연준이 12월 FOMC에서 기준금리를 3.50%~3.75%로 25bp 인하했고, 이에 따라 연말 산타 랠리가 본격화될 전망이다."
        val docs = FactCheckSampleCatalog.buildReferenceDocuments()
        val pipeline = FactCheckPipeline(
            whitelist = registry,
            claimExtractor = DeterministicClaimExtractor(registry),
            evidenceRetriever = WhitelistedEvidenceRetriever(registry, listOf(InMemoryEvidenceProvider(docs))),
            verificationEngine = ClaimVerificationEngine(registry)
        )
        val run = pipeline.run(compound)
        assertEquals(2, run.alert.report.results.size)
        assertEquals("policy", run.alert.report.results[0].claimType)
        assertEquals("VERIFIED", run.alert.report.results[0].status)
        assertEquals("forecast", run.alert.report.results[1].claimType)
        assertEquals("UNVERIFIED_OR_OPINION", run.alert.report.results[1].status)
    }

    @Test
    fun liveOfficialParsersHandleFredCsvSecEdgarAtomAndTier2ScopedRss() {
        val registry = SourceWhitelistRegistry.loadDefault()
        val liveProvider = LiveOfficialEvidenceProvider()

        val fredCsv = """
            observation_date,DFEDTARU
            2025-12-09,4.00
            2025-12-10,3.75
        """.trimIndent()
        val fredDoc = liveProvider.parseFredCsvLatest(fredCsv, "DFEDTARU", "FRED Target Upper", "FOMC / Federal Reserve")
        assertNotNull(fredDoc)
        assertEquals(EvidenceOrigin.LIVE, fredDoc!!.origin)
        assertEquals("3.75%", fredDoc.metricOrValue)
        assertEquals("https://fred.stlouisfed.org/series/DFEDTARU", fredDoc.url)

        val secAtom = """
            <?xml version="1.0" encoding="ISO-8859-1"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <title>13F-HR - SCION ASSET MANAGEMENT, LLC (0001649339)</title>
                <link rel="alternate" type="text/html" href="https://www.sec.gov/Archives/edgar/data/1649339/000164933925000012/index.htm"/>
                <summary type="html">Form 13F-HR quarterly holdings filing</summary>
                <updated>2025-12-16T16:05:00-05:00</updated>
              </entry>
            </feed>
        """.trimIndent()
        val secDocs = liveProvider.parseAtomItems(secAtom, "SEC EDGAR", "Institutional Position / Strategy")
        assertEquals(1, secDocs.size)
        assertEquals(EvidenceOrigin.LIVE, secDocs[0].origin)
        assertEquals(false, secDocs[0].coversFullPortfolioStrategy)
        assertTrue(registry.isWhitelisted(secDocs[0].url))

        val tier2Rss = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"><channel>
              <item>
                <title>BOJ holds rate at 0.50% - Reuters</title>
                <pubDate>Fri, 19 Dec 2025 04:00:00 GMT</pubDate>
                <source url="https://www.reuters.com">Reuters</source>
              </item>
              <item>
                <title>Random blog claims BOJ shock - MacroBlog</title>
                <pubDate>Fri, 19 Dec 2025 04:10:00 GMT</pubDate>
                <source url="https://macroblog.substack.com">MacroBlog</source>
              </item>
            </channel></rss>
        """.trimIndent()
        val wireDocs = liveProvider.parseTier2ScopedRssItems(tier2Rss, "Bank of Japan", registry)
        assertEquals(1, wireDocs.size)
        assertEquals("Reuters", wireDocs[0].sourceName)
        assertEquals(EvidenceOrigin.LIVE, wireDocs[0].origin)
    }

    @Test
    fun classifyUrlOrPublisherIdentifiesTierBadgesForNewsSummaryCard() {
        val registry = SourceWhitelistRegistry.loadDefault()
        assertEquals(SourceTier.TIER_1, registry.classifyUrlOrPublisher("https://news.google.com/rss/1", "Federal Reserve").tier)
        assertEquals(SourceTier.TIER_2, registry.classifyUrlOrPublisher("https://news.google.com/rss/2", "Reuters").tier)
        assertEquals(SourceTier.TIER_2, registry.classifyUrlOrPublisher("https://news.google.com/rss/3", "Bloomberg").tier)
        assertTrue(registry.classifyUrlOrPublisher("https://news.google.com/rss/4", "신화통신").isStateMedia)
        assertFalse(registry.classifyUrlOrPublisher("https://news.google.com/rss/5", "YouTube").isWhitelisted)
    }

    @Test
    fun unverifiedAuditLoggerPrunesOldArtifactsBeyondRetentionLimit() = runTest {
        val registry = SourceWhitelistRegistry.loadDefault()
        val logDir = tempFolder.newFolder("retention_logs")
        val logger = UnverifiedAuditLogger(logDir, maxRetainedRuns = 2)
        val pipeline = FactCheckPipeline(
            whitelist = registry,
            claimExtractor = DeterministicClaimExtractor(registry),
            evidenceRetriever = WhitelistedEvidenceRetriever(registry, emptyList()),
            verificationEngine = ClaimVerificationEngine(registry),
            auditLogger = logger
        )
        repeat(4) { i ->
            Thread.sleep(5)
            pipeline.run("연말 산타 랠리 전망 테스트 #$i.")
        }
        val reportFiles = logDir.listFiles { _, name -> name.startsWith("factcheck-report-") }.orEmpty()
        val excludedFiles = logDir.listFiles { _, name -> name.startsWith("excluded-unverified-") }.orEmpty()
        assertEquals(2, reportFiles.size)
        assertEquals(2, excludedFiles.size)
    }
}
