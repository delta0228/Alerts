package com.example

import com.example.ai.NewsSentimentTone
import com.example.ai.StockNewsSummaryAgent
import com.example.data.local.entities.HoldingEntity
import com.example.data.remote.StockNewsArticle
import com.example.engine.DisplayCurrency
import com.example.engine.PortfolioValuationEngine
import com.example.model.MarketType
import com.example.model.Stock
import com.example.ui.components.TreemapSizeMetric
import com.example.ui.components.resolveTreemapWeightedItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase6NewsAndHoldingsSyncTest {

    private fun sampleStock(symbol: String, name: String, market: MarketType, price: Double, rate: Double): Stock {
        return Stock(
            symbol = symbol,
            name = name,
            market = market,
            currentPrice = price,
            changePrice = price * (rate / 100.0),
            changeRate = rate,
            openPrice = price,
            highPrice = price * 1.02,
            lowPrice = price * 0.98,
            prevClosePrice = price / (1.0 + rate / 100.0),
            volume = 10_000_000L,
            tradingValue = (price * 10_000_000L).toLong()
        )
    }

    @Test
    fun onDeviceNewsSummarizerClassifiesBullishAndBearishWithThreeBullets() {
        val nvda = sampleStock("NVDA", "엔비디아 (NVIDIA)", MarketType.US, 142.0, 3.8)
        val bullishNews = listOf(
            StockNewsArticle("1", "NVIDIA surges to record high after AI chip demand beats growth forecast", "Reuters", "https://example.com/1", 1_700_000_000_000L),
            StockNewsArticle("2", "Analysts upgrade NVDA to Buy with strong margin expansion", "Bloomberg", "https://example.com/2", 1_700_000_100_000L)
        )
        val bullSummary = StockNewsSummaryAgent.summarizeOnDevice(nvda, bullishNews)
        assertEquals(NewsSentimentTone.BULLISH, bullSummary.tone)
        assertEquals(3, bullSummary.bullets.size)
        assertEquals("ON-DEVICE", bullSummary.sourceLabel)

        val tsla = sampleStock("TSLA", "테슬라 (Tesla)", MarketType.US, 230.0, -4.1)
        val bearishNews = listOf(
            StockNewsArticle("3", "Tesla plunges on delivery miss and recall warning amid tariff risk", "WSJ", "https://example.com/3", 1_700_000_200_000L),
            StockNewsArticle("4", "Broker cuts target after weak quarterly margin decline", "CNBC", "https://example.com/4", 1_700_000_300_000L)
        )
        val bearSummary = StockNewsSummaryAgent.summarizeOnDevice(tsla, bearishNews)
        assertEquals(NewsSentimentTone.BEARISH, bearSummary.tone)
        assertEquals(3, bearSummary.bullets.size)
    }

    @Test
    fun geminiNewsJsonParserExtractsToneAndThreeBullets() {
        val raw = """
            ```json
            {
              "tone": "BULLISH",
              "bullets": [
                "AI 데이터센터 GPU 매출이 시장 예상치를 크게 상회했습니다.",
                "주요 투자은행들이 목표주가를 일제히 상향 조정했습니다.",
                "차세대 아키텍처 양산 일정이 계획대로 순항 중입니다."
              ]
            }
            ```
        """.trimIndent()
        val parsed = StockNewsSummaryAgent.parseGeminiSummaryJson(raw)
        assertEquals(NewsSentimentTone.BULLISH, parsed.tone)
        assertEquals(3, parsed.bullets.size)
        assertEquals("GEMINI AI", parsed.sourceLabel)
    }

    @Test
    fun treemapHoldingValueModeWeightsTilesByRealConvertedMarketValue() {
        val samsung = sampleStock("005930", "삼성전자", MarketType.KOSPI, 80_000.0, 1.5)
        val msft = sampleStock("MSFT", "Microsoft", MarketType.US, 450.0, 2.0)
        val aapl = sampleStock("AAPL", "Apple", MarketType.US, 230.0, -0.5)

        val holdings = listOf(
            HoldingEntity("005930", quantity = 10.0, avgBuyPrice = 70_000.0), // 800,000 KRW (+14.29%)
            HoldingEntity("MSFT", quantity = 4.0, avgBuyPrice = 400.0)        // $1,800 * 1400 = 2,520,000 KRW (+12.5%)
        )
        val summary = PortfolioValuationEngine.evaluate(
            holdings = holdings,
            stocks = listOf(samsung, msft, aapl),
            displayCurrency = DisplayCurrency.KRW,
            usdKrwRate = 1400.0
        )

        val items = resolveTreemapWeightedItems(
            stocks = listOf(samsung, msft, aapl),
            metric = TreemapSizeMetric.HOLDING_VALUE,
            portfolioSummary = summary
        )
        // Only the 2 held stocks appear in HOLDING_VALUE mode, with MSFT > Samsung by real KRW value
        assertEquals(2, items.size)
        assertEquals("MSFT", items[0].stock.symbol)
        assertEquals(2_520_000f, items[0].weight, 1f)
        assertTrue(items[0].displayRatePct > 12.0) // unrealized P&L %, not daily changeRate (2.0%)
        assertEquals("005930", items[1].stock.symbol)
        assertEquals(800_000f, items[1].weight, 1f)
    }
}
