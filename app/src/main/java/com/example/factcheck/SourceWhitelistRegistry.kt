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

    /**
     * Classifies a news item by URL first, then falls back to publisher name matching
     * (helpful when aggregators like Google News RSS wrap the article URL under news.google.com).
     */
    fun classifyUrlOrPublisher(url: String?, publisherName: String?): SourceClassification {
        val byUrl = classifyUrl(url)
        if (byUrl.isWhitelisted || byUrl.isStateMedia ||
            (byUrl.matchedSourceName != null && byUrl.isExcluded)
        ) {
            return byUrl
        }
        val pub = publisherName?.trim().orEmpty()
        if (pub.isEmpty()) return byUrl
        val lower = pub.lowercase()

        if (hasStateMediaAttribution(pub)) {
            return SourceClassification(
                host = byUrl.host,
                tier = SourceTier.NONE,
                isWhitelisted = false,
                isExcluded = true,
                isStateMedia = true,
                isOfficialPartyAuthority = false,
                matchedSourceName = "STATE_MEDIA",
                exclusionReason = "상대국 관영매체 단독 보도(당사자 공식 확인 없음)"
            )
        }
        val excludedPublisherHints = listOf(
            "youtube", "유튜브", "substack", "medium", "tistory", "블로그", "blog",
            "reddit", "디시", "커뮤니티", "seeking alpha", "seekingalpha", "x.com"
        )
        if (excludedPublisherHints.any { lower.contains(it) }) {
            return SourceClassification(
                host = byUrl.host,
                tier = SourceTier.NONE,
                isWhitelisted = false,
                isExcluded = true,
                isStateMedia = false,
                isOfficialPartyAuthority = false,
                matchedSourceName = "EXCLUDED_COMMENTARY",
                exclusionReason = "블로그·영상 해설·커뮤니티 출처는 단독 근거 불가"
            )
        }

        val tier1PublisherAliases = mapOf(
            "federal reserve" to "Board of Governors of the Federal Reserve System (FOMC)",
            "연준" to "Board of Governors of the Federal Reserve System (FOMC)",
            "new york fed" to "Federal Reserve Bank of New York",
            "뉴욕 연은" to "Federal Reserve Bank of New York",
            "treasury" to "U.S. Department of the Treasury",
            "white house" to "The White House",
            "백악관" to "The White House",
            "sec" to "U.S. Securities and Exchange Commission (SEC EDGAR)",
            "cboe" to "Cboe Global Markets",
            "bank of japan" to "Bank of Japan (BOJ)",
            "일본은행" to "Bank of Japan (BOJ)",
            "fred" to "Federal Reserve Economic Data (FRED / St. Louis Fed)",
            "한국은행" to "Bank of Korea / FSC / FSS DART"
        )
        tier1PublisherAliases.entries.firstOrNull { lower.contains(it.key) }?.let { (_, name) ->
            return SourceClassification(
                host = byUrl.host,
                tier = SourceTier.TIER_1,
                isWhitelisted = true,
                isExcluded = false,
                isStateMedia = false,
                isOfficialPartyAuthority = true,
                matchedSourceName = name,
                exclusionReason = null
            )
        }

        val tier2PublisherAliases = mapOf(
            "reuters" to "Reuters",
            "로이터" to "Reuters",
            "ap news" to "Associated Press (AP News)",
            "associated press" to "Associated Press (AP News)",
            "ap통신" to "Associated Press (AP News)",
            "bloomberg" to "Bloomberg",
            "블룸버그" to "Bloomberg",
            "afp" to "Agence France-Presse (AFP)",
            "financial times" to "Financial Times",
            "wall street journal" to "The Wall Street Journal",
            "wsj" to "The Wall Street Journal"
        )
        tier2PublisherAliases.entries.firstOrNull { lower.contains(it.key) }?.let { (_, name) ->
            return SourceClassification(
                host = byUrl.host,
                tier = SourceTier.TIER_2,
                isWhitelisted = true,
                isExcluded = false,
                isStateMedia = false,
                isOfficialPartyAuthority = false,
                matchedSourceName = name,
                exclusionReason = null
            )
        }

        return byUrl
    }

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
