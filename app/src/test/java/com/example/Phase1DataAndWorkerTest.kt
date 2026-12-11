package com.example

import com.example.data.local.CandleJsonCodec
import com.example.data.remote.OfflineMarketFallback
import com.example.data.remote.StockQueryAliasResolver
import com.example.model.Candle
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.Stock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1DataAndWorkerTest {

    @Test
    fun aliasResolverMapsKoreanAndEnglishUsKrCryptoQueries() {
        val msft = StockQueryAliasResolver.resolve("마이크로소프트")
        assertNotNull(msft)
        assertEquals("MSFT", msft!!.domainSymbol)
        assertEquals(MarketType.US, msft.market)

        val pltr = StockQueryAliasResolver.resolve("팔란티어")
        assertEquals("PLTR", pltr?.domainSymbol)

        val samsung = StockQueryAliasResolver.resolve("삼전")
        assertEquals("005930", samsung?.domainSymbol)
        assertEquals(MarketType.KOSPI, samsung?.market)

        val btc = StockQueryAliasResolver.resolve("비트코인")
        assertEquals("BTC-USD", btc?.domainSymbol)
        assertEquals(MarketType.CRYPTO, btc?.market)
    }

    @Test
    fun candleJsonCodecPreservesOhlcvRoundTrip() {
        val original = listOf(
            Candle(1_700_000_000_000L, 410.0, 418.5, 408.2, 416.8, 12_345_678L),
            Candle(1_700_086_400_000L, 416.8, 425.0, 415.0, 422.4, 15_900_000L)
        )
        val encoded = CandleJsonCodec.encode(original)
        val decoded = CandleJsonCodec.decode(encoded)
        assertEquals(original.size, decoded.size)
        assertEquals(original[0].close, decoded[0].close, 0.0001)
        assertEquals(original[1].volume, decoded[1].volume)
    }

    @Test
    fun offlineFallbackHydratesZeroPriceAndSynthesizesValidCandles() {
        val emptyMsft = Stock("MSFT", "Microsoft", MarketType.US, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 0L)
        val hydrated = OfflineMarketFallback.hydrateIfZero(emptyMsft)
        assertTrue(hydrated.currentPrice > 0.0)
        assertTrue(hydrated.volume > 0L)

        val candles = OfflineMarketFallback.synthesizeCandles(hydrated, ChartTimeframe.DAILY, count = 60)
        assertEquals(60, candles.size)
        assertTrue(candles.all { it.high >= it.low && it.close > 0.0 })
    }
}
