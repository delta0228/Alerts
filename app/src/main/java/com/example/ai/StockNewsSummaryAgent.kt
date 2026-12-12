package com.example.ai

import com.example.data.remote.StockNewsArticle
import com.example.model.Stock
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class NewsSentimentTone(val label: String, val badgeCode: String) {
    BULLISH("호재", "BULLISH"),
    NEUTRAL("중립", "NEUTRAL"),
    BEARISH("악재", "BEARISH")
}

data class StockNewsSummary(
    val tone: NewsSentimentTone,
    val bullets: List<String>,
    val sourceLabel: String,
    val analyzedAtMillis: Long = System.currentTimeMillis()
)

sealed interface StockNewsUiState {
    data object Idle : StockNewsUiState
    data object Loading : StockNewsUiState
    data class Success(
        val symbol: String,
        val articles: List<StockNewsArticle>,
        val summary: StockNewsSummary,
        val isSummarizingAi: Boolean = false
    ) : StockNewsUiState
    data class Error(val symbol: String, val message: String) : StockNewsUiState
}

private data class GeminiNewsSummaryDto(
    val tone: String? = null,
    val bullets: List<String>? = null
)

/**
 * Stock News 3-Line Summarizer & Sentiment Classifier.
 * Uses Gemini 2.5 Flash REST API when user configures an API key,
 * and falls back seamlessly to deterministic bilingual KR/EN keyword & headline analysis.
 */
object StockNewsSummaryAgent {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val summaryDtoAdapter = moshi.adapter(GeminiNewsSummaryDto::class.java)

