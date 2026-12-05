package com.example.engine

import com.example.model.CalculatedCandle
import com.example.model.RuleType
import com.example.model.Stock

/**
 * 모든 백테스트 조건 모듈에 전달되는 고정 입력 데이터 계약 (Fixed Input Contract).
 * 내장 프리셋, 사용자 커스텀 조건문, AI 에이전트 생성 모듈 모두 이 단일 입력 구조만을 참조합니다.
 */
data class BacktestEvaluationInput(
    val stock: Stock,
    val barIndex: Int,
    val prev: CalculatedCandle,
    val current: CalculatedCandle,
    val lookbackCandles: List<CalculatedCandle>,
    val inPosition: Boolean,
    val entryPrice: Double,
    val barsHeld: Int,
    val unrealizedReturnPct: Double
) {
    fun resolveMetric(metric: EvalMetric, usePrev: Boolean = false): Double? {
        val target = if (usePrev) prev else current
        val basePrev = if (usePrev) {
            val prevIdx = (lookbackCandles.size - 3).coerceAtLeast(0)
            lookbackCandles.getOrNull(prevIdx) ?: prev
        } else {
            prev
        }
        return when (metric) {
            EvalMetric.CLOSE -> target.candle.close
            EvalMetric.OPEN -> target.candle.open
            EvalMetric.HIGH -> target.candle.high
            EvalMetric.LOW -> target.candle.low
            EvalMetric.VOLUME -> target.candle.volume.toDouble()
            EvalMetric.CHANGE_RATE_PCT -> {
                if (basePrev.candle.close > 0.0) {
                    ((target.candle.close - basePrev.candle.close) / basePrev.candle.close) * 100.0
                } else null
            }
            EvalMetric.RSI14 -> target.indicators.rsi14
            EvalMetric.MA5 -> target.indicators.ma5
            EvalMetric.MA20 -> target.indicators.ma20
            EvalMetric.MA60 -> target.indicators.ma60
            EvalMetric.MA120 -> target.indicators.ma120
            EvalMetric.BOLLINGER_UPPER -> target.indicators.bollingerUpper
            EvalMetric.BOLLINGER_MIDDLE -> target.indicators.bollingerMiddle
            EvalMetric.BOLLINGER_LOWER -> target.indicators.bollingerLower
            EvalMetric.MACD -> target.indicators.macd
            EvalMetric.MACD_SIGNAL -> target.indicators.macdSignal
            EvalMetric.MACD_HIST -> target.indicators.macdHist
            EvalMetric.VOLUME_MA20 -> target.indicators.volumeMa20
            EvalMetric.VOLUME_RATIO -> {
                val volMa = target.indicators.volumeMa20
                if (volMa != null && volMa > 0.0) target.candle.volume.toDouble() / volMa else null
            }
            EvalMetric.UNREALIZED_PNL_PCT -> unrealizedReturnPct
            EvalMetric.BARS_HELD -> barsHeld.toDouble()
        }
    }
}

enum class EvalMetric(
    val displayName: String,
    val kotlinAccessExpr: String,
    val defaultThreshold: Double
) {
    CLOSE("현재가(종가)", "input.current.candle.close", 70000.0),
    OPEN("시가", "input.current.candle.open", 70000.0),
    HIGH("고가", "input.current.candle.high", 70000.0),
    LOW("저가", "input.current.candle.low", 70000.0),
    VOLUME("거래량", "input.current.candle.volume.toDouble()", 1000000.0),
    CHANGE_RATE_PCT("전봉대비 등락률(%)", "changeRatePct(input)", -2.5),
    RSI14("RSI(14)", "input.current.indicators.rsi14", 30.0),
    MA5("5일 이평선", "input.current.indicators.ma5", 0.0),
    MA20("20일 이평선", "input.current.indicators.ma20", 0.0),
    MA60("60일 이평선", "input.current.indicators.ma60", 0.0),
    MA120("120일 이평선", "input.current.indicators.ma120", 0.0),
    BOLLINGER_UPPER("볼린저 상단", "input.current.indicators.bollingerUpper", 0.0),
    BOLLINGER_MIDDLE("볼린저 중심", "input.current.indicators.bollingerMiddle", 0.0),
    BOLLINGER_LOWER("볼린저 하단", "input.current.indicators.bollingerLower", 0.0),
    MACD("MACD", "input.current.indicators.macd", 0.0),
    MACD_SIGNAL("MACD Signal", "input.current.indicators.macdSignal", 0.0),
    MACD_HIST("MACD Hist", "input.current.indicators.macdHist", 0.0),
    VOLUME_MA20("20일 평균거래량", "input.current.indicators.volumeMa20", 0.0),
    VOLUME_RATIO("거래량 배수(vs 20일평균)", "volumeRatio(input)", 2.0),
    UNREALIZED_PNL_PCT("보유 수익률(%)", "input.unrealizedReturnPct", 5.0),
    BARS_HELD("보유 봉 수", "input.barsHeld.toDouble()", 15.0)
}

