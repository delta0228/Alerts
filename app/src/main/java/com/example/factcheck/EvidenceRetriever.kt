package com.example.factcheck

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Pluggable Stage 2 evidence provider interface.
 */
interface EvidenceProvider {
    suspend fun search(claim: ExtractedClaim, whitelist: SourceWhitelistRegistry): List<EvidenceDocument>
}

data class MatchedEvidence(
    val document: EvidenceDocument,
    val classification: SourceClassification,
    val entityMatches: Boolean,
    val dateMatches: Boolean,
    val metricMatches: Boolean,
    val metricMismatchDetail: String?,
    val dateMismatchDetail: String?,
    val relevanceScore: Int
)

/**
 * In-memory deterministic evidence provider for curated official bulletins,
 * cached releases, and reproducible unit tests.
 */
class InMemoryEvidenceProvider(
    private val documents: List<EvidenceDocument>
) : EvidenceProvider {
    override suspend fun search(claim: ExtractedClaim, whitelist: SourceWhitelistRegistry): List<EvidenceDocument> {
        return documents
    }
}

/**
 * Live Tier 1 & Tier 2 official source provider:
 * - Tier 1: Federal Reserve RSS, NY Fed RSS, Cboe VIX CSV, FRED CSV (VIXCLS/DFEDTARU/CPIAUCSL/DGS10),
 *           U.S. Treasury RSS, White House & State Dept RSS, SEC EDGAR Atom (13F/8-K), BOJ RSS
 * - Tier 2: Strictly domain-filtered wire feeds (Reuters, AP News, Bloomberg) verified against SourceWhitelistRegistry
 * Every document is tagged EvidenceOrigin.LIVE and gracefully returns empty on network failure.
 */