    private val restClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(24, TimeUnit.SECONDS)
            .build()
    }

    private val bullishKeywords = listOf(
        "surge", "soar", "rally", "beat", "beats", "record", "upgrade", "buy", "outperform",
        "growth", "profit", "boom", "breakout", "partnership", "deal", "dividend", "ai ",
        "approval", "launch", "expand", "strong", "gain", "jumps", "high", "bullish",
        "호실적", "급등", "돌파", "상향", "수주", "신고가", "흑자", "매수", "성장", "호재", "계약", "확대"
    )

    private val bearishKeywords = listOf(
        "plunge", "drop", "fall", "falls", "miss", "misses", "cut", "cuts", "downgrade",
        "sell", "lawsuit", "probe", "investigation", "recall", "warning", "loss", "decline",
        "slump", "risk", "tariff", "ban", "delay", "layoff", "weak", "bearish", "crash",
        "급락", "하락", "부진", "하향", "적자", "소송", "리콜", "악재", "우려", "축소", "규제", "둔화"
    )

    suspend fun summarizeNews(
        stock: Stock,
        articles: List<StockNewsArticle>,
        apiKey: String? = null
    ): StockNewsSummary {
        val cleanKey = apiKey?.trim().orEmpty()
        if (cleanKey.isNotEmpty() && articles.isNotEmpty()) {
            val remoteSummary = runCatching {
                requestGeminiNewsSummary(stock, articles, cleanKey)
            }.getOrNull()
            if (remoteSummary != null) return remoteSummary
        }
        return summarizeOnDevice(stock, articles)
    }

    private suspend fun requestGeminiNewsSummary(
        stock: Stock,
        articles: List<StockNewsArticle>,
        apiKey: String,
        modelName: String = "gemini-2.5-flash"
    ): StockNewsSummary = withContext(Dispatchers.IO) {
        val headlinesText = articles.take(8).mapIndexed { i, a ->
            "${i + 1}. [${a.publisher}] ${a.title}"
        }.joinToString("\n")

        val prompt = """
            당신은 주식 시장 리서치 애널리스트입니다.
            종목: ${stock.name} (${stock.symbol}), 당일 등락률: ${"%+.2f%%".format(stock.changeRate)}
            최신 뉴스 헤드라인:
            $headlinesText

            위 헤드라인을 종합해 투자자 관점의 핵심 3줄 한국어 요약과 톤(BULLISH/NEUTRAL/BEARISH)을 순수 JSON 객체로만 출력하세요:
            {"tone": "BULLISH|NEUTRAL|BEARISH", "bullets": ["핵심 요약 1", "핵심 요약 2", "핵심 요약 3"]}
            각 bullet은 48자 이내의 간결한 한국어 문장으로 작성하세요.
        """.trimIndent()

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.2)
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
            if (!resp.isSuccessful) error("Gemini News API HTTP ${resp.code}")
            val bodyStr = resp.body?.string().orEmpty()
            val root = JSONObject(bodyStr)
            val text = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                .orEmpty()
            parseGeminiSummaryJson(text)
        }
    }

    internal fun parseGeminiSummaryJson(rawJson: String): StockNewsSummary {
        val cleaned = rawJson
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val dto = summaryDtoAdapter.fromJson(cleaned) ?: error("빈 요약 JSON")
        val tone = when (dto.tone?.trim()?.uppercase()) {
            "BULLISH" -> NewsSentimentTone.BULLISH
            "BEARISH" -> NewsSentimentTone.BEARISH
            else -> NewsSentimentTone.NEUTRAL
        }
        val bullets = dto.bullets.orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(3)
        if (bullets.isEmpty()) error("요약 문장이 비어 있습니다.")
        return StockNewsSummary(
            tone = tone,
            bullets = bullets,
            sourceLabel = "GEMINI AI"
        )
    }

    /**
     * Pure deterministic On-Device Keyword Sentiment & 3-Line News Summary Fallback.
     */
    fun summarizeOnDevice(
        stock: Stock,
        articles: List<StockNewsArticle>
    ): StockNewsSummary {
        if (articles.isEmpty()) {
            val tone = when {
                stock.changeRate >= 1.8 -> NewsSentimentTone.BULLISH
                stock.changeRate <= -1.8 -> NewsSentimentTone.BEARISH
                else -> NewsSentimentTone.NEUTRAL
            }
            return StockNewsSummary(
                tone = tone,
                bullets = listOf(
                    "${stock.name.substringBefore(" (")} 관련 최신 Yahoo Finance 뉴스가 아직 수집되지 않았습니다.",
                    "현재 주가 흐름은 전일 대비 ${"%+.2f%%".format(stock.changeRate)}로 ${tone.label} 구간입니다.",
                    "제미나이 허브 또는 뉴스 새로고침으로 최신 헤드라인을 다시 불러올 수 있습니다."
                ),
                sourceLabel = "ON-DEVICE"
            )
        }

        var bullScore = 0
        var bearScore = 0
        val matchedBull = mutableSetOf<String>()
        val matchedBear = mutableSetOf<String>()

        articles.forEach { article ->
            val lower = article.title.lowercase()
            bullishKeywords.forEach { kw ->
                if (lower.contains(kw)) {
                    bullScore++
                    matchedBull.add(kw.trim())
                }
            }
            bearishKeywords.forEach { kw ->
                if (lower.contains(kw)) {
                    bearScore++
                    matchedBear.add(kw.trim())
                }
            }
        }

        val netScore = (bullScore - bearScore) + when {
            stock.changeRate >= 2.5 -> 1
            stock.changeRate <= -2.5 -> -1
            else -> 0
        }
        val tone = when {
            netScore >= 2 -> NewsSentimentTone.BULLISH
            netScore <= -2 -> NewsSentimentTone.BEARISH
            else -> NewsSentimentTone.NEUTRAL
        }

        val lead = articles.first()
        val second = articles.getOrNull(1)
        val publishers = articles.map { it.publisher }.distinct().take(3).joinToString(" · ")

        val bullet1 = "주요 이슈(${lead.publisher}): ${lead.title.take(58)}" + if (lead.title.length > 58) "…" else ""
        val bullet2 = if (second != null) {
            "후속 동향(${second.publisher}): ${second.title.take(56)}" + if (second.title.length > 56) "…" else ""
        } else {
            "총 ${articles.size}건의 최신 기사가 ${publishers} 등에서 보도되었습니다."
        }
        val keywordHint = when (tone) {
            NewsSentimentTone.BULLISH -> matchedBull.take(3).joinToString(", ").ifEmpty { "상승 모멘텀" }
            NewsSentimentTone.BEARISH -> matchedBear.take(3).joinToString(", ").ifEmpty { "하락 압력" }
            NewsSentimentTone.NEUTRAL -> "긍정(${bullScore})·부정(${bearScore}) 혼재"
        }
        val bullet3 = "감성 분석: ${tone.label} 우세 ($keywordHint · 당일 ${"%+.2f%%".format(stock.changeRate)})"

        return StockNewsSummary(
            tone = tone,
            bullets = listOf(bullet1, bullet2, bullet3),
            sourceLabel = "ON-DEVICE"
        )
    }
}
