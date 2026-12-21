package com.example.factcheck

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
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

/**
 * Stage 1 interface: extracts atomic verifiable claims from unstructured news,
 * video transcripts, or research reports.
 */
interface ClaimExtractor {
    suspend fun extract(sourceInput: String): List<ExtractedClaim>
}

/**
 * Deterministic bilingual (KR/EN) atomic claim extractor.
 * Works fully offline/on-device and captures entity, metric/value, date/period,
 * claim_type, market data basis, timezone, and guardrail hints.
 */
class DeterministicClaimExtractor(
    private val whitelist: SourceWhitelistRegistry = SourceWhitelistRegistry.loadDefault()
) : ClaimExtractor {

    override suspend fun extract(sourceInput: String): List<ExtractedClaim> {
        val raw = sourceInput.trim()
        if (raw.isEmpty()) return emptyList()

        val sentences = splitIntoAtomicSentences(raw)
        return sentences.mapNotNull { sentence ->
            val cleaned = cleanBulletPrefix(sentence).trim()
            if (cleaned.length < 6) return@mapNotNull null
            buildClaim(cleaned)
        }
    }

    internal fun splitIntoAtomicSentences(text: String): List<String> {
        val lines = text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val result = mutableListOf<String>()
        for (line in lines) {
            // Split on sentence-ending punctuation without breaking decimals (3.50), dates (2026.12.18), or domains (.gov).
            val parts = line.split(Regex("(?<!\\d)\\.(?!\\d|[a-zA-Z])(?=\\s|$)|[!?]+(?=\\s|$)"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            for (part in parts) {
                val subClauses = splitCompoundClauses(part)
                for (clause in subClauses) {
                    val restored = if (clause.endsWith(".") || clause.endsWith("!") || clause.endsWith("?")) clause else "$clause."
                    result.add(restored)
                }
            }
        }
        return result
    }

    /**
     * Splits compound sentences into atomic clauses ONLY when distinct fact/forecast or
     * contrasting attributions are mixed inside a single sentence, while preserving unified
     * single-event statements (e.g., FOMC rate cut + FOMC dot plot in one sentence).
     */
    internal fun splitCompoundClauses(sentence: String): List<String> {
        val clauseDelimiters = listOf(
            Regex(",\\s*(?:이에\\s*따라|반면|그러나|한편)\\s+"),
            Regex("\\s+(?:이에\\s*따라|반면|그러나|한편)\\s+"),
            Regex("(?<=했고|했으며|했으나|했지만|하지만|지만),\\s+"),
            Regex(",\\s*(?:while|whereas|and\\s+analysts\\s+expect|which\\s+is\\s+expected\\s+to)\\s+", RegexOption.IGNORE_CASE)
        )

        var current = listOf(sentence.trim())
        for (delimiter in clauseDelimiters) {
            val next = mutableListOf<String>()
            for (segment in current) {
                val split = segment.split(delimiter).map { it.trim().trimEnd(',') }.filter { it.isNotEmpty() }
                if (split.size >= 2 && shouldAcceptClauseSplit(split)) {
                    next.addAll(split)
                } else {
                    next.add(segment)
                }
            }
            current = next
        }
        return current
    }

    private fun shouldAcceptClauseSplit(parts: List<String>): Boolean {
        if (parts.any { it.length < 8 }) return false
        val forecastCue = listOf(
            "전망", "예상", "랠리", "급등할", "상승할", "하락할", "본격화될", "불가피",
            "forecast", "expected", "rally", "will surge", "likely to"
        )
        val hasForecastPart = parts.any { p ->
            val l = p.lowercase()
            forecastCue.any { l.contains(it) } && !l.contains("점도표") && !l.contains("dot plot")
        }
        val hasNonForecastPart = parts.any { p ->
            val l = p.lowercase()
            forecastCue.none { l.contains(it) } || l.contains("점도표") || l.contains("dot plot")
        }
        if (hasForecastPart && hasNonForecastPart) return true

        val distinctEntities = parts.map { p -> extractEntity(p, p.lowercase()) }.distinct()
        if (distinctEntities.size >= 2) return true

        val hasStateMediaSplit = parts.any { whitelist.hasStateMediaAttribution(it) } &&
            parts.any { !whitelist.hasStateMediaAttribution(it) }
        return hasStateMediaSplit
    }

    private fun cleanBulletPrefix(sentence: String): String {
        return sentence
            .replace(Regex("^(?:[-*•▪▸]|\\d+[.)]|\\[\\d+])\\s+"), "")
            .trim()
    }

    private fun buildClaim(sentence: String): ExtractedClaim {
        val lower = sentence.lowercase()
        val entity = extractEntity(sentence, lower)
        val metric = extractMetricOrValue(sentence)
        val dateOrPeriod = extractDateOrPeriod(sentence)
        val marketBasis = extractMarketDataBasis(sentence, lower)
        val timezone = extractTimezone(sentence)
        val sourceAttr = extractSourceAttribution(sentence, lower)
        val assertsLaw = detectsEnactedLawAssertion(sentence, lower)
        val assertsFullStrategy = detectsFullPortfolioStrategyAssertion(sentence, lower)
        val claimType = classifyClaimType(sentence, lower, metric, marketBasis)

        val hints = mutableSetOf<GuardrailFlag>()
        if (claimType == ClaimType.FORECAST) {
            hints.add(GuardrailFlag.OPINION_OR_FORECAST)
        }
        if (whitelist.hasStateMediaAttribution(sentence) ||
            (sourceAttr != null && whitelist.hasStateMediaAttribution(sourceAttr))
        ) {
            hints.add(GuardrailFlag.STATE_MEDIA_UNCONFIRMED_BY_COUNTERPARTY)
        }
        if (assertsLaw || containsPolicyPrincipleTerms(lower)) {
            hints.add(GuardrailFlag.POLICY_PRINCIPLE_NOT_LAW)
        }
        if (claimType == ClaimType.MARKET_DATA && (marketBasis == MarketDataBasis.UNSPECIFIED || timezone == null)) {
            hints.add(GuardrailFlag.MARKET_DATA_BASIS_OR_TIMEZONE_DIFF)
        }
        if (assertsFullStrategy) {
            hints.add(GuardrailFlag.PARTIAL_POSITION_OVERGENERALIZATION)
        }

        return ExtractedClaim(
            claimText = sentence,
            entity = entity,
            metricOrValue = metric,
            dateOrPeriod = dateOrPeriod,
            claimType = claimType,
            sourceAttribution = sourceAttr,
            marketDataBasis = marketBasis,
            timezone = timezone,
            assertsEnactedLaw = assertsLaw,
            assertsFullPortfolioStrategy = assertsFullStrategy,
            guardrailHints = hints
        )
    }

    private fun extractEntity(sentence: String, lower: String): String {
        return when {
            lower.contains("뉴욕 연은") || lower.contains("뉴욕연은") ||
                lower.contains("new york fed") || lower.contains("ny fed") ||
                Regex("\\brmp\\b", RegexOption.IGNORE_CASE).containsMatchIn(sentence) ->
                "Federal Reserve Bank of New York"

            lower.contains("fomc") || lower.contains("연준") ||
                lower.contains("federal reserve") || lower.contains("점도표") ||
                lower.contains("dot plot") ->
                "FOMC / Federal Reserve"

            Regex("\\bvix\\b", RegexOption.IGNORE_CASE).containsMatchIn(sentence) ||
                lower.contains("변동성 지수") || lower.contains("cboe") ->
                "Cboe VIX"

            lower.contains("미 재무부") || lower.contains("재무부") || lower.contains("u.s. treasury") ||
                lower.contains("treasury department") ->
                "U.S. Treasury"

            lower.contains("일본은행") || Regex("\\bboj\\b", RegexOption.IGNORE_CASE).containsMatchIn(sentence) ||
                lower.contains("bank of japan") ->
                "Bank of Japan"

            Regex("\\bsec\\b", RegexOption.IGNORE_CASE).containsMatchIn(sentence) ||
                lower.contains("edgar") || lower.contains("13f") || lower.contains("10-k") || lower.contains("8-k") ->
                "SEC EDGAR"

            lower.contains("백악관") || lower.contains("white house") ||
                lower.contains("국무부") || lower.contains("state department") ||
                lower.contains("미·중") || lower.contains("미중") ||
                lower.contains("외교") || lower.contains("정상회담") || lower.contains("정상") ||
                whitelist.hasStateMediaAttribution(sentence) ->
                "White House / Diplomatic Statement"

            lower.contains("헤지펀드") || lower.contains("버리") || lower.contains("포지션") ||
                lower.contains("숏") || lower.contains("short position") || lower.contains("청산") ->
                "Institutional Position / Strategy"

            lower.contains("법률") || lower.contains("법안") || lower.contains("결의안") ||
                lower.contains("정책 원칙") || lower.contains("의회") || lower.contains("congress") ||
                lower.contains("legislation") || lower.contains("resolution") ->
                "Policy / Legislation"

            lower.contains("s&p") || lower.contains("나스닥") || lower.contains("nasdaq") ||
                lower.contains("다우") || lower.contains("증시") || lower.contains("코스피") ->
                "Equity Market Index"

            else -> {
                val firstToken = sentence.split(Regex("\\s+")).take(2).joinToString(" ")
                firstToken.ifBlank { "General Market" }
            }
        }
    }

    private fun extractMetricOrValue(sentence: String): String? {
        val matches = mutableListOf<String>()

        // 1. Rate range e.g. 3.50%~3.75% or 3.50%-3.75% or 3.50% to 3.75%
        Regex("\\d+(?:\\.\\d+)?%\\s*(?:~|-|–|to)\\s*\\d+(?:\\.\\d+)?%", RegexOption.IGNORE_CASE)
            .findAll(sentence).forEach { matches.add(it.value.trim()) }

        // 2. Basis points e.g. 25bp, 25 bps, 0.25%p
        Regex("\\d+(?:\\.\\d+)?\\s*(?:bps?|%p)", RegexOption.IGNORE_CASE)
            .findAll(sentence).forEach { matches.add(it.value.trim()) }

        // 3. Dollar/Currency volumes (KR & EN) e.g. 월 400억 달러, $40 billion, $40B
        Regex("(?:월\\s*)?\\d+(?:,\\d{3})*(?:\\.\\d+)?\\s*(?:조|억)\\s*(?:달러|원|엔)")
            .findAll(sentence).forEach { matches.add(it.value.trim()) }
        Regex("\\$\\d+(?:,\\d{3})*(?:\\.\\d+)?\\s*(?:trillion|billion|million|[TBM]\\b)?", RegexOption.IGNORE_CASE)
            .findAll(sentence).forEach { matches.add(it.value.trim()) }

        // 4. Cut/hike counts e.g. 1회 인하, 2 cuts
        Regex("\\d+\\s*(?:회\\s*(?:인하|인상|동결)|(?:rate\\s*)?(?:cut|cuts|hike|hikes))", RegexOption.IGNORE_CASE)
            .findAll(sentence).forEach { matches.add(it.value.trim()) }

        // 5. Standalone percentages not already captured inside a range
        Regex("\\d+(?:\\.\\d+)?%").findAll(sentence).forEach { m ->
            val v = m.value.trim()
            if (matches.none { it.contains(v) }) {
                matches.add(v)
            }
        }

        // 6. Index/indicator numeric level e.g. VIX 18.20, VIX는 18.20, 종가 15.87
        Regex("(?:VIX|종가|장중|선물|지수|level|close|at|수준)\\s*(?:은|는|가|이|:)?\\s*(\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
            .findAll(sentence).forEach { m ->
                val num = m.groupValues[1]
                if (matches.none { it.contains(num) }) {
                    matches.add(num)
                }
            }

        // 7. Fallback decimal number (avoiding years like 2025/2026)
        if (matches.isEmpty()) {
            Regex("\\b\\d+\\.\\d+\\b").findAll(sentence).forEach { m ->
                matches.add(m.value)
            }
        }

        return matches.distinct().take(3).joinToString(", ").ifBlank { null }
    }

    private fun extractDateOrPeriod(sentence: String): String? {
        val patterns = listOf(
            Regex("\\d{4}-\\d{2}-\\d{2}(?:[T\\s]\\d{2}:\\d{2}(?::\\d{2})?(?:Z|[+-]\\d{2}:?\\d{2}|\\s*(?:EST|EDT|ET|UTC|KST))?)?"),
            Regex("\\d{4}년\\s*\\d{1,2}월\\s*\\d{1,2}일"),
            Regex("\\d{4}년\\s*\\d{1,2}월"),
            Regex("\\d{1,2}월\\s*\\d{1,2}일"),
            Regex("(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\.?\\s+\\d{1,2},?\\s+\\d{4}", RegexOption.IGNORE_CASE),
            Regex("\\d{4}년\\s*[1-4]분기|\\bQ[1-4]\\s*\\d{4}\\b", RegexOption.IGNORE_CASE),
            Regex("\\d{4}년|\\d{1,2}월\\s*FOMC", RegexOption.IGNORE_CASE),
            Regex("전일\\s*종가|당일\\s*종가|연말|연내|장중|현재|올해|내년|year-end|end of year", RegexOption.IGNORE_CASE)
        )
        for (p in patterns) {
            val found = p.find(sentence)?.value?.trim()
            if (!found.isNullOrBlank()) return found
        }
        return null
    }

    private fun extractMarketDataBasis(sentence: String, lower: String): MarketDataBasis {
        return when {
            lower.contains("선물") || lower.contains("futures") -> MarketDataBasis.FUTURES
            lower.contains("종가") || lower.contains("closing") || Regex("\\bclose\\b").containsMatchIn(lower) -> MarketDataBasis.CLOSE
            lower.contains("장중") || lower.contains("intraday") || lower.contains("실시간") ||
                lower.contains("발언") || lower.contains("현재") -> MarketDataBasis.INTRADAY
            else -> MarketDataBasis.UNSPECIFIED
        }
    }

    private fun extractTimezone(sentence: String): String? {
        val m = Regex("\\b(EST|EDT|ET|UTC|GMT|KST|JST|CT|CST|CDT)\\b").find(sentence)
        return m?.groupValues?.get(1)
    }

    private fun extractSourceAttribution(sentence: String, lower: String): String? {
        val known = listOf(
            "신화통신", "환구시보", "인민일보", "타스통신", "관영매체", "관영 언론",
            "xinhua", "global times", "cgtn", "cctv", "tass", "state media",
            "유튜브", "블로그", "커뮤니티", "익명", "소식통", "백악관", "연준", "뉴욕 연은",
            "로이터", "블룸버그", "AP통신", "reuters", "bloomberg", "ap news", "white house"
        )
        return known.firstOrNull { lower.contains(it.lowercase()) }
    }

    private fun classifyClaimType(
        sentence: String,
        lower: String,
        metric: String?,
        basis: MarketDataBasis
    ): ClaimType {
        val strongForecastMarkers = listOf(
            "전망", "예상된다", "예상됨", "예측", "산타 랠리", "연말 랠리", "랠리가", "랠리로",
            "급등할 것", "상승할 것", "하락할 것", "이어갈 것", "본격화될 것", "불가피",
            "기대감", "유력하다", "가능성이 높", "주관적", "낙관론", "비관론",
            "forecast", "expected to", "likely to", "santa rally", "year-end rally",
            "will surge", "will rally", "could surge", "bull run", "predicted to"
        )
        val hasStrongForecast = strongForecastMarkers.any { lower.contains(it) }

        val marketMarkers = listOf(
            "vix", "변동성 지수", "종가", "장중", "선물", "국채금리", "국채 수익률",
            "환율", "주가", "포지션", "숏", "청산", "s&p 500", "나스닥", "nasdaq",
            "close", "intraday", "futures", "yield", "short position", "liquidated"
        )
        val hasMarketMarker = marketMarkers.any { lower.contains(it) } || basis != MarketDataBasis.UNSPECIFIED

        val policyMarkers = listOf(
            "fomc", "기준금리", "금리", "점도표", "dot plot", "rmp", "매입", "양적",
            "연준", "뉴욕 연은", "일본은행", "boj", "재무부", "관세", "제재",
            "법률", "법안", "결의안", "정책 원칙", "입법", "법제화", "행정명령",
            "rate cut", "policy", "bill", "resolution", "enacted", "law", "tariff"
        )
        val hasPolicyMarker = policyMarkers.any { lower.contains(it) }

        // Forward-looking forecasts / opinions always map to FORECAST unless it is a concrete central-bank SEP/dot plot report.
        if (hasStrongForecast && !lower.contains("점도표") && !lower.contains("dot plot") && !lower.contains("fomc")) {
            return ClaimType.FORECAST
        }
        // Diplomatic / state-media statements about tariff deals or summit talks are FACT (to be verified against official party confirmation).
        if ((lower.contains("외교") || lower.contains("정상") || lower.contains("합의했다고") ||
                lower.contains("발언") || whitelist.hasStateMediaAttribution(sentence)) &&
            !lower.contains("fomc") && !lower.contains("rmp") && !lower.contains("법률") && !lower.contains("결의안")
        ) {
            return ClaimType.FACT
        }
        if (hasMarketMarker && (metric != null || lower.contains("포지션") || lower.contains("숏") || lower.contains("청산"))) {
            return ClaimType.MARKET_DATA
        }
        if (hasPolicyMarker) {
            return ClaimType.POLICY
        }
        if (hasStrongForecast) {
            return ClaimType.FORECAST
        }
        return ClaimType.FACT
    }

    private fun detectsEnactedLawAssertion(sentence: String, lower: String): Boolean {
        val lawMarkers = listOf(
            "확정 법률", "법률로 확정", "법률 확정", "법제화 완료", "법제화됐다", "입법 완료",
            "법안이 확정", "법적 구속력이 확정", "의무 법률", "시행법", "법률 시행",
            "enacted law", "enacted into law", "signed into law", "binding law", "passed into law"
        )
        return lawMarkers.any { lower.contains(it) }
    }

    private fun containsPolicyPrincipleTerms(lower: String): Boolean {
        val principleTerms = listOf(
            "정책 원칙", "결의안", "초안", "권고안", "가이드라인", "프레임워크", "비구속",
            "policy principle", "resolution", "draft", "framework", "non-binding"
        )
        return principleTerms.any { lower.contains(it) }
    }

    private fun detectsFullPortfolioStrategyAssertion(sentence: String, lower: String): Boolean {
        val positionTerms = listOf("청산", "축소", "전환", "숏", "포지션", "liquidated", "trimmed", "closed short", "short position")
        val overgeneralizationTerms = listOf(
            "전체 전략", "전면 전환", "완전 전환", "모든 숏", "전량 청산", "전략을 완전히",
            "강세 전환 확정", "약세 관점 폐기", "entire strategy", "all short", "fully flipped",
            "abandoned all shorts", "overall strategy"
        )
        return positionTerms.any { lower.contains(it) } && overgeneralizationTerms.any { lower.contains(it) }
    }
}

private data class GeminiClaimDto(
    @param:Json(name = "claim_text") val claimText: String? = null,
    @param:Json(name = "entity") val entity: String? = null,
    @param:Json(name = "metric_or_value") val metricOrValue: String? = null,
    @param:Json(name = "date_or_period") val dateOrPeriod: String? = null,
    @param:Json(name = "claim_type") val claimType: String? = null
)

/**
 * Optional Gemini-powered claim extractor with automatic deterministic fallback.
 */
class GeminiClaimExtractor(
    private val apiKey: String?,
    private val modelName: String = "gemini-2.5-flash",
    private val fallback: ClaimExtractor = DeterministicClaimExtractor(),
    private val whitelist: SourceWhitelistRegistry = SourceWhitelistRegistry.loadDefault(),
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(24, TimeUnit.SECONDS)
        .build()
) : ClaimExtractor {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listAdapter = moshi.adapter<List<GeminiClaimDto>>(
        Types.newParameterizedType(List::class.java, GeminiClaimDto::class.java)
    )

    override suspend fun extract(sourceInput: String): List<ExtractedClaim> {
        val cleanKey = apiKey?.trim().orEmpty()
        if (cleanKey.isEmpty() || sourceInput.isBlank()) {
            return fallback.extract(sourceInput)
        }
        val remote = runCatching { requestGeminiClaims(sourceInput, cleanKey) }.getOrNull()
        return if (!remote.isNullOrEmpty()) remote else fallback.extract(sourceInput)
    }

    private suspend fun requestGeminiClaims(sourceInput: String, key: String): List<ExtractedClaim> =
        withContext(Dispatchers.IO) {
            val prompt = """
                Extract atomic claims from the following text as a JSON array.
                Required fields per object: claim_text, entity, metric_or_value, date_or_period, claim_type (one of: fact, policy, market_data, forecast).
                Preserve original numbers, dates, and source attributions strictly without hallucinating.
                Text:
                $sourceInput
            """.trimIndent()

            val payload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.1)
                        put("responseMimeType", "application/json")
                    }
                )
            }

            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$key")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Gemini claim extraction HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val text = JSONObject(body)
                    .optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text", "")
                    .orEmpty()
                parseClaimsJson(text)
            }
        }

    internal suspend fun parseClaimsJson(rawJson: String): List<ExtractedClaim> {
        val cleaned = rawJson
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val dtos = listAdapter.fromJson(cleaned).orEmpty()
        val deterministic = DeterministicClaimExtractor(whitelist)
        return dtos.mapNotNull { dto ->
            val text = dto.claimText?.trim().orEmpty()
            if (text.isEmpty()) return@mapNotNull null
            val enriched = deterministic.extract(text).firstOrNull()
            ExtractedClaim(
                claimText = text,
                entity = dto.entity?.trim()?.takeIf { it.isNotEmpty() } ?: enriched?.entity ?: "General",
                metricOrValue = dto.metricOrValue?.trim()?.takeIf { it.isNotEmpty() } ?: enriched?.metricOrValue,
                dateOrPeriod = dto.dateOrPeriod?.trim()?.takeIf { it.isNotEmpty() } ?: enriched?.dateOrPeriod,
                claimType = ClaimType.fromWire(dto.claimType),
                sourceAttribution = enriched?.sourceAttribution,
                marketDataBasis = enriched?.marketDataBasis ?: MarketDataBasis.UNSPECIFIED,
                timezone = enriched?.timezone,
                assertsEnactedLaw = enriched?.assertsEnactedLaw ?: false,
                assertsFullPortfolioStrategy = enriched?.assertsFullPortfolioStrategy ?: false,
                guardrailHints = enriched?.guardrailHints ?: emptySet()
            )
        }
    }
}
