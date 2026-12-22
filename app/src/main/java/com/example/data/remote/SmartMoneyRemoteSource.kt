package com.example.data.remote

import com.example.model.CotHistoryPoint
import com.example.model.GuruHolding
import com.example.model.GuruPortfolio
import com.example.model.HoldingActionTag
import com.example.model.MarketType
import com.example.model.NasdaqFuturesPositioning
import com.example.model.Stock
import com.example.model.TraderGroupPosition
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private data class CftcCotRowDto(
    val report_date_as_yyyy_mm_dd: String? = null,
    val open_interest_all: String? = null,
    val lev_money_positions_long: String? = null,
    val lev_money_positions_short: String? = null,
    val asset_mgr_positions_long: String? = null,
    val asset_mgr_positions_short: String? = null,
    val dealer_positions_long_all: String? = null,
    val dealer_positions_short_all: String? = null,
    val nonrept_positions_long_all: String? = null,
    val nonrept_positions_short_all: String? = null
)

/**
 * Fetches official CFTC Commitments of Traders (COT) E-Mini Nasdaq-100 Futures positioning
 * (contract code 209742), live NQ=F quote, and live SEC EDGAR 13F-HR institutional portfolios
 * (with automatic quarter-over-quarter NEW/ADD/TRIM/HOLD diffing & Yahoo Finance live quotes).
 */
