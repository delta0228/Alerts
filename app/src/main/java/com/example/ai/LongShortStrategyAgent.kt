package com.example.ai

import com.example.engine.ConditionClause
import com.example.engine.ElliottWaveEngine
import com.example.engine.EvalMetric
import com.example.engine.EvalOperator
import com.example.engine.LogicalCombinator
import com.example.engine.ModularConditionSpec
import com.example.engine.ModuleSourceTag
import com.example.engine.OperandType
import com.example.engine.TradeSide
import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.MarketType
import com.example.model.RuleType
import com.example.model.Stock
import com.example.model.WavePhase
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Optional indicator context blocks that the user can toggle on.
 * When the set is empty, the agent runs in pure Vanilla mode (ticker/name only).
 */
enum class StrategyContextOption(
    val label: String,
    val shortLabel: String
) {
    PRICE_MA("가격 · 이동평균선", "가격/이평"),
    MOMENTUM("모멘텀 (RSI · MACD)", "RSI/MACD"),
    VOLATILITY_VOLUME("볼린저 · 거래량", "볼린저/거래량"),
    ELLIOTT_WAVE("엘리엇 파동", "엘리엇")
}

enum class RecommendedPosition(val label: String, val badgeText: String) {
    LONG("롱 (매수 관점)", "LONG"),
    SHORT("숏 (하락/인버스 관점)", "SHORT"),
    NEUTRAL("관망 (중립)", "NEUTRAL");

    fun toTradeSide(): TradeSide = if (this == SHORT) TradeSide.SHORT else TradeSide.LONG
}

data class LongShortRecommendation(
    val symbol: String,
    val stockName: String,
    val market: MarketType,
    val timeframe: ChartTimeframe,
    val usedOptions: Set<StrategyContextOption>,
    val promptContextPreview: String,
    val position: RecommendedPosition,
    val confidencePct: Int,
    val entryPrice: Double,
    val takeProfitPct: Double,
    val stopLossPct: Double,
    val maxHoldBars: Int,
    val strategyTitle: String,
    val summary: String,
    val rationale: List<String>,
    val invalidationNote: String,
    val sourceLabel: String,
    val strategyModule: ModularConditionSpec
) {
    val isVanilla: Boolean get() = usedOptions.isEmpty()

    val targetPrice: Double
        get() = if (position == RecommendedPosition.SHORT) {
            entryPrice * (1.0 - takeProfitPct / 100.0)
        } else {
            entryPrice * (1.0 + takeProfitPct / 100.0)
        }

    val stopLossPrice: Double
        get() = if (position == RecommendedPosition.SHORT) {
            entryPrice * (1.0 + stopLossPct / 100.0)
        } else {
            entryPrice * (1.0 - stopLossPct / 100.0)
        }

    val riskRewardRatio: Double
        get() = if (stopLossPct > 0.0) takeProfitPct / stopLossPct else 1.0
}

sealed interface LongShortAgentState {
    data object Idle : LongShortAgentState
    data class Analyzing(val stageLabel: String, val streamedChars: Int = 0) : LongShortAgentState
    data class Success(val recommendation: LongShortRecommendation) : LongShortAgentState
    data class Error(val message: String) : LongShortAgentState
}

object LongShortStrategyAgent {

    private val clauseSchema: Schema = Schema.obj(
        properties = mapOf(
            "leftMetric" to Schema.enumeration(
                values = EvalMetric.entries.map { it.name },
                description = "좌변 지표"
            ),
            "operator" to Schema.enumeration(
                values = EvalOperator.entries.map { it.name },
                description = "비교 연산자"
            ),
            "rightType" to Schema.enumeration(
                values = OperandType.entries.map { it.name },
                description = "우변 타입 (CONSTANT, METRIC, METRIC_MULTIPLIER)"
            ),
            "rightValue" to Schema.double("기준 수치 또는 배수"),
            "rightMetric" to Schema.enumeration(
                values = EvalMetric.entries.map { it.name },
                description = "rightType이 METRIC 또는 METRIC_MULTIPLIER일 때 우변 지표"
            )
        ),
        optionalProperties = listOf("rightMetric")
    )