enum class EvalOperator(
    val displayName: String,
    val symbol: String
) {
    LT("미만 (<)", "<"),
    LTE("이하 (≤)", "<="),
    GT("초과 (>)", ">"),
    GTE("이상 (≥)", ">="),
    CROSS_OVER("상향 돌파 (CrossOver)", "CROSS_OVER"),
    CROSS_UNDER("하향 이탈 (CrossUnder)", "CROSS_UNDER")
}

enum class OperandType {
    CONSTANT,
    METRIC,
    METRIC_MULTIPLIER
}

enum class LogicalCombinator(val displayName: String, val kotlinOp: String) {
    AND("모두 충족 (AND)", "&&"),
    OR("하나 이상 충족 (OR)", "||")
}

enum class ModuleSourceTag(val label: String) {
    BUILTIN("기본 모듈"),
    USER_CUSTOM("사용자 정의"),
    AI_AGENT("AI 에이전트 생성")
}

/**
 * 고정 출력 양식을 구성하는 단일 조건 절(Clause).
 */
data class ConditionClause(
    val leftMetric: EvalMetric,
    val operator: EvalOperator,
    val rightType: OperandType = OperandType.CONSTANT,
    val rightValue: Double = 0.0,
    val rightMetric: EvalMetric? = null
) {
    fun evaluate(input: BacktestEvaluationInput): Boolean {
        val currLeft = input.resolveMetric(leftMetric, usePrev = false) ?: return false
        val currRight = resolveRight(input, usePrev = false) ?: return false

        return when (operator) {
            EvalOperator.LT -> currLeft < currRight
            EvalOperator.LTE -> currLeft <= currRight
            EvalOperator.GT -> currLeft > currRight
            EvalOperator.GTE -> currLeft >= currRight
            EvalOperator.CROSS_OVER -> {
                val prevLeft = input.resolveMetric(leftMetric, usePrev = true) ?: return false
                val prevRight = resolveRight(input, usePrev = true) ?: return false
                prevLeft <= prevRight && currLeft > currRight
            }
            EvalOperator.CROSS_UNDER -> {
                val prevLeft = input.resolveMetric(leftMetric, usePrev = true) ?: return false
                val prevRight = resolveRight(input, usePrev = true) ?: return false
                prevLeft >= prevRight && currLeft < currRight
            }
        }
    }

    private fun resolveRight(input: BacktestEvaluationInput, usePrev: Boolean): Double? {
        return when (rightType) {
            OperandType.CONSTANT -> rightValue
            OperandType.METRIC -> {
                val metric = rightMetric ?: return null
                input.resolveMetric(metric, usePrev = usePrev)
            }
            OperandType.METRIC_MULTIPLIER -> {
                val metric = rightMetric ?: return null
                val metricVal = input.resolveMetric(metric, usePrev = usePrev) ?: return null
                metricVal * rightValue
            }
        }
    }

    fun toHumanReadable(): String {
        val rightText = when (rightType) {
            OperandType.CONSTANT -> formatNum(rightValue)
            OperandType.METRIC -> rightMetric?.displayName ?: "지표"
            OperandType.METRIC_MULTIPLIER -> "${formatNum(rightValue)} × ${rightMetric?.displayName ?: "지표"}"
        }
        return "${leftMetric.displayName} ${operator.symbol} $rightText"
    }

    fun toKotlinExpression(index: Int): String {
        val leftVar = "l$index"
        val rightVar = "r$index"
        val leftDecl = "val $leftVar = input.resolveMetric(EvalMetric.${leftMetric.name}) ?: return false"
        val rightDecl = when (rightType) {
            OperandType.CONSTANT -> "val $rightVar = ${formatNum(rightValue)}"
            OperandType.METRIC -> {
                val rm = rightMetric ?: EvalMetric.CLOSE
                "val $rightVar = input.resolveMetric(EvalMetric.${rm.name}) ?: return false"
            }
            OperandType.METRIC_MULTIPLIER -> {
                val rm = rightMetric ?: EvalMetric.CLOSE
                "val $rightVar = (input.resolveMetric(EvalMetric.${rm.name}) ?: return false) * ${formatNum(rightValue)}"
            }
        }

        val conditionExpr = when (operator) {
            EvalOperator.LT -> "$leftVar < $rightVar"
            EvalOperator.LTE -> "$leftVar <= $rightVar"
            EvalOperator.GT -> "$leftVar > $rightVar"
            EvalOperator.GTE -> "$leftVar >= $rightVar"
            EvalOperator.CROSS_OVER -> {
                val prevLeft = "input.resolveMetric(EvalMetric.${leftMetric.name}, usePrev = true) ?: return false"
                val prevRight = when (rightType) {
                    OperandType.CONSTANT -> formatNum(rightValue)
                    OperandType.METRIC -> "input.resolveMetric(EvalMetric.${(rightMetric ?: EvalMetric.CLOSE).name}, usePrev = true) ?: return false"
                    OperandType.METRIC_MULTIPLIER -> "(input.resolveMetric(EvalMetric.${(rightMetric ?: EvalMetric.CLOSE).name}, usePrev = true) ?: return false) * ${formatNum(rightValue)}"
                }
                "($prevLeft) <= ($prevRight) && $leftVar > $rightVar"
            }
            EvalOperator.CROSS_UNDER -> {
                val prevLeft = "input.resolveMetric(EvalMetric.${leftMetric.name}, usePrev = true) ?: return false"
                val prevRight = when (rightType) {
                    OperandType.CONSTANT -> formatNum(rightValue)
                    OperandType.METRIC -> "input.resolveMetric(EvalMetric.${(rightMetric ?: EvalMetric.CLOSE).name}, usePrev = true) ?: return false"
                    OperandType.METRIC_MULTIPLIER -> "(input.resolveMetric(EvalMetric.${(rightMetric ?: EvalMetric.CLOSE).name}, usePrev = true) ?: return false) * ${formatNum(rightValue)}"
                }
                "($prevLeft) >= ($prevRight) && $leftVar < $rightVar"
            }
        }
        return "$leftDecl\n        $rightDecl\n        val c$index = ($conditionExpr)"
    }

    private fun formatNum(value: Double): String {
        return if (value % 1.0 == 0.0) {
            String.format("%.1f", value)
        } else {
            String.format("%.2f", value)
        }
    }
}

