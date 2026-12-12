package com.example.data.remote

import com.example.model.Candle
import com.example.model.ChartTimeframe
import com.example.model.MarketIndex
import com.example.model.MarketType
import com.example.model.Stock
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class QuoteSnapshot(
    val stock: Stock,
    val sparkline: List<Double>
)

data class StockNewsArticle(
    val id: String,
    val title: String,
    val publisher: String,
    val link: String,
    val publishedAtMillis: Long
)

data class ResolvedTickerAlias(
    val domainSymbol: String,
    val displayName: String,
    val market: MarketType
)

/**
 * Resolves common Korean & English stock/ETF/crypto queries into canonical tickers
 * before hitting Yahoo Finance Search so KR/US natural queries always match cleanly.
 */
object StockQueryAliasResolver {
    private val aliases: Map<String, ResolvedTickerAlias> = mapOf(
        // US Mega-Cap & Popular Equities/ETFs
        "마이크로소프트" to ResolvedTickerAlias("MSFT", "마이크로소프트 (Microsoft)", MarketType.US),
        "마소" to ResolvedTickerAlias("MSFT", "마이크로소프트 (Microsoft)", MarketType.US),
        "MICROSOFT" to ResolvedTickerAlias("MSFT", "마이크로소프트 (Microsoft)", MarketType.US),
        "MSFT" to ResolvedTickerAlias("MSFT", "마이크로소프트 (Microsoft)", MarketType.US),
        "엔비디아" to ResolvedTickerAlias("NVDA", "엔비디아 (NVIDIA)", MarketType.US),
        "NVIDIA" to ResolvedTickerAlias("NVDA", "엔비디아 (NVIDIA)", MarketType.US),
        "NVDA" to ResolvedTickerAlias("NVDA", "엔비디아 (NVIDIA)", MarketType.US),
        "애플" to ResolvedTickerAlias("AAPL", "애플 (Apple)", MarketType.US),
        "APPLE" to ResolvedTickerAlias("AAPL", "애플 (Apple)", MarketType.US),
        "테슬라" to ResolvedTickerAlias("TSLA", "테슬라 (Tesla)", MarketType.US),
        "TESLA" to ResolvedTickerAlias("TSLA", "테슬라 (Tesla)", MarketType.US),
        "구글" to ResolvedTickerAlias("GOOGL", "구글 (Alphabet)", MarketType.US),
        "알파벳" to ResolvedTickerAlias("GOOGL", "구글 (Alphabet)", MarketType.US),
        "GOOGLE" to ResolvedTickerAlias("GOOGL", "구글 (Alphabet)", MarketType.US),
        "아마존" to ResolvedTickerAlias("AMZN", "아마존 (Amazon)", MarketType.US),
        "AMAZON" to ResolvedTickerAlias("AMZN", "아마존 (Amazon)", MarketType.US),
        "메타" to ResolvedTickerAlias("META", "메타 (Meta)", MarketType.US),
        "META" to ResolvedTickerAlias("META", "메타 (Meta)", MarketType.US),
        "팔란티어" to ResolvedTickerAlias("PLTR", "팔란티어 (Palantir)", MarketType.US),
        "PALANTIR" to ResolvedTickerAlias("PLTR", "팔란티어 (Palantir)", MarketType.US),
        "PLTR" to ResolvedTickerAlias("PLTR", "팔란티어 (Palantir)", MarketType.US),
        "넷플릭스" to ResolvedTickerAlias("NFLX", "넷플릭스 (Netflix)", MarketType.US),
        "브로드컴" to ResolvedTickerAlias("AVGO", "브로드컴 (Broadcom)", MarketType.US),
        "AMD" to ResolvedTickerAlias("AMD", "AMD", MarketType.US),
        "TSMC" to ResolvedTickerAlias("TSM", "TSMC", MarketType.US),
        "QQQ" to ResolvedTickerAlias("QQQ", "Invesco QQQ ETF", MarketType.US),
        "SPY" to ResolvedTickerAlias("SPY", "SPDR S&P 500 ETF", MarketType.US),
        "SCHD" to ResolvedTickerAlias("SCHD", "Schwab US Dividend ETF", MarketType.US),
        "SOXL" to ResolvedTickerAlias("SOXL", "Direxion Semiconductor 3X", MarketType.US),
        "TQQQ" to ResolvedTickerAlias("TQQQ", "ProShares UltraPro QQQ", MarketType.US),
        // KR Equities
        "삼성전자" to ResolvedTickerAlias("005930", "삼성전자", MarketType.KOSPI),
        "삼전" to ResolvedTickerAlias("005930", "삼성전자", MarketType.KOSPI),
        "SAMSUNG" to ResolvedTickerAlias("005930", "삼성전자", MarketType.KOSPI),
        "하이닉스" to ResolvedTickerAlias("000660", "SK하이닉스", MarketType.KOSPI),
        "SK하이닉스" to ResolvedTickerAlias("000660", "SK하이닉스", MarketType.KOSPI),
        "현대차" to ResolvedTickerAlias("005380", "현대차", MarketType.KOSPI),
        "네이버" to ResolvedTickerAlias("035420", "NAVER", MarketType.KOSPI),
        "카카오" to ResolvedTickerAlias("035720", "카카오", MarketType.KOSPI),
        "셀트리온" to ResolvedTickerAlias("068270", "셀트리온", MarketType.KOSPI),
        "에코프로" to ResolvedTickerAlias("086520", "에코프로", MarketType.KOSDAQ),
        "에코프로비엠" to ResolvedTickerAlias("247540", "에코프로비엠", MarketType.KOSDAQ),
        "알테오젠" to ResolvedTickerAlias("196170", "알테오젠", MarketType.KOSDAQ),
        "한화에어로스페이스" to ResolvedTickerAlias("012450", "한화에어로스페이스", MarketType.KOSPI),
        // Crypto
        "비트코인" to ResolvedTickerAlias("BTC-USD", "비트코인 (BTC)", MarketType.CRYPTO),
        "비트" to ResolvedTickerAlias("BTC-USD", "비트코인 (BTC)", MarketType.CRYPTO),
        "BTC" to ResolvedTickerAlias("BTC-USD", "비트코인 (BTC)", MarketType.CRYPTO),
        "이더리움" to ResolvedTickerAlias("ETH-USD", "이더리움 (ETH)", MarketType.CRYPTO),
        "이더" to ResolvedTickerAlias("ETH-USD", "이더리움 (ETH)", MarketType.CRYPTO),
        "ETH" to ResolvedTickerAlias("ETH-USD", "이더리움 (ETH)", MarketType.CRYPTO),
        "솔라나" to ResolvedTickerAlias("SOL-USD", "솔라나 (SOL)", MarketType.CRYPTO),
        "SOL" to ResolvedTickerAlias("SOL-USD", "솔라나 (SOL)", MarketType.CRYPTO),
        "리플" to ResolvedTickerAlias("XRP-USD", "리플 (XRP)", MarketType.CRYPTO),
        "XRP" to ResolvedTickerAlias("XRP-USD", "리플 (XRP)", MarketType.CRYPTO),
        "도지" to ResolvedTickerAlias("DOGE-USD", "도지코인 (DOGE)", MarketType.CRYPTO),
        "도지코인" to ResolvedTickerAlias("DOGE-USD", "도지코인 (DOGE)", MarketType.CRYPTO),
        "DOGE" to ResolvedTickerAlias("DOGE-USD", "도지코인 (DOGE)", MarketType.CRYPTO),
        "에이다" to ResolvedTickerAlias("ADA-USD", "에이다 (ADA)", MarketType.CRYPTO),
        "ADA" to ResolvedTickerAlias("ADA-USD", "에이다 (ADA)", MarketType.CRYPTO),
        "비앤비" to ResolvedTickerAlias("BNB-USD", "바이낸스코인 (BNB)", MarketType.CRYPTO),
        "BNB" to ResolvedTickerAlias("BNB-USD", "바이낸스코인 (BNB)", MarketType.CRYPTO),
        "아발란체" to ResolvedTickerAlias("AVAX-USD", "아발란체 (AVAX)", MarketType.CRYPTO),
        "AVAX" to ResolvedTickerAlias("AVAX-USD", "아발란체 (AVAX)", MarketType.CRYPTO),
        "수이" to ResolvedTickerAlias("SUI20947-USD", "수이 (SUI)", MarketType.CRYPTO)
    )