    private val recommendationSchema: Schema = Schema.obj(
        properties = mapOf(
            "position" to Schema.enumeration(
                values = listOf("LONG", "SHORT", "NEUTRAL"),
                description = "추천 방향: LONG, SHORT, NEUTRAL"
            ),
            "confidencePct" to Schema.integer("신뢰도 0~100"),
            "strategyTitle" to Schema.string("추천 전략 이름 (한국어, 24자 이내)"),
            "summary" to Schema.string("전략 핵심 요약 1~2문장 (한국어)"),
            "rationale" to Schema.array(
                items = Schema.string("근거 항목"),
                description = "정량적 또는 종목 특성 기반 핵심 근거 2~3개"
            ),
            "invalidationNote" to Schema.string("시나리오 무효화 조건 및 리스크 주의사항 1문장"),
            "takeProfitPct" to Schema.double("권장 익절 목표 % (1.0 ~ 25.0)"),
            "stopLossPct" to Schema.double("권장 손절 한도 % (0.5 ~ 15.0)"),
            "maxHoldBars" to Schema.integer("권장 최대 보유 봉 수 (3 ~ 60)"),
            "entryCombinator" to Schema.enumeration(listOf("AND", "OR"), "진입 조건 논리 결합"),
            "entryClauses" to Schema.array(clauseSchema, "백테스트/알림용 진입 조건 목록 (최소 1개)"),
            "exitCombinator" to Schema.enumeration(listOf("AND", "OR"), "청산 조건 논리 결합"),
            "exitClauses" to Schema.array(clauseSchema, "반대 신호 청산 조건 목록")
        )
    )

    private val systemPrompt = content {
        text(
            """
            당신은 주식 롱/숏 전략 추천 및 백테스트 설계 에이전트입니다.
            사용자가 지정한 종목에 대해 제공된 입력 컨텍스트만을 근거로 LONG / SHORT / NEUTRAL(관망) 전략을 제안하세요.
            - 입력이 Vanilla(티커/종목명만 제공)인 경우: 가짜 실시간 지표를 지어내지 말고, 해당 종목의 섹터·변동성 특성과 범용 퀀트 규칙을 바탕으로 실행 가능한 롱 또는 숏 전략을 제안하세요.
            - 선택적 지표 컨텍스트가 제공된 경우: 제공된 실제 수치를 인용하여 근거를 설명하세요.
            - 확정적 매수·매도 권유 표현은 피하고, 조건 기반 시나리오와 무효화(손절) 기준을 명확히 제시하세요.
            - entryClauses에는 반드시 1개 이상의 유효한 조건 절을 포함해 백테스트 엔진에서 즉시 검증할 수 있게 하세요.
            - 반드시 지정된 JSON 스키마로만 응답하세요.
            """.trimIndent()
        )
    }

