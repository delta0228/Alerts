package com.example.engine

import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.RuleType
import com.example.model.Stock
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

enum class TradeSide(val displayName: String, val shortLabel: String) {
    LONG("롱 (매수)", "LONG"),
    SHORT("숏 (공매도/인버스)", "SHORT")
}

enum class ExitReason(val displayName: String) {
    TAKE_PROFIT("목표가 익절"),
    STOP_LOSS("손절매 이탈"),
    OPPOSITE_SIGNAL("반대 신호 청산"),
    MAX_HOLD_BARS("최대 보유 만료"),
    END_OF_DATA("데이터 종료 청산")
}

data class BacktestConfig(
    val symbol: String,
    val timeframe: ChartTimeframe = ChartTimeframe.DAILY,
    val lookbackYears: Int = 3,
    val side: TradeSide = TradeSide.LONG,
    val ruleType: RuleType = RuleType.MA_GOLDEN_CROSS,
    val thresholdValue: Double = 30.0,
    val param1: Int = 5,
    val param2: Int = 20,
    val initialCapital: Double = 10_000_000.0,
    val takeProfitPct: Double = 4.0, // 익절 % (0.0이면 비활성)
    val stopLossPct: Double = 2.0,   // 손절 % (0.0이면 비활성)
    val maxHoldBars: Int = 20,       // 최대 보유 봉 수
    val exitOnOppositeSignal: Boolean = true,
    val feeRatePct: Double = 0.015,   // 매매 수수료 % (편도)
    val slippagePct: Double = 0.05    // 체결 슬리피지 % (편도)
) {
    val totalOneWayCostPct: Double get() = (feeRatePct + slippagePct).coerceAtLeast(0.0)
}

data class BacktestTrade(
    val tradeId: Int,
    val side: TradeSide = TradeSide.LONG,
    val entryIndex: Int,
    val entryTimestamp: Long,
    val entryPrice: Double,
    val exitIndex: Int,
    val exitTimestamp: Long,
    val exitPrice: Double,
    val shares: Int,
    val grossProfit: Double,
    val netProfit: Double,
    val profitRatePct: Double,
    val holdingBars: Int,
    val exitReason: ExitReason
) {
    val isWin: Boolean get() = netProfit > 0
}

data class EquityPoint(
    val index: Int,
    val timestamp: Long,
    val equity: Double,
    val returnPct: Double,
    val drawdownPct: Double,
    val price: Double
)

data class BacktestResult(
    val config: BacktestConfig,
    val stock: Stock,
    val initialCapital: Double,
    val finalCapital: Double,
    val totalProfit: Double,
    val totalReturnPct: Double,
    val benchmarkReturnPct: Double,
    val totalTrades: Int,
    val winningTrades: Int,
    val losingTrades: Int,
    val winRatePct: Double,
    val profitFactor: Double,
    val maxDrawdownPct: Double,
    val avgTradeProfitPct: Double,
    val avgWinPct: Double,
    val avgLossPct: Double,
    val avgHoldingBars: Double,
    val sharpeRatio: Double = 0.0,
    val sortinoRatio: Double = 0.0,
    val payoffRatio: Double = 0.0,
    val cagrPct: Double = 0.0,
    val totalFeesPaid: Double = 0.0,
    val equityCurve: List<EquityPoint>,
    val trades: List<BacktestTrade>,
    val candles: List<CalculatedCandle>,
    val strategyLabel: String = config.ruleType.title,
    val attachedModuleNames: List<String> = emptyList()
)

data class StrategyPreset(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val ruleType: RuleType,
    val param1: Int,
    val param2: Int,
    val thresholdValue: Double,
    val takeProfitPct: Double,
    val stopLossPct: Double,
    val maxHoldBars: Int,
    val exitOnOpposite: Boolean
)

object BacktestEngine {

