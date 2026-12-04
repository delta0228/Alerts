package com.example.ai

import com.example.engine.ConditionClause
import com.example.engine.EvalMetric
import com.example.engine.EvalOperator
import com.example.engine.LogicalCombinator
import com.example.engine.ModularConditionSpec
import com.example.engine.ModuleSourceTag
import com.example.engine.OperandType
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

sealed interface AgentGenerationState {
    data object Idle : AgentGenerationState
    data class Generating(val stageLabel: String, val streamedChars: Int = 0) : AgentGenerationState
    data class Success(val module: ModularConditionSpec) : AgentGenerationState
    data class Error(val message: String) : AgentGenerationState
}

object ConditionModuleAgent {

    private val clauseSchema: Schema = Schema.obj(
        properties = mapOf(
            "leftMetric" to Schema.enumeration(
                values = EvalMetric.entries.map { it.name },
                description = "좌변 지표 (고정 입력 BacktestEvaluationInput에서 추출)"
            ),
            "operator" to Schema.enumeration(
                values = EvalOperator.entries.map { it.name },
                description = "비교 연산자"
            ),
            "rightType" to Schema.enumeration(
                values = OperandType.entries.map { it.name },
                description = "우변 타입: CONSTANT(고정 수치), METRIC(다른 지표와 비교), METRIC_MULTIPLIER(다른 지표 * 배수)"
            ),
            "rightValue" to Schema.double(
                description = "CONSTANT일 때 기준 수치(예: RSI 30이면 30.0), METRIC_MULTIPLIER일 때 배수(예: 1.5), METRIC일 때 0.0"
            ),
            "rightMetric" to Schema.enumeration(
                values = EvalMetric.entries.map { it.name },
                description = "rightType이 METRIC 또는 METRIC_MULTIPLIER일 때 참조할 우변 지표"
            )
        ),
        optionalProperties = listOf("rightMetric")
    )

    private val moduleResponseSchema: Schema = Schema.obj(
        properties = mapOf(
            "moduleName" to Schema.string("생성된 백테스트 조건 모듈 이름 (한국어, 25자 이내)"),
            "description" to Schema.string("매수 진입 및 청산 로직 요약 (한국어 1~2문장)"),
            "iconEmoji" to Schema.string("전략을 표현하는 이모지 1개"),
            "entryCombinator" to Schema.enumeration(
                values = listOf("AND", "OR"),
                description = "entryClauses 결합 논리 연산자"
            ),
            "entryClauses" to Schema.array(
                items = clauseSchema,
                description = "매수 진입 조건 목록 (최소 1개 이상)"
            ),
            "exitCombinator" to Schema.enumeration(
                values = listOf("AND", "OR"),
                description = "exitClauses 결합 논리 연산자"
            ),
            "exitClauses" to Schema.array(
                items = clauseSchema,
                description = "반대 신호 청산 조건 목록 (없으면 빈 배열)"
            ),
            "recommendedTakeProfitPct" to Schema.double("권장 익절 목표 % (1.0 ~ 20.0)"),
            "recommendedStopLossPct" to Schema.double("권장 손절 한도 % (0.5 ~ 15.0)"),
            "recommendedMaxHoldBars" to Schema.integer("권장 최대 보유 봉 수 (3 ~ 120)"),
            "exitOnOppositeSignal" to Schema.boolean("exitClauses 충족 시 즉시 청산 여부")
        )
    )

    private val systemPrompt = content {
        text(
            """
            당신은 퀀트 백테스트 조건 모듈 생성 에이전트입니다.
            사용자의 자연어 매매 전략 설명을 받아, 고정 입력 구조(BacktestEvaluationInput)와 고정 출력 JSON 양식에 정확히 일치하는 조건 모듈을 생성하세요.

            [고정 입력 구조 BacktestEvaluationInput 지표 매핑 규칙]
            - CLOSE / OPEN / HIGH / LOW: 현재 봉의 종가/시가/고가/저가
            - RSI14: 14일 RSI (0~100, 과매도는 보통 <= 30.0, 과매수는 >= 70.0)
            - MA5 / MA20 / MA60 / MA120: 5/20/60/120 이동평균선
            - BOLLINGER_UPPER / BOLLINGER_MIDDLE / BOLLINGER_LOWER: 볼린저밴드 상단/중심/하단
            - MACD / MACD_SIGNAL / MACD_HIST: MACD 지표
            - VOLUME / VOLUME_MA20 / VOLUME_RATIO: 거래량, 20일 평균 거래량, 거래량 배수(volume / volumeMa20)
            - CHANGE_RATE_PCT: 직전 봉 대비 등락률(%) (예: -3% 급락이면 CHANGE_RATE_PCT LTE CONSTANT -3.0)
            - UNREALIZED_PNL_PCT / BARS_HELD: 현재 보유 수익률(%), 보유 봉 수

            [중요 작성 지침]
            1. '거래량 2배 돌파' -> leftMetric=VOLUME_RATIO, operator=GTE, rightType=CONSTANT, rightValue=2.0
            2. '5일선이 20일선 골든크로스' -> leftMetric=MA5, operator=CROSS_OVER, rightType=METRIC, rightMetric=MA20
            3. '종가가 볼린저 하단 이하' -> leftMetric=CLOSE, operator=LTE, rightType=METRIC, rightMetric=BOLLINGER_LOWER
            4. 'RSI 30 이하' -> leftMetric=RSI14, operator=LTE, rightType=CONSTANT, rightValue=30.0
            5. entryClauses에는 최소 1개 이상의 유효한 조건을 반드시 포함하세요.
            6. 반드시 정의된 JSON 스키마만 출력하세요.
            """.trimIndent()
        )
    }