    /**
     * Builds the exact input context sent to the agent.
     * In Vanilla mode (selectedOptions is empty), only ticker/name/market/timeframe are included.
     */
    fun buildPromptContext(
        stock: Stock,
        timeframe: ChartTimeframe,
        candles: List<CalculatedCandle>,
        selectedOptions: Set<StrategyContextOption>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("[대상 종목]")
        sb.appendLine("- 종목명: ${stock.name}")
        sb.appendLine("- 티커: ${stock.symbol} (${stock.market.name})")
        sb.appendLine("- 분석 기준 주기: ${timeframe.label}")

        if (selectedOptions.isEmpty()) {
            sb.appendLine("- 입력 모드: Vanilla (지표 미주입 — 티커 단독 분석)")
            return sb.toString().trim()
        }

        sb.appendLine("- 입력 모드: 옵션 지표 포함 (${selectedOptions.joinToString(", ") { it.shortLabel }})")
        val latest = candles.lastOrNull()
        val ind = latest?.indicators

        if (StrategyContextOption.PRICE_MA in selectedOptions) {
            sb.appendLine()
            sb.appendLine("[가격 · 이동평균선]")
            val priceStr = formatPrice(stock.currentPrice, stock.market.isUsdPriced)
            sb.appendLine("- 현재가: $priceStr (등락률 %+.2f%%)".format(stock.changeRate))
            if (ind != null) {
                val ma5 = ind.ma5?.let { formatPrice(it, stock.market.isUsdPriced) } ?: "N/A"
                val ma20 = ind.ma20?.let { formatPrice(it, stock.market.isUsdPriced) } ?: "N/A"
                val ma60 = ind.ma60?.let { formatPrice(it, stock.market.isUsdPriced) } ?: "N/A"
                sb.appendLine("- MA5: $ma5 / MA20: $ma20 / MA60: $ma60")
                val recent20 = candles.takeLast(20)
                if (recent20.isNotEmpty()) {
                    val hi = recent20.maxOf { it.candle.high }
                    val lo = recent20.minOf { it.candle.low }
                    sb.appendLine(
                        "- 최근 20봉 범위: 저가 ${formatPrice(lo, stock.market.isUsdPriced)} ~ 고가 ${formatPrice(hi, stock.market.isUsdPriced)}"
                    )
                }
            }
        }

        if (StrategyContextOption.MOMENTUM in selectedOptions) {
            sb.appendLine()
            sb.appendLine("[모멘텀 (RSI · MACD)]")
            if (ind != null) {
                sb.appendLine("- RSI(14): ${ind.rsi14?.let { "%.1f".format(it) } ?: "N/A"}")
                sb.appendLine(
                    "- MACD: ${ind.macd?.let { "%.3f".format(it) } ?: "N/A"} / Signal: ${ind.macdSignal?.let { "%.3f".format(it) } ?: "N/A"} / Hist: ${ind.macdHist?.let { "%+.3f".format(it) } ?: "N/A"}"
                )
            } else {
                sb.appendLine("- 지표 데이터 로딩 중")
            }
        }

        if (StrategyContextOption.VOLATILITY_VOLUME in selectedOptions) {
            sb.appendLine()
            sb.appendLine("[볼린저 밴드 · 거래량]")
            if (latest != null && ind != null) {
                val bbU = ind.bollingerUpper?.let { formatPrice(it, stock.market.isUsdPriced) } ?: "N/A"
                val bbM = ind.bollingerMiddle?.let { formatPrice(it, stock.market.isUsdPriced) } ?: "N/A"
                val bbL = ind.bollingerLower?.let { formatPrice(it, stock.market.isUsdPriced) } ?: "N/A"
                sb.appendLine("- 볼린저 밴드: 상단 $bbU / 중심 $bbM / 하단 $bbL")
                val volRatio = if ((ind.volumeMa20 ?: 0.0) > 0.0) {
                    latest.candle.volume.toDouble() / ind.volumeMa20!!
                } else null
                sb.appendLine(
                    "- 거래량: %,d주 (20봉 평균 대비 ${volRatio?.let { "%.2f배".format(it) } ?: "N/A"})".format(latest.candle.volume)
                )
            } else {
                sb.appendLine("- 데이터 로딩 중")
            }
        }

        if (StrategyContextOption.ELLIOTT_WAVE in selectedOptions) {
            sb.appendLine()
            sb.appendLine("[엘리엇 파동]")
            if (candles.size >= 15) {
                val wave = ElliottWaveEngine.analyzeElliottWaves(candles)
                sb.appendLine("- 현재 국면: ${wave.currentPhase.title} (신뢰도 ${wave.confidenceScore}%)")
                sb.appendLine("- 패턴: ${wave.patternType.displayName}")
                sb.appendLine("- 전략 팁: ${wave.strategyTip}")
            } else {
                sb.appendLine("- 유효한 엘리엇 파동 패턴 미감지")
            }
        }

        return sb.toString().trim()
    }