    val PRESET_STRATEGIES = listOf(
        StrategyPreset(
            id = "ma_golden_cross",
            title = "5/20일 이평 골든크로스",
            description = "단기 5일선이 20일선을 상향 돌파 시 매수, 익절 +5% / 손절 -2.5%",
            iconEmoji = "⚡",
            ruleType = RuleType.MA_GOLDEN_CROSS,
            param1 = 5,
            param2 = 20,
            thresholdValue = 0.0,
            takeProfitPct = 5.0,
            stopLossPct = 2.5,
            maxHoldBars = 25,
            exitOnOpposite = true
        ),
        StrategyPreset(
            id = "rsi_oversold_bounce",
            title = "RSI(14) 30 과매도 반등",
            description = "RSI가 30 이하 과매도권 진입 시 역추세 매수, 익절 +4% / 손절 -2%",
            iconEmoji = "💎",
            ruleType = RuleType.RSI_OVERSOLD,
            param1 = 14,
            param2 = 0,
            thresholdValue = 30.0,
            takeProfitPct = 4.0,
            stopLossPct = 2.0,
            maxHoldBars = 15,
            exitOnOpposite = true
        ),
        StrategyPreset(
            id = "bollinger_lower_reversal",
            title = "볼린저 밴드 하단 터치 반등",
            description = "하단 밴드 이탈 후 반등 시 매수, 익절 +3.5% / 손절 -2%",
            iconEmoji = "🛡️",
            ruleType = RuleType.BOLLINGER_LOWER_TOUCH,
            param1 = 20,
            param2 = 2,
            thresholdValue = 0.0,
            takeProfitPct = 3.5,
            stopLossPct = 2.0,
            maxHoldBars = 12,
            exitOnOpposite = false
        ),
        StrategyPreset(
            id = "volume_surge_breakout",
            title = "거래량 2배 폭증 돌파",
            description = "20일 평균 대비 2배 거래량 발생 시 모멘텀 진입, 익절 +6% / 손절 -3%",
            iconEmoji = "🚀",
            ruleType = RuleType.VOLUME_SURGE,
            param1 = 20,
            param2 = 0,
            thresholdValue = 2.0,
            takeProfitPct = 6.0,
            stopLossPct = 3.0,
            maxHoldBars = 20,
            exitOnOpposite = false
        ),
        StrategyPreset(
            id = "plunge_dip_buying",
            title = "단기 급락 저가 매수",
            description = "단기 -2.5% 이상 하락 시 기술적 반등 노림, 익절 +3% / 손절 -1.8%",
            iconEmoji = "📉",
            ruleType = RuleType.CHANGE_RATE_PLUNGE,
            param1 = 0,
            param2 = 0,
            thresholdValue = 2.5,
            takeProfitPct = 3.0,
            stopLossPct = 1.8,
            maxHoldBars = 10,
            exitOnOpposite = false
        )
    )