class SmartMoneyRemoteSource(
    private val marketSource: MarketDataRemoteSource = MarketDataRemoteSource()
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .build()

    /**
     * Fetches the latest and previous SEC EDGAR 13F-HR filings for the given institution CIK,
     * parses the Information Table XML, computes QoQ NEW/ADD/TRIM/HOLD changes, and returns
     * an updated GuruPortfolio. Falls back safely to [base] when offline.
     */
    suspend fun fetchLatestSec13fPortfolio(base: GuruPortfolio): GuruPortfolio = withContext(Dispatchers.IO) {
        val paddedCik = base.cik.trim().padStart(10, '0')
        val numericCik = base.cik.trim().trimStart('0').ifEmpty { "0" }
        val live = runCatching {
            val submissionsUrl = "https://data.sec.gov/submissions/CIK$paddedCik.json"
            val submissionsJson = httpGetText(submissionsUrl) ?: return@runCatching null
            val filings = parseSecSubmissionsFor13f(submissionsJson)
            val latestMeta = filings.firstOrNull() ?: return@runCatching null
            val prevMeta = filings.getOrNull(1)

            val latestXml = fetch13fInfoTableXml(numericCik, latestMeta.accessionNumber) ?: return@runCatching null
            val prevXml = prevMeta?.let { runCatching { fetch13fInfoTableXml(numericCik, it.accessionNumber) }.getOrNull() }

            val built = buildLivePortfolioFrom13fXml(
                base = base,
                latestMeta = latestMeta,
                latestXml = latestXml,
                previousXml = prevXml
            ) ?: return@runCatching null

            // Resolve any unmapped issuer names into real US tickers via Yahoo Finance search
            val resolvedHoldings = built.holdings.map { h ->
                if (h.symbol.matches(Regex("^[A-Z0-9.-]{1,6}$"))) {
                    h
                } else {
                    val found = runCatching {
                        marketSource.searchRemoteStocks(h.name.substringBefore(" (")).firstOrNull()
                    }.getOrNull()
                    if (found != null) h.copy(symbol = found.symbol, name = found.name) else h
                }
            }
            built.copy(holdings = resolvedHoldings)
        }.getOrNull()

        live ?: base
    }

    private fun fetch13fInfoTableXml(numericCik: String, accessionNumber: String): String? {
        val accNoHyphens = accessionNumber.replace("-", "")
        val indexUrl = "https://www.sec.gov/Archives/edgar/data/$numericCik/$accNoHyphens/index.json"
        val indexJson = httpGetText(indexUrl) ?: return null
        val xmlFileName = parseSecFilingIndexForInfoTable(indexJson) ?: return null
        val xmlUrl = "https://www.sec.gov/Archives/edgar/data/$numericCik/$accNoHyphens/$xmlFileName"
        return httpGetText(xmlUrl)
    }

    private fun httpGetText(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json, application/xml, text/xml, */*")
            .header("User-Agent", SEC_USER_AGENT)
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()?.takeIf { it.isNotBlank() }
        }
    }

    suspend fun fetchNasdaqFuturesPositioning(): NasdaqFuturesPositioning = withContext(Dispatchers.IO) {
        val nqIndex = runCatching {
            marketSource.fetchMarketIndex("NQ=F", "NASDAQ 100 선물")
        }.getOrNull()
        val nqPrice = nqIndex?.price ?: 21_480.0
        val nqChange = nqIndex?.changeRate ?: 0.0

        val liveCftc = runCatching {
            val url = "https://publicreporting.cftc.gov/resource/gpe5-46if.json" +
                "?\$where=cftc_contract_market_code='209742'" +
                "&\$order=report_date_as_yyyy_mm_dd%20DESC&\$limit=12"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "STOCKY-Android/1.0.6")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("CFTC HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                parseCftcCotJson(body, nqPrice, nqChange, isLive = true)
            }
        }.getOrNull()

        liveCftc ?: fallbackNasdaqPositioning(nqPrice, nqChange)
    }

    suspend fun hydrateGuruPortfolioLiveQuotes(guru: GuruPortfolio): GuruPortfolio = withContext(Dispatchers.IO) {
        val sem = Semaphore(4)
        val updatedHoldings = coroutineScope {
            guru.holdings.map { h ->
                async {
                    sem.withPermit {
                        val stub = Stock(
                            symbol = h.symbol,
                            name = h.name,
                            market = MarketType.US,
                            currentPrice = 0.0,
                            changePrice = 0.0,
                            changeRate = 0.0,
                            openPrice = 0.0,
                            highPrice = 0.0,
                            lowPrice = 0.0,
                            prevClosePrice = 0.0,
                            volume = 0L,
                            tradingValue = 0L
                        )
                        val snap = runCatching { marketSource.fetchLiveQuote(stub) }.getOrNull()
                        if (snap != null) {
                            h.copy(
                                livePrice = snap.stock.currentPrice,
                                liveChangeRate = snap.stock.changeRate
                            )
                        } else {
                            val fb = OfflineMarketFallback.hydrateIfZero(stub)
                            h.copy(
                                livePrice = fb.currentPrice,
                                liveChangeRate = fb.changeRate
                            )
                        }
                    }
                }
            }.awaitAll()
        }
        guru.copy(holdings = updatedHoldings)
    }

    companion object {
        private const val SEC_USER_AGENT = "STOCKY-Android/1.0.8 (contact@stocky.local)"

        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        internal data class Sec13fFilingMeta(
            val accessionNumber: String,
            val filingDate: String,
            val reportDate: String
        )

        internal data class Sec13fHoldingEntry(
            val cusip: String,
            val issuerName: String,
            val valueDollars: Double,
            val shares: Long
        )

        private val cusipToTicker: Map<String, Pair<String, String>> = mapOf(
            "037833100" to ("AAPL" to "애플 (Apple)"),
            "025816109" to ("AXP" to "아메리칸 익스프레스"),
            "060505104" to ("BAC" to "뱅크오브아메리카"),
            "191216100" to ("KO" to "코카콜라 (Coca-Cola)"),
            "166764100" to ("CVX" to "셰브론 (Chevron)"),
            "674599105" to ("OXY" to "옥시덴탈 페트롤리움"),
            "615369105" to ("MCO" to "무디스 (Moody's)"),
            "H1467J104" to ("CB" to "처브 (Chubb)"),
            "500754106" to ("KHC" to "크래프트 하인즈"),
            "23918K108" to ("DVA" to "다비타 (DaVita)"),
            "88160R101" to ("TSLA" to "테슬라 (Tesla)"),
            "19260Q107" to ("COIN" to "코인베이스 (Coinbase)"),
            "69608A108" to ("PLTR" to "팔란티어 (Palantir)"),
            "77543R102" to ("ROKU" to "로쿠 (Roku)"),
            "771049103" to ("RBLX" to "로블록스 (Roblox)"),
            "770700102" to ("HOOD" to "로빈후드 (Robinhood)"),
            "30303M102" to ("META" to "메타 (Meta)"),
            "02079K305" to ("GOOGL" to "구글 (Alphabet)"),
            "02079K107" to ("GOOG" to "구글 (Alphabet C)"),
            "594918104" to ("MSFT" to "마이크로소프트 (Microsoft)"),
            "67066G104" to ("NVDA" to "엔비디아 (NVIDIA)"),
            "023135106" to ("AMZN" to "아마존 (Amazon)"),
            "874039100" to ("TSM" to "TSMC"),
            "90353T100" to ("UBER" to "우버 (Uber)"),
            "11271J107" to ("BN" to "브룩필드 (Brookfield)"),
            "43300A203" to ("HLT" to "힐튼 (Hilton)"),
            "169656105" to ("CMG" to "치폴레 (Chipotle)"),
            "76131D103" to ("QSR" to "레스토랑 브랜즈"),
            "01609W102" to ("BABA" to "알리바바 (Alibaba)"),
            "47215P106" to ("JD" to "징둥닷컴 (JD.com)"),
            "056752108" to ("BIDU" to "바이두 (Baidu)"),
            "722304102" to ("PDD" to "핀둬둬 (PDD Holdings)"),
            "518439104" to ("EL" to "에스티로더 (Estee Lauder)"),
            "60855R100" to ("MOH" to "몰리나 헬스케어"),
            "78462F103" to ("SPY" to "SPDR S&P 500 ETF"),
            "464287465" to ("EFA" to "iShares MSCI EAFE ETF"),
            "464287234" to ("EEM" to "iShares MSCI Emerging ETF"),
            "931142103" to ("WMT" to "월마트 (Walmart)"),
            "632307104" to ("NTRA" to "나테라 (Natera)"),
            "19247G107" to ("COHR" to "코히런트 (Coherent)"),
            "22266T109" to ("CPNG" to "쿠팡 (Coupang)"),
            "881624209" to ("TEVA" to "테바 제약 (Teva)")
        )

        private val issuerKeywordToTicker: List<Pair<String, Pair<String, String>>> = listOf(
            "APPLE INC" to ("AAPL" to "애플 (Apple)"),
            "AMERICAN EXPRESS" to ("AXP" to "아메리칸 익스프레스"),
            "BANK AMERICA" to ("BAC" to "뱅크오브아메리카"),
            "BANK OF AMERICA" to ("BAC" to "뱅크오브아메리카"),
            "COCA COLA" to ("KO" to "코카콜라 (Coca-Cola)"),
            "CHEVRON" to ("CVX" to "셰브론 (Chevron)"),
            "OCCIDENTAL" to ("OXY" to "옥시덴탈 페트롤리움"),
            "MOODYS" to ("MCO" to "무디스 (Moody's)"),
            "CHUBB" to ("CB" to "처브 (Chubb)"),
            "ALPHABET" to ("GOOGL" to "구글 (Alphabet)"),
            "MICROSOFT" to ("MSFT" to "마이크로소프트 (Microsoft)"),
            "NVIDIA" to ("NVDA" to "엔비디아 (NVIDIA)"),
            "TESLA" to ("TSLA" to "테슬라 (Tesla)"),
            "AMAZON" to ("AMZN" to "아마존 (Amazon)"),
            "META PLATFORMS" to ("META" to "메타 (Meta)"),
            "COINBASE" to ("COIN" to "코인베이스 (Coinbase)"),
            "PALANTIR" to ("PLTR" to "팔란티어 (Palantir)"),
            "UBER" to ("UBER" to "우버 (Uber)"),
            "BROOKFIELD" to ("BN" to "브룩필드 (Brookfield)"),
            "HILTON" to ("HLT" to "힐튼 (Hilton)"),
            "CHIPOTLE" to ("CMG" to "치폴레 (Chipotle)"),
            "ALIBABA" to ("BABA" to "알리바바 (Alibaba)"),
            "JD COM" to ("JD" to "징둥닷컴 (JD.com)"),
            "BAIDU" to ("BIDU" to "바이두 (Baidu)"),
            "PDD HOLDINGS" to ("PDD" to "핀둬둬 (PDD Holdings)"),
            "SPDR S&P 500" to ("SPY" to "SPDR S&P 500 ETF"),
            "WALMART" to ("WMT" to "월마트 (Walmart)"),
            "TAIWAN SEMICONDUCTOR" to ("TSM" to "TSMC"),
            "COUPANG" to ("CPNG" to "쿠팡 (Coupang)"),
            "NATERA" to ("NTRA" to "나테라 (Natera)"),
            "COHERENT" to ("COHR" to "코히런트 (Coherent)"),
            "TEVA" to ("TEVA" to "테바 제약 (Teva)")
        )

        internal fun parseSecSubmissionsFor13f(rawJson: String): List<Sec13fFilingMeta> {
            return runCatching {
                val mapAdapter = moshi.adapter<Map<String, Any?>>(
                    Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
                )
                val root = mapAdapter.fromJson(rawJson) ?: return emptyList()
                @Suppress("UNCHECKED_CAST")
                val filings = root["filings"] as? Map<String, Any?> ?: return emptyList()
                @Suppress("UNCHECKED_CAST")
                val recent = filings["recent"] as? Map<String, Any?> ?: return emptyList()
                val forms = (recent["form"] as? List<*>).orEmpty()
                val accessions = (recent["accessionNumber"] as? List<*>).orEmpty()
                val filingDates = (recent["filingDate"] as? List<*>).orEmpty()
                val reportDates = (recent["reportDate"] as? List<*>).orEmpty()

                val found = mutableListOf<Sec13fFilingMeta>()
                for (i in forms.indices) {
                    val form = (forms[i] as? String).orEmpty().trim().uppercase(Locale.US)
                    if (form == "13F-HR") {
                        val acc = (accessions.getOrNull(i) as? String).orEmpty().trim()
                        val fDate = (filingDates.getOrNull(i) as? String).orEmpty().trim()
                        val rDate = (reportDates.getOrNull(i) as? String).orEmpty().trim()
                        if (acc.isNotEmpty() && fDate.isNotEmpty()) {
                            found.add(Sec13fFilingMeta(acc, fDate, rDate.ifEmpty { fDate }))
                            if (found.size >= 2) break
                        }
                    }
                }
                found
            }.getOrDefault(emptyList())
        }

        internal fun parseSecFilingIndexForInfoTable(indexJson: String): String? {
            return runCatching {
                val mapAdapter = moshi.adapter<Map<String, Any?>>(
                    Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
                )
                val root = mapAdapter.fromJson(indexJson) ?: return null
                @Suppress("UNCHECKED_CAST")
                val directory = root["directory"] as? Map<String, Any?> ?: return null
                val items = (directory["item"] as? List<*>).orEmpty()

                var bestInfoTableName: String? = null
                var fallbackLargestXml: Pair<String, Long>? = null

                for (rawItem in items) {
                    @Suppress("UNCHECKED_CAST")
                    val obj = rawItem as? Map<String, Any?> ?: continue
                    val name = (obj["name"] as? String).orEmpty().trim()
                    val lower = name.lowercase(Locale.US)
                    if (!lower.endsWith(".xml") || lower == "primary_doc.xml" || lower.contains("xsl")) continue
                    val size = when (val s = obj["size"]) {
                        is Number -> s.toLong()
                        is String -> s.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    if (lower.contains("infotable") || lower.contains("13f")) {
                        bestInfoTableName = name
                        break
                    }
                    if (fallbackLargestXml == null || size > fallbackLargestXml.second) {
                        fallbackLargestXml = name to size
                    }
                }
                bestInfoTableName ?: fallbackLargestXml?.first
            }.getOrNull()
        }

        internal fun parseSec13fInfoTableXml(xml: String): List<Sec13fHoldingEntry> {
            val rowRegex = Regex(
                "<(?:[a-zA-Z0-9_]+:)?infoTable\\b[^>]*>(.*?)</(?:[a-zA-Z0-9_]+:)?infoTable>",
                setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
            )
            val byCusip = linkedMapOf<String, Sec13fHoldingEntry>()
            rowRegex.findAll(xml).forEach { match ->
                val block = match.groupValues[1]
                // Exclude option derivatives (PUT/CALL) from core common equity weights
                val putCall = extractNsXmlTag(block, "putCall")
                if (putCall.isNotBlank()) return@forEach

                val cusip = extractNsXmlTag(block, "cusip").uppercase(Locale.US)
                val issuer = extractNsXmlTag(block, "nameOfIssuer").trim()
                val rawValue = extractNsXmlTag(block, "value").replace(",", "").toDoubleOrNull() ?: 0.0
                val rawShares = extractNsXmlTag(block, "sshPrnamt").replace(",", "").toLongOrNull() ?: 0L
                if (cusip.isBlank() || issuer.isBlank() || rawValue <= 0.0) return@forEach

                val existing = byCusip[cusip]
                if (existing == null) {
                    byCusip[cusip] = Sec13fHoldingEntry(cusip, issuer, rawValue, rawShares)
                } else {
                    byCusip[cusip] = existing.copy(
                        valueDollars = existing.valueDollars + rawValue,
                        shares = existing.shares + rawShares
                    )
                }
            }
            return byCusip.values.sortedByDescending { it.valueDollars }
        }

        internal fun buildLivePortfolioFrom13fXml(
            base: GuruPortfolio,
            latestMeta: Sec13fFilingMeta,
            latestXml: String,
            previousXml: String?,
            nowMillis: Long = System.currentTimeMillis()
        ): GuruPortfolio? {
            val currentEntries = parseSec13fInfoTableXml(latestXml)
            if (currentEntries.isEmpty()) return null
            val prevByCusip = previousXml?.let { parseSec13fInfoTableXml(it).associateBy { e -> e.cusip } }.orEmpty()

            val totalValue = currentEntries.sumOf { it.valueDollars }.coerceAtLeast(1.0)
            // Post-2023 SEC 13F reports exact dollars; older/scaled files report thousands.
            val normalizedTotalDollars = if (totalValue < 5_000_000.0) totalValue * 1000.0 else totalValue

            val topHoldings = currentEntries.take(8).map { entry ->
                val weightPct = (entry.valueDollars / totalValue) * 100.0
                val (symbol, displayName) = resolveSecIssuer(entry.cusip, entry.issuerName)
                val (actionTag, qLabel) = computeQuarterAction(entry, prevByCusip)
                GuruHolding(
                    symbol = symbol,
                    name = displayName,
                    weightPct = (weightPct * 10.0).toInt() / 10.0,
                    actionTag = actionTag,
                    quarterChangeLabel = qLabel
                )
            }

            val filingLabel = "SEC 13F-HR · ${latestMeta.filingDate} (기준 ${latestMeta.reportDate})"
            return base.copy(
                latestFilingDate = filingLabel,
                aumLabel = formatAumLabel(normalizedTotalDollars),
                holdings = topHoldings,
                isLiveSecFiling = true,
                fetchedAtMillis = nowMillis
            )
        }

        private fun computeQuarterAction(
            entry: Sec13fHoldingEntry,
            prevByCusip: Map<String, Sec13fHoldingEntry>
        ): Pair<HoldingActionTag, String> {
            if (prevByCusip.isEmpty()) return HoldingActionTag.HOLD to "최신 13F 보유"
            val prev = prevByCusip[entry.cusip]
            if (prev == null || prev.shares <= 0L) {
                return HoldingActionTag.NEW to "신규 편입"
            }
            val pctDelta = ((entry.shares - prev.shares).toDouble() / prev.shares.toDouble()) * 100.0
            return when {
                pctDelta >= 1.0 -> HoldingActionTag.ADD to "+%.1f%% 확대".format(Locale.US, pctDelta)
                pctDelta <= -1.0 -> HoldingActionTag.TRIM to "-%.1f%% 축소".format(Locale.US, abs(pctDelta))
                else -> HoldingActionTag.HOLD to "비중 유지"
            }
        }

        private fun resolveSecIssuer(cusip: String, issuerName: String): Pair<String, String> {
            cusipToTicker[cusip.uppercase(Locale.US)]?.let { return it }
            val upper = issuerName.uppercase(Locale.US).replace(".", " ").replace(",", " ")
            issuerKeywordToTicker.firstOrNull { upper.contains(it.first) }?.let { return it.second }
            val fallbackSym = upper.split(Regex("\\s+")).firstOrNull { it.length in 2..5 } ?: issuerName.take(5).uppercase(Locale.US)
            return fallbackSym to issuerName
        }

        private fun formatAumLabel(dollars: Double): String {
            return when {
                dollars >= 1_000_000_000.0 -> "$%.1fB".format(Locale.US, dollars / 1_000_000_000.0)
                dollars >= 1_000_000.0 -> "$%.0fM".format(Locale.US, dollars / 1_000_000.0)
                else -> "$%,.0f".format(Locale.US, dollars)
            }
        }

        private fun extractNsXmlTag(block: String, tagName: String): String {
            val regex = Regex(
                "<(?:[a-zA-Z0-9_]+:)?$tagName\\b[^>]*>(.*?)</(?:[a-zA-Z0-9_]+:)?$tagName>",
                setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
            )
            return regex.find(block)?.groupValues?.get(1)?.trim().orEmpty()
        }

        private val cotListAdapter = moshi.adapter<List<CftcCotRowDto>>(
            Types.newParameterizedType(List::class.java, CftcCotRowDto::class.java)
        )

        private fun String?.toLongSafe(): Long =
            this?.trim()?.toDoubleOrNull()?.toLong() ?: 0L

        internal fun parseCftcCotJson(
            rawJson: String,
            futuresPrice: Double,
            futuresChangeRate: Double,
            isLive: Boolean
        ): NasdaqFuturesPositioning? {
            val rows = runCatching { cotListAdapter.fromJson(rawJson) }.getOrNull()
            if (rows.isNullOrEmpty()) return null

            val latest = rows.first()
            val prev = rows.getOrNull(1)

            val levL = latest.lev_money_positions_long.toLongSafe()
            val levS = latest.lev_money_positions_short.toLongSafe()
            val prevLevNet = prev?.let { it.lev_money_positions_long.toLongSafe() - it.lev_money_positions_short.toLongSafe() }

            val amL = latest.asset_mgr_positions_long.toLongSafe()
            val amS = latest.asset_mgr_positions_short.toLongSafe()
            val prevAmNet = prev?.let { it.asset_mgr_positions_long.toLongSafe() - it.asset_mgr_positions_short.toLongSafe() }

            val dlrL = latest.dealer_positions_long_all.toLongSafe()
            val dlrS = latest.dealer_positions_short_all.toLongSafe()
            val prevDlrNet = prev?.let { it.dealer_positions_long_all.toLongSafe() - it.dealer_positions_short_all.toLongSafe() }

            val retL = latest.nonrept_positions_long_all.toLongSafe()
            val retS = latest.nonrept_positions_short_all.toLongSafe()
            val prevRetNet = prev?.let { it.nonrept_positions_long_all.toLongSafe() - it.nonrept_positions_short_all.toLongSafe() }

            val history = rows.reversed().map { r ->
                val lL = r.lev_money_positions_long.toLongSafe()
                val lS = r.lev_money_positions_short.toLongSafe()
                val aL = r.asset_mgr_positions_long.toLongSafe()
                val aS = r.asset_mgr_positions_short.toLongSafe()
                val sum = (lL + lS + aL + aS).coerceAtLeast(1L)
                CotHistoryPoint(
                    reportDate = (r.report_date_as_yyyy_mm_dd ?: "").take(10),
                    leveragedNet = lL - lS,
                    assetMgrNet = aL - aS,
                    compositeLongPct = ((lL + aL).toDouble() / sum.toDouble()) * 100.0
                )
            }

            return NasdaqFuturesPositioning(
                futuresPrice = futuresPrice,
                futuresChangeRate = futuresChangeRate,
                reportDate = (latest.report_date_as_yyyy_mm_dd ?: "2026-12-08").take(10),
                openInterest = latest.open_interest_all.toLongSafe(),
                leveragedFunds = TraderGroupPosition(
                    id = "leveraged",
                    label = "헤지펀드 · CTA",
                    subtitle = "Leveraged Funds (단기·추세 자금)",
                    longContracts = levL,
                    shortContracts = levS,
                    prevNetContracts = prevLevNet
                ),
                assetManagers = TraderGroupPosition(
                    id = "asset_mgr",
                    label = "기관 · 자산운용사",
                    subtitle = "Asset Managers (연기금·펀드)",
                    longContracts = amL,
                    shortContracts = amS,
                    prevNetContracts = prevAmNet
                ),
                dealers = TraderGroupPosition(
                    id = "dealers",
                    label = "딜러 · 투자은행",
                    subtitle = "Dealer / Intermediary (헤지 상대방)",
                    longContracts = dlrL,
                    shortContracts = dlrS,
                    prevNetContracts = prevDlrNet
                ),
                retailNonReportable = TraderGroupPosition(
                    id = "retail",
                    label = "개인 · 소규모 트레이더",
                    subtitle = "Non-Reportable Positions",
                    longContracts = retL,
                    shortContracts = retS,
                    prevNetContracts = prevRetNet
                ),
                history12w = history,
                isLiveCftc = isLive
            )
        }

        /**
         * Offline reference snapshot seeded from actual 2026-12-08 CFTC E-Mini Nasdaq-100 COT data.
         */
        fun fallbackNasdaqPositioning(
            futuresPrice: Double = 21_480.0,
            futuresChangeRate: Double = 0.0
        ): NasdaqFuturesPositioning {
            val hist = listOf(
                CotHistoryPoint("2026-10-06", -4_120, 74_200, 62.1),
                CotHistoryPoint("2026-10-20", 2_310, 78_900, 65.4),
                CotHistoryPoint("2026-11-03", 5_480, 81_500, 67.0),
                CotHistoryPoint("2026-11-17", 1_920, 80_100, 65.9),
                CotHistoryPoint("2026-12-01", -1_450, 79_800, 65.2),
                CotHistoryPoint("2026-12-08", -830, 81_644, 66.4)
            )
            return NasdaqFuturesPositioning(
                futuresPrice = futuresPrice,
                futuresChangeRate = futuresChangeRate,
                reportDate = "2026-12-08",
                openInterest = 293_296L,
                leveragedFunds = TraderGroupPosition(
                    id = "leveraged",
                    label = "헤지펀드 · CTA",
                    subtitle = "Leveraged Funds (단기·추세 자금)",
                    longContracts = 49_340L,
                    shortContracts = 50_170L,
                    prevNetContracts = -1_450L
                ),
                assetManagers = TraderGroupPosition(
                    id = "asset_mgr",
                    label = "기관 · 자산운용사",
                    subtitle = "Asset Managers (연기금·펀드)",
                    longContracts = 114_430L,
                    shortContracts = 32_786L,
                    prevNetContracts = 79_800L
                ),
                dealers = TraderGroupPosition(
                    id = "dealers",
                    label = "딜러 · 투자은행",
                    subtitle = "Dealer / Intermediary (헤지 상대방)",
                    longContracts = 48_392L,
                    shortContracts = 138_014L,
                    prevNetContracts = -88_400L
                ),
                retailNonReportable = TraderGroupPosition(
                    id = "retail",
                    label = "개인 · 소규모 트레이더",
                    subtitle = "Non-Reportable Positions",
                    longContracts = 48_001L,
                    shortContracts = 28_205L,
                    prevNetContracts = 18_600L
                ),
                history12w = hist,
                isLiveCftc = false
            )
        }
    }
}

