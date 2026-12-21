package com.example.factcheck

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Stage 4: Formats fact-checked results into:
 *  - Main Alert: VERIFIED claims ONLY (concise summary + source URL + reference date + market basis/timezone)
 *  - Collapsible Reference Section: DISCREPANCY claims with 1-line "원문 대비 차이점"
 *  - Excluded Audit List: UNVERIFIED_OR_OPINION claims omitted from main alert and logged separately
 */
object FilteredAlertFormatter {

    fun format(
        sourceInput: String,
        checkedAtIso: String,
        evaluatedClaims: List<EvaluatedClaim>
    ): FilteredFactCheckAlert {
        val verified = evaluatedClaims.filter { it.statusEnum == VerificationStatus.VERIFIED }
        val discrepancies = evaluatedClaims.filter { it.statusEnum == VerificationStatus.DISCREPANCY }
        val excluded = evaluatedClaims.filter { it.statusEnum == VerificationStatus.UNVERIFIED_OR_OPINION }

        val report = FactCheckReport(
            sourceInput = sourceInput,
            checkedAt = checkedAtIso,
            results = evaluatedClaims.map { it.result }
        )
        val reportJson = FactCheckJsonCodec.toPrettyJson(report)

        val shouldDispatch = verified.isNotEmpty()
        val mainTitle = if (verified.isNotEmpty()) {
            "[팩트체크 요약] 확인된 사실 ${verified.size}건"
        } else {
            "[팩트체크] 공식 근거 확인 항목 없음"
        }

        val mainBody = buildString {
            if (verified.isEmpty()) {
                append("공신력 출처(Tier 1/복수 Tier 2)로 확인된 사실 항목이 없어 메인 알림을 전송하지 않습니다.")
            } else {
                verified.forEachIndexed { idx, item ->
                    val dateStr = item.referenceDate ?: checkedAtIso.substringBefore("T")
                    val basisSuffix = item.marketDataBasisNote?.let { " [$it]" }.orEmpty()
                    val tierLabel = if (item.tierEnum == SourceTier.TIER_1) "Tier 1" else "Tier 2 교차확인"
                    append("${idx + 1}. ${item.result.claimText}$basisSuffix\n")
                    append("   - 출처($tierLabel · ${item.referenceSourceName ?: "공식"}): ${item.result.evidenceUrl}\n")
                    append("   - 기준일: $dateStr")
                    if (idx < verified.lastIndex) append("\n")
                }
            }
        }

        val discrepancySection = if (discrepancies.isEmpty()) {
            null
        } else {
            buildString {
                append("<details>\n")
                append("<summary>참고: 원문 대비 차이 존재 (${discrepancies.size}건)</summary>\n\n")
                discrepancies.forEachIndexed { idx, item ->
                    val diffLine = item.result.discrepancyNote
                        ?.replace("\n", " ")
                        ?.trim()
                        ?: "원문과 수치·시점·뉘앙스 차이 존재"
                    append("${idx + 1}. ${item.result.claimText}\n")
                    append("   - 원문 대비 차이점: $diffLine\n")
                    if (!item.result.evidenceUrl.isNullOrBlank()) {
                        append("   - 참고 원문(${item.referenceDate ?: "-"}): ${item.result.evidenceUrl}\n")
                    }
                }
                append("</details>")
            }
        }

        return FilteredFactCheckAlert(
            shouldDispatchMainAlert = shouldDispatch,
            mainAlertTitle = mainTitle,
            mainAlertBody = mainBody,
            discrepancySection = discrepancySection,
            verifiedItems = verified,
            discrepancyItems = discrepancies,
            excludedItems = excluded,
            report = report,
            reportJson = reportJson
        )
    }
}

/**
 * Persists UNVERIFIED_OR_OPINION excluded items and full JSON check reports as separate log artifacts
 * so unverified/opinion content is completely isolated from the main alert channel.
 */
class UnverifiedAuditLogger(
    private val logDirectory: File,
    private val maxRetainedRuns: Int = DEFAULT_MAX_RETAINED_RUNS
) {

    data class SavedAuditArtifacts(
        val excludedLogFile: File?,
        val fullReportFile: File,
        val prunedFileCount: Int = 0
    )

    fun persist(alert: FilteredFactCheckAlert): SavedAuditArtifacts {
        if (!logDirectory.exists()) {
            logDirectory.mkdirs()
        }
        val stamp = timestampSlug()

        val fullReportFile = File(logDirectory, "$PREFIX_REPORT$stamp.json")
        fullReportFile.writeText(alert.reportJson, Charsets.UTF_8)

        val excludedLogFile = if (alert.excludedItems.isNotEmpty()) {
            val excludedOnlyReport = FactCheckReport(
                sourceInput = alert.report.sourceInput,
                checkedAt = alert.report.checkedAt,
                results = alert.excludedItems.map { it.result }
            )
            val file = File(logDirectory, "$PREFIX_EXCLUDED$stamp.json")
            file.writeText(FactCheckJsonCodec.toPrettyJson(excludedOnlyReport), Charsets.UTF_8)
            file
        } else {
            null
        }

        val pruned = pruneOldFiles(PREFIX_REPORT) + pruneOldFiles(PREFIX_EXCLUDED)

        return SavedAuditArtifacts(
            excludedLogFile = excludedLogFile,
            fullReportFile = fullReportFile,
            prunedFileCount = pruned
        )
    }

    private fun pruneOldFiles(prefix: String): Int {
        val limit = maxRetainedRuns.coerceAtLeast(1)
        val matching = logDirectory.listFiles { _, name ->
            name.startsWith(prefix) && name.endsWith(".json")
        }?.sortedByDescending { it.name }.orEmpty()

        if (matching.size <= limit) return 0
        var deleted = 0
        matching.drop(limit).forEach { oldFile ->
            if (oldFile.delete()) deleted++
        }
        return deleted
    }

    private fun timestampSlug(): String {
        val fmt = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date())
    }

    companion object {
        const val DEFAULT_MAX_RETAINED_RUNS = 50
        private const val PREFIX_REPORT = "factcheck-report-"
        private const val PREFIX_EXCLUDED = "excluded-unverified-"
    }
}