/**
 * 모든 백테스트 평가 모듈이 구현해야 하는 표준 계약 인터페이스.
 */
interface BacktestConditionModule {
    val id: String
    val name: String
    val description: String
    val sourceTag: ModuleSourceTag

    fun evaluateEntry(input: BacktestEvaluationInput): Boolean
    fun evaluateExit(input: BacktestEvaluationInput): Boolean
    fun toFixedContractKotlinCode(): String
}

/**
 * 고정 입출력 계약(BacktestEvaluationInput -> Entry/Exit Boolean)을 따르는 선언형 모듈 구현체.
 * AI 에이전트가 생성한 JSON 스펙 또는 사용자가 UI에서 조립한 조건이 이 클래스로 인스턴스화됩니다.
 */
data class ModularConditionSpec(
    override val id: String,
    override val name: String,
    override val description: String,
    override val sourceTag: ModuleSourceTag = ModuleSourceTag.USER_CUSTOM,
    val iconEmoji: String = "🧩",
    val entryCombinator: LogicalCombinator = LogicalCombinator.AND,
    val entryClauses: List<ConditionClause>,
    val exitCombinator: LogicalCombinator = LogicalCombinator.OR,
    val exitClauses: List<ConditionClause> = emptyList(),
    val recommendedTakeProfitPct: Double = 4.0,
    val recommendedStopLossPct: Double = 2.0,
    val recommendedMaxHoldBars: Int = 20,
    val exitOnOppositeSignal: Boolean = true,
    val linkedRuleType: RuleType? = null
) : BacktestConditionModule {

    override fun evaluateEntry(input: BacktestEvaluationInput): Boolean {
        if (entryClauses.isEmpty()) return false
        return when (entryCombinator) {
            LogicalCombinator.AND -> entryClauses.all { it.evaluate(input) }
            LogicalCombinator.OR -> entryClauses.any { it.evaluate(input) }
        }
    }

    override fun evaluateExit(input: BacktestEvaluationInput): Boolean {
        if (exitClauses.isEmpty()) return false
        return when (exitCombinator) {
            LogicalCombinator.AND -> exitClauses.all { it.evaluate(input) }
            LogicalCombinator.OR -> exitClauses.any { it.evaluate(input) }
        }
    }

    fun entrySummary(): String {
        if (entryClauses.isEmpty()) return "진입 조건 없음"
        val joiner = if (entryCombinator == LogicalCombinator.AND) " AND " else " OR "
        return entryClauses.joinToString(joiner) { it.toHumanReadable() }
    }

    fun exitSummary(): String {
        if (exitClauses.isEmpty()) return "익절/손절 기본 규칙 사용"
        val joiner = if (exitCombinator == LogicalCombinator.AND) " AND " else " OR "
        return exitClauses.joinToString(joiner) { it.toHumanReadable() }
    }

    override fun toFixedContractKotlinCode(): String {
        val safeClassName = name
            .replace(Regex("[^A-Za-z0-9가-힣_]"), "")
            .take(18)
            .ifBlank { "Custom" } + "Module"

        val entryBody = if (entryClauses.isEmpty()) {
            "return false"
        } else {
            val decls = entryClauses.mapIndexed { idx, clause -> clause.toKotlinExpression(idx) }
                .joinToString("\n        ")
            val combined = entryClauses.indices.joinToString(" ${entryCombinator.kotlinOp} ") { "c$it" }
            "$decls\n        return $combined"
        }

        val exitBody = if (exitClauses.isEmpty()) {
            "return false"
        } else {
            val decls = exitClauses.mapIndexed { idx, clause -> clause.toKotlinExpression(idx) }
                .joinToString("\n        ")
            val combined = exitClauses.indices.joinToString(" ${exitCombinator.kotlinOp} ") { "c$it" }
            "$decls\n        return $combined"
        }

        return """
// [고정 입력 계약: BacktestEvaluationInput -> Boolean]
class $safeClassName : BacktestConditionModule {
    override val name = "$name"

    override fun evaluateEntry(input: BacktestEvaluationInput): Boolean {
        $entryBody
    }

    override fun evaluateExit(input: BacktestEvaluationInput): Boolean {
        $exitBody
    }
}
        """.trimIndent()
    }
}