    fun resolve(query: String): ResolvedTickerAlias? {
        val clean = query.trim()
        if (clean.isEmpty()) return null
        return aliases[clean] ?: aliases[clean.uppercase()]
    }
}

/**
 * Deterministic offline fallback quote & OHLCV candle generator used ONLY when
 * Yahoo Finance is unreachable AND no Room cache exists yet.
 */
object OfflineMarketFallback {
    private val referencePrices: Map<String, Pair<Double, Double>> = mapOf(
        "005930" to (74800.0 to 1.45),
        "000660" to (196500.0 to 2.34),
        "373220" to (388500.0 to -0.77),
        "005380" to (246000.0 to 1.03),
        "035420" to (189400.0 to -0.52),
        "068270" to (184200.0 to 0.88),
        "247540" to (162500.0 to -1.85),
        "035720" to (43200.0 to -1.14),
        "005490" to (341000.0 to 0.59),
        "086520" to (84600.0 to -2.10),
        "NVDA" to (136.40 to 3.12),
        "AAPL" to (229.80 to 0.94),
        "TSLA" to (258.60 to -1.62),
        "MSFT" to (428.50 to 1.28),
        "GOOGL" to (174.20 to 0.65),
        "AMZN" to (206.90 to 1.74),
        "BTC-USD" to (96420.0 to 2.85),
        "ETH-USD" to (3420.0 to 1.92),
        "SOL-USD" to (218.40 to 4.15),
        "XRP-USD" to (2.38 to -0.84),
        "DOGE-USD" to (0.392 to 1.55)
    )

