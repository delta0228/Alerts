package com.example.factcheck

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

enum class SourceTier {
    TIER_1,
    TIER_2,
    NONE
}

enum class EvidenceOrigin(val badgeLabel: String) {
    LIVE("LIVE 공식"),
    DEMO("DEMO 샘플")
}

enum class FactCheckMode(val labelKo: String) {
    DEMO_SAMPLE("데모 샘플 DB"),
    LIVE_ONLY("실시간 공식 전용")
}

enum class ClaimType(val wireValue: String) {
    FACT("fact"),
    POLICY("policy"),
    MARKET_DATA("market_data"),
    FORECAST("forecast");

    companion object {
        fun fromWire(raw: String?): ClaimType {
            return when (raw?.trim()?.lowercase()) {
                "policy" -> POLICY
                "market_data", "market-data", "marketdata" -> MARKET_DATA
                "forecast", "opinion" -> FORECAST
                else -> FACT
            }
        }
    }
}

enum class VerificationStatus {
    VERIFIED,
    DISCREPANCY,
    UNVERIFIED_OR_OPINION
}

enum class MarketDataBasis(val labelKo: String) {
    CLOSE("종가"),
    INTRADAY("장중"),
    FUTURES("선물"),
    UNSPECIFIED("기준 미명시")
}

enum class GuardrailFlag {
    POLICY_PRINCIPLE_NOT_LAW,
    STATE_MEDIA_UNCONFIRMED_BY_COUNTERPARTY,
    MARKET_DATA_BASIS_OR_TIMEZONE_DIFF,
    PARTIAL_POSITION_OVERGENERALIZATION,
    OPINION_OR_FORECAST
}

/**
 * Stage 1 output: atomic verifiable claim extracted from raw text, news, transcript, or report.
 */
data class ExtractedClaim(
    val claimText: String,
    val entity: String,
    val metricOrValue: String? = null,
    val dateOrPeriod: String? = null,
    val claimType: ClaimType = ClaimType.FACT,
    val sourceAttribution: String? = null,
    val marketDataBasis: MarketDataBasis = MarketDataBasis.UNSPECIFIED,
    val timezone: String? = null,
    val assertsEnactedLaw: Boolean = false,
    val assertsFullPortfolioStrategy: Boolean = false,
    val guardrailHints: Set<GuardrailFlag> = emptySet()
)

/**
 * Stage 2 evidence record retrieved exclusively from whitelisted Tier 1 / Tier 2 domains.
 */
data class EvidenceDocument(
    val url: String,
    val sourceName: String,
    val title: String,
    val excerpt: String,
    val publishedDate: String,
    val entity: String? = null,
    val metricOrValue: String? = null,
    val marketDataBasis: MarketDataBasis = MarketDataBasis.UNSPECIFIED,
    val timezone: String? = null,
    val isEnactedLaw: Boolean? = null,
    val isOfficialPartyConfirmation: Boolean = false,
    val coversFullPortfolioStrategy: Boolean? = null,
    val keywords: List<String> = emptyList(),
    val origin: EvidenceOrigin = EvidenceOrigin.DEMO
)

/**
 * Strict output item schema matching Section 5 JSON contract.
 */
data class FactCheckResultItem(
    @param:Json(name = "claim_text") val claimText: String,
    @param:Json(name = "claim_type") val claimType: String,
    @param:Json(name = "status") val status: String,
    @param:Json(name = "evidence_tier") val evidenceTier: String,
    @param:Json(name = "evidence_url") val evidenceUrl: String?,
    @param:Json(name = "evidence_excerpt") val evidenceExcerpt: String?,
    @param:Json(name = "discrepancy_note") val discrepancyNote: String?
)

/**
 * Strict top-level output report matching Section 5 JSON contract.
 */
data class FactCheckReport(
    @param:Json(name = "source_input") val sourceInput: String,
    @param:Json(name = "checked_at") val checkedAt: String,
    @param:Json(name = "results") val results: List<FactCheckResultItem>
)

/**
 * Internal enriched evaluation result carrying reference date, corroborating URLs,
 * and guardrail flags for Stage 4 formatting while keeping FactCheckResultItem strictly schema-compliant.
 */
data class EvaluatedClaim(
    val claim: ExtractedClaim,
    val result: FactCheckResultItem,
    val statusEnum: VerificationStatus,
    val tierEnum: SourceTier,
    val referenceDate: String?,
    val referenceSourceName: String?,
    val marketDataBasisNote: String?,
    val corroboratingUrls: List<String> = emptyList(),
    val triggeredGuardrails: Set<GuardrailFlag> = emptySet(),
    val evidenceOrigin: EvidenceOrigin = EvidenceOrigin.DEMO
)

/**
 * Stage 4 formatted alert output separating main verified alert, discrepancy reference section,
 * and excluded unverified/opinion items.
 */
data class FilteredFactCheckAlert(
    val shouldDispatchMainAlert: Boolean,
    val mainAlertTitle: String,
    val mainAlertBody: String,
    val discrepancySection: String?,
    val verifiedItems: List<EvaluatedClaim>,
    val discrepancyItems: List<EvaluatedClaim>,
    val excludedItems: List<EvaluatedClaim>,
    val report: FactCheckReport,
    val reportJson: String
)

object FactCheckJsonCodec {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val reportAdapter = moshi.adapter(FactCheckReport::class.java)
        .serializeNulls()
        .indent("  ")

    private val compactReportAdapter = moshi.adapter(FactCheckReport::class.java)
        .serializeNulls()

    fun toPrettyJson(report: FactCheckReport): String = reportAdapter.toJson(report)

    fun toCompactJson(report: FactCheckReport): String = compactReportAdapter.toJson(report)

    fun fromJson(raw: String): FactCheckReport? = runCatching {
        compactReportAdapter.fromJson(raw)
    }.getOrNull()
}