    suspend fun recommendStrategy(
        stock: Stock,
        timeframe: ChartTimeframe,
        candles: List<CalculatedCandle>,
        selectedOptions: Set<StrategyContextOption>,
        onProgress: (stageLabel: String, chars: Int) -> Unit = { _, _ -> }
    ): LongShortRecommendation {
        val contextText = buildPromptContext(stock, timeframe, candles, selectedOptions)

        // Try Firebase AI (Gemini) when initialized; fall back seamlessly to on-device engine otherwise.
        val isFirebaseReady = runCatching { FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isNotEmpty() }
            .getOrDefault(false)

        if (isFirebaseReady) {
            try {
                onProgress(
                    if (selectedOptions.isEmpty()) "Gemini Vanilla(티커 단독) 분석 중..." else "Gemini 에이전트 지표 분석 중...",
                    0
                )
                return requestGeminiRecommendation(
                    stock = stock,
                    timeframe = timeframe,
                    selectedOptions = selectedOptions,
                    contextText = contextText,
                    modelName = "gemini-4-hydrogen",
                    thinkingLevel = ThinkingLevel.LOW,
                    timeoutMs = 22_000L,
                    onChunk = { chars -> onProgress("롱/숏 전략 구조화 중...", chars) }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                try {
                    onProgress("보조 모델로 재시도 중...", 0)
                    return requestGeminiRecommendation(
                        stock = stock,
                        timeframe = timeframe,
                        selectedOptions = selectedOptions,
                        contextText = contextText,
                        modelName = "gemini-3.5-flash-lite",
                        thinkingLevel = ThinkingLevel.MINIMAL,
                        timeoutMs = 25_000L,
                        onChunk = { chars -> onProgress("롱/숏 전략 구조화 중...", chars) }
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Fall through to deterministic on-device fallback
                }
            }
        }

        onProgress(
            if (selectedOptions.isEmpty()) "Vanilla 티커 컨텍스트 분석 중..." else "선택 지표(${selectedOptions.size}개) 분석 중...",
            0
        )
        kotlinx.coroutines.delay(220L)
        onProgress("롱/숏 진입·목표·손절 전략 구성 중...", 0)
        kotlinx.coroutines.delay(220L)
        return buildOnDeviceFallbackRecommendation(
            stock = stock,
            timeframe = timeframe,
            candles = candles,
            selectedOptions = selectedOptions,
            contextText = contextText
        )
    }

    private suspend fun requestGeminiRecommendation(
        stock: Stock,
        timeframe: ChartTimeframe,
        selectedOptions: Set<StrategyContextOption>,
        contextText: String,
        modelName: String,
        thinkingLevel: ThinkingLevel,
        timeoutMs: Long,
        onChunk: (Int) -> Unit
    ): LongShortRecommendation {
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recommendationSchema
                maxOutputTokens = 4096
                temperature = 0.25f
                thinkingConfig = thinkingConfig { this.thinkingLevel = thinkingLevel }
            },
            systemInstruction = systemPrompt
        )

        val buffer = StringBuilder()
        withTimeout(timeoutMs) {
            model.generateContentStream(
                content {
                    text("아래 입력 컨텍스트를 바탕으로 이 종목의 롱/숏 전략과 백테스트 모듈을 JSON으로 제안하세요:\n\n$contextText")
                }
            ).collect { chunk ->
                val piece = chunk.text ?: ""
                if (piece.isNotEmpty()) {
                    buffer.append(piece)
                    onChunk(buffer.length)
                }
            }
        }

        val raw = buffer.toString().trim()
        if (raw.isEmpty()) throw IllegalStateException("빈 AI 응답")
        return parseGeminiJson(raw, stock, timeframe, selectedOptions, contextText)
    }

    private fun parseGeminiJson(
        rawJson: String,
        stock: Stock,
        timeframe: ChartTimeframe,
        selectedOptions: Set<StrategyContextOption>,
        contextText: String
    ): LongShortRecommendation {
        val cleaned = rawJson
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(cleaned)

        val posStr = obj.optString("position", "NEUTRAL").uppercase()
        val position = when (posStr) {
            "LONG" -> RecommendedPosition.LONG
            "SHORT" -> RecommendedPosition.SHORT
            else -> RecommendedPosition.NEUTRAL
        }
        val confidence = obj.optInt("confidencePct", 62).coerceIn(10, 95)
        val title = obj.optString("strategyTitle").trim().ifBlank { "${stock.name} ${position.badgeText} 전략" }
        val summary = obj.optString("summary").trim().ifBlank { "입력된 컨텍스트를 바탕으로 구성한 조건 기반 전략입니다." }
        val invalidation = obj.optString("invalidationNote").trim()
            .ifBlank { "손절 기준 이탈 시 시나리오를 즉시 재평가하세요." }
        val tp = obj.optDouble("takeProfitPct", 5.0).coerceIn(1.0, 25.0)
        val sl = obj.optDouble("stopLossPct", 2.5).coerceIn(0.5, 15.0)
        val maxHold = obj.optInt("maxHoldBars", 20).coerceIn(3, 60)

        val rationaleArr = obj.optJSONArray("rationale")
        val rationale = buildList {
            if (rationaleArr != null) {
                for (i in 0 until rationaleArr.length()) {
                    val line = rationaleArr.optString(i).trim()
                    if (line.isNotEmpty()) add(line)
                }
            }
        }.ifEmpty { listOf(summary) }

        val entryCombinator = if (obj.optString("entryCombinator", "AND").equals("OR", true)) {
            LogicalCombinator.OR
        } else {
            LogicalCombinator.AND
        }
        val exitCombinator = if (obj.optString("exitCombinator", "OR").equals("AND", true)) {
            LogicalCombinator.AND
        } else {
            LogicalCombinator.OR
        }
        val entryClauses = parseClauseArray(obj.optJSONArray("entryClauses")).ifEmpty {
            defaultClausesForPosition(position).first
        }
        val exitClauses = parseClauseArray(obj.optJSONArray("exitClauses")).ifEmpty {
            defaultClausesForPosition(position).second
        }

        val module = ModularConditionSpec(
            id = "ai_ls_${stock.symbol}_${System.currentTimeMillis()}",
            name = title,
            description = summary,
            sourceTag = ModuleSourceTag.AI_AGENT,
            iconEmoji = if (position == RecommendedPosition.SHORT) "🔻" else if (position == RecommendedPosition.LONG) "🚀" else "⚖️",
            entryCombinator = entryCombinator,
            entryClauses = entryClauses,
            exitCombinator = exitCombinator,
            exitClauses = exitClauses,
            recommendedTakeProfitPct = tp,
            recommendedStopLossPct = sl,
            recommendedMaxHoldBars = maxHold,
            exitOnOppositeSignal = exitClauses.isNotEmpty(),
            linkedRuleType = if (position == RecommendedPosition.SHORT) RuleType.RSI_OVERBOUGHT else RuleType.RSI_OVERSOLD
        )

        return LongShortRecommendation(
            symbol = stock.symbol,
            stockName = stock.name,
            market = stock.market,
            timeframe = timeframe,
            usedOptions = selectedOptions,
            promptContextPreview = contextText,
            position = position,
            confidencePct = confidence,
            entryPrice = stock.currentPrice,
            takeProfitPct = tp,
            stopLossPct = sl,
            maxHoldBars = maxHold,
            strategyTitle = title,
            summary = summary,
            rationale = rationale,
            invalidationNote = invalidation,
            sourceLabel = "Gemini AI",
            strategyModule = module
        )
    }