    fun hydrateIfZero(stock: Stock): Stock {
        if (stock.currentPrice > 0.0) return stock
        val (refPrice, refRate) = referencePrices[stock.symbol.uppercase()] ?: run {
            val seed = (stock.symbol.hashCode() and 0x7FFF)
            val fallbackPrice = if (stock.market == MarketType.KOSPI || stock.market == MarketType.KOSDAQ) {
                25000.0 + (seed % 90) * 1000.0
            } else {
                45.0 + (seed % 260).toDouble()
            }
            fallbackPrice to (((seed % 70) - 30) / 10.0)
        }
        val prev = refPrice / (1.0 + refRate / 100.0)
        val diff = refPrice - prev
        val vol = 3_500_000L + (abs(stock.symbol.hashCode()) % 12_000_000L)
        return stock.copy(
            currentPrice = refPrice,
            changePrice = diff,
            changeRate = refRate,
            openPrice = (prev + refPrice) * 0.5,
            highPrice = maxOf(prev, refPrice) * 1.012,
            lowPrice = minOf(prev, refPrice) * 0.988,
            prevClosePrice = prev,
            volume = vol,
            tradingValue = (refPrice * vol).toLong()
        )
    }

    fun synthesizeCandles(stock: Stock, timeframe: ChartTimeframe, count: Int = 90): List<Candle> {
        val hydrated = hydrateIfZero(stock)
        val anchor = hydrated.currentPrice.coerceAtLeast(1.0)
        val stepMs = timeframe.minutes.toLong().coerceAtLeast(1L) * 60_000L
        val now = System.currentTimeMillis()
        val seed = (stock.symbol.hashCode() and 0xFFFF).toDouble()
        val list = ArrayList<Candle>(count)
        var price = anchor * 0.92
        for (i in 0 until count) {
            val ts = now - (count - 1 - i) * stepMs
            val wave = kotlin.math.sin((i + seed * 0.01) * 0.28) * 0.014 +
                kotlin.math.cos((i + seed * 0.02) * 0.11) * 0.008
            val open = price
            val targetClose = if (i == count - 1) anchor else (open * (1.0 + wave + 0.0009)).coerceAtLeast(anchor * 0.5)
            val high = maxOf(open, targetClose) * 1.008
            val low = minOf(open, targetClose) * 0.992
            val vol = (hydrated.volume.coerceAtLeast(100_000L) / 20L) * (10 + (i % 9)) / 10L
            list.add(Candle(ts, open, high, low, targetClose, vol))
            price = targetClose
        }
        return list
    }
}

