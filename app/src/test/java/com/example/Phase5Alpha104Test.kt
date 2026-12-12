package com.example

import com.example.data.AppDataBackupManager
import com.example.data.FavoriteGroup
import com.example.data.local.entities.HoldingEntity
import com.example.engine.DisplayCurrency
import com.example.engine.MarketSessionHelper
import com.example.engine.MarketSessionStatus
import com.example.engine.PortfolioValuationEngine
import com.example.model.AlertRule
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.RuleScope
import com.example.model.RuleType
import com.example.model.Stock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class Phase5Alpha104Test {

    @Test
    fun portfolioValuationConvertsMultiCurrencyKrwAndUsdAccurately() {
        val samsung = Stock("005930", "삼성전자", MarketType.KOSPI, 80_000.0, 2000.0, 2.56, 78_000.0, 81_000.0, 78_000.0, 78_000.0, 10_000_000L, 800_000_000_000L)
        val msft = Stock("MSFT", "Microsoft", MarketType.US, 450.0, 10.0, 2.27, 440.0, 452.0, 439.0, 440.0, 20_000_000L, 9_000_000_000L)

        val holdings = listOf(
            HoldingEntity("005930", quantity = 10.0, avgBuyPrice = 70_000.0), // cost 700,000 KRW -> val 800,000 KRW
            HoldingEntity("MSFT", quantity = 2.0, avgBuyPrice = 400.0)        // cost $800 -> val $900
        )

        val fx = 1400.0
        val krwSummary = PortfolioValuationEngine.evaluate(holdings, listOf(samsung, msft), DisplayCurrency.KRW, fx)
        // Expected KRW value: 800,000 + (900 * 1400) = 2,060,000 KRW
        // Expected KRW cost:  700,000 + (800 * 1400) = 1,820,000 KRW
        assertEquals(2_060_000.0, krwSummary.totalMarketValue, 0.01)
        assertEquals(1_820_000.0, krwSummary.totalCostBasis, 0.01)
        assertEquals(240_000.0, krwSummary.totalUnrealizedPnl, 0.01)
        assertEquals(100.0, krwSummary.items.sumOf { it.weightPct }, 0.01)

        val usdSummary = PortfolioValuationEngine.evaluate(holdings, listOf(samsung, msft), DisplayCurrency.USD, fx)
        assertEquals(2_060_000.0 / fx, usdSummary.totalMarketValue, 0.01)
    }

    @Test
    fun marketSessionHelperClassifiesKrUsAndCryptoSessionsCorrectly() {
        // Crypto is always 24H live
        assertEquals(MarketSessionStatus.CRYPTO_24H, MarketSessionHelper.currentSession(MarketType.CRYPTO))

        // Wednesday 11:00 KST -> KOSPI REGULAR
        val krMidDay = Calendar.getInstance(TimeZone.getTimeZone("Asia/Seoul")).apply {
            set(2026, Calendar.MAY, 13, 11, 0, 0)
        }.timeInMillis
        assertEquals(MarketSessionStatus.REGULAR, MarketSessionHelper.currentSession(MarketType.KOSPI, krMidDay))

        // Saturday 11:00 KST -> KOSPI CLOSED
        val krWeekend = Calendar.getInstance(TimeZone.getTimeZone("Asia/Seoul")).apply {
            set(2026, Calendar.MAY, 16, 11, 0, 0)
        }.timeInMillis
        assertEquals(MarketSessionStatus.CLOSED, MarketSessionHelper.currentSession(MarketType.KOSPI, krWeekend))

        // Wednesday 10:00 America/New_York -> US REGULAR
        val usOpen = Calendar.getInstance(TimeZone.getTimeZone("America/New_York")).apply {
            set(2026, Calendar.MAY, 13, 10, 0, 0)
        }.timeInMillis
        assertEquals(MarketSessionStatus.REGULAR, MarketSessionHelper.currentSession(MarketType.US, usOpen))

        // Wednesday 07:00 America/New_York -> US PRE_MARKET
        val usPre = Calendar.getInstance(TimeZone.getTimeZone("America/New_York")).apply {
            set(2026, Calendar.MAY, 13, 7, 0, 0)
        }.timeInMillis
        assertEquals(MarketSessionStatus.PRE_MARKET, MarketSessionHelper.currentSession(MarketType.US, usPre))
    }

    @Test
    fun backupManagerExportsAndImportsGroupsHoldingsAndRulesRoundTrip() {
        val groups = listOf(FavoriteGroup("g1", "핵심 반도체", 0xFF00E5B8L, listOf("005930", "NVDA")))
        val holdings = listOf(HoldingEntity("NVDA", 5.0, 120.5, "분할매수"))
        val rules = listOf(
            AlertRule(
                name = "NVDA RSI 과매도",
                scope = RuleScope.SPECIFIC,
                targetSymbol = "NVDA",
                targetSymbolName = "엔비디아",
                timeframe = ChartTimeframe.DAILY,
                ruleType = RuleType.RSI_OVERSOLD,
                thresholdValue = 30.0
            )
        )

        val json = AppDataBackupManager.exportToJson(groups, holdings, rules, emptyList())
        assertTrue(json.contains("핵심 반도체"))
        assertTrue(json.contains("NVDA"))

        val restored = AppDataBackupManager.importFromJson(json).getOrThrow()
        assertEquals(1, restored.favoriteGroups.size)
        assertEquals("핵심 반도체", restored.favoriteGroups.first().name)
        assertEquals(1, restored.holdings.size)
        assertEquals(120.5, restored.holdings.first().avgBuyPrice, 0.001)
        assertEquals(1, restored.alertRules.size)
        assertEquals(RuleType.RSI_OVERSOLD, restored.alertRules.first().ruleType)
    }
}
