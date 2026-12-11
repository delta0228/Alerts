package com.example.ai

import com.example.engine.ConditionClause
import com.example.engine.EvalMetric
import com.example.engine.EvalOperator
import com.example.engine.LogicalCombinator
import com.example.engine.ModularConditionSpec
import com.example.engine.ModuleSourceTag
import com.example.engine.OperandType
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.abs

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
            "moduleName" to Schema.string("생성된 조건식 모듈 이름 (한국어, 25자 이내)"),
            "description" to Schema.string("조건식 진입 및 청산 로직 요약 (한국어 1~2문장)"),
            "iconEmoji" to Schema.string("전략을 표현하는 기호 1개"),
            "entryCombinator" to Schema.enumeration(
                values = listOf("AND", "OR"),
                description = "entryClauses 결합 논리 연산자"
            ),
            "entryClauses" to Schema.array(
                items = clauseSchema,
                description = "조건식 목록 (최소 1개 이상)"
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
            당신은 퀀트 조건식 및 백테스트 모듈 생성 에이전트입니다.
            사용자의 자연어 조건 설명을 받아, 고정 입력 구조(BacktestEvaluationInput)와 고정 출력 JSON 양식에 정확히 일치하는 조건식 모듈을 생성하세요.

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

    private val restClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    suspend fun generateConditionModule(
        userPrompt: String,
        apiKey: String? = null,
        onProgress: (stageLabel: String, chars: Int) -> Unit = { _, _ -> }
    ): ModularConditionSpec {
        val trimmed = userPrompt.trim()
        require(trimmed.isNotEmpty()) { "조건식 설명을 입력해 주세요." }

        // 1. Direct Gemini REST API (when user configures their Gemini API Key)
        val cleanKey = apiKey?.trim().orEmpty()
        if (cleanKey.isNotEmpty()) {
            try {
                onProgress("Gemini 2.5 Flash API 호출 중...", 0)
                return requestViaGeminiRestApi(
                    apiKey = cleanKey,
                    userPrompt = trimmed,
                    onChars = { chars -> onProgress("Gemini JSON 조건식 파싱 중...", chars) }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onProgress("Gemini API 연결 실패 — 온디바이스 폴백 전환 중...", 0)
            }
        }

        // 2. Firebase AI path (when google-services.json is configured)
        val isFirebaseReady = runCatching {
            FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isNotEmpty()
        }.getOrDefault(false)

        if (isFirebaseReady) {
            try {
                onProgress("Gemini 에이전트 분석 중 (고정 규격 변환)...", 0)
                return requestWithModel(
                    modelName = "gemini-4-hydrogen",
                    thinkingLevel = ThinkingLevel.LOW,
                    timeoutMs = 22_000L,
                    userPrompt = trimmed,
                    onChunk = { chars -> onProgress("조건식 AST 모듈 생성 중...", chars) }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: TimeoutCancellationException) {
                try {
                    onProgress("응답 시간 초과 — 보조 모델로 재시도 중...", 0)
                    return requestWithModel(
                        modelName = "gemini-3.5-flash-lite",
                        thinkingLevel = ThinkingLevel.MINIMAL,
                        timeoutMs = 25_000L,
                        userPrompt = trimmed,
                        onChunk = { chars -> onProgress("조건식 AST 모듈 생성 중...", chars) }
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Fall through to on-device parser
                }
            } catch (_: Exception) {
                // Fall through to on-device parser seamlessly
            }
        }

        // Deterministic On-Device Korean/English Natural-Language Condition Parser (zero Firebase dependency)
        onProgress("온디바이스 에이전트 구문 분석 중...", 0)
        delay(200L)
        onProgress("복합 조건식 AST 조립 중...", 0)
        delay(200L)
        return buildOnDeviceConditionSpec(trimmed)
    }

    /**
     * Parses Korean / English natural-language trading condition descriptions into a valid ModularConditionSpec
     * so users can create custom composite AND/OR conditions even without FirebaseApp configured.
     */
    internal fun buildOnDeviceConditionSpec(prompt: String): ModularConditionSpec {
        val normalized = prompt.trim()
        val lower = normalized.lowercase()

        val entryCombinator = if (
            lower.contains("또는") || lower.contains("혹은") || lower.contains("이거나") ||
            Regex("""\bor\b""").containsMatchIn(lower)
        ) {
            LogicalCombinator.OR
        } else {
            LogicalCombinator.AND
        }

        val entryClauses = mutableListOf<ConditionClause>()
        val exitClauses = mutableListOf<ConditionClause>()
        val titleParts = mutableListOf<String>()

        // 1. RSI parsing (e.g., "RSI 30 이하", "RSI(14)가 25 미만", "과매도", "과매수")
        val rsiNumMatch = Regex("""rsi(?:\s*\(\d+\))?[^0-9]{0,10}(\d+(?:\.\d+)?)""").find(lower)
        if (rsiNumMatch != null) {
            val v = rsiNumMatch.groupValues[1].toDoubleOrNull()?.coerceIn(5.0, 95.0) ?: 30.0
            val afterIdx = (rsiNumMatch.range.last + 1).coerceAtMost(lower.length)
            val window = lower.substring(maxOf(0, rsiNumMatch.range.first - 6), minOf(lower.length, afterIdx + 12))
            val isUpper = window.contains("이상") || window.contains("초과") || window.contains("위") ||
                window.contains("돌파") || window.contains(">") || (v >= 60.0 && !window.contains("이하") && !window.contains("미만"))
            val op = when {
                window.contains("초과") || window.contains(">") && !window.contains(">=") -> EvalOperator.GT
                window.contains("미만") || window.contains("<") && !window.contains("<=") -> EvalOperator.LT
                isUpper -> EvalOperator.GTE
                else -> EvalOperator.LTE
            }
            entryClauses.add(ConditionClause(EvalMetric.RSI14, op, OperandType.CONSTANT, v))
            exitClauses.add(
                ConditionClause(
                    EvalMetric.RSI14,
                    if (isUpper) EvalOperator.LTE else EvalOperator.GTE,
                    OperandType.CONSTANT,
                    if (isUpper) 45.0 else 70.0
                )
            )
            titleParts.add("RSI ${v.toInt()}${if (isUpper) "↑" else "↓"}")
        } else if (lower.contains("과매도")) {
            entryClauses.add(ConditionClause(EvalMetric.RSI14, EvalOperator.LTE, OperandType.CONSTANT, 30.0))
            exitClauses.add(ConditionClause(EvalMetric.RSI14, EvalOperator.GTE, OperandType.CONSTANT, 70.0))
            titleParts.add("RSI 과매도")
        } else if (lower.contains("과매수")) {
            entryClauses.add(ConditionClause(EvalMetric.RSI14, EvalOperator.GTE, OperandType.CONSTANT, 70.0))
            exitClauses.add(ConditionClause(EvalMetric.RSI14, EvalOperator.LTE, OperandType.CONSTANT, 45.0))
            titleParts.add("RSI 과매수")
        }

        // 2. Moving Average Golden/Dead Cross or Price vs MA
        val maMatches = Regex("""(?:ma\s*|이평\s*|이동평균\s*)?(5|20|60|120)\s*(?:일\s*이동평균선?|일\s*이평선?|일선|이평선|이평|이동평균선?|봉)?""")
            .findAll(lower)
            .mapNotNull { m ->
                val raw = m.value
                val num = m.groupValues[1].toIntOrNull()
                val looksLikeMa = raw.contains("ma") || raw.contains("이평") || raw.contains("이동평균") ||
                    raw.contains("일선") || lower.contains("골든") || lower.contains("데드")
                if (looksLikeMa && num != null) (num to m.range) else null
            }
            .distinctBy { it.first }
            .toList()
        val maNumbers = maMatches.map { it.first }

        fun intToMa(n: Int): EvalMetric = when (n) {
            5 -> EvalMetric.MA5
            20 -> EvalMetric.MA20
            60 -> EvalMetric.MA60
            else -> EvalMetric.MA120
        }

        if (lower.contains("골든크로스") || lower.contains("골든 크로스") || lower.contains("정배열")) {
            val fast = if (maNumbers.size >= 2) intToMa(maNumbers[0]) else EvalMetric.MA5
            val slow = if (maNumbers.size >= 2) intToMa(maNumbers[1]) else EvalMetric.MA20
            val op = if (lower.contains("정배열") && !lower.contains("골든")) EvalOperator.GT else EvalOperator.CROSS_OVER
            entryClauses.add(ConditionClause(fast, op, OperandType.METRIC, 0.0, slow))
            exitClauses.add(ConditionClause(fast, EvalOperator.CROSS_UNDER, OperandType.METRIC, 0.0, slow))
            titleParts.add(if (op == EvalOperator.CROSS_OVER) "이평 골든크로스" else "이평 정배열")
        } else if (lower.contains("데드크로스") || lower.contains("데드 크로스") || lower.contains("역배열")) {
            val fast = if (maNumbers.size >= 2) intToMa(maNumbers[0]) else EvalMetric.MA5
            val slow = if (maNumbers.size >= 2) intToMa(maNumbers[1]) else EvalMetric.MA20
            val op = if (lower.contains("역배열") && !lower.contains("데드")) EvalOperator.LT else EvalOperator.CROSS_UNDER
            entryClauses.add(ConditionClause(fast, op, OperandType.METRIC, 0.0, slow))
            exitClauses.add(ConditionClause(fast, EvalOperator.CROSS_OVER, OperandType.METRIC, 0.0, slow))
            titleParts.add(if (op == EvalOperator.CROSS_UNDER) "이평 데드크로스" else "이평 역배열")
        } else if (maMatches.isNotEmpty() && !lower.contains("평균 거래량") && !lower.contains("평균거래량")) {
            val (maPeriod, maRange) = maMatches.first()
            val targetMa = intToMa(maPeriod)
            val maWindow = lower.substring(
                maxOf(0, maRange.first - 6),
                minOf(lower.length, maRange.last + 18)
            )
            val isExplicitAbove = maWindow.contains("위") || maWindow.contains("상단") ||
                maWindow.contains("이상") || maWindow.contains("돌파") || maWindow.contains("상향") || maWindow.contains("지지")
            val isBelow = !isExplicitAbove && (
                maWindow.contains("이하") || maWindow.contains("아래") ||
                    maWindow.contains("이탈") || maWindow.contains("하회") || maWindow.contains("하향")
                )
            val isCross = maWindow.contains("돌파") || maWindow.contains("이탈")
            val op = when {
                isCross && isBelow -> EvalOperator.CROSS_UNDER
                isCross -> EvalOperator.CROSS_OVER
                isBelow -> EvalOperator.LTE
                else -> EvalOperator.GTE
            }
            entryClauses.add(ConditionClause(EvalMetric.CLOSE, op, OperandType.METRIC, 0.0, targetMa))
            titleParts.add("${maPeriod}이평 ${if (isBelow) "이탈" else "상단"}")
        }

        // 3. Bollinger Bands
        if (lower.contains("볼린저") || lower.contains("bollinger") || lower.contains("bb")) {
            when {
                lower.contains("상단") || lower.contains("upper") -> {
                    entryClauses.add(ConditionClause(EvalMetric.CLOSE, EvalOperator.GTE, OperandType.METRIC, 0.0, EvalMetric.BOLLINGER_UPPER))
                    exitClauses.add(ConditionClause(EvalMetric.CLOSE, EvalOperator.LTE, OperandType.METRIC, 0.0, EvalMetric.BOLLINGER_MIDDLE))
                    titleParts.add("볼린저 상단")
                }
                lower.contains("중심") || lower.contains("중단") || lower.contains("middle") -> {
                    val op = if (lower.contains("이하") || lower.contains("아래")) EvalOperator.LTE else EvalOperator.GTE
                    entryClauses.add(ConditionClause(EvalMetric.CLOSE, op, OperandType.METRIC, 0.0, EvalMetric.BOLLINGER_MIDDLE))
                    titleParts.add("볼린저 중심")
                }
                else -> {
                    entryClauses.add(ConditionClause(EvalMetric.CLOSE, EvalOperator.LTE, OperandType.METRIC, 0.0, EvalMetric.BOLLINGER_LOWER))
                    exitClauses.add(ConditionClause(EvalMetric.CLOSE, EvalOperator.GTE, OperandType.METRIC, 0.0, EvalMetric.BOLLINGER_MIDDLE))
                    titleParts.add("볼린저 하단")
                }
            }
        }

        // 4. Volume Ratio / Surge
        if (lower.contains("거래량") || lower.contains("volume")) {
            val multMatch = Regex("""(\d+(?:\.\d+)?)\s*배""").find(lower)
            val mult = multMatch?.groupValues?.get(1)?.toDoubleOrNull()?.coerceIn(0.5, 20.0) ?: 2.0
            entryClauses.add(ConditionClause(EvalMetric.VOLUME_RATIO, EvalOperator.GTE, OperandType.CONSTANT, mult))
            titleParts.add("거래량 ${if (mult == mult.toInt().toDouble()) mult.toInt() else mult}배")
        }

        // 5. MACD
        if (lower.contains("macd")) {
            when {
                lower.contains("데드") || lower.contains("하향") || lower.contains("음수") || lower.contains("이하") -> {
                    entryClauses.add(ConditionClause(EvalMetric.MACD, EvalOperator.CROSS_UNDER, OperandType.METRIC, 0.0, EvalMetric.MACD_SIGNAL))
                    exitClauses.add(ConditionClause(EvalMetric.MACD, EvalOperator.CROSS_OVER, OperandType.METRIC, 0.0, EvalMetric.MACD_SIGNAL))
                    titleParts.add("MACD 하향")
                }
                lower.contains("히스토") || lower.contains("0 이상") || lower.contains("양수") -> {
                    entryClauses.add(ConditionClause(EvalMetric.MACD_HIST, EvalOperator.GT, OperandType.CONSTANT, 0.0))
                    titleParts.add("MACD 양전환")
                }
                else -> {
                    entryClauses.add(ConditionClause(EvalMetric.MACD, EvalOperator.CROSS_OVER, OperandType.METRIC, 0.0, EvalMetric.MACD_SIGNAL))
                    exitClauses.add(ConditionClause(EvalMetric.MACD, EvalOperator.CROSS_UNDER, OperandType.METRIC, 0.0, EvalMetric.MACD_SIGNAL))
                    titleParts.add("MACD 상향")
                }
            }
        }

        // 6. Change Rate (%)
        val pctMatch = Regex("""([+-]?\d+(?:\.\d+)?)\s*%""").find(lower)
        if (pctMatch != null && !lower.contains("익절") && !lower.contains("손절")) {
            val rawPct = pctMatch.groupValues[1].toDoubleOrNull() ?: 3.0
            val isDrop = rawPct < 0.0 || lower.contains("급락") || lower.contains("하락") || lower.contains("폭락")
            val signed = if (isDrop) -abs(rawPct) else abs(rawPct)
            val op = if (isDrop) EvalOperator.LTE else EvalOperator.GTE
            entryClauses.add(ConditionClause(EvalMetric.CHANGE_RATE_PCT, op, OperandType.CONSTANT, signed))
            titleParts.add(if (isDrop) "${signed}% 급락" else "+${signed}% 급등")
        } else if (lower.contains("급등")) {
            entryClauses.add(ConditionClause(EvalMetric.CHANGE_RATE_PCT, EvalOperator.GTE, OperandType.CONSTANT, 4.0))
            titleParts.add("+4% 급등")
        } else if (lower.contains("급락")) {
            entryClauses.add(ConditionClause(EvalMetric.CHANGE_RATE_PCT, EvalOperator.LTE, OperandType.CONSTANT, -3.5))
            titleParts.add("-3.5% 급락")
        }

        // 7. Explicit Price Threshold (e.g. "현재가 70000원 이상", "가격 $50000 돌파")
        val priceMatch = Regex("""(?:현재가|종가|가격|주가)\s*(?:가|이)?\s*(\$)?(\d+(?:,\d+)*(?:\.\d+)?)\s*(원|달러)?(?!\s*(?:일|봉|선|이평|이동평균|%))""").find(lower)
        if (priceMatch != null) {
            val hasCurrency = priceMatch.groupValues[1].isNotEmpty() || priceMatch.groupValues[3].isNotEmpty()
            val priceVal = priceMatch.groupValues[2].replace(",", "").toDoubleOrNull()
            if (priceVal != null && (hasCurrency || priceVal >= 100.0)) {
                val pWindow = lower.substring(
                    maxOf(0, priceMatch.range.first - 4),
                    minOf(lower.length, priceMatch.range.last + 14)
                )
                val isBelow = pWindow.contains("이하") || pWindow.contains("미만") || pWindow.contains("이탈") || pWindow.contains("아래")
                entryClauses.add(
                    ConditionClause(
                        EvalMetric.CLOSE,
                        if (isBelow) EvalOperator.LTE else EvalOperator.GTE,
                        OperandType.CONSTANT,
                        priceVal
                    )
                )
                titleParts.add("가격 ${if (isBelow) "이탈" else "돌파"}")
            }
        }

        // 7b. Candle direction ("양봉" / "음봉")
        if (lower.contains("양봉")) {
            entryClauses.add(ConditionClause(EvalMetric.CLOSE, EvalOperator.GT, OperandType.METRIC, 0.0, EvalMetric.OPEN))
            titleParts.add("양봉")
        } else if (lower.contains("음봉")) {
            entryClauses.add(ConditionClause(EvalMetric.CLOSE, EvalOperator.LT, OperandType.METRIC, 0.0, EvalMetric.OPEN))
            titleParts.add("음봉")
        }

        // 8. Optional TP / SL extraction
        val tpMatch = Regex("""익절[^0-9]{0,6}(\d+(?:\.\d+)?)\s*%?""").find(lower)
        val slMatch = Regex("""손절[^0-9]{0,6}(\d+(?:\.\d+)?)\s*%?""").find(lower)
        val takeProfit = tpMatch?.groupValues?.get(1)?.toDoubleOrNull()?.coerceIn(1.0, 25.0) ?: 5.0
        val stopLoss = slMatch?.groupValues?.get(1)?.toDoubleOrNull()?.coerceIn(0.5, 15.0) ?: 2.5

        // Fallback if user wrote a broad intent like "반등" / "눌림목" / "돌파" without explicit numbers
        if (entryClauses.isEmpty()) {
            when {
                lower.contains("숏") || lower.contains("하락") || lower.contains("매도") -> {
                    entryClauses.add(ConditionClause(EvalMetric.MA5, EvalOperator.CROSS_UNDER, OperandType.METRIC, 0.0, EvalMetric.MA20))
                    entryClauses.add(ConditionClause(EvalMetric.RSI14, EvalOperator.GTE, OperandType.CONSTANT, 55.0))
                    exitClauses.add(ConditionClause(EvalMetric.MA5, EvalOperator.CROSS_OVER, OperandType.METRIC, 0.0, EvalMetric.MA20))
                    titleParts.add("하락 추세 이탈")
                }
                lower.contains("눌림") || lower.contains("반등") || lower.contains("저점") -> {
                    entryClauses.add(ConditionClause(EvalMetric.RSI14, EvalOperator.LTE, OperandType.CONSTANT, 35.0))
                    entryClauses.add(ConditionClause(EvalMetric.CLOSE, EvalOperator.LTE, OperandType.METRIC, 0.0, EvalMetric.BOLLINGER_LOWER))
                    exitClauses.add(ConditionClause(EvalMetric.RSI14, EvalOperator.GTE, OperandType.CONSTANT, 65.0))
                    titleParts.add("눌림목 반등 포착")
                }
                else -> {
                    entryClauses.add(ConditionClause(EvalMetric.CLOSE, EvalOperator.GTE, OperandType.METRIC, 0.0, EvalMetric.MA20))
                    entryClauses.add(ConditionClause(EvalMetric.VOLUME_RATIO, EvalOperator.GTE, OperandType.CONSTANT, 1.5))
                    exitClauses.add(ConditionClause(EvalMetric.CLOSE, EvalOperator.CROSS_UNDER, OperandType.METRIC, 0.0, EvalMetric.MA20))
                    titleParts.add("추세 돌파 모멘텀")
                }
            }
        }

        val moduleName = titleParts.take(3).joinToString(" + ").ifBlank { "나만의 조건식" }
        val description = "입력: \"$normalized\" → ${entryClauses.size}개 조건(${entryCombinator.name})으로 구성된 나만의 조건식"

        return ModularConditionSpec(
            id = "ai_${System.currentTimeMillis()}",
            name = moduleName,
            description = description,
            sourceTag = ModuleSourceTag.AI_AGENT,
            iconEmoji = "⚡",
            entryCombinator = entryCombinator,
            entryClauses = entryClauses,
            exitCombinator = LogicalCombinator.OR,
            exitClauses = exitClauses,
            recommendedTakeProfitPct = takeProfit,
            recommendedStopLossPct = stopLoss,
            recommendedMaxHoldBars = 20,
            exitOnOppositeSignal = exitClauses.isNotEmpty()
        )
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

    /**
     * Direct Gemini REST API call using user-supplied API key (no Firebase dependency).
     */
    private suspend fun requestViaGeminiRestApi(
        apiKey: String,
        userPrompt: String,
        modelName: String = "gemini-2.5-flash",
        onChars: (Int) -> Unit = {}
    ): ModularConditionSpec = withContext(Dispatchers.IO) {
        val promptText = """
            당신은 퀀트 조건식 및 백테스트 모듈 생성 에이전트입니다.
            사용자의 자연어 조건을 아래 JSON 객체 형식으로만 반환하세요(마크다운 설명 없이 순수 JSON):
            {
              "moduleName": "한국어 조건식 이름 (25자 이내)",
              "description": "진입/청산 로직 요약 (1~2문장)",
              "iconEmoji": "기호 1개",
              "entryCombinator": "AND 또는 OR",
              "entryClauses": [
                {"leftMetric": "RSI14|CLOSE|MA5|MA20|MA60|BOLLINGER_LOWER|BOLLINGER_UPPER|MACD|MACD_SIGNAL|MACD_HIST|VOLUME_RATIO|CHANGE_RATE_PCT", "operator": "LT|LTE|GT|GTE|CROSS_OVER|CROSS_UNDER", "rightType": "CONSTANT|METRIC|METRIC_MULTIPLIER", "rightValue": 30.0, "rightMetric": "옵션"}
              ],
              "exitCombinator": "OR",
              "exitClauses": [],
              "recommendedTakeProfitPct": 5.0,
              "recommendedStopLossPct": 2.5,
              "recommendedMaxHoldBars": 20,
              "exitOnOppositeSignal": true
            }
            사용자 조건: $userPrompt
        """.trimIndent()

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", promptText))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.15)
                    put("responseMimeType", "application/json")
                }
            )
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        restClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("Gemini API HTTP ${resp.code}")
            }
            val bodyStr = resp.body?.string().orEmpty()
            val root = JSONObject(bodyStr)
            val text = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                .orEmpty()
            if (text.isBlank()) error("Gemini 빈 응답")
            onChars(text.length)
            parseModularSpecJson(text)
        }
    }

    internal fun parseModularSpecJson(rawJson: String): ModularConditionSpec {
        val cleaned = rawJson
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(cleaned)

        val moduleName = obj.optString("moduleName").trim().ifBlank { "AI 커스텀 조건 모듈" }
        val description = obj.optString("description").trim().ifBlank { "AI 에이전트가 생성한 조건식 모듈" }
        val iconEmoji = obj.optString("iconEmoji").trim().ifBlank { "⚡" }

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
