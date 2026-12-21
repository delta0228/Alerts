package com.example.factcheck

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.InputStream
import java.net.URI

data class SourceEntryConfig(
    @param:Json(name = "name") val name: String,
    @param:Json(name = "domains") val domains: List<String>,
    @param:Json(name = "category") val category: String,
    @param:Json(name = "official_party_authority") val officialPartyAuthority: Boolean = false
)

data class ExcludedSourceGroupConfig(
    @param:Json(name = "category") val category: String,
    @param:Json(name = "reason") val reason: String,
    @param:Json(name = "domains") val domains: List<String>
)

data class SourcesTiersConfig(
    @param:Json(name = "TIER_1") val tier1: List<SourceEntryConfig> = emptyList(),
    @param:Json(name = "TIER_2") val tier2: List<SourceEntryConfig> = emptyList()
)

data class SourcesWhitelistConfig(
    @param:Json(name = "version") val version: String = "1.0.0",
    @param:Json(name = "description") val description: String = "",
    @param:Json(name = "tier2_min_distinct_sources") val tier2MinDistinctSources: Int = 2,
    @param:Json(name = "tiers") val tiers: SourcesTiersConfig = SourcesTiersConfig(),
    @param:Json(name = "excluded") val excluded: List<ExcludedSourceGroupConfig> = emptyList(),
    @param:Json(name = "state_media_attribution_keywords") val stateMediaAttributionKeywords: List<String> = emptyList()
)

data class SourceClassification(
    val host: String,
    val tier: SourceTier,
    val isWhitelisted: Boolean,
    val isExcluded: Boolean,
    val isStateMedia: Boolean,
    val isOfficialPartyAuthority: Boolean,
    val matchedSourceName: String?,
    val exclusionReason: String?
)

/**
 * Loads and evaluates the externalized source whitelist (`factcheck/sources.json`).
 * Enforces Tier 1 (official primary institutions) > Tier 2 (cross-checkable major wire agencies)
 * while explicitly rejecting personal blogs, YouTube commentary, anonymous communities, and state media.
 */
class SourceWhitelistRegistry(val config: SourcesWhitelistConfig) {

    val tier2MinDistinctSources: Int
        get() = config.tier2MinDistinctSources.coerceAtLeast(2)

    fun classifyUrl(url: String?): SourceClassification {
        val host = extractNormalizedHost(url)
        if (host.isEmpty()) {
            return SourceClassification(
                host = "",
                tier = SourceTier.NONE,
                isWhitelisted = false,
                isExcluded = true,
                isStateMedia = false,
                isOfficialPartyAuthority = false,
                matchedSourceName = null,
                exclusionReason = "유효하지 않은 URL"
            )
        }

        // Check excluded list first so blocked domains can never leak through.
        for (group in config.excluded) {
            if (group.domains.any { domainMatches(host, it) }) {
                return SourceClassification(
                    host = host,
                    tier = SourceTier.NONE,
                    isWhitelisted = false,
                    isExcluded = true,
                    isStateMedia = group.category.equals("STATE_MEDIA", ignoreCase = true),
                    isOfficialPartyAuthority = false,
                    matchedSourceName = group.category,
                    exclusionReason = group.reason
                )
            }
        }

        for (entry in config.tiers.tier1) {
            if (entry.domains.any { domainMatches(host, it) }) {
                return SourceClassification(
                    host = host,
                    tier = SourceTier.TIER_1,
                    isWhitelisted = true,
                    isExcluded = false,
                    isStateMedia = false,
                    isOfficialPartyAuthority = entry.officialPartyAuthority,
                    matchedSourceName = entry.name,
                    exclusionReason = null
                )
            }
        }

        for (entry in config.tiers.tier2) {
            if (entry.domains.any { domainMatches(host, it) }) {
                return SourceClassification(
                    host = host,
                    tier = SourceTier.TIER_2,
                    isWhitelisted = true,
                    isExcluded = false,
                    isStateMedia = false,
                    isOfficialPartyAuthority = entry.officialPartyAuthority,
                    matchedSourceName = entry.name,
                    exclusionReason = null
                )
            }
        }

        return SourceClassification(
            host = host,
            tier = SourceTier.NONE,
            isWhitelisted = false,
            isExcluded = true,
            isStateMedia = false,
            isOfficialPartyAuthority = false,
            matchedSourceName = null,
            exclusionReason = "화이트리스트(Tier 1/Tier 2)에 등록되지 않은 출처"
        )
    }

    fun isWhitelisted(url: String?): Boolean = classifyUrl(url).isWhitelisted

    fun canonicalSourceKey(url: String?): String {
        val classification = classifyUrl(url)
        return (classification.matchedSourceName ?: classification.host).lowercase()
    }

    fun hasStateMediaAttribution(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val lower = text.lowercase()
        return config.stateMediaAttributionKeywords.any { kw ->
            kw.isNotBlank() && lower.contains(kw.lowercase())
        }
    }

    fun tier1Domains(): List<String> = config.tiers.tier1.flatMap { it.domains }.distinct()

    fun tier2Domains(): List<String> = config.tiers.tier2.flatMap { it.domains }.distinct()

    companion object {
        const val DEFAULT_RESOURCE_PATH = "factcheck/sources.json"

        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        private val configAdapter = moshi.adapter(SourcesWhitelistConfig::class.java)

        fun loadDefault(classLoader: ClassLoader? = SourceWhitelistRegistry::class.java.classLoader): SourceWhitelistRegistry {
            val stream = classLoader?.getResourceAsStream(DEFAULT_RESOURCE_PATH)
                ?: Thread.currentThread().contextClassLoader?.getResourceAsStream(DEFAULT_RESOURCE_PATH)
                ?: error("Default whitelist resource '$DEFAULT_RESOURCE_PATH' not found on classpath.")
            return loadFromStream(stream)
        }

        fun loadFromFile(file: File): SourceWhitelistRegistry {
            require(file.exists() && file.isFile) { "Whitelist config file not found: ${file.absolutePath}" }
            return loadFromJson(file.readText(Charsets.UTF_8))
        }

        fun loadFromStream(stream: InputStream): SourceWhitelistRegistry {
            return stream.bufferedReader(Charsets.UTF_8).use { reader ->
                loadFromJson(reader.readText())
            }
        }

        fun loadFromJson(json: String): SourceWhitelistRegistry {
            val parsed = configAdapter.fromJson(json)
                ?: error("Failed to parse sources whitelist JSON.")
            return SourceWhitelistRegistry(parsed)
        }

        fun loadFromEnvOrDefault(envPath: String? = System.getenv("FACT_CHECK_SOURCES_PATH")): SourceWhitelistRegistry {
            val cleanPath = envPath?.trim().orEmpty()
            if (cleanPath.isNotEmpty()) {
                val external = File(cleanPath)
                if (external.exists() && external.isFile) {
                    return loadFromFile(external)
                }
            }
            return loadDefault()
        }

        fun extractNormalizedHost(rawUrl: String?): String {
            val trimmed = rawUrl?.trim().orEmpty()
            if (trimmed.isEmpty()) return ""
            val withScheme = if (trimmed.contains("://")) trimmed else "https://$trimmed"
            val host = runCatching { URI(withScheme).host }.getOrNull().orEmpty().lowercase()
            return host.removePrefix("www.")
        }

        private fun domainMatches(host: String, allowedDomain: String): Boolean {
            val normalizedAllowed = allowedDomain.trim().lowercase().removePrefix("www.")
            if (normalizedAllowed.isEmpty()) return false
            return host == normalizedAllowed || host.endsWith(".$normalizedAllowed")
        }
    }
}