    suspend fun generateConditionModule(
        userPrompt: String,
        onProgress: (stageLabel: String, chars: Int) -> Unit = { _, _ -> }
    ): ModularConditionSpec {
        val trimmed = userPrompt.trim()
        require(trimmed.isNotEmpty()) { "조건문 설명을 입력해 주세요." }

        return try {
            onProgress("Gemini 에이전트 분석 중 (고정 규격 변환)...", 0)
            requestWithModel(
                modelName = "gemini-4-hydrogen",
                thinkingLevel = ThinkingLevel.LOW,
                timeoutMs = 25_000L,
                userPrompt = trimmed,
                onChunk = { chars -> onProgress("조건 AST 모듈 생성 중...", chars) }
            )
        } catch (e: TimeoutCancellationException) {
            onProgress("응답 시간 초과 — 보조 모델로 재시도 중...", 0)
            requestWithModel(
                modelName = "gemini-3.5-flash-lite",
                thinkingLevel = ThinkingLevel.MINIMAL,
                timeoutMs = 35_000L,
                userPrompt = trimmed,
                onChunk = { chars -> onProgress("조건 AST 모듈 생성 중...", chars) }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (primaryError: Exception) {
            onProgress("보조 모델로 재시도 중...", 0)
            requestWithModel(
                modelName = "gemini-3.5-flash-lite",
                thinkingLevel = ThinkingLevel.MINIMAL,
                timeoutMs = 35_000L,
                userPrompt = trimmed,
                onChunk = { chars -> onProgress("조건 AST 모듈 생성 중...", chars) }
            )
        }
    }

    private suspend fun requestWithModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        timeoutMs: Long,
        userPrompt: String,
        onChunk: (Int) -> Unit
    ): ModularConditionSpec {
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = moduleResponseSchema
                maxOutputTokens = 4096
                temperature = 0.2f
                thinkingConfig = thinkingConfig {
                    this.thinkingLevel = thinkingLevel
                }
            },
            systemInstruction = systemPrompt
        )

        val buffer = StringBuilder()
        withTimeout(timeoutMs) {
            model.generateContentStream(
                content {
                    text("다음 전략을 고정 BacktestEvaluationInput 규격의 백테스트 모듈 JSON으로 변환하세요:\n$userPrompt")
                }
            ).collect { chunk ->
                val piece = chunk.text ?: ""
                if (piece.isNotEmpty()) {
                    buffer.append(piece)
                    onChunk(buffer.length)
                }
            }
        }

        val rawJson = buffer.toString().trim()
        if (rawJson.isEmpty()) {
            throw IllegalStateException("AI 에이전트로부터 빈 응답을 받았습니다.")
        }
        return parseModularSpecJson(rawJson)
    }

    internal fun parseModularSpecJson(rawJson: String): ModularConditionSpec {
        val cleaned = rawJson
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(cleaned)

        val moduleName = obj.optString("moduleName").trim().ifBlank { "AI 커스텀 조건 모듈" }
        val description = obj.optString("description").trim().ifBlank { "AI 에이전트가 생성한 백테스트 조건 모듈" }
        val iconEmoji = obj.optString("iconEmoji").trim().ifBlank { "🤖" }

        val entryCombinator = parseCombinator(obj.optString("entryCombinator", "AND"))
        val entryClauses = parseClauseArray(obj.optJSONArray("entryClauses"))
        if (entryClauses.isEmpty()) {
            throw IllegalStateException("생성된 모듈에 진입 조건이 없습니다. 더 구체적인 지표 조건을 입력해 주세요.")
        }

        val exitCombinator = parseCombinator(obj.optString("exitCombinator", "OR"))
        val exitClauses = parseClauseArray(obj.optJSONArray("exitClauses"))

        val takeProfit = obj.optDouble("recommendedTakeProfitPct", 4.0).coerceIn(0.5, 30.0)
        val stopLoss = obj.optDouble("recommendedStopLossPct", 2.0).coerceIn(0.5, 20.0)
        val maxHold = obj.optInt("recommendedMaxHoldBars", 20).coerceIn(3, 120)
        val exitOnOpposite = obj.optBoolean("exitOnOppositeSignal", exitClauses.isNotEmpty())

        return ModularConditionSpec(
            id = "ai_${System.currentTimeMillis()}",
            name = moduleName,
            description = description,
            sourceTag = ModuleSourceTag.AI_AGENT,
            iconEmoji = iconEmoji,
            entryCombinator = entryCombinator,
            entryClauses = entryClauses,
            exitCombinator = exitCombinator,
            exitClauses = exitClauses,
            recommendedTakeProfitPct = takeProfit,
            recommendedStopLossPct = stopLoss,
            recommendedMaxHoldBars = maxHold,
            exitOnOppositeSignal = exitOnOpposite
        )
    }

    private fun parseCombinator(value: String): LogicalCombinator {
        return if (value.equals("OR", ignoreCase = true)) LogicalCombinator.OR else LogicalCombinator.AND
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
            val rightMetric = if (rightMetricName.isNotBlank()) {
                enumValueOrNull<EvalMetric>(rightMetricName)
            } else {
                null
            }

            if (rightType != OperandType.CONSTANT && rightMetric == null) {
                continue
            }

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
}
