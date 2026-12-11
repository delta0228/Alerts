package com.example

import com.example.engine.RuleEvaluationEngine
import com.example.engine.TechnicalAnalysisEngine
import com.example.model.AlertRule
import com.example.model.Candle
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.RuleScope
import com.example.model.RuleType
import com.example.model.Stock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StockAlertEngineTest {

    private fun sampleStock(
        symbol: String = "005930",
        name: String = "삼성전자",
        currentPrice: Double = 75000.0,
        prevClose: Double = 70000.0
    ): Stock {
        val diff = currentPrice - prevClose
        val rate = if (prevClose > 0.0) (diff / prevClose) * 100.0 else 0.0
        return Stock(
            symbol = symbol,
            name = name,
            market = MarketType.KOSPI,
            currentPrice = currentPrice,
            changePrice = diff,
            changeRate = rate,
            openPrice = prevClose + 1000.0,
            highPrice = currentPrice + 500.0,
            lowPrice = prevClose + 500.0,
            prevClosePrice = prevClose,
            volume = 15_000_000L,
            tradingValue = (currentPrice * 15_000_000L).toLong()
        )
    }

    @Test
    fun testSmaCalculation() {
        val prices = listOf(10.0, 20.0, 30.0, 40.0, 50.0)
        val smaSeries = TechnicalAnalysisEngine.calculateSMA(prices, 5)
        assertEquals(30.0, smaSeries.last()!!, 0.001)
    }

    @Test
    fun testRsiCalculation() {
        val prices = listOf(
            44.34, 44.09, 44.15, 43.61, 44.33, 44.83, 45.10,
            45.42, 45.84, 46.08, 45.89, 46.03, 45.61, 46.28, 46.28
        )
        val rsiSeries = TechnicalAnalysisEngine.calculateRSI(prices, 14)
        val latestRsi = rsiSeries.last()
        assertNotNull(latestRsi)
        assertTrue(latestRsi!! > 0.0 && latestRsi < 100.0)
    }

    @Test
    fun testBollingerBandsCalculation() {
        val prices = (1..20).map { 100.0 + it }
        val (upper, middle, lower) = TechnicalAnalysisEngine.calculateBollingerBands(prices, 20, 2.0)
        val u = upper.last()!!
        val m = middle.last()!!
        val l = lower.last()!!
        assertTrue(u > m)
        assertTrue(m > l)
    }

    @Test
    fun testMacdCalculation() {
        val prices = (1..35).map { 100.0 + it * 1.5 }
        val (macdLine, signalLine, hist) = TechnicalAnalysisEngine.calculateMACD(prices, 12, 26, 9)
        assertNotNull(macdLine.last())
        assertNotNull(signalLine.last())
        assertNotNull(hist.last())
    }

    @Test
    fun testPriceAboveRuleEvaluation() {
        val stock = sampleStock(currentPrice = 75000.0, prevClose = 70000.0)
        val rule = AlertRule(
            id = 1,
            name = "목표가 돌파",
            scope = RuleScope.SPECIFIC,
            targetSymbol = "005930",
            timeframe = ChartTimeframe.M5,
            ruleType = RuleType.PRICE_ABOVE,
            thresholdValue = 74000.0
        )
        val candles = TechnicalAnalysisEngine.calculateIndicators(
            listOf(
                Candle(1000, 71000.0, 73000.0, 70500.0, 72000.0, 500000),
                Candle(2000, 72000.0, 75500.0, 71500.0, 75000.0, 600000)
            )
        )
        val history = RuleEvaluationEngine.evaluateRule(rule, stock, candles)
        assertNotNull(history)
    }

    @Test
    fun testCooldownSuppression() {
        val now = System.currentTimeMillis()
        val rule = AlertRule(
            id = 1,
            name = "쿨다운 테스트",
            scope = RuleScope.SPECIFIC,
            targetSymbol = "005930",
            timeframe = ChartTimeframe.M5,
            ruleType = RuleType.PRICE_ABOVE,
            thresholdValue = 70000.0,
            cooldownMinutes = 30,
            lastTriggeredAt = now - (10 * 60 * 1000)
        )
        val stock = sampleStock(currentPrice = 75000.0, prevClose = 70000.0)
        val candles = TechnicalAnalysisEngine.calculateIndicators(
            listOf(Candle(1000, 70000.0, 76000.0, 70000.0, 75000.0, 10000))
        )
        val history = RuleEvaluationEngine.evaluateRule(rule, stock, candles, now)
        assertNull(history)
    }

    @Test
    fun testVolumeSurgeUsesSameTimeframeBarVolumeNotDailyCumulative() {
        // Daily stock.volume = 17,600,000 shares, while each 5-minute candle averages ~100,000 shares.
        // Latest 5m candle is 110,000 (1.1x) -> MUST NOT trigger a 2.0x surge alert!
        val stock = sampleStock(currentPrice = 75000.0, prevClose = 74000.0).copy(volume = 17_600_000L)
        val rule = AlertRule(
            id = 2,
            name = "5분봉 거래량 2배",
            scope = RuleScope.SPECIFIC,
            targetSymbol = "005930",
            timeframe = ChartTimeframe.M5,
            ruleType = RuleType.VOLUME_SURGE,
            thresholdValue = 2.0
        )
        val normalBars = (1..25).map { i ->
            Candle(
                timestamp = i * 300_000L,
                open = 74800.0,
                high = 75100.0,
                low = 74700.0,
                close = 75000.0,
                volume = if (i == 25) 110_000L else 100_000L
            )
        }
        val calcNormal = TechnicalAnalysisEngine.calculateIndicators(normalBars)
        assertNull(RuleEvaluationEngine.evaluateRule(rule, stock, calcNormal))

        // Genuine 2.5x bar spike (250,000 vs 100,000 prior 20-bar avg) -> SHOULD trigger cleanly!
        val spikeBars = normalBars.dropLast(1) + normalBars.last().copy(volume = 250_000L)
        val calcSpike = TechnicalAnalysisEngine.calculateIndicators(spikeBars)
        val triggered = RuleEvaluationEngine.evaluateRule(rule, stock, calcSpike)
        assertNotNull(triggered)
        assertTrue(triggered!!.message.contains("2.5배"))
        assertTrue(triggered.message.contains("직전 20봉 평균"))
    }

    @Test
    fun testCryptoVolumeFormatsAsUsdInsteadOfShares() {
        val btc = Stock(
            symbol = "BTC-USD",
            name = "비트코인 (BTC)",
            market = MarketType.CRYPTO,
            currentPrice = 96000.0,
            changePrice = 1200.0,
            changeRate = 1.26,
            openPrice = 94800.0,
            highPrice = 96500.0,
            lowPrice = 94500.0,
            prevClosePrice = 94800.0,
            volume = 26_000_000_000L,
            tradingValue = 26_000_000_000L
        )
        val rule = AlertRule(
            id = 3,
            name = "BTC 거래량 2배",
            scope = RuleScope.SPECIFIC,
            targetSymbol = "BTC-USD",
            timeframe = ChartTimeframe.DAILY,
            ruleType = RuleType.VOLUME_SURGE,
            thresholdValue = 2.0
        )
        val bars = (1..22).map { i ->
            Candle(
                timestamp = i * 86_400_000L,
                open = 95000.0,
                high = 96500.0,
                low = 94000.0,
                close = 96000.0,
                volume = if (i == 22) 26_000_000_000L else 10_000_000_000L
            )
        }
        val calc = TechnicalAnalysisEngine.calculateIndicators(bars)
        val triggered = RuleEvaluationEngine.evaluateRule(rule, btc, calc)
        assertNotNull(triggered)
        assertTrue("Crypto volume should format in USD, not 주: ${triggered!!.message}", triggered.message.contains("$"))
        assertTrue(!triggered.message.contains("주"))
    }
}