    /**
     * Deterministic fallback engine used when Firebase AI is not configured locally.
     * Strictly honors Vanilla (ticker-only) vs selected indicator options.
     */
    private fun buildOnDeviceFallbackRecommendation(
        stock: Stock,
        timeframe: ChartTimeframe,
        candles: List<CalculatedCandle>,
        selectedOptions: Set<StrategyContextOption>,
        contextText: String
    ): LongShortRecommendation {
        val isUS = stock.market.isUsdPriced
        val entryPrice = stock.currentPrice.takeIf { it > 0.0 } ?: candles.lastOrNull()?.candle?.close ?: 0.0

        // Pure Vanilla Mode: do NOT inspect technical indicator values; derive clean ticker-level strategy
        if (selectedOptions.isEmpty()) {
            val isCrypto = stock.market == MarketType.CRYPTO
            val isGrowthTech = stock.market == MarketType.US ||
                isCrypto ||
                stock.symbol in setOf("005930", "000660", "035420", "035720", "247540")
            val position = if (stock.changeRate <= -4.5) RecommendedPosition.SHORT else RecommendedPosition.LONG
            val tp = if (isCrypto) 8.0 else if (isGrowthTech) 6.0 else 4.5
            val sl = if (isCrypto) 4.0 else if (isGrowthTech) 3.0 else 2.2
            val (entryClauses, exitClauses) = defaultClausesForPosition(position)
            val title = if (position == RecommendedPosition.SHORT) {
                "${stock.name} 단기 하락추세 숏"
            } else {
                "${stock.name} 추세 돌파 롱"
            }
            val summary = if (position == RecommendedPosition.SHORT) {
                "Vanilla(티커 단독) 모드 기준, 변동성 구간에서 과열·이탈 신호를 노리는 기본 숏 시나리오입니다."
            } else {
                "Vanilla(티커 단독) 모드 기준, 지표 편향 없이 ${stock.name}(${stock.symbol})의 추세 전환 구간을 공략하는 기본 롱 시나리오입니다."
            }
            val rationale = listOf(
                "지표를 주입하지 않은 Vanilla(티커 단독) 입력으로 범용 스윙 규칙을 구성했습니다.",
                if (isGrowthTech) "변동성이 큰 대형/성장주 특성을 고려해 손익비 1 : 2.0(익절 +${tp}% / 손절 -${sl}%)로 설정했습니다."
                else "안정형 종목 특성을 반영해 익절 +${tp}% / 손절 -${sl}% 기준을 적용했습니다.",
                "실시간 차트 수치를 반영하려면 상단 옵션 칩(가격/이평, RSI/MACD 등)을 켜고 재분석하세요."
            )
            val invalidation = if (position == RecommendedPosition.SHORT) {
                "종가가 ${formatPrice(entryPrice * (1.0 + sl / 100.0), isUS)} 상향 돌파 시 숏 시나리오 무효화"
            } else {
                "종가가 ${formatPrice(entryPrice * (1.0 - sl / 100.0), isUS)} 하향 이탈 시 롱 시나리오 무효화"
            }
            val module = ModularConditionSpec(
                id = "vanilla_ls_${stock.symbol}_${System.currentTimeMillis()}",
                name = title,
                description = summary,
                sourceTag = ModuleSourceTag.AI_AGENT,
                iconEmoji = if (position == RecommendedPosition.SHORT) "🔻" else "🧭",
                entryCombinator = LogicalCombinator.AND,
                entryClauses = entryClauses,
                exitCombinator = LogicalCombinator.OR,
                exitClauses = exitClauses,
                recommendedTakeProfitPct = tp,
                recommendedStopLossPct = sl,
                recommendedMaxHoldBars = 20,
                exitOnOppositeSignal = true,
                linkedRuleType = if (position == RecommendedPosition.SHORT) RuleType.MA_DEAD_CROSS else RuleType.MA_GOLDEN_CROSS
            )
            return LongShortRecommendation(
                symbol = stock.symbol,
                stockName = stock.name,
                market = stock.market,
                timeframe = timeframe,
                usedOptions = emptySet(),
                promptContextPreview = contextText,
                position = position,
                confidencePct = 58,
                entryPrice = entryPrice,
                takeProfitPct = tp,
                stopLossPct = sl,
                maxHoldBars = 20,
                strategyTitle = title,
                summary = summary,
                rationale = rationale,
                invalidationNote = invalidation,
                sourceLabel = "온디바이스 분석 (Vanilla)",
                strategyModule = module
            )
        }

        // Indicator-augmented scoring (only evaluates options explicitly checked by user)
        var score = 0 // positive -> LONG, negative -> SHORT
        val rationale = mutableListOf<String>()
        val latest = candles.lastOrNull()
        val ind = latest?.indicators

        if (StrategyContextOption.PRICE_MA in selectedOptions && ind != null) {
            val ma5 = ind.ma5
            val ma20 = ind.ma20
            val ma60 = ind.ma60
            if (ma5 != null && ma20 != null) {
                if (ma5 > ma20 && entryPrice >= ma20) {
                    score += 2
                    rationale.add("단기 5이평(${formatPrice(ma5, isUS)})이 20이평(${formatPrice(ma20, isUS)}) 상단 유지 — 상승 추세 우위")
                } else if (ma5 < ma20 && entryPrice <= ma20) {
                    score -= 2
                    rationale.add("단기 5이평(${formatPrice(ma5, isUS)})이 20이평(${formatPrice(ma20, isUS)}) 하회 — 하락 추세 압력")
                } else {
                    rationale.add("현재가가 20이평(${formatPrice(ma20, isUS)}) 부근에서 방향성 탐색 중")
                }
            }
            if (ma20 != null && ma60 != null) {
                score += if (ma20 > ma60) 1 else -1
            }
        }

        if (StrategyContextOption.MOMENTUM in selectedOptions && ind != null) {
            val rsi = ind.rsi14
            if (rsi != null) {
                when {
                    rsi <= 32.0 -> {
                        score += 2
                        rationale.add("RSI(14) %.1f 과매도권 진입 — 기술적 반등(롱) 유리 구간".format(rsi))
                    }
                    rsi >= 68.0 -> {
                        score -= 2
                        rationale.add("RSI(14) %.1f 과매수권 진입 — 단기 차익실현(숏) 압력 증가".format(rsi))
                    }
                    else -> {
                        rationale.add("RSI(14) %.1f 중립 구간".format(rsi))
                    }
                }
            }
            val hist = ind.macdHist
            if (hist != null) {
                if (hist > 0.0) {
                    score += 1
                    rationale.add("MACD 히스토그램 양전(%+.2f)으로 매수 모멘텀 강화".format(hist))
                } else if (hist < 0.0) {
                    score -= 1
                    rationale.add("MACD 히스토그램 음수(%+.2f)로 하락 모멘텀 우세".format(hist))
                }
            }
        }

        if (StrategyContextOption.VOLATILITY_VOLUME in selectedOptions && latest != null && ind != null) {
            val bbL = ind.bollingerLower
            val bbU = ind.bollingerUpper
            if (bbL != null && latest.candle.close <= bbL * 1.01) {
                score += 1
                rationale.add("볼린저 밴드 하단(${formatPrice(bbL, isUS)}) 근접 — 평균 회귀 반등 주목")
            } else if (bbU != null && latest.candle.close >= bbU * 0.99) {
                score -= 1
                rationale.add("볼린저 밴드 상단(${formatPrice(bbU, isUS)}) 도달 — 단기 저항 구간")
            }
            val volMa = ind.volumeMa20
            if (volMa != null && volMa > 0.0) {
                val ratio = latest.candle.volume.toDouble() / volMa
                if (ratio >= 1.5) {
                    val dir = if (latest.candle.close >= latest.candle.open) "양봉" else "음봉"
                    score += if (latest.candle.close >= latest.candle.open) 1 else -1
                    rationale.add("거래량 20봉 평균 대비 %.1f배 급증($dir 동반)".format(ratio))
                }
            }
        }

        if (StrategyContextOption.ELLIOTT_WAVE in selectedOptions && candles.size >= 15) {
            val wave = ElliottWaveEngine.analyzeElliottWaves(candles)
            when (wave.currentPhase) {
                WavePhase.WAVE_1_START, WavePhase.WAVE_2_PULLBACK, WavePhase.WAVE_3_IMPULSE, WavePhase.WAVE_4_CONSOLIDATION -> {
                    score += 2
                    rationale.add("엘리엇 파동 '${wave.currentPhase.title}' 포착 — 상승 파동 연장(롱) 시나리오")
                }
                WavePhase.WAVE_5_CLIMAX, WavePhase.WAVE_A_CORRECTION, WavePhase.WAVE_B_REBOUND -> {
                    score -= 2
                    rationale.add("엘리엇 파동 '${wave.currentPhase.title}' 포착 — 고점 과열·조정(숏) 대응")
                }
                else -> {
                    rationale.add("엘리엇 파동 '${wave.currentPhase.title}' 진행 중")
                }
            }
        }

        val position = when {
            score >= 1 -> RecommendedPosition.LONG
            score <= -1 -> RecommendedPosition.SHORT
            else -> RecommendedPosition.NEUTRAL
        }
        val confidence = (52 + abs(score) * 7).coerceIn(50, 88)
        val tp = if (position == RecommendedPosition.NEUTRAL) 4.0 else 5.5
        val sl = if (position == RecommendedPosition.NEUTRAL) 2.5 else 2.5
        val maxHold = 20

        val (entryClauses, exitClauses) = buildClausesFromOptions(position, selectedOptions)
        val title = when (position) {
            RecommendedPosition.LONG -> "${stock.name} 지표결합 롱 전략"
            RecommendedPosition.SHORT -> "${stock.name} 지표결합 숏 전략"
            RecommendedPosition.NEUTRAL -> "${stock.name} 중립·돌파 대기 전략"
        }
        val summary = when (position) {
            RecommendedPosition.LONG -> "선택된 ${selectedOptions.size}개 지표에서 상승·반등 신호가 우세해 조건 충족 시 롱 진입을 권장합니다."
            RecommendedPosition.SHORT -> "선택된 ${selectedOptions.size}개 지표에서 하락·과열 압력이 우세해 숏(인버스/헤지) 관점이 유리합니다."
            RecommendedPosition.NEUTRAL -> "강세·약세 지표가 혼재해 추격 진입보다 조건 돌파 확인 후 대응하는 관망 전략입니다."
        }
        val invalidation = if (position == RecommendedPosition.SHORT) {
            "가격이 ${formatPrice(entryPrice * (1.0 + sl / 100.0), isUS)} 이상 상향 돌파 시 숏 시나리오 무효화"
        } else {
            "가격이 ${formatPrice(entryPrice * (1.0 - sl / 100.0), isUS)} 이하 하향 이탈 시 롱 시나리오 무효화"
        }

        val module = ModularConditionSpec(
            id = "quant_ls_${stock.symbol}_${System.currentTimeMillis()}",
            name = title,
            description = summary,
            sourceTag = ModuleSourceTag.AI_AGENT,
            iconEmoji = when (position) {
                RecommendedPosition.LONG -> "🚀"
                RecommendedPosition.SHORT -> "🔻"
                RecommendedPosition.NEUTRAL -> "⚖️"
            },
            entryCombinator = LogicalCombinator.OR,
            entryClauses = entryClauses,
            exitCombinator = LogicalCombinator.OR,
            exitClauses = exitClauses,
            recommendedTakeProfitPct = tp,
            recommendedStopLossPct = sl,
            recommendedMaxHoldBars = maxHold,
            exitOnOppositeSignal = true,
            linkedRuleType = when (position) {
                RecommendedPosition.SHORT -> RuleType.MA_DEAD_CROSS
                else -> RuleType.MA_GOLDEN_CROSS
            }
        )

        return LongShortRecommendation(
            symbol = stock.symbol,
            stockName = stock.name,
            market = stock.market,
            timeframe = timeframe,
            usedOptions = selectedOptions,
            promptContextPreview = contextText,
            position = position,
            confidencePct = confidence,
            entryPrice = entryPrice,
            takeProfitPct = tp,
            stopLossPct = sl,
            maxHoldBars = maxHold,
            strategyTitle = title,
            summary = summary,
            rationale = rationale.take(3).ifEmpty { listOf(summary) },
            invalidationNote = invalidation,
            sourceLabel = "온디바이스 퀀트 분석",
            strategyModule = module
        )
    }