/**
 * 여러 조건 모듈을 백테스트 엔진에 순차 결합(Attach)할 수 있는 복합 파이프라인 모듈.
 * 예: [RSI 30 이하 모듈] + [20일선 상향 돌파 모듈] 을 AND/OR로 결합하여 평가
 */
data class AttachedModulePipeline(
    val modules: List<ModularConditionSpec>,
    val combinator: LogicalCombinator = LogicalCombinator.AND
) : BacktestConditionModule {
    override val id: String = "pipeline_${modules.joinToString("_") { it.id }}"
    override val name: String = if (modules.isEmpty()) {
        "연결된 모듈 없음"
    } else if (modules.size == 1) {
        modules.first().name
    } else {
        "${modules.first().name} 외 ${modules.size - 1}개 (${combinator.name})"
    }
    override val description: String = modules.joinToString(" + ") { it.name }
    override val sourceTag: ModuleSourceTag = if (modules.any { it.sourceTag == ModuleSourceTag.AI_AGENT }) {
        ModuleSourceTag.AI_AGENT
    } else if (modules.any { it.sourceTag == ModuleSourceTag.USER_CUSTOM }) {
        ModuleSourceTag.USER_CUSTOM
    } else {
        ModuleSourceTag.BUILTIN
    }

    override fun evaluateEntry(input: BacktestEvaluationInput): Boolean {
        if (modules.isEmpty()) return false
        return when (combinator) {
            LogicalCombinator.AND -> modules.all { it.evaluateEntry(input) }
            LogicalCombinator.OR -> modules.any { it.evaluateEntry(input) }
        }
    }

    override fun evaluateExit(input: BacktestEvaluationInput): Boolean {
        if (modules.isEmpty()) return false
        // 연결된 모듈 중 어느 하나라도 청산 신호를 발생시키면 청산
        return modules.any { it.evaluateExit(input) }
    }

    override fun toFixedContractKotlinCode(): String {
        if (modules.isEmpty()) return "// 연결된 모듈이 없습니다."
        if (modules.size == 1) return modules.first().toFixedContractKotlinCode()
        val moduleCalls = modules.indices.joinToString(" ${combinator.kotlinOp} ") { idx ->
            "module$idx.evaluateEntry(input)"
        }
        return buildString {
            appendLine("// [복합 파이프라인 모듈: 고정 입력 BacktestEvaluationInput]")
            appendLine("fun evaluateAttachedPipeline(input: BacktestEvaluationInput): Boolean {")
            modules.forEachIndexed { idx, mod ->
                appendLine("    // #$idx: ${mod.name} (${mod.entrySummary()})")
            }
            appendLine("    return $moduleCalls")
            appendLine("}")
            appendLine()
            append(modules.first().toFixedContractKotlinCode())
        }
    }
}

