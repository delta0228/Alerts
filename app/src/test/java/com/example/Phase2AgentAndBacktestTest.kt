package com.example

import com.example.ai.ConditionModuleAgent
import com.example.engine.BacktestConfig
import com.example.engine.BacktestEngine
import com.example.engine.LogicalCombinator
import com.example.engine.TechnicalAnalysisEngine
import com.example.model.Candle
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.RuleType
import com.example.model.Stock
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class Phase2AgentAndBacktestTest {

    @Test
    fun backtestEngineComputesSharpePayoffAndAppliesFeeSlippageDrag() {
        val stock = Stock(
            symbol = "NVDA",
            name = "NVIDIA",
            market = MarketType.US,
            currentPrice = 138.0,
            changePrice = 3.0,
            changeRate = 2.2,
            openPrice = 135.0,
            highPrice = 139.0,
            lowPrice = 134.0,
            prevClosePrice = 135.0,
            volume = 45_000_000L,
            tradingValue = 6_210_000_000L
        )
        val raw = (0 until 180).map { i ->
            val p = 90.0 + i * 0.25 + sin(i * 0.42) * 14.0
            Candle(
                timestamp = 1_700_000_000_000L + i * 86_400_000L,
                open = p - 0.8,
                high = p + 2.4,
                low = p - 2.2,
                close = p + 0.6,
                volume = 30_000_000L + (i % 5) * 4_000_000L
            )
        }
        val calculated = TechnicalAnalysisEngine.calculateIndicators(raw)

        val zeroCost = BacktestEngine.runBacktest(
            stock = stock,
            candles = calculated,
            config = BacktestConfig(
                symbol = "NVDA",
                timeframe = ChartTimeframe.DAILY,
                ruleType = RuleType.MA_GOLDEN_CROSS,
                feeRatePct = 0.0,
                slippagePct = 0.0
            )
        )
        val highCost = BacktestEngine.runBacktest(
            stock = stock,
            candles = calculated,
            config = BacktestConfig(
                symbol = "NVDA",
                timeframe = ChartTimeframe.DAILY,
                ruleType = RuleType.MA_GOLDEN_CROSS,
                feeRatePct = 0.10,
                slippagePct = 0.20
            )
        )

        assertTrue(zeroCost.totalTrades > 0)
        assertTrue("Higher fee+slippage should reduce final capital", zeroCost.finalCapital >= highCost.finalCapital)
        assertTrue(highCost.totalFeesPaid > 0.0)
        assertTrue(zeroCost.sharpeRatio.isFinite())
        assertTrue(zeroCost.sortinoRatio.isFinite())
        assertTrue(zeroCost.payoffRatio >= 0.0)
    }

    @Test
    fun onDeviceAgentParsesKoreanMultiClausePromptIntoAndSpec() = runBlocking {
        val spec = ConditionModuleAgent.generateConditionModule(
            userPrompt = "RSI 30 이하이고 거래량 2배 돌파, 익절 8% 손절 3%",
            apiKey = ""
        )
        assertEquals(LogicalCombinator.AND, spec.entryCombinator)
        assertTrue("Expected at least 2 clauses", spec.entryClauses.size >= 2)
        assertEquals(8.0, spec.recommendedTakeProfitPct, 0.01)
        assertEquals(3.0, spec.recommendedStopLossPct, 0.01)
    }
}
