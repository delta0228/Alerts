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
import java.util.concurrent.TimeUnit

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
 * (contract code 209742), live NQ=F quote, and curates SEC 13F superinvestor portfolios
 * enriched with real-time Yahoo Finance quotes.
 */
class SmartMoneyRemoteSource(
    private val marketSource: MarketDataRemoteSource = MarketDataRemoteSource()
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .build()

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
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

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
 * Curated SEC 13F Superinvestor Portfolios (Warren Buffett, Cathie Wood, Michael Burry,
 * Bill Ackman, Ray Dalio, Stanley Druckenmiller).
 */
object CuratedGuruPortfolios {
    val ALL: List<GuruPortfolio> = listOf(
        GuruPortfolio(
            id = "buffett",
            investorName = "워렌 버핏",
            fundName = "Berkshire Hathaway",
            cik = "0001067983",
            styleTag = "가치 · 경제적 해자",
            philosophy = "현금흐름이 압도적인 우량 독점 기업을 장기 집중 보유",
            latestFilingDate = "SEC 13F 최신 공시",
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
            investorName = "레이 달리오",
            fundName = "Bridgewater Associates",
            cik = "0001350694",
            styleTag = "올웨더 · 매크로 리스크 패리티",
            philosophy = "경기·인플레이션 국면 변화에 견디는 ETF·우량 빅테크 분산 포트폴리오",
            latestFilingDate = "SEC 13F 최신 공시",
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