/**
 * 레거시 RuleType 기반 백테스트 호출도 동일한 고정 입력 계약 위에서 실행하는 어댑터 모듈.
 */
class RuleTypeAdapterModule(
    private val config: BacktestConfig
) : BacktestConditionModule {
    override val id: String = "legacy_${config.ruleType.name}"
    override val name: String = config.ruleType.title
    override val description: String = config.ruleType.templateText
    override val sourceTag: ModuleSourceTag = ModuleSourceTag.BUILTIN

    override fun evaluateEntry(input: BacktestEvaluationInput): Boolean {
        val prev = input.prev
        val current = input.current
        return when (config.ruleType) {
            RuleType.MA_GOLDEN_CROSS -> {
                val pf = getMa(input, config.param1, usePrev = true)
                val ps = getMa(input, config.param2, usePrev = true)
                val cf = getMa(input, config.param1, usePrev = false)
                val cs = getMa(input, config.param2, usePrev = false)
                pf != null && ps != null && cf != null && cs != null && pf <= ps && cf > cs
            }
            RuleType.MA_DEAD_CROSS -> {
                val pf = getMa(input, config.param1, usePrev = true)
                val ps = getMa(input, config.param2, usePrev = true)
                val cf = getMa(input, config.param1, usePrev = false)
                val cs = getMa(input, config.param2, usePrev = false)
                pf != null && ps != null && cf != null && cs != null && pf >= ps && cf < cs
            }
            RuleType.RSI_OVERSOLD -> {
                val currRsi = current.indicators.rsi14
                val prevRsi = prev.indicators.rsi14
                currRsi != null && (currRsi <= config.thresholdValue ||
                    (prevRsi != null && prevRsi <= config.thresholdValue && currRsi > prevRsi))
            }
            RuleType.RSI_OVERBOUGHT -> {
                val currRsi = current.indicators.rsi14
                currRsi != null && currRsi >= config.thresholdValue
            }
            RuleType.BOLLINGER_LOWER_TOUCH -> {
                val lower = current.indicators.bollingerLower
                lower != null && current.candle.low <= lower
            }
            RuleType.BOLLINGER_UPPER_BREAK -> {
                val upper = current.indicators.bollingerUpper
                upper != null && current.candle.high >= upper
            }
            RuleType.VOLUME_SURGE -> {
                val avgVol = current.indicators.volumeMa20
                avgVol != null && avgVol > 0 &&
                    current.candle.volume >= avgVol * config.thresholdValue &&
                    current.candle.close > current.candle.open
            }
            RuleType.PRICE_ABOVE -> {
                current.candle.close >= config.thresholdValue && prev.candle.close < config.thresholdValue
            }
            RuleType.PRICE_BELOW -> {
                current.candle.close <= config.thresholdValue && prev.candle.close > config.thresholdValue
            }
            RuleType.CHANGE_RATE_SURGE -> {
                val cr = ((current.candle.close - prev.candle.close) / prev.candle.close) * 100.0
                cr >= config.thresholdValue
            }
            RuleType.CHANGE_RATE_PLUNGE -> {
                val cr = ((current.candle.close - prev.candle.close) / prev.candle.close) * 100.0
                cr <= -config.thresholdValue
            }
            RuleType.ELLIOTT_WAVE_3_IMPULSE -> {
                current.candle.isBullish && current.candle.close > prev.candle.high
            }
            RuleType.ELLIOTT_WAVE_4_PULLBACK -> {
                !prev.candle.isBullish && current.candle.isBullish && current.candle.close > prev.candle.close
            }
            RuleType.ELLIOTT_WAVE_5_TOP -> {
                current.candle.high > prev.candle.high && !current.candle.isBullish
            }
            RuleType.CUSTOM_EXPRESSION -> false
        }
    }

    override fun evaluateExit(input: BacktestEvaluationInput): Boolean {
        val prev = input.prev
        val current = input.current
        return when (config.ruleType) {
            RuleType.MA_GOLDEN_CROSS -> {
                val pf = getMa(input, config.param1, usePrev = true)
                val ps = getMa(input, config.param2, usePrev = true)
                val cf = getMa(input, config.param1, usePrev = false)
                val cs = getMa(input, config.param2, usePrev = false)
                pf != null && ps != null && cf != null && cs != null && cf < cs
            }
            RuleType.RSI_OVERSOLD -> {
                val rsi = current.indicators.rsi14
                rsi != null && rsi >= 65.0
            }
            RuleType.BOLLINGER_LOWER_TOUCH -> {
                val upper = current.indicators.bollingerUpper
                upper != null && current.candle.high >= upper
            }
            RuleType.VOLUME_SURGE, RuleType.CHANGE_RATE_SURGE -> {
                current.candle.close < current.candle.open && current.candle.close < prev.candle.low
            }
            else -> false
        }
    }

    override fun toFixedContractKotlinCode(): String {
        return """
// [고정 입력 계약: BacktestEvaluationInput -> Boolean]
// 내장 전략 어댑터: ${config.ruleType.title}
        """.trimIndent()
    }

    private fun getMa(input: BacktestEvaluationInput, period: Int, usePrev: Boolean): Double? {
        val candle = if (usePrev) input.prev else input.current
        when (period) {
            5 -> return candle.indicators.ma5
            20 -> return candle.indicators.ma20
            60 -> return candle.indicators.ma60
            120 -> return candle.indicators.ma120
        }
        val safePeriod = period.coerceAtLeast(1)
        val endExclusive = if (usePrev) input.lookbackCandles.size - 1 else input.lookbackCandles.size
        if (endExclusive < safePeriod) return null
        val start = endExclusive - safePeriod
        var sum = 0.0
        for (idx in start until endExclusive) {
            sum += input.lookbackCandles[idx].candle.close
        }
        return sum / safePeriod
    }
}

