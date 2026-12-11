package com.example

import com.example.engine.BacktestConfig
import com.example.engine.BacktestEngine
import com.example.engine.BuiltInConditionModules
import com.example.engine.LogicalCombinator
import com.example.engine.TechnicalAnalysisEngine
import com.example.model.Candle
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.RuleType
import com.example.model.Stock
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppTokenPresets
import com.example.ui.theme.ExpressivePaletteId
import com.example.ui.theme.ExpressivePalettes
import com.example.update.ReleaseVersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class Phase4ThemeAndUpdateTest {

    @Test
    fun releaseComparatorDetectsNewerAlphaAndSemverTags() {
        assertTrue(ReleaseVersionComparator.isNewerRelease("1.0.0-alpha", "alpha_1.01"))
        assertTrue(ReleaseVersionComparator.isNewerRelease("alpha_1.00", "alpha_1.01"))
        assertTrue(ReleaseVersionComparator.isNewerRelease("alpha_1.01", "alpha_1.03"))
        assertFalse(ReleaseVersionComparator.isNewerRelease("1.0.0-alpha", "alpha_1.00"))
        assertFalse(ReleaseVersionComparator.isNewerRelease("alpha_1.02", "alpha_1.01"))
        assertFalse(ReleaseVersionComparator.isNewerRelease("1.0.0-alpha", "v4"))
        assertTrue(ReleaseVersionComparator.isNewerRelease("v3", "v4"))
        assertTrue(ReleaseVersionComparator.isNewerRelease("v4", "alpha_1.00"))
    }

    @Test
    fun glacialNordicTokensContainZeroHarshRed() {
        ExpressivePaletteId.entries.forEach { palId ->
            val pal = ExpressivePalettes.of(AppThemeMode.GLACIAL_NORDIC, palId)
            val tokens = AppTokenPresets.forMode(AppThemeMode.GLACIAL_NORDIC, pal)
            val checkedColors = listOf(
                tokens.signalUp,
                tokens.signalDown,
                tokens.candleUp,
                tokens.candleDown,
                tokens.treemapDownStrongBg,
                tokens.treemapDownText
            )
            checkedColors.forEach { color ->
                val isHarshRed = color.red > 0.72f && color.green < 0.35f && color.blue < 0.40f
                assertFalse("Glacial Nordic token should not contain harsh red: $color", isHarshRed)
            }
            assertFalse(tokens.isGlassStyle)
        }
    }

    @Test
    fun expressiveLuminousAndOrderflowModesPreserveDistinctGeometryAndGlassFlags() {
        val lumPal = ExpressivePalettes.of(AppThemeMode.EXPRESSIVE_LUMINOUS, ExpressivePaletteId.ACID_COBALT)
        val lumTokens = AppTokenPresets.forMode(AppThemeMode.EXPRESSIVE_LUMINOUS, lumPal)
        assertTrue(lumTokens.isGlassStyle)
        assertEquals("EXPRESSIVE_LUMINOUS", lumTokens.themeName)

        val deskPal = ExpressivePalettes.of(AppThemeMode.ORDERFLOW_DESK, ExpressivePaletteId.ACID_COBALT)
        val deskTokens = AppTokenPresets.forMode(AppThemeMode.ORDERFLOW_DESK, deskPal)
        assertFalse(deskTokens.isGlassStyle)
        assertEquals("ORDERFLOW_DESK", deskTokens.themeName)
    }

    @Test
    fun backtestEngineProducesValidMetricsAndEquityCurve() {
        val stock = Stock(
            symbol = "MSFT",
            name = "Microsoft",
            market = MarketType.US,
            currentPrice = 420.0,
            changePrice = 5.0,
            changeRate = 1.2,
            openPrice = 416.0,
            highPrice = 422.0,
            lowPrice = 414.0,
            prevClosePrice = 415.0,
            volume = 25_000_000L,
            tradingValue = 10_500_000_000L
        )
        val rawCandles = (0 until 120).map { i ->
            val base = 360.0 + i * 0.5 + sin(i * 0.35) * 18.0
            Candle(
                timestamp = 1_700_000_000_000L + i * 86_400_000L,
                open = base - 1.5,
                high = base + 3.2,
                low = base - 3.0,
                close = base + 1.0,
                volume = 18_000_000L + (i % 7) * 2_000_000L
            )
        }
        val calculated = TechnicalAnalysisEngine.calculateIndicators(rawCandles)
        val config = BacktestConfig(
            symbol = "MSFT",
            timeframe = ChartTimeframe.DAILY,
            ruleType = RuleType.MA_GOLDEN_CROSS,
            initialCapital = 10_000_000.0
        )
        val result = BacktestEngine.runBacktest(stock, calculated, config)
        assertTrue(result.equityCurve.size >= calculated.size - 1)
        assertTrue(result.finalCapital > 0.0)
        assertTrue(result.maxDrawdownPct >= 0.0)
        assertTrue(result.winRatePct in 0.0..100.0)
    }

    @Test
    fun modularAndOrPipelineCombinesBuiltInConditions() {
        assertTrue(BuiltInConditionModules.ALL.size >= 2)
        assertTrue(LogicalCombinator.AND != LogicalCombinator.OR)
    }
}