class MarketDataRemoteSource {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor(Interceptor { chain ->
            val req = chain.request().newBuilder()
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "application/json, text/plain, */*")
                .header("Accept-Language", "ko-KR,ko;q=0.9,en-US;q=0.8,en;q=0.7")
                .build()
            chain.proceed(req)
        })
        .build()

    private val primaryApi: YahooFinanceApi = Retrofit.Builder()
        .baseUrl("https://query1.finance.yahoo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(YahooFinanceApi::class.java)

    private val fallbackApi: YahooFinanceApi = Retrofit.Builder()
        .baseUrl("https://query2.finance.yahoo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(YahooFinanceApi::class.java)

    fun toYahooTicker(symbol: String, market: MarketType): String {
        val trimmed = symbol.trim().uppercase()
        if (trimmed.contains(".") || trimmed.startsWith("^")) return trimmed
        return when (market) {
            MarketType.KOSPI -> if (trimmed.all { it.isDigit() }) "$trimmed.KS" else trimmed
            MarketType.KOSDAQ -> if (trimmed.all { it.isDigit() }) "$trimmed.KQ" else trimmed
            MarketType.CRYPTO -> if (trimmed.contains("-")) trimmed else "$trimmed-USD"
            MarketType.US, MarketType.ALL -> trimmed
        }
    }

    private suspend fun getChartWithFailover(
        yahooSymbol: String,
        interval: String,
        range: String
    ): YahooChartResult? = withContext(Dispatchers.IO) {
        val primaryResult = runCatching {
            primaryApi.getChart(yahooSymbol, interval, range).chart?.result?.firstOrNull()
        }.getOrNull()

        if (primaryResult != null) return@withContext primaryResult

        runCatching {
            fallbackApi.getChart(yahooSymbol, interval, range).chart?.result?.firstOrNull()
        }.getOrNull()
    }

    private suspend fun getChartByPeriodWithFailover(
        yahooSymbol: String,
        interval: String,
        period1: Long,
        period2: Long
    ): YahooChartResult? = withContext(Dispatchers.IO) {
        val primaryResult = runCatching {
            primaryApi.getChartByPeriod(yahooSymbol, interval, period1, period2).chart?.result?.firstOrNull()
        }.getOrNull()

        if (primaryResult != null) return@withContext primaryResult

        runCatching {
            fallbackApi.getChartByPeriod(yahooSymbol, interval, period1, period2).chart?.result?.firstOrNull()
        }.getOrNull()
    }

    suspend fun fetchLiveQuote(stock: Stock): QuoteSnapshot? {
        val ticker = toYahooTicker(stock.symbol, stock.market)
        val result = getChartWithFailover(ticker, interval = "1d", range = "1mo") ?: return null
        val meta = result.meta ?: return null
        val candles = parseCandles(result)
        val lastCandle = candles.lastOrNull()

        val currentPrice = meta.regularMarketPrice
            ?: lastCandle?.close
            ?: return null

        val prevClose = resolvePreviousClose(meta, candles, currentPrice)
        val openPrice = lastCandle?.open ?: prevClose
        val highPrice = meta.regularMarketDayHigh
            ?: lastCandle?.high?.let { maxOf(it, currentPrice) }
            ?: maxOf(openPrice, currentPrice)
        val lowPrice = meta.regularMarketDayLow
            ?: lastCandle?.low?.let { minOf(it, currentPrice) }
            ?: minOf(openPrice, currentPrice)
        val volume = meta.regularMarketVolume ?: lastCandle?.volume ?: stock.volume

        val changePrice = currentPrice - prevClose
        val changeRate = if (prevClose > 0.0) (changePrice / prevClose) * 100.0 else 0.0

        val updatedStock = stock.copy(
            currentPrice = currentPrice,
            changePrice = changePrice,
            changeRate = changeRate,
            openPrice = openPrice,
            highPrice = highPrice,
            lowPrice = lowPrice,
            prevClosePrice = prevClose,
            volume = volume,
            tradingValue = (currentPrice * volume).toLong(),
            high52w = meta.fiftyTwoWeekHigh ?: stock.high52w,
            low52w = meta.fiftyTwoWeekLow ?: stock.low52w
        )

        val sparkline = candles.takeLast(14).map { it.close }
        return QuoteSnapshot(stock = updatedStock, sparkline = sparkline)
    }

    suspend fun fetchUsdKrwRate(): Double? {
        val result = getChartWithFailover("KRW=X", interval = "1d", range = "5d") ?: return null
        val metaPrice = result.meta?.regularMarketPrice?.takeIf { it > 500.0 }
        if (metaPrice != null) return metaPrice
        return parseCandles(result).lastOrNull()?.close?.takeIf { it > 500.0 }
    }

    suspend fun fetchStockNews(stock: Stock, limit: Int = 8): List<StockNewsArticle> = withContext(Dispatchers.IO) {
        val isKoreanEquity = stock.market == MarketType.KOSPI || stock.market == MarketType.KOSDAQ
        if (isKoreanEquity) {
            val krNews = fetchGoogleNewsKrRss(stock.name.substringBefore(" (").trim(), limit)
            if (krNews.isNotEmpty()) return@withContext krNews
        }

        val ticker = toYahooTicker(stock.symbol, stock.market)
        val queries = buildList {
            add(ticker)
            if (stock.symbol != ticker) add(stock.symbol)
            val cleanName = stock.name.substringBefore(" (").trim()
            if (cleanName.isNotEmpty() && !cleanName.equals(stock.symbol, ignoreCase = true)) {
                add(cleanName)
            }
        }
        for (q in queries) {
            val resp = runCatching {
                primaryApi.searchSymbols(query = q, quotesCount = 0, newsCount = limit)
            }.getOrNull() ?: runCatching {
                fallbackApi.searchSymbols(query = q, quotesCount = 0, newsCount = limit)
            }.getOrNull()

            val items = resp?.news.orEmpty()
                .mapNotNull { n ->
                    val title = n.title?.trim().orEmpty()
                    if (title.isEmpty()) return@mapNotNull null
                    StockNewsArticle(
                        id = n.uuid?.takeIf { it.isNotBlank() } ?: "${q}_${title.hashCode()}",
                        title = title,
                        publisher = n.publisher?.trim().takeIf { !it.isNullOrEmpty() } ?: "Yahoo Finance",
                        link = n.link?.trim().orEmpty(),
                        publishedAtMillis = (n.providerPublishTime ?: 0L) * 1000L
                    )
                }
                .distinctBy { it.title }
                .take(limit)

            if (items.isNotEmpty()) return@withContext items
        }

        // Fallback to Google News KR RSS if Yahoo returns empty for any asset
        val fallbackName = stock.name.substringBefore(" (").trim().ifBlank { stock.symbol }
        fetchGoogleNewsKrRss(fallbackName, limit)
    }

    private fun fetchGoogleNewsKrRss(stockName: String, limit: Int): List<StockNewsArticle> {
        if (stockName.isBlank()) return emptyList()
        return runCatching {
            val encoded = URLEncoder.encode("$stockName 주가", "UTF-8")
            val url = "https://news.google.com/rss/search?q=$encoded&hl=ko&gl=KR&ceid=KR:ko"
            val req = Request.Builder().url(url).build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val xml = resp.body?.string().orEmpty()
                parseGoogleNewsRssXml(xml, limit)
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private val ITEM_REGEX = Regex("""<item>(.*?)</item>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val TITLE_REGEX = Regex("""<title>(?:<!\[CDATA\[)?(.*?)(?:\]\]>)?</title>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val LINK_REGEX = Regex("""<link>(.*?)</link>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val SOURCE_REGEX = Regex("""<source[^>]*>(?:<!\[CDATA\[)?(.*?)(?:\]\]>)?</source>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        private val PUBDATE_REGEX = Regex("""<pubDate>(.*?)</pubDate>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

        internal fun parseGoogleNewsRssXml(xml: String, limit: Int = 8): List<StockNewsArticle> {
            if (xml.isBlank()) return emptyList()
            val rfcFmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.ENGLISH)
            val results = mutableListOf<StockNewsArticle>()
            for (match in ITEM_REGEX.findAll(xml)) {
                val block = match.groupValues[1]
                val rawTitle = TITLE_REGEX.find(block)?.groupValues?.get(1)?.trim().orEmpty()
                    .replace("&amp;", "&")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                if (rawTitle.isBlank()) continue
                val link = LINK_REGEX.find(block)?.groupValues?.get(1)?.trim().orEmpty()
                val source = SOURCE_REGEX.find(block)?.groupValues?.get(1)?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: rawTitle.substringAfterLast(" - ", "Google 뉴스")
                val cleanTitle = rawTitle.substringBeforeLast(" - $source").trim().ifBlank { rawTitle }
                val pubRaw = PUBDATE_REGEX.find(block)?.groupValues?.get(1)?.trim().orEmpty()
                val pubMs = runCatching { rfcFmt.parse(pubRaw)?.time ?: 0L }.getOrDefault(0L)

                results.add(
                    StockNewsArticle(
                        id = "gn_${cleanTitle.hashCode()}",
                        title = cleanTitle,
                        publisher = source,
                        link = link,
                        publishedAtMillis = pubMs
                    )
                )
                if (results.size >= limit) break
            }
            return results.distinctBy { it.title }
        }
    }

    suspend fun fetchMarketIndex(yahooSymbol: String, title: String): MarketIndex? {
        val result = getChartWithFailover(yahooSymbol, interval = "1d", range = "1mo") ?: return null
        val meta = result.meta ?: return null
        val candles = parseCandles(result)
        val price = meta.regularMarketPrice ?: candles.lastOrNull()?.close ?: return null
        val prevClose = resolvePreviousClose(meta, candles, price)
        val changeRate = if (prevClose > 0.0) ((price - prevClose) / prevClose) * 100.0 else 0.0
        val sparkline = candles.takeLast(12).map { it.close }
        return MarketIndex(
            symbol = yahooSymbol,
            title = title,
            price = price,
            changeRate = changeRate,
            sparkline = sparkline
        )
    }

    fun resolveYahooRange(
        timeframe: ChartTimeframe,
        customDays: Int = 1,
        lookbackYears: Int? = null
    ): String {
        if (lookbackYears != null) {
            val years = lookbackYears.coerceIn(1, 20)
            return when (timeframe) {
                ChartTimeframe.M1 -> "5d"
                ChartTimeframe.M5, ChartTimeframe.M15 -> "1mo"
                ChartTimeframe.H1 -> if (years >= 2) "2y" else "1y"
                else -> if (years <= 5) "p5y" else "p20y"
            }
        }
        return when (timeframe) {
            ChartTimeframe.M1 -> "5d"
            ChartTimeframe.M5 -> "5d"
            ChartTimeframe.M15 -> "5d"
            ChartTimeframe.H1 -> "1mo"
            ChartTimeframe.DAILY -> "6mo"
            ChartTimeframe.D2, ChartTimeframe.D3 -> "1y"
            ChartTimeframe.D5, ChartTimeframe.D10 -> "2y"
            ChartTimeframe.WEEKLY -> "2y"
            ChartTimeframe.MONTHLY -> "5y"
            ChartTimeframe.YEARLY -> "max"
            ChartTimeframe.CUSTOM_DAYS -> when {
                customDays <= 5 -> "1y"
                customDays <= 20 -> "2y"
                else -> "5y"
            }
        }
    }

    suspend fun fetchCandles(
        stock: Stock,
        timeframe: ChartTimeframe,
        customDays: Int = 1,
        lookbackYears: Int? = null
    ): List<Candle> {
        val ticker = toYahooTicker(stock.symbol, stock.market)
        val interval = when (timeframe) {
            ChartTimeframe.M1 -> "1m"
            ChartTimeframe.M5 -> "5m"
            ChartTimeframe.M15 -> "15m"
            ChartTimeframe.H1 -> "60m"
            ChartTimeframe.DAILY,
            ChartTimeframe.D2,
            ChartTimeframe.D3,
            ChartTimeframe.D5,
            ChartTimeframe.D10,
            ChartTimeframe.CUSTOM_DAYS -> "1d"
            ChartTimeframe.WEEKLY -> "1wk"
            ChartTimeframe.MONTHLY,
            ChartTimeframe.YEARLY -> "1mo"
        }
        val range = resolveYahooRange(timeframe, customDays, lookbackYears)

        val result = if (range == "p5y" || range == "p20y") {
            val nowSec = System.currentTimeMillis() / 1000L
            val fetchYears = if (range == "p5y") 5.6 else 20.6
            val period1 = (nowSec - (fetchYears * 365.25 * 86400.0).toLong()).coerceAtLeast(0L)
            getChartByPeriodWithFailover(ticker, interval = interval, period1 = period1, period2 = nowSec)
                ?: getChartWithFailover(ticker, interval = interval, range = if (range == "p5y") "5y" else "max")
        } else {
            getChartWithFailover(ticker, interval = interval, range = range)
        } ?: return emptyList()
        val rawCandles = parseCandles(result)
        if (rawCandles.isEmpty()) return emptyList()

        return when (timeframe) {
            ChartTimeframe.D2 -> aggregateByCount(rawCandles, 2)
            ChartTimeframe.D3 -> aggregateByCount(rawCandles, 3)
            ChartTimeframe.D5 -> aggregateByCount(rawCandles, 5)
            ChartTimeframe.D10 -> aggregateByCount(rawCandles, 10)
            ChartTimeframe.CUSTOM_DAYS -> aggregateByCount(rawCandles, customDays.coerceAtLeast(1))
            ChartTimeframe.YEARLY -> aggregateByYear(rawCandles)
            else -> rawCandles
        }
    }

    suspend fun searchRemoteStocks(query: String): List<Stock> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()

        val aliasHit = StockQueryAliasResolver.resolve(cleanQuery)
        if (aliasHit != null) {
            val stub = Stock(
                symbol = aliasHit.domainSymbol,
                name = aliasHit.displayName,
                market = aliasHit.market,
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
            fetchLiveQuote(stub)?.let { return@withContext listOf(it.stock) }
            // Offline fallback when Yahoo API is unreachable for a known alias
            return@withContext listOf(OfflineMarketFallback.hydrateIfZero(stub))
        }

        val response = runCatching { primaryApi.searchSymbols(cleanQuery) }.getOrNull()
            ?: runCatching { fallbackApi.searchSymbols(cleanQuery) }.getOrNull()
            ?: return@withContext emptyList()

        val candidates = response.quotes.orEmpty()
            .filter { q ->
                val type = q.quoteType.orEmpty()
                type.equals("EQUITY", ignoreCase = true) ||
                    type.equals("ETF", ignoreCase = true) ||
                    type.equals("CRYPTOCURRENCY", ignoreCase = true)
            }
            .take(5)

        val resolved = mutableListOf<Stock>()
        for (q in candidates) {
            val rawSym = q.symbol ?: continue
            val isCrypto = q.quoteType.equals("CRYPTOCURRENCY", ignoreCase = true) ||
                rawSym.endsWith("-USD", ignoreCase = true) ||
                rawSym.endsWith("-KRW", ignoreCase = true)
            val (domainSym, market) = when {
                isCrypto -> rawSym.uppercase() to MarketType.CRYPTO
                rawSym.endsWith(".KS") -> rawSym.removeSuffix(".KS") to MarketType.KOSPI
                rawSym.endsWith(".KQ") -> rawSym.removeSuffix(".KQ") to MarketType.KOSDAQ
                else -> rawSym to MarketType.US
            }
            val displayName = q.shortname ?: q.longname ?: domainSym
            val stub = Stock(
                symbol = domainSym,
                name = displayName,
                market = market,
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
            fetchLiveQuote(stub)?.let { resolved.add(it.stock) }
        }
        resolved
    }

    private fun resolvePreviousClose(
        meta: YahooChartMeta,
        candles: List<Candle>,
        currentPrice: Double
    ): Double {
        meta.regularMarketPreviousClose?.takeIf { it > 0.0 }?.let { return it }
        meta.previousClose?.takeIf { it > 0.0 }?.let { return it }

        if (candles.size >= 2) {
            val last = candles.last()
            val marketTimeMs = (meta.regularMarketTime ?: 0L) * 1000L
            val isLastBarToday = if (marketTimeMs > 0L) {
                abs(marketTimeMs - last.timestamp) < 20L * 60L * 60L * 1000L
            } else {
                true
            }
            return if (isLastBarToday) {
                candles[candles.lastIndex - 1].close
            } else {
                last.close
            }
        }
        return meta.chartPreviousClose?.takeIf { it > 0.0 } ?: currentPrice
    }

    private fun parseCandles(result: YahooChartResult): List<Candle> {
        val timestamps = result.timestamp ?: return emptyList()
        val quote = result.indicators?.quote?.firstOrNull() ?: return emptyList()
        val opens = quote.open.orEmpty()
        val highs = quote.high.orEmpty()
        val lows = quote.low.orEmpty()
        val closes = quote.close.orEmpty()
        val volumes = quote.volume.orEmpty()

        val list = ArrayList<Candle>(timestamps.size)
        for (i in timestamps.indices) {
            val tsSec = timestamps[i] ?: continue
            val close = closes.getOrNull(i) ?: continue
            if (close <= 0.0) continue

            val open = opens.getOrNull(i)?.takeIf { it > 0.0 } ?: close
            val high = highs.getOrNull(i)?.takeIf { it > 0.0 } ?: maxOf(open, close)
            val low = lows.getOrNull(i)?.takeIf { it > 0.0 } ?: minOf(open, close)
            val vol = volumes.getOrNull(i)?.coerceAtLeast(0L) ?: 0L

            list.add(
                Candle(
                    timestamp = tsSec * 1000L,
                    open = open,
                    high = maxOf(high, open, close),
                    low = minOf(low, open, close),
                    close = close,
                    volume = vol
                )
            )
        }
        return list
    }

    private fun aggregateByCount(candles: List<Candle>, daysPerBar: Int): List<Candle> {
        if (daysPerBar <= 1 || candles.size <= 1) return candles
        return candles.chunked(daysPerBar).map { chunk ->
            Candle(
                timestamp = chunk.last().timestamp,
                open = chunk.first().open,
                high = chunk.maxOf { it.high },
                low = chunk.minOf { it.low },
                close = chunk.last().close,
                volume = chunk.sumOf { it.volume }
            )
        }
    }

    private fun aggregateByYear(candles: List<Candle>): List<Candle> {
        if (candles.isEmpty()) return emptyList()
        val cal = Calendar.getInstance()
        return candles.groupBy { c ->
            cal.timeInMillis = c.timestamp
            cal.get(Calendar.YEAR)
        }.toSortedMap().values.map { yearBars ->
            Candle(
                timestamp = yearBars.last().timestamp,
                open = yearBars.first().open,
                high = yearBars.maxOf { it.high },
                low = yearBars.minOf { it.low },
                close = yearBars.last().close,
                volume = yearBars.sumOf { it.volume }
            )
        }
    }
}