class LiveOfficialEvidenceProvider(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build(),
    private val enableTier2WireFeeds: Boolean = true
) : EvidenceProvider {

    companion object {
        private const val OFFICIAL_USER_AGENT = "STOCKY-FactCheck/1.0.8 (contact@stocky.local)"
    }

    override suspend fun search(claim: ExtractedClaim, whitelist: SourceWhitelistRegistry): List<EvidenceDocument> =
        withContext(Dispatchers.IO) {
            val lower = "${claim.entity} ${claim.claimText}".lowercase()
            val docs = mutableListOf<EvidenceDocument>()

            // 1. Cboe VIX + FRED VIXCLS
            if (lower.contains("vix") || lower.contains("변동성")) {
                fetchCboeVixLatest()?.let { docs.add(it) }
                fetchFredLatest("VIXCLS", "FRED VIX Close (VIXCLS)", "Cboe VIX")?.let { docs.add(it) }
            }

            // 2. Federal Reserve (FOMC) + FRED Fed Funds Target Upper / Effective Rate
            if (lower.contains("fomc") || lower.contains("연준") || lower.contains("federal reserve") ||
                lower.contains("금리") || lower.contains("점도표")
            ) {
                docs.addAll(
                    fetchRssFeed(
                        feedUrl = "https://www.federalreserve.gov/feeds/press_monetary.xml",
                        sourceName = "Board of Governors of the Federal Reserve System",
                        defaultEntity = "FOMC / Federal Reserve"
                    )
                )
                fetchFredLatest("DFEDTARU", "FRED Federal Funds Target Range Upper Limit", "FOMC / Federal Reserve")
                    ?.let { docs.add(it) }
                fetchFredLatest("DFEDTARL", "FRED Federal Funds Target Range Lower Limit", "FOMC / Federal Reserve")
                    ?.let { docs.add(it) }
            }

            // 3. CPI / Inflation / 10Y Treasury Yield via FRED
            if (lower.contains("cpi") || lower.contains("물가") || lower.contains("인플레이션")) {
                fetchFredLatest("CPIAUCSL", "FRED Consumer Price Index (CPIAUCSL)", "U.S. Macro / BLS")
                    ?.let { docs.add(it) }
            }
            if (lower.contains("국채") || lower.contains("treasury") || lower.contains("재무부") || lower.contains("10년물")) {
                fetchFredLatest("DGS10", "FRED 10-Year Treasury Yield (DGS10)", "U.S. Treasury")
                    ?.let { docs.add(it) }
                docs.addAll(
                    fetchRssFeed(
                        feedUrl = "https://home.treasury.gov/system/files/136/treasury-press-releases.xml",
                        sourceName = "U.S. Department of the Treasury",
                        defaultEntity = "U.S. Treasury"
                    )
                )
            }

            // 4. NY Fed (RMP / Markets)
            if (lower.contains("뉴욕 연은") || lower.contains("뉴욕연은") || lower.contains("new york fed") ||
                lower.contains("ny fed") || lower.contains("rmp")
            ) {
                docs.addAll(
                    fetchRssFeed(
                        feedUrl = "https://www.newyorkfed.org/rss/feeds/pressreleases.xml",
                        sourceName = "Federal Reserve Bank of New York",
                        defaultEntity = "Federal Reserve Bank of New York"
                    )
                )
            }

            // 5. White House & U.S. State Department (Official Diplomatic Confirmations)
            if (lower.contains("백악관") || lower.contains("white house") || lower.contains("관세") ||
                lower.contains("외교") || lower.contains("정상") || lower.contains("국무부")
            ) {
                docs.addAll(
                    fetchRssFeed(
                        feedUrl = "https://www.whitehouse.gov/feed/",
                        sourceName = "The White House",
                        defaultEntity = "White House / Diplomatic Statement"
                    )
                )
                docs.addAll(
                    fetchRssFeed(
                        feedUrl = "https://www.state.gov/rss-feed/press-releases/feed/",
                        sourceName = "U.S. Department of State",
                        defaultEntity = "White House / Diplomatic Statement"
                    )
                )
            }

            // 6. SEC EDGAR Atom Feeds (13F & 8-K)
            if (lower.contains("sec") || lower.contains("13f") || lower.contains("8-k") ||
                lower.contains("헤지펀드") || lower.contains("포지션") || lower.contains("청산") || lower.contains("숏")
            ) {
                docs.addAll(
                    fetchSecEdgarAtom(
                        formType = if (lower.contains("8-k")) "8-K" else "13F-HR",
                        defaultEntity = "Institutional Position / Strategy"
                    )
                )
            }

            // 7. Bank of Japan (BOJ)
            if (lower.contains("boj") || lower.contains("일본은행") || lower.contains("bank of japan")) {
                docs.addAll(
                    fetchRssFeed(
                        feedUrl = "https://www.boj.or.jp/en/rss/whatsnew.xml",
                        sourceName = "Bank of Japan",
                        defaultEntity = "Bank of Japan"
                    )
                )
            }

            // 8. Tier 2 Wire Agencies (strictly filtered to reuters.com / apnews.com / bloomberg.com)
            if (enableTier2WireFeeds) {
                docs.addAll(fetchTier2WireEvidence(claim, whitelist))
            }

            docs.filter { whitelist.isWhitelisted(it.url) }
        }

    private fun fetchCboeVixLatest(): EvidenceDocument? = runCatching {
        val url = "https://cdn.cboe.com/api/global/us_indices/daily_prices/VIX_History.csv"
        val req = Request.Builder().url(url).header("User-Agent", OFFICIAL_USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val lines = resp.body?.string().orEmpty().lines().filter { it.isNotBlank() }
            if (lines.size < 2) return null
            val last = lines.last().split(",")
            if (last.size < 5) return null
            val dateRaw = last[0].trim()
            val closeVal = last[4].trim()
            EvidenceDocument(
                url = url,
                sourceName = "Cboe Global Markets",
                title = "Cboe VIX Historical Daily Close",
                excerpt = "Cboe VIX official close on $dateRaw (16:15 EST): $closeVal",
                publishedDate = "$dateRaw 16:15 EST",
                entity = "Cboe VIX",
                metricOrValue = closeVal,
                marketDataBasis = MarketDataBasis.CLOSE,
                timezone = "EST",
                isOfficialPartyConfirmation = true,
                keywords = listOf("vix", "cboe", "volatility", "close"),
                origin = EvidenceOrigin.LIVE
            )
        }
    }.getOrNull()

    private fun fetchFredLatest(seriesId: String, title: String, entity: String): EvidenceDocument? = runCatching {
        val url = "https://fred.stlouisfed.org/graph/fredgraph.csv?id=$seriesId"
        val req = Request.Builder().url(url).header("User-Agent", OFFICIAL_USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            parseFredCsvLatest(resp.body?.string().orEmpty(), seriesId, title, entity)
        }
    }.getOrNull()

    internal fun parseFredCsvLatest(csv: String, seriesId: String, title: String, entity: String): EvidenceDocument? {
        val lines = csv.lines().map { it.trim() }.filter { it.isNotBlank() && !it.endsWith(",.") }
        if (lines.size < 2) return null
        val last = lines.last().split(",")
        if (last.size < 2) return null
        val dateRaw = last[0].trim()
        val value = last[1].trim()
        val unitSuffix = if (seriesId in setOf("DFEDTARU", "DFEDTARL", "DFF", "DGS10")) "%" else ""
        return EvidenceDocument(
            url = "https://fred.stlouisfed.org/series/$seriesId",
            sourceName = "FRED (Federal Reserve Bank of St. Louis)",
            title = title,
            excerpt = "FRED $seriesId official closing value on $dateRaw (EST): $value$unitSuffix",
            publishedDate = "$dateRaw EST",
            entity = entity,
            metricOrValue = "$value$unitSuffix",
            marketDataBasis = MarketDataBasis.CLOSE,
            timezone = "EST",
            isOfficialPartyConfirmation = true,
            keywords = listOf(seriesId.lowercase(), "fred", "close", entity.lowercase()),
            origin = EvidenceOrigin.LIVE
        )
    }

    private fun fetchSecEdgarAtom(formType: String, defaultEntity: String): List<EvidenceDocument> = runCatching {
        val url = "https://www.sec.gov/cgi-bin/browse-edgar?action=getcurrent&type=$formType&count=12&output=atom"
        val req = Request.Builder().url(url).header("User-Agent", OFFICIAL_USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            parseAtomItems(resp.body?.string().orEmpty(), "SEC EDGAR", defaultEntity).take(10)
        }
    }.getOrDefault(emptyList())

    private fun fetchRssFeed(feedUrl: String, sourceName: String, defaultEntity: String): List<EvidenceDocument> =
        runCatching {
            val req = Request.Builder().url(feedUrl).header("User-Agent", OFFICIAL_USER_AGENT).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val xml = resp.body?.string().orEmpty()
                parseSimpleRssItems(xml, sourceName, defaultEntity).take(10)
            }
        }.getOrDefault(emptyList())

    private fun fetchTier2WireEvidence(
        claim: ExtractedClaim,
        whitelist: SourceWhitelistRegistry
    ): List<EvidenceDocument> = runCatching {
        val querySeed = claim.entity.replace("/", " ").trim().take(40)
        if (querySeed.isBlank()) return emptyList()
        val domains = listOf("reuters.com", "apnews.com", "bloomberg.com")
        val collected = mutableListOf<EvidenceDocument>()
        for (domain in domains) {
            val encoded = URLEncoder.encode("$querySeed site:$domain", "UTF-8")
            val rssUrl = "https://news.google.com/rss/search?q=$encoded&hl=en-US&gl=US&ceid=US:en"
            val req = Request.Builder().url(rssUrl).header("User-Agent", OFFICIAL_USER_AGENT).build()
            runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val xml = resp.body?.string().orEmpty()
                    collected.addAll(parseTier2ScopedRssItems(xml, claim.entity, whitelist).take(3))
                }
            }
        }
        collected
    }.getOrDefault(emptyList())

    internal fun parseSimpleRssItems(xml: String, sourceName: String, defaultEntity: String): List<EvidenceDocument> {
        val itemRegex = Regex("<item>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        return itemRegex.findAll(xml).mapNotNull { m ->
            val block = m.groupValues[1]
            val title = extractXmlTag(block, "title")
            val link = extractXmlTag(block, "link")
            val desc = extractXmlTag(block, "description").ifBlank { title }
            val pubDate = extractXmlTag(block, "pubDate").ifBlank { extractXmlTag(block, "dc:date") }
            if (link.isBlank() || desc.isBlank()) return@mapNotNull null
            EvidenceDocument(
                url = link,
                sourceName = sourceName,
                title = title,
                excerpt = desc.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim().take(360),
                publishedDate = pubDate.ifBlank { "unknown" },
                entity = defaultEntity,
                isOfficialPartyConfirmation = true,
                origin = EvidenceOrigin.LIVE
            )
        }.toList()
    }

    internal fun parseAtomItems(xml: String, sourceName: String, defaultEntity: String): List<EvidenceDocument> {
        val entryRegex = Regex("<entry[^>]*>(.*?)</entry>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val hrefRegex = Regex("<link[^>]*href=\"([^\"]+)\"[^>]*>", RegexOption.IGNORE_CASE)
        return entryRegex.findAll(xml).mapNotNull { m ->
            val block = m.groupValues[1]
            val title = extractXmlTag(block, "title")
            val link = hrefRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            val summary = extractXmlTag(block, "summary").ifBlank { title }
            val updated = extractXmlTag(block, "updated")
            if (link.isBlank() || summary.isBlank()) return@mapNotNull null
            EvidenceDocument(
                url = link,
                sourceName = sourceName,
                title = title,
                excerpt = summary.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim().take(360),
                publishedDate = updated.ifBlank { "unknown" },
                entity = defaultEntity,
                isOfficialPartyConfirmation = true,
                coversFullPortfolioStrategy = if (title.contains("13F", ignoreCase = true)) false else null,
                origin = EvidenceOrigin.LIVE
            )
        }.toList()
    }

    internal fun parseTier2ScopedRssItems(
        xml: String,
        defaultEntity: String,
        whitelist: SourceWhitelistRegistry
    ): List<EvidenceDocument> {
        val itemRegex = Regex("<item>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val sourceTagRegex = Regex("<source[^>]*url=\"([^\"]+)\"[^>]*>(.*?)</source>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        return itemRegex.findAll(xml).mapNotNull { m ->
            val block = m.groupValues[1]
            val title = extractXmlTag(block, "title").substringBeforeLast(" - ").trim()
            val pubDate = extractXmlTag(block, "pubDate")
            val sourceMatch = sourceTagRegex.find(block) ?: return@mapNotNull null
            val sourceUrl = sourceMatch.groupValues[1].trim()
            val sourceName = sourceMatch.groupValues[2].trim().ifBlank { "Wire Agency" }
            val cls = whitelist.classifyUrl(sourceUrl)
            if (cls.tier != SourceTier.TIER_2 || !cls.isWhitelisted) return@mapNotNull null
            if (title.isBlank()) return@mapNotNull null
            EvidenceDocument(
                url = sourceUrl,
                sourceName = cls.matchedSourceName ?: sourceName,
                title = title,
                excerpt = title,
                publishedDate = pubDate.ifBlank { "unknown" },
                entity = defaultEntity,
                isOfficialPartyConfirmation = false,
                origin = EvidenceOrigin.LIVE
            )
        }.toList()
    }

    private fun extractXmlTag(block: String, tag: String): String {
        val regex = Regex("<$tag[^>]*>(.*?)</$tag>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val raw = regex.find(block)?.groupValues?.get(1)?.trim().orEmpty()
        return raw.removePrefix("<![CDATA[").removeSuffix("]]>").trim()
    }
}

