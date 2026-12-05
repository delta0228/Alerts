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
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class QuoteSnapshot(
    val stock: Stock,
    val sparkline: List<Double>
)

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

    private val cryptoQueryAliases = mapOf(
        "비트코인" to ("BTC-USD" to "비트코인 (BTC)"),
        "비트" to ("BTC-USD" to "비트코인 (BTC)"),
        "BTC" to ("BTC-USD" to "비트코인 (BTC)"),
        "이더리움" to ("ETH-USD" to "이더리움 (ETH)"),
        "이더" to ("ETH-USD" to "이더리움 (ETH)"),
        "ETH" to ("ETH-USD" to "이더리움 (ETH)"),
        "솔라나" to ("SOL-USD" to "솔라나 (SOL)"),
        "SOL" to ("SOL-USD" to "솔라나 (SOL)"),
        "리플" to ("XRP-USD" to "리플 (XRP)"),
        "XRP" to ("XRP-USD" to "리플 (XRP)"),
        "도지" to ("DOGE-USD" to "도지코인 (DOGE)"),
        "도지코인" to ("DOGE-USD" to "도지코인 (DOGE)"),
        "DOGE" to ("DOGE-USD" to "도지코인 (DOGE)"),
        "에이다" to ("ADA-USD" to "에이다 (ADA)"),
        "ADA" to ("ADA-USD" to "에이다 (ADA)"),
        "비앤비" to ("BNB-USD" to "바이낸스코인 (BNB)"),
        "BNB" to ("BNB-USD" to "바이낸스코인 (BNB)"),
        "아발란체" to ("AVAX-USD" to "아발란체 (AVAX)"),
        "AVAX" to ("AVAX-USD" to "아발란체 (AVAX)"),
        "수이" to ("SUI20947-USD" to "수이 (SUI)")
    )

    suspend fun searchRemoteStocks(query: String): List<Stock> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()

        val upperQuery = cleanQuery.uppercase()
        val aliasHit = cryptoQueryAliases[cleanQuery] ?: cryptoQueryAliases[upperQuery]
        if (aliasHit != null) {
            val (ticker, label) = aliasHit
            val stub = Stock(
                symbol = ticker,
                name = label,
                market = MarketType.CRYPTO,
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
