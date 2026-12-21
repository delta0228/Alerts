package com.example.factcheck

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class FactCheckPipelineConfig(
    val enabled: Boolean = true,
    val liveFetchEnabled: Boolean = false,
    val sourcesPath: String? = null,
    val excludedLogDir: File? = null,
    val geminiApiKey: String? = null
) {
    companion object {
        fun fromEnvironment(env: Map<String, String> = System.getenv()): FactCheckPipelineConfig {
            val enabled = env["FACT_CHECK_ENABLED"]?.trim()?.lowercase()?.let { it != "false" && it != "0" } ?: true
            val liveFetch = env["FACT_CHECK_LIVE_FETCH"]?.trim()?.lowercase()?.let { it == "true" || it == "1" } ?: false
            val sourcesPath = env["FACT_CHECK_SOURCES_PATH"]?.trim()?.takeIf { it.isNotEmpty() }
            val logDir = env["FACT_CHECK_LOG_DIR"]?.trim()?.takeIf { it.isNotEmpty() }?.let { File(it) }
            val geminiKey = env["GEMINI_API_KEY"]?.trim()?.takeIf { it.isNotEmpty() }
            return FactCheckPipelineConfig(
                enabled = enabled,
                liveFetchEnabled = liveFetch,
                sourcesPath = sourcesPath,
                excludedLogDir = logDir,
                geminiApiKey = geminiKey
            )
        }
    }
}

data class FactCheckExecutionResult(
    val alert: FilteredFactCheckAlert,
    val savedArtifacts: UnverifiedAuditLogger.SavedAuditArtifacts? = null
)

/**
 * End-to-end 4-stage trusted-source fact-checking pipeline:
 *  1. Claim Extraction (atomic verifiable claims)
 *  2. Evidence Retrieval & Matching (Tier 1 -> Tier 2 whitelist only)
 *  3. Status Classification (VERIFIED / DISCREPANCY / UNVERIFIED_OR_OPINION + 4 Guardrails)
 *  4. Filtered Alert Output & Excluded Audit Logging
 */
class FactCheckPipeline(
    private val whitelist: SourceWhitelistRegistry = SourceWhitelistRegistry.loadDefault(),
    private val claimExtractor: ClaimExtractor = DeterministicClaimExtractor(whitelist),
    private val evidenceRetriever: WhitelistedEvidenceRetriever = WhitelistedEvidenceRetriever(
        whitelist = whitelist,
        providers = listOf(LiveOfficialEvidenceProvider())
    ),
    private val verificationEngine: ClaimVerificationEngine = ClaimVerificationEngine(whitelist),
    private val auditLogger: UnverifiedAuditLogger? = null,
    private val clockIsoProvider: () -> String = { currentIso8601Utc() }
) {

    suspend fun run(sourceInput: String): FactCheckExecutionResult {
        val checkedAt = clockIsoProvider()

        // Stage 1: Claim Extraction
        val claims = claimExtractor.extract(sourceInput)

        // Stage 2 & 3: Evidence Retrieval/Matching (Tier 1 -> Tier 2) + Classification & Guardrails
        val evaluated = claims.map { claim ->
            val matchedEvidence = evidenceRetriever.retrieveAndMatch(claim)
            verificationEngine.evaluate(claim, matchedEvidence)
        }

        // Stage 4: Filtered Alert Output + Excluded Log Artifact
        val alert = FilteredAlertFormatter.format(
            sourceInput = sourceInput,
            checkedAtIso = checkedAt,
            evaluatedClaims = evaluated
        )
        val artifacts = auditLogger?.persist(alert)

        return FactCheckExecutionResult(
            alert = alert,
            savedArtifacts = artifacts
        )
    }

    companion object {
        fun fromConfig(
            config: FactCheckPipelineConfig = FactCheckPipelineConfig.fromEnvironment(),
            additionalProviders: List<EvidenceProvider> = emptyList()
        ): FactCheckPipeline {
            val registry = SourceWhitelistRegistry.loadFromEnvOrDefault(config.sourcesPath)
            val providers = buildList {
                addAll(additionalProviders)
                if (config.liveFetchEnabled) {
                    add(LiveOfficialEvidenceProvider())
                }
            }
            val extractor: ClaimExtractor = if (!config.geminiApiKey.isNullOrBlank()) {
                GeminiClaimExtractor(
                    apiKey = config.geminiApiKey,
                    fallback = DeterministicClaimExtractor(registry),
                    whitelist = registry
                )
            } else {
                DeterministicClaimExtractor(registry)
            }
            val logger = config.excludedLogDir?.let { UnverifiedAuditLogger(it) }
            return FactCheckPipeline(
                whitelist = registry,
                claimExtractor = extractor,
                evidenceRetriever = WhitelistedEvidenceRetriever(registry, providers),
                verificationEngine = ClaimVerificationEngine(registry),
                auditLogger = logger
            )
        }

        fun currentIso8601Utc(nowMillis: Long = System.currentTimeMillis()): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return fmt.format(Date(nowMillis))
        }
    }
}