    private fun defaultClausesForPosition(
        position: RecommendedPosition
    ): Pair<List<ConditionClause>, List<ConditionClause>> {
        return if (position == RecommendedPosition.SHORT) {
            listOf(
                ConditionClause(EvalMetric.MA5, EvalOperator.CROSS_UNDER, OperandType.METRIC, rightMetric = EvalMetric.MA20)
            ) to listOf(
                ConditionClause(EvalMetric.MA5, EvalOperator.CROSS_OVER, OperandType.METRIC, rightMetric = EvalMetric.MA20)
            )
        } else {
            listOf(
                ConditionClause(EvalMetric.MA5, EvalOperator.CROSS_OVER, OperandType.METRIC, rightMetric = EvalMetric.MA20)
            ) to listOf(
                ConditionClause(EvalMetric.MA5, EvalOperator.CROSS_UNDER, OperandType.METRIC, rightMetric = EvalMetric.MA20)
            )
        }
    }

    private fun buildClausesFromOptions(
        position: RecommendedPosition,
        options: Set<StrategyContextOption>
    ): Pair<List<ConditionClause>, List<ConditionClause>> {
        val entries = mutableListOf<ConditionClause>()
        val exits = mutableListOf<ConditionClause>()
        val isShort = position == RecommendedPosition.SHORT

        if (StrategyContextOption.MOMENTUM in options) {
            if (isShort) {
                entries.add(ConditionClause(EvalMetric.RSI14, EvalOperator.GTE, OperandType.CONSTANT, 68.0))
                exits.add(ConditionClause(EvalMetric.RSI14, EvalOperator.LTE, OperandType.CONSTANT, 35.0))
            } else {
                entries.add(ConditionClause(EvalMetric.RSI14, EvalOperator.LTE, OperandType.CONSTANT, 32.0))
                exits.add(ConditionClause(EvalMetric.RSI14, EvalOperator.GTE, OperandType.CONSTANT, 68.0))
            }
        }
        if (StrategyContextOption.PRICE_MA in options || entries.isEmpty()) {
            val (defE, defX) = defaultClausesForPosition(position)
            entries.addAll(defE)
            exits.addAll(defX)
        }
        if (StrategyContextOption.VOLATILITY_VOLUME in options) {
            if (isShort) {
                entries.add(ConditionClause(EvalMetric.HIGH, EvalOperator.GTE, OperandType.METRIC, rightMetric = EvalMetric.BOLLINGER_UPPER))
            } else {
                entries.add(ConditionClause(EvalMetric.LOW, EvalOperator.LTE, OperandType.METRIC, rightMetric = EvalMetric.BOLLINGER_LOWER))
            }
        }
        return entries to exits
    }