/**
 * Stage 2 retriever & matcher:
 * 1. Filters strictly through SourceWhitelistRegistry (Tier 1 -> Tier 2 only; rejects excluded/unlisted domains).
 * 2. Requires valid non-blank original URL and excerpt snippet before adopting any evidence.
 * 3. Scores and compares entity, date/period, and numeric metrics between claim and evidence.
 */
class WhitelistedEvidenceRetriever(
    private val whitelist: SourceWhitelistRegistry,
    private val providers: List<EvidenceProvider>
) {

    suspend fun retrieveAndMatch(claim: ExtractedClaim): List<MatchedEvidence> {
        val rawDocs = mutableListOf<EvidenceDocument>()
        for (provider in providers) {
            rawDocs.addAll(provider.search(claim, whitelist))
        }

        // Strict whitelist + URL + snippet gate
        val validCandidates = rawDocs.mapNotNull { doc ->
            val cleanUrl = doc.url.trim()
            val cleanExcerpt = doc.excerpt.trim()
            if (cleanUrl.isEmpty() || cleanExcerpt.isEmpty()) return@mapNotNull null
            if (!cleanUrl.startsWith("https://", ignoreCase = true) && !cleanUrl.startsWith("http://", ignoreCase = true)) {
                return@mapNotNull null
            }

            val classification = whitelist.classifyUrl(cleanUrl)
            if (!classification.isWhitelisted || classification.isExcluded || classification.tier == SourceTier.NONE) {
                return@mapNotNull null
            }

            evaluateCandidateMatch(claim, doc, classification)
        }

        // Deduplicate by URL, prioritize TIER_1 strictly before TIER_2, then highest relevance score.
        return validCandidates
            .distinctBy { it.document.url }
            .sortedWith(
                compareBy<MatchedEvidence>(
                    { if (it.classification.tier == SourceTier.TIER_1) 0 else 1 },
                    { -it.relevanceScore }
                )
            )
    }

    private fun evaluateCandidateMatch(
        claim: ExtractedClaim,
        doc: EvidenceDocument,
        classification: SourceClassification
    ): MatchedEvidence? {
        val claimCorpus = "${claim.entity} ${claim.claimText}".lowercase()
        val docCorpus = "${doc.entity.orEmpty()} ${doc.title} ${doc.excerpt} ${doc.keywords.joinToString(" ")}".lowercase()

        val entityMatches = checkEntityAlignment(claim, doc, claimCorpus, docCorpus)
        if (!entityMatches) return null

        val topicOverlap = computeTopicOverlapScore(claimCorpus, docCorpus)
        if (topicOverlap <= 0 && !strongEntityMatch(claim.entity, doc.entity)) {
            return null
        }

        val (dateMatches, dateMismatchDetail) = compareDates(claim.dateOrPeriod, doc.publishedDate, docCorpus)
        val (metricMatches, metricMismatchDetail) = compareMetrics(claim, doc)

        var score = 0
        if (classification.tier == SourceTier.TIER_1) score += 100 else score += 50
        score += topicOverlap * 10
        if (entityMatches) score += 30
        if (dateMatches) score += 20
        if (metricMatches) score += 30

        return MatchedEvidence(
            document = doc,
            classification = classification,
            entityMatches = entityMatches,
            dateMatches = dateMatches,
            metricMatches = metricMatches,
            metricMismatchDetail = metricMismatchDetail,
            dateMismatchDetail = dateMismatchDetail,
            relevanceScore = score
        )
    }

    private fun strongEntityMatch(claimEntity: String, docEntity: String?): Boolean {
        if (docEntity.isNullOrBlank()) return false
        return claimEntity.equals(docEntity, ignoreCase = true)
    }

    private fun checkEntityAlignment(
        claim: ExtractedClaim,
        doc: EvidenceDocument,
        claimCorpus: String,
        docCorpus: String
    ): Boolean {
        if (strongEntityMatch(claim.entity, doc.entity)) return true

        val entityTokenGroups = mapOf(
            "Federal Reserve Bank of New York" to listOf("new york fed", "ny fed", "뉴욕 연은", "newyorkfed", "rmp", "reserve management"),
            "FOMC / Federal Reserve" to listOf("fomc", "federal reserve", "연준", "dot plot", "점도표", "federalreserve", "fed funds"),
            "Cboe VIX" to listOf("vix", "cboe", "vixcls", "volatility index"),
            "U.S. Treasury" to listOf("treasury", "재무부", "tic", "refunding"),
            "Bank of Japan" to listOf("boj", "bank of japan", "일본은행"),
            "SEC EDGAR" to listOf("sec", "edgar", "13f", "10-k", "8-k"),
            "White House / Diplomatic Statement" to listOf("white house", "백악관", "state department", "diplom", "tariff", "관세", "정상"),
            "Institutional Position / Strategy" to listOf("13f", "short", "position", "포지션", "숏", "청산", "hedge fund", "scion", "burry"),
            "Policy / Legislation" to listOf("law", "bill", "resolution", "principle", "policy", "법률", "법안", "결의안", "정책 원칙")
        )

        val expectedTokens = entityTokenGroups[claim.entity]
        if (expectedTokens != null) {
            return expectedTokens.any { docCorpus.contains(it) }
        }

        val claimTokens = extractSignificantTokens(claim.entity.lowercase())
        return claimTokens.any { it.length >= 2 && docCorpus.contains(it) }
    }

    private fun computeTopicOverlapScore(claimCorpus: String, docCorpus: String): Int {
        val domainConcepts = listOf(
            listOf("fomc", "금리", "rate", "점도표", "dot plot", "sep"),
            listOf("rmp", "단기국채", "t-bill", "treasury bills", "reserve management", "매입", "purchase"),
            listOf("vix", "vixcls", "변동성", "volatility"),
            listOf("관세", "tariff", "정상", "summit", "합의", "agreement", "외교", "diplom"),
            listOf("결의안", "resolution", "원칙", "principle", "법률", "law", "입법", "enacted", "bill"),
            listOf("숏", "short", "청산", "liquidat", "position", "포지션", "13f", "전략", "strategy"),
            listOf("boj", "일본은행", "엔화", "yen", "yield curve")
        )

        var score = 0
        for (group in domainConcepts) {
            if (group.any { claimCorpus.contains(it) } && group.any { docCorpus.contains(it) }) {
                score += 2
            }
        }
        val tokens = extractSignificantTokens(claimCorpus)
        score += tokens.count { it.length >= 3 && docCorpus.contains(it) }.coerceAtMost(5)
        return score
    }

    private fun extractSignificantTokens(text: String): Set<String> {
        return Regex("[a-z0-9가-힣]+")
            .findAll(text.lowercase())
            .map { it.value }
            .filter { it.length >= 2 }
            .toSet()
    }

    internal fun compareDates(
        claimDate: String?,
        docPublishedDate: String,
        docCorpus: String
    ): Pair<Boolean, String?> {
        if (claimDate.isNullOrBlank()) return true to null
        val cLower = claimDate.lowercase()
        val combinedDoc = "${docPublishedDate.lowercase()} $docCorpus"

        // Relative terms like "현재", "전일 종가", "연말" do not contradict an explicit document date.
        if (cLower in setOf("현재", "장중", "전일 종가", "당일 종가", "연말", "연내", "올해", "내년")) {
            return true to null
        }

        val claimYear = Regex("\\b(20\\d{2})\\b").find(claimDate)?.groupValues?.get(1)
        val docYears = Regex("\\b(20\\d{2})\\b").findAll(combinedDoc).map { it.groupValues[1] }.toSet()
        if (claimYear != null && docYears.isNotEmpty() && claimYear !in docYears) {
            return false to "기준 시점 차이(주장: $claimDate vs 원문: $docPublishedDate)"
        }

        val claimMonth = extractMonthNumber(claimDate)
        val docMonths = extractAllMonthNumbers(combinedDoc)
        if (claimMonth != null && docMonths.isNotEmpty() && claimMonth !in docMonths) {
            return false to "기준 월 차이(주장: $claimDate vs 원문: $docPublishedDate)"
        }

        val claimDay = extractDayNumber(claimDate)
        val docDay = extractDayNumber(docPublishedDate)
        if (claimDay != null && docDay != null && claimDay != docDay && !combinedDoc.contains("${claimDay}일") && !combinedDoc.contains("-$claimDay")) {
            val padded = claimDay.toString().padStart(2, '0')
            if (!docPublishedDate.contains("-$padded") && !combinedDoc.contains(" $claimDay,") && !combinedDoc.contains(" $padded")) {
                return false to "기준 일자 차이(주장: $claimDate vs 원문: $docPublishedDate)"
            }
        }

        return true to null
    }

    internal fun compareMetrics(claim: ExtractedClaim, doc: EvidenceDocument): Pair<Boolean, String?> {
        val claimNums = extractNormalizedNumbers("${claim.metricOrValue.orEmpty()} ${claim.claimText}")
        val docMetricText = "${doc.metricOrValue.orEmpty()} ${doc.excerpt}"
        val docNums = extractNormalizedNumbers(docMetricText)

        if (claimNums.isEmpty() || docNums.isEmpty()) {
            return true to null
        }

        // Check every typed numeric group (PERCENT, BP, BILLIONS, COUNT, INDEX)
        for ((unit, claimValues) in claimNums) {
            val docValues = docNums[unit] ?: continue
            if (claimValues.isEmpty() || docValues.isEmpty()) continue

            val unmatched = claimValues.filter { cv ->
                docValues.none { dv ->
                    val tol = when (unit) {
                        NumericUnit.PERCENT -> 0.02
                        NumericUnit.INDEX -> 0.05
                        NumericUnit.BILLIONS -> 0.5
                        NumericUnit.BP -> 0.5
                        NumericUnit.COUNT -> 0.01
                    }
                    abs(cv - dv) <= tol
                }
            }
            if (unmatched.isNotEmpty()) {
                val claimDisplay = claim.metricOrValue ?: unmatched.joinToString(", ")
                val docDisplay = doc.metricOrValue ?: docValues.joinToString(", ")
                return false to "수치 불일치(주장: $claimDisplay vs 원문: $docDisplay)"
            }
        }

        return true to null
    }

    internal enum class NumericUnit { PERCENT, BP, BILLIONS, COUNT, INDEX }

    internal fun extractNormalizedNumbers(text: String): Map<NumericUnit, List<Double>> {
        val result = mutableMapOf<NumericUnit, MutableList<Double>>()
        fun add(unit: NumericUnit, value: Double) {
            result.getOrPut(unit) { mutableListOf() }.add(value)
        }

        // Percentages (exclude %p which is bp/percentage-point delta)
        Regex("(\\d+(?:\\.\\d+)?)%(?!p)", RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
            m.groupValues[1].toDoubleOrNull()?.let { add(NumericUnit.PERCENT, it) }
        }

        // Basis points
        Regex("(\\d+(?:\\.\\d+)?)\\s*bps?", RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
            m.groupValues[1].toDoubleOrNull()?.let { add(NumericUnit.BP, it) }
        }
        Regex("(\\d+(?:\\.\\d+)?)\\s*%p", RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
            m.groupValues[1].toDoubleOrNull()?.let { add(NumericUnit.BP, it * 100.0) }
        }

        // Dollar Billions: Korean "400억 달러" == 40.0 billion USD, English "$40 billion" / "$40B" == 40.0 billion USD
        Regex("(\\d+(?:,\\d{3})*(?:\\.\\d+)?)\\s*억\\s*달러").findAll(text).forEach { m ->
            m.groupValues[1].replace(",", "").toDoubleOrNull()?.let { add(NumericUnit.BILLIONS, it / 10.0) }
        }
        Regex("(\\d+(?:,\\d{3})*(?:\\.\\d+)?)\\s*조\\s*달러").findAll(text).forEach { m ->
            m.groupValues[1].replace(",", "").toDoubleOrNull()?.let { add(NumericUnit.BILLIONS, it * 1000.0) }
        }
        Regex("\\$?(\\d+(?:,\\d{3})*(?:\\.\\d+)?)\\s*(?:billion|bn|B\\b)", RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
            m.groupValues[1].replace(",", "").toDoubleOrNull()?.let { add(NumericUnit.BILLIONS, it) }
        }

        // Cut / hike count
        Regex("(\\d+)\\s*(?:회\\s*(?:인하|인상)|(?:rate\\s*)?(?:cut|cuts|hike|hikes))", RegexOption.IGNORE_CASE).findAll(text).forEach { m ->
            m.groupValues[1].toDoubleOrNull()?.let { add(NumericUnit.COUNT, it) }
        }

        // Index / price decimals (excluding percentages, bp, years, and currency billions)
        val stripped = text
            .replace(Regex("\\d{4}-\\d{2}-\\d{2}"), " ")
            .replace(Regex("\\d{2}:\\d{2}(?::\\d{2})?"), " ")
            .replace(Regex("\\d+(?:\\.\\d+)?%p?", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\d+(?:\\.\\d+)?\\s*bps?", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\$?\\d+(?:,\\d{3})*(?:\\.\\d+)?\\s*(?:billion|bn|B\\b|억\\s*달러|조\\s*달러)", RegexOption.IGNORE_CASE), " ")

        Regex("\\b(\\d+\\.\\d+)\\b").findAll(stripped).forEach { m ->
            m.groupValues[1].toDoubleOrNull()?.let { add(NumericUnit.INDEX, it) }
        }

        return result
    }

    private fun extractMonthNumber(text: String): Int? {
        Regex("(\\d{1,2})월").find(text)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..12 }?.let { return it }
        Regex("20\\d{2}-(\\d{2})-\\d{2}").find(text)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..12 }?.let { return it }
        val lower = text.lowercase()
        val engMonths = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
        engMonths.forEachIndexed { idx, abbr ->
            if (Regex("\\b$abbr[a-z]*\\b").containsMatchIn(lower)) return idx + 1
        }
        return null
    }

    private fun extractAllMonthNumbers(text: String): Set<Int> {
        val set = mutableSetOf<Int>()
        Regex("(\\d{1,2})월").findAll(text).forEach { m ->
            m.groupValues[1].toIntOrNull()?.takeIf { it in 1..12 }?.let { set.add(it) }
        }
        Regex("20\\d{2}-(\\d{2})-\\d{2}").findAll(text).forEach { m ->
            m.groupValues[1].toIntOrNull()?.takeIf { it in 1..12 }?.let { set.add(it) }
        }
        val lower = text.lowercase()
        val engMonths = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
        engMonths.forEachIndexed { idx, abbr ->
            if (Regex("\\b$abbr[a-z]*\\b").containsMatchIn(lower)) set.add(idx + 1)
        }
        return set
    }

    private fun extractDayNumber(text: String): Int? {
        Regex("(\\d{1,2})일").find(text)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..31 }?.let { return it }
        Regex("20\\d{2}-\\d{2}-(\\d{2})").find(text)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..31 }?.let { return it }
        Regex("(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\.?\\s+(\\d{1,2})", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..31 }?.let { return it }
        return null
    }
}