/**
 * Curated SEC 13F Institutional Portfolios (auto-refreshed live from SEC EDGAR 13F-HR by CIK;
 * static holdings below serve only as offline fallback when SEC EDGAR is unreachable).
 */
object CuratedGuruPortfolios {
    val ALL: List<GuruPortfolio> = listOf(
        GuruPortfolio(
            id = "berkshire",
            investorName = "그렉 아벨",
            fundName = "Berkshire Hathaway",
            cik = "0001067983",
            styleTag = "가치 · 경제적 해자 · 현 CEO",
            philosophy = "워렌 버핏(2026년 별세)의 가치투자 철학을 계승해 현금흐름 우량 기업을 장기 집중 보유",
            latestFilingDate = "SEC 13F 오프라인 캐시",
            aumLabel = "$267B",
            holdings = listOf(
                GuruHolding("AAPL", "애플 (Apple)", 24.8, HoldingActionTag.HOLD, "핵심 1위"),
                GuruHolding("AXP", "아메리칸 익스프레스", 16.4, HoldingActionTag.HOLD, "장기 보유"),
                GuruHolding("BAC", "뱅크오브아메리카", 11.2, HoldingActionTag.TRIM, "-8.2% 축소"),
                GuruHolding("KO", "코카콜라 (Coca-Cola)", 9.8, HoldingActionTag.HOLD, "배당 핵심"),
                GuruHolding("CVX", "셰브론 (Chevron)", 6.5, HoldingActionTag.HOLD, "에너지 방어"),
                GuruHolding("OXY", "옥시덴탈 페트롤리움", 4.9, HoldingActionTag.ADD, "+2.4% 확대"),
                GuruHolding("MCO", "무디스 (Moody's)", 4.3, HoldingActionTag.HOLD, "유지")
            )
        ),
        GuruPortfolio(
            id = "cathie",
            investorName = "캐시 우드",
            fundName = "ARK Invest (ARKK)",
            cik = "0001697748",
            styleTag = "파괴적 혁신 · AI · 크립토",
            philosophy = "자율주행·AI·디지털 자산·바이오 혁신 성장주에 고베타 집중 투자",
            latestFilingDate = "ARK 일일 공시 기준",
            aumLabel = "$11.8B",
            holdings = listOf(
                GuruHolding("TSLA", "테슬라 (Tesla)", 13.6, HoldingActionTag.ADD, "로보택시 핵심"),
                GuruHolding("COIN", "코인베이스 (Coinbase)", 9.4, HoldingActionTag.HOLD, "크립토 거래소"),
                GuruHolding("PLTR", "팔란티어 (Palantir)", 7.8, HoldingActionTag.TRIM, "일부 차익실현"),
                GuruHolding("ROKU", "로쿠 (Roku)", 7.2, HoldingActionTag.ADD, "+4.1% 확대"),
                GuruHolding("RBLX", "로블록스 (Roblox)", 6.4, HoldingActionTag.HOLD, "유지"),
                GuruHolding("HOOD", "로빈후드 (Robinhood)", 5.9, HoldingActionTag.ADD, "+6.5% 확대"),
                GuruHolding("META", "메타 (Meta)", 4.2, HoldingActionTag.NEW, "신규 편입")
            )
        ),
        GuruPortfolio(
            id = "burry",
            investorName = "마이클 버리",
            fundName = "Scion Asset Management",
            cik = "0001649339",
            styleTag = "역발상 · 딥밸류",
            philosophy = "시장 컨센서스와 반대되는 극단적 저평가 구간을 집중 공략",
            latestFilingDate = "SEC 13F 최신 공시",
            aumLabel = "$135M",
            holdings = listOf(
                GuruHolding("BABA", "알리바바 (Alibaba)", 19.5, HoldingActionTag.HOLD, "중국 빅테크 1위"),
                GuruHolding("JD", "징둥닷컴 (JD.com)", 15.8, HoldingActionTag.ADD, "+12.0% 확대"),
                GuruHolding("BIDU", "바이두 (Baidu)", 12.6, HoldingActionTag.HOLD, "AI 저평가"),
                GuruHolding("PDD", "핀둬둬 (PDD Holdings)", 11.4, HoldingActionTag.NEW, "신규 편입"),
                GuruHolding("EL", "에스티로더 (Estee Lauder)", 8.9, HoldingActionTag.NEW, "턴어라운드"),
                GuruHolding("MOH", "몰리나 헬스케어", 7.4, HoldingActionTag.HOLD, "헬스케어 방어")
            )
        ),
        GuruPortfolio(
            id = "ackman",
            investorName = "빌 애크먼",
            fundName = "Pershing Square Capital",
            cik = "0001336528",
            styleTag = "초집중 퀄리티 · 행동주의",
            philosophy = "10개 내외 예측 가능한 프랜차이즈·플랫폼 우량주에 초집중 투자",
            latestFilingDate = "SEC 13F 최신 공시",
            aumLabel = "$13.2B",
            holdings = listOf(
                GuruHolding("UBER", "우버 (Uber)", 18.6, HoldingActionTag.NEW, "신규 대형 편입"),
                GuruHolding("BN", "브룩필드 (Brookfield)", 16.2, HoldingActionTag.ADD, "+5.4% 확대"),
                GuruHolding("GOOGL", "구글 (Alphabet)", 15.1, HoldingActionTag.HOLD, "AI 검색·클라우드"),
                GuruHolding("HLT", "힐튼 (Hilton)", 13.8, HoldingActionTag.HOLD, "유지"),
                GuruHolding("CMG", "치폴레 (Chipotle)", 12.9, HoldingActionTag.TRIM, "-3.1% 리밸런싱"),
                GuruHolding("QSR", "레스토랑 브랜즈", 11.4, HoldingActionTag.HOLD, "유지")
            )
        ),
        GuruPortfolio(
            id = "dalio",
            investorName = "브리지워터",
            fundName = "Bridgewater Associates",
            cik = "0001350694",
            styleTag = "올웨더 · 매크로 리스크 패리티",
            philosophy = "레이 달리오 설립 기관으로 경기·인플레이션 국면 변화에 견디는 ETF·빅테크 분산 운용",
            latestFilingDate = "SEC 13F 오프라인 캐시",
            aumLabel = "$21.8B",
            holdings = listOf(
                GuruHolding("SPY", "SPDR S&P 500 ETF", 22.1, HoldingActionTag.ADD, "+9.0% 확대"),
                GuruHolding("GOOGL", "구글 (Alphabet)", 6.4, HoldingActionTag.HOLD, "핵심 테크"),
                GuruHolding("NVDA", "엔비디아 (NVIDIA)", 5.8, HoldingActionTag.TRIM, "일부 비중 조절"),
                GuruHolding("MSFT", "마이크로소프트 (Microsoft)", 5.2, HoldingActionTag.ADD, "+3.5% 확대"),
                GuruHolding("META", "메타 (Meta)", 4.6, HoldingActionTag.HOLD, "유지"),
                GuruHolding("WMT", "월마트 (Walmart)", 3.9, HoldingActionTag.HOLD, "필수소비재 방어")
            )
        ),
        GuruPortfolio(
            id = "druckenmiller",
            investorName = "스탠리 드러켄밀러",
            fundName = "Duquesne Family Office",
            cik = "0001536411",
            styleTag = "글로벌 매크로 · AI 인프라",
            philosophy = "유동성과 실적 변곡점을 포착해 핵심 주도 섹터에 기민하게 집중",
            latestFilingDate = "SEC 13F 최신 공시",
            aumLabel = "$3.7B",
            holdings = listOf(
                GuruHolding("NTRA", "나테라 (Natera)", 14.2, HoldingActionTag.HOLD, "바이오 1위"),
                GuruHolding("COHR", "코히런트 (Coherent)", 9.8, HoldingActionTag.ADD, "AI 광통신"),
                GuruHolding("TSM", "TSMC", 8.6, HoldingActionTag.ADD, "+14.0% 확대"),
                GuruHolding("CPNG", "쿠팡 (Coupang)", 8.1, HoldingActionTag.HOLD, "이커머스"),
                GuruHolding("TEVA", "테바 제약 (Teva)", 7.5, HoldingActionTag.ADD, "+8.5% 확대"),
                GuruHolding("MSFT", "마이크로소프트 (Microsoft)", 6.3, HoldingActionTag.NEW, "신규 편입")
            )
        )
    )
}