    private fun parseClauseArray(array: JSONArray?): List<ConditionClause> {
        if (array == null) return emptyList()
        val list = mutableListOf<ConditionClause>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val leftMetric = enumValueOrNull<EvalMetric>(item.optString("leftMetric")) ?: continue
            val operator = enumValueOrNull<EvalOperator>(item.optString("operator")) ?: continue
            val rightType = enumValueOrNull<OperandType>(item.optString("rightType")) ?: OperandType.CONSTANT
            val rightValue = item.optDouble("rightValue", leftMetric.defaultThreshold)
            val rightMetricName = item.optString("rightMetric", "")
            val rightMetric = if (rightMetricName.isNotBlank()) enumValueOrNull<EvalMetric>(rightMetricName) else null
            if (rightType != OperandType.CONSTANT && rightMetric == null) continue
            list.add(
                ConditionClause(
                    leftMetric = leftMetric,
                    operator = operator,
                    rightType = rightType,
                    rightValue = if (rightValue.isNaN()) 0.0 else rightValue,
                    rightMetric = rightMetric
                )
            )
        }
        return list
    }

    private inline fun <reified T : Enum<T>> enumValueOrNull(name: String): T? {
        return enumValues<T>().firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
    }

    private fun formatPrice(price: Double, isUS: Boolean): String {
        return if (isUS) {
            when {
                price < 1.0 -> "$%,.4f".format(price)
                price < 10.0 -> "$%,.3f".format(price)
                else -> "$%,.2f".format(price)
            }
        } else {
            "%,.0f원".format(price)
        }
    }
}