/**
 * 재사용 가능한 표준 내장 조건 모듈 카탈로그 (RSI 30 모듈, 골든크로스 모듈 등).
 */
object BuiltInConditionModules {
    val RSI_30_MODULE = ModularConditionSpec(
        id = "builtin_rsi_30",
        name = "RSI(14) 30 이하 과매도 모듈",
        description = "RSI(14)가 30 이하로 하락 시 매수 진입, RSI 65 이상 과열 시 청산",
        sourceTag = ModuleSourceTag.BUILTIN,
        iconEmoji = "💎",
        entryCombinator = LogicalCombinator.AND,
        entryClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.RSI14,
                operator = EvalOperator.LTE,
                rightType = OperandType.CONSTANT,
                rightValue = 30.0
            )
        ),
        exitCombinator = LogicalCombinator.OR,
        exitClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.RSI14,
                operator = EvalOperator.GTE,
                rightType = OperandType.CONSTANT,
                rightValue = 65.0
            )
        ),
        recommendedTakeProfitPct = 4.0,
        recommendedStopLossPct = 2.0,
        recommendedMaxHoldBars = 15,
        exitOnOppositeSignal = true,
        linkedRuleType = RuleType.RSI_OVERSOLD
    )

    val MA_GOLDEN_CROSS_MODULE = ModularConditionSpec(
        id = "builtin_ma_golden",
        name = "5/20 이평선 골든크로스 모듈",
        description = "5일선이 20일선을 상향 돌파 시 진입, 데드크로스 시 청산",
        sourceTag = ModuleSourceTag.BUILTIN,
        iconEmoji = "⚡",
        entryCombinator = LogicalCombinator.AND,
        entryClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.MA5,
                operator = EvalOperator.CROSS_OVER,
                rightType = OperandType.METRIC,
                rightMetric = EvalMetric.MA20
            )
        ),
        exitCombinator = LogicalCombinator.OR,
        exitClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.MA5,
                operator = EvalOperator.CROSS_UNDER,
                rightType = OperandType.METRIC,
                rightMetric = EvalMetric.MA20
            )
        ),
        recommendedTakeProfitPct = 5.0,
        recommendedStopLossPct = 2.5,
        recommendedMaxHoldBars = 25,
        exitOnOppositeSignal = true,
        linkedRuleType = RuleType.MA_GOLDEN_CROSS
    )

    val BOLLINGER_LOWER_MODULE = ModularConditionSpec(
        id = "builtin_bb_lower",
        name = "볼린저 밴드 하단 반등 모듈",
        description = "저가가 볼린저 하단선 이하 터치 시 매수, 상단선 도달 시 청산",
        sourceTag = ModuleSourceTag.BUILTIN,
        iconEmoji = "🛡️",
        entryCombinator = LogicalCombinator.AND,
        entryClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.LOW,
                operator = EvalOperator.LTE,
                rightType = OperandType.METRIC,
                rightMetric = EvalMetric.BOLLINGER_LOWER
            )
        ),
        exitCombinator = LogicalCombinator.OR,
        exitClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.HIGH,
                operator = EvalOperator.GTE,
                rightType = OperandType.METRIC,
                rightMetric = EvalMetric.BOLLINGER_UPPER
            )
        ),
        recommendedTakeProfitPct = 3.5,
        recommendedStopLossPct = 2.0,
        recommendedMaxHoldBars = 12,
        exitOnOppositeSignal = true,
        linkedRuleType = RuleType.BOLLINGER_LOWER_TOUCH
    )

    val VOLUME_SURGE_MODULE = ModularConditionSpec(
        id = "builtin_vol_surge",
        name = "거래량 2배 양봉 돌파 모듈",
        description = "거래량 20일 평균 대비 2.0배 이상 & 종가가 시가보다 높은 양봉 돌파",
        sourceTag = ModuleSourceTag.BUILTIN,
        iconEmoji = "🚀",
        entryCombinator = LogicalCombinator.AND,
        entryClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.VOLUME_RATIO,
                operator = EvalOperator.GTE,
                rightType = OperandType.CONSTANT,
                rightValue = 2.0
            ),
            ConditionClause(
                leftMetric = EvalMetric.CLOSE,
                operator = EvalOperator.GT,
                rightType = OperandType.METRIC,
                rightMetric = EvalMetric.OPEN
            )
        ),
        exitCombinator = LogicalCombinator.OR,
        exitClauses = emptyList(),
        recommendedTakeProfitPct = 6.0,
        recommendedStopLossPct = 3.0,
        recommendedMaxHoldBars = 20,
        exitOnOppositeSignal = false,
        linkedRuleType = RuleType.VOLUME_SURGE
    )

    val MACD_GOLDEN_MODULE = ModularConditionSpec(
        id = "builtin_macd_golden",
        name = "MACD 시그널 상향 돌파 모듈",
        description = "MACD 선이 Signal 선을 상향 돌파 시 진입, 데드크로스 시 청산",
        sourceTag = ModuleSourceTag.BUILTIN,
        iconEmoji = "📈",
        entryCombinator = LogicalCombinator.AND,
        entryClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.MACD,
                operator = EvalOperator.CROSS_OVER,
                rightType = OperandType.METRIC,
                rightMetric = EvalMetric.MACD_SIGNAL
            )
        ),
        exitCombinator = LogicalCombinator.OR,
        exitClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.MACD,
                operator = EvalOperator.CROSS_UNDER,
                rightType = OperandType.METRIC,
                rightMetric = EvalMetric.MACD_SIGNAL
            )
        ),
        recommendedTakeProfitPct = 5.0,
        recommendedStopLossPct = 2.5,
        recommendedMaxHoldBars = 20,
        exitOnOppositeSignal = true
    )

    val TREND_ABOVE_MA20_MODULE = ModularConditionSpec(
        id = "builtin_above_ma20",
        name = "20일선 상단 상승추세 필터",
        description = "종가가 20일 이동평균선 위에 있을 때만 진입 허용 (결합용 필터 모듈)",
        sourceTag = ModuleSourceTag.BUILTIN,
        iconEmoji = "🧭",
        entryCombinator = LogicalCombinator.AND,
        entryClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.CLOSE,
                operator = EvalOperator.GTE,
                rightType = OperandType.METRIC,
                rightMetric = EvalMetric.MA20
            )
        ),
        exitCombinator = LogicalCombinator.OR,
        exitClauses = emptyList(),
        recommendedTakeProfitPct = 4.5,
        recommendedStopLossPct = 2.0,
        recommendedMaxHoldBars = 20,
        exitOnOppositeSignal = false
    )

    val PLUNGE_DIP_MODULE = ModularConditionSpec(
        id = "builtin_plunge_dip",
        name = "단기 -2.5% 급락 반등 모듈",
        description = "전봉 대비 등락률 -2.5% 이하 급락 시 기술적 반등 매수",
        sourceTag = ModuleSourceTag.BUILTIN,
        iconEmoji = "📉",
        entryCombinator = LogicalCombinator.AND,
        entryClauses = listOf(
            ConditionClause(
                leftMetric = EvalMetric.CHANGE_RATE_PCT,
                operator = EvalOperator.LTE,
                rightType = OperandType.CONSTANT,
                rightValue = -2.5
            )
        ),
        exitCombinator = LogicalCombinator.OR,
        exitClauses = emptyList(),
        recommendedTakeProfitPct = 3.0,
        recommendedStopLossPct = 1.8,
        recommendedMaxHoldBars = 10,
        exitOnOppositeSignal = false,
        linkedRuleType = RuleType.CHANGE_RATE_PLUNGE
    )

    val ALL = listOf(
        RSI_30_MODULE,
        MA_GOLDEN_CROSS_MODULE,
        BOLLINGER_LOWER_MODULE,
        VOLUME_SURGE_MODULE,
        MACD_GOLDEN_MODULE,
        TREND_ABOVE_MA20_MODULE,
        PLUNGE_DIP_MODULE
    )

    fun fromRuleType(ruleType: RuleType, thresholdValue: Double): ModularConditionSpec {
        return when (ruleType) {
            RuleType.RSI_OVERSOLD -> RSI_30_MODULE.copy(
                entryClauses = listOf(
                    ConditionClause(EvalMetric.RSI14, EvalOperator.LTE, OperandType.CONSTANT, thresholdValue)
                )
            )
            RuleType.RSI_OVERBOUGHT -> RSI_30_MODULE.copy(
                id = "builtin_rsi_overbought",
                name = "RSI ${thresholdValue.toInt()} 이상 진입 모듈",
                entryClauses = listOf(
                    ConditionClause(EvalMetric.RSI14, EvalOperator.GTE, OperandType.CONSTANT, thresholdValue)
                )
            )
            RuleType.MA_GOLDEN_CROSS -> MA_GOLDEN_CROSS_MODULE
            RuleType.BOLLINGER_LOWER_TOUCH -> BOLLINGER_LOWER_MODULE
            RuleType.VOLUME_SURGE -> VOLUME_SURGE_MODULE.copy(
                entryClauses = listOf(
                    ConditionClause(EvalMetric.VOLUME_RATIO, EvalOperator.GTE, OperandType.CONSTANT, thresholdValue),
                    ConditionClause(EvalMetric.CLOSE, EvalOperator.GT, OperandType.METRIC, rightMetric = EvalMetric.OPEN)
                )
            )
            RuleType.CHANGE_RATE_PLUNGE -> PLUNGE_DIP_MODULE.copy(
                entryClauses = listOf(
                    ConditionClause(EvalMetric.CHANGE_RATE_PCT, EvalOperator.LTE, OperandType.CONSTANT, -kotlin.math.abs(thresholdValue))
                )
            )
            else -> MA_GOLDEN_CROSS_MODULE
        }
    }
}