    /**
     * Executes backtest simulation on historical candlestick series using any fixed-input
     * [BacktestConditionModule] (built-in preset, composite attached modules, or AI-generated module).
     */
    fun runBacktest(
        stock: Stock,
        candles: List<CalculatedCandle>,
        config: BacktestConfig,
        module: BacktestConditionModule = RuleTypeAdapterModule(config)
    ): BacktestResult {
        if (candles.size < 25) {
            return createEmptyResult(stock, candles, config, module)
        }

        var capital = config.initialCapital
        var maxCapitalSeen = capital
        var maxDrawdownPct = 0.0

        val executedTrades = mutableListOf<BacktestTrade>()
        val equityPoints = mutableListOf<EquityPoint>()

        var inPosition = false
        var entryIndex = -1
        var entryTime = 0L
        var entryPrice = 0.0
        var shares = 0
        var tradeCounter = 1

        val feeFactor = config.totalOneWayCostPct / 100.0
        var totalFeesPaid = 0.0

        for (i in 1 until candles.size) {
            val prevCalculated = candles[i - 1]
            val currentCalculated = candles[i]
            val currentCandle = currentCalculated.candle
            val lookbackStart = max(0, i - 65)
            val lookbackSlice = candles.subList(lookbackStart, i + 1)

            val barsHeldNow = if (inPosition && entryIndex >= 0) i - entryIndex else 0
            val unrealizedPctNow = if (inPosition && entryPrice > 0.0) {
                if (config.side == TradeSide.LONG) {
                    ((currentCandle.close - entryPrice) / entryPrice) * 100.0
                } else {
                    ((entryPrice - currentCandle.close) / entryPrice) * 100.0
                }
            } else {
                0.0
            }

            val evalInput = BacktestEvaluationInput(
                stock = stock,
                barIndex = i,
                prev = prevCalculated,
                current = currentCalculated,
                lookbackCandles = lookbackSlice,
                inPosition = inPosition,
                entryPrice = entryPrice,
                barsHeld = barsHeldNow,
                unrealizedReturnPct = unrealizedPctNow
            )

            if (!inPosition) {
                // Check Entry Signal through modular BacktestConditionModule
                val isEntrySignal = module.evaluateEntry(evalInput)

                if (isEntrySignal && i < candles.size - 2) {
                    // Open Long or Short Position at current close
                    entryPrice = currentCandle.close
                    shares = if (entryPrice > 0.0) (capital / entryPrice).toInt() else 0
                    if (shares > 0) {
                        val entryFeeCost = shares * entryPrice * feeFactor
                        totalFeesPaid += entryFeeCost
                        if (config.side == TradeSide.LONG) {
                            val buyCost = shares * entryPrice + entryFeeCost
                            capital -= buyCost
                        } else {
                            // Short: deduct entry fee, keep principal as margin collateral
                            capital -= entryFeeCost
                        }
                        inPosition = true
                        entryIndex = i
                        entryTime = currentCandle.timestamp
                    }
                }
            } else {
                // Currently in position -> Check Exit conditions
                val barsHeld = i - entryIndex
                var shouldExit = false
                var exitPrice = currentCandle.close
                var exitReason = ExitReason.END_OF_DATA

                if (config.side == TradeSide.LONG) {
                    // 1. Take Profit Check (Long)
                    if (config.takeProfitPct > 0.0) {
                        val targetPrice = entryPrice * (1.0 + config.takeProfitPct / 100.0)
                        if (currentCandle.high >= targetPrice) {
                            shouldExit = true
                            exitPrice = targetPrice
                            exitReason = ExitReason.TAKE_PROFIT
                        }
                    }
                    // 2. Stop Loss Check (Long, priority over take profit if hit)
                    if (config.stopLossPct > 0.0) {
                        val stopPrice = entryPrice * (1.0 - config.stopLossPct / 100.0)
                        if (currentCandle.low <= stopPrice) {
                            shouldExit = true
                            exitPrice = stopPrice
                            exitReason = ExitReason.STOP_LOSS
                        }
                    }
                } else {
                    // 1. Take Profit Check (Short: price drops to target)
                    if (config.takeProfitPct > 0.0) {
                        val targetPrice = entryPrice * (1.0 - config.takeProfitPct / 100.0)
                        if (currentCandle.low <= targetPrice) {
                            shouldExit = true
                            exitPrice = targetPrice
                            exitReason = ExitReason.TAKE_PROFIT
                        }
                    }
                    // 2. Stop Loss Check (Short: price rises to stop, priority over take profit)
                    if (config.stopLossPct > 0.0) {
                        val stopPrice = entryPrice * (1.0 + config.stopLossPct / 100.0)
                        if (currentCandle.high >= stopPrice) {
                            shouldExit = true
                            exitPrice = stopPrice
                            exitReason = ExitReason.STOP_LOSS
                        }
                    }
                }

                // 3. Modular Exit / Opposite Signal Check
                if (!shouldExit && config.exitOnOppositeSignal) {
                    val isOpposite = module.evaluateExit(evalInput)
                    if (isOpposite) {
                        shouldExit = true
                        exitPrice = currentCandle.close
                        exitReason = ExitReason.OPPOSITE_SIGNAL
                    }
                }

                // 4. Max Holding Period
                if (!shouldExit && barsHeld >= config.maxHoldBars) {
                    shouldExit = true
                    exitPrice = currentCandle.close
                    exitReason = ExitReason.MAX_HOLD_BARS
                }

                // 5. Last Candle Forced Exit
                if (!shouldExit && i == candles.size - 1) {
                    shouldExit = true
                    exitPrice = currentCandle.close
                    exitReason = ExitReason.END_OF_DATA
                }

                if (shouldExit) {
                    val gross: Double
                    val net: Double
                    val returnPct: Double
                    val exitFeeCost = shares * exitPrice * feeFactor
                    totalFeesPaid += exitFeeCost
                    if (config.side == TradeSide.LONG) {
                        val sellProceeds = shares * exitPrice - exitFeeCost
                        capital += sellProceeds
                        gross = shares * (exitPrice - entryPrice)
                        net = gross - (shares * entryPrice * feeFactor) - exitFeeCost
                        returnPct = ((exitPrice - entryPrice) / entryPrice) * 100.0 - (feeFactor * 200.0)
                    } else {
                        gross = shares * (entryPrice - exitPrice)
                        capital += (gross - exitFeeCost)
                        net = gross - (shares * entryPrice * feeFactor) - exitFeeCost
                        returnPct = ((entryPrice - exitPrice) / entryPrice) * 100.0 - (feeFactor * 200.0)
                    }

                    executedTrades.add(
                        BacktestTrade(
                            tradeId = tradeCounter++,
                            side = config.side,
                            entryIndex = entryIndex,
                            entryTimestamp = entryTime,
                            entryPrice = entryPrice,
                            exitIndex = i,
                            exitTimestamp = currentCandle.timestamp,
                            exitPrice = exitPrice,
                            shares = shares,
                            grossProfit = gross,
                            netProfit = net,
                            profitRatePct = returnPct,
                            holdingBars = barsHeld,
                            exitReason = exitReason
                        )
                    )

                    inPosition = false
                    entryIndex = -1
                    shares = 0
                }
            }

            // Calculate Portfolio Equity at this bar
            val currentPortfolioValue = if (inPosition) {
                if (config.side == TradeSide.LONG) {
                    capital + (shares * currentCandle.close * (1.0 - feeFactor))
                } else {
                    capital + (shares * (entryPrice - currentCandle.close)) - (shares * currentCandle.close * feeFactor)
                }
            } else {
                capital
            }

            maxCapitalSeen = max(maxCapitalSeen, currentPortfolioValue)
            val currentDrawdownPct = if (maxCapitalSeen > 0) {
                ((maxCapitalSeen - currentPortfolioValue) / maxCapitalSeen) * 100.0
            } else 0.0

            maxDrawdownPct = max(maxDrawdownPct, currentDrawdownPct)

            val capitalReturnPct = ((currentPortfolioValue - config.initialCapital) / config.initialCapital) * 100.0

            equityPoints.add(
                EquityPoint(
                    index = i,
                    timestamp = currentCandle.timestamp,
                    equity = currentPortfolioValue,
                    returnPct = capitalReturnPct,
                    drawdownPct = currentDrawdownPct,
                    price = currentCandle.close
                )
            )
        }

        // Finalize Summary Metrics
        val finalCapital = equityPoints.lastOrNull()?.equity ?: capital
        val totalProfit = finalCapital - config.initialCapital
        val totalReturnPct = (totalProfit / config.initialCapital) * 100.0

        val firstPrice = candles.first().candle.close
        val lastPrice = candles.last().candle.close
        val benchmarkReturnPct = ((lastPrice - firstPrice) / firstPrice) * 100.0

        val winTrades = executedTrades.filter { it.isWin }
        val lossTrades = executedTrades.filter { !it.isWin }
        val totalTrades = executedTrades.size
        val winRatePct = if (totalTrades > 0) (winTrades.size.toDouble() / totalTrades) * 100.0 else 0.0

        val grossWins = winTrades.sumOf { it.netProfit }
        val grossLosses = lossTrades.sumOf { -it.netProfit }
        val profitFactor = if (grossLosses > 0.0) grossWins / grossLosses else if (grossWins > 0.0) 9.99 else 0.0

        val avgTradeProfitPct = if (totalTrades > 0) executedTrades.map { it.profitRatePct }.average() else 0.0
        val avgWinPct = if (winTrades.isNotEmpty()) winTrades.map { it.profitRatePct }.average() else 0.0
        val avgLossPct = if (lossTrades.isNotEmpty()) lossTrades.map { it.profitRatePct }.average() else 0.0
        val avgHoldingBars = if (totalTrades > 0) executedTrades.map { it.holdingBars.toDouble() }.average() else 0.0
        val payoffRatio = when {
            avgLossPct < 0.0 -> (avgWinPct / abs(avgLossPct)).coerceIn(0.0, 99.9)
            avgWinPct > 0.0 -> 9.99
            else -> 0.0
        }

        // Annualized Sharpe & Sortino Ratio from bar-to-bar equity returns
        val barReturns = if (equityPoints.size >= 2) {
            (1 until equityPoints.size).mapNotNull { idx ->
                val prevEq = equityPoints[idx - 1].equity
                val curEq = equityPoints[idx].equity
                if (prevEq > 0.0) (curEq - prevEq) / prevEq else null
            }
        } else emptyList()

        val barsPerYear = when (config.timeframe) {
            ChartTimeframe.WEEKLY -> 52.0
            ChartTimeframe.MONTHLY -> 12.0
            ChartTimeframe.YEARLY -> 1.0
            else -> 252.0
        }

        val sharpeRatio = if (barReturns.size >= 2) {
            val mean = barReturns.average()
            val variance = barReturns.sumOf { (it - mean).pow(2) } / (barReturns.size - 1)
            val stdDev = sqrt(variance)
            if (stdDev > 1e-9) ((mean / stdDev) * sqrt(barsPerYear)).coerceIn(-10.0, 15.0) else 0.0
        } else 0.0

        val sortinoRatio = if (barReturns.size >= 2) {
            val mean = barReturns.average()
            val downsideSq = barReturns.filter { it < 0.0 }.sumOf { it.pow(2) }
            val downsideDev = sqrt(downsideSq / barReturns.size)
            if (downsideDev > 1e-9) ((mean / downsideDev) * sqrt(barsPerYear)).coerceIn(-10.0, 20.0) else sharpeRatio
        } else 0.0

        val yearsElapsed = (equityPoints.size.toDouble() / barsPerYear).coerceAtLeast(0.08)
        val cagrPct = if (config.initialCapital > 0.0 && finalCapital > 0.0) {
            (((finalCapital / config.initialCapital).pow(1.0 / yearsElapsed)) - 1.0) * 100.0
        } else 0.0

        val attachedNames = when (module) {
            is AttachedModulePipeline -> module.modules.map { it.name }
            else -> listOf(module.name)
        }

        return BacktestResult(
            config = config,
            stock = stock,
            initialCapital = config.initialCapital,
            finalCapital = finalCapital,
            totalProfit = totalProfit,
            totalReturnPct = totalReturnPct,
            benchmarkReturnPct = benchmarkReturnPct,
            totalTrades = totalTrades,
            winningTrades = winTrades.size,
            losingTrades = lossTrades.size,
            winRatePct = winRatePct,
            profitFactor = min(profitFactor, 99.9),
            maxDrawdownPct = maxDrawdownPct,
            avgTradeProfitPct = avgTradeProfitPct,
            avgWinPct = avgWinPct,
            avgLossPct = avgLossPct,
            avgHoldingBars = avgHoldingBars,
            sharpeRatio = sharpeRatio,
            sortinoRatio = sortinoRatio,
            payoffRatio = payoffRatio,
            cagrPct = cagrPct,
            totalFeesPaid = totalFeesPaid,
            equityCurve = equityPoints,
            trades = executedTrades,
            candles = candles,
            strategyLabel = module.name,
            attachedModuleNames = attachedNames
        )
    }

    private fun createEmptyResult(
        stock: Stock,
        candles: List<CalculatedCandle>,
        config: BacktestConfig,
        module: BacktestConditionModule = RuleTypeAdapterModule(config)
    ): BacktestResult {
        val attachedNames = when (module) {
            is AttachedModulePipeline -> module.modules.map { it.name }
            else -> listOf(module.name)
        }
        return BacktestResult(
            config = config,
            stock = stock,
            initialCapital = config.initialCapital,
            finalCapital = config.initialCapital,
            totalProfit = 0.0,
            totalReturnPct = 0.0,
            benchmarkReturnPct = 0.0,
            totalTrades = 0,
            winningTrades = 0,
            losingTrades = 0,
            winRatePct = 0.0,
            profitFactor = 0.0,
            maxDrawdownPct = 0.0,
            avgTradeProfitPct = 0.0,
            avgWinPct = 0.0,
            avgLossPct = 0.0,
            avgHoldingBars = 0.0,
            equityCurve = emptyList(),
            trades = emptyList(),
            candles = candles,
            strategyLabel = module.name,
            attachedModuleNames = attachedNames
        )
    }
}
