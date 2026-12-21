package com.example.factcheck

/**
 * Stage 3: Classifies every extracted claim into VERIFIED, DISCREPANCY, or UNVERIFIED_OR_OPINION
 * while enforcing all 4 mandatory verification guardrails:
 *  1. Policy principle/resolution vs enacted binding law distinction
 *  2. Official party confirmation vs counterpart state-media-only report distinction
 *  3. Market data basis (close/intraday/futures) and reference timestamp/timezone disclosure
 *  4. Partial position liquidation/switch vs whole-portfolio strategy overgeneralization prevention
 */
class ClaimVerificationEngine(
    private val whitelist: SourceWhitelistRegistry
) {

    fun evaluate(claim: ExtractedClaim, matchedEvidences: List<MatchedEvidence>): EvaluatedClaim {
        val triggeredGuardrails = claim.guardrailHints.toMutableSet()

        // Rule A: Forecasts, market outlooks, and subjective commentary are always UNVERIFIED_OR_OPINION.
        if (claim.claimType == ClaimType.FORECAST) {
            triggeredGuardrails.add(GuardrailFlag.OPINION_OR_FORECAST)
            return buildUnverified(
                claim = claim,
                note = "시장 전망·해석 또는 주관적 평가(검증 가능한 확정 사실 아님)",
                guardrails = triggeredGuardrails
            )
        }

        // Guardrail 2: Counterpart state-media attribution without official party confirmation.
        val isStateMediaAttributed = whitelist.hasStateMediaAttribution(claim.claimText) ||
            whitelist.hasStateMediaAttribution(claim.sourceAttribution)
        val officialPartyConfirmations = matchedEvidences.filter {
            it.classification.tier == SourceTier.TIER_1 &&
                (it.document.isOfficialPartyConfirmation || it.classification.isOfficialPartyAuthority)
        }

        if (isStateMediaAttributed && officialPartyConfirmations.isEmpty()) {
            triggeredGuardrails.add(GuardrailFlag.STATE_MEDIA_UNCONFIRMED_BY_COUNTERPARTY)
            return buildUnverified(
                claim = claim,
                note = "상대국 관영매체 단독 보도이며 당사자(예: 백악관·관계부처) 공식 확인 없음",
                guardrails = triggeredGuardrails
            )
        }

        if (matchedEvidences.isEmpty()) {
            val note = when {
                claim.entity.contains("Diplomatic", ignoreCase = true) ||
                    claim.entity.contains("White House", ignoreCase = true) ->
                    "당사자 공식 발표 및 공신력 출처(Tier 1/복수 Tier 2) 확인 없음"
                else ->
                    "화이트리스트(Tier 1/Tier 2) 원문 근거 미확인"
            }
            return buildUnverified(claim = claim, note = note, guardrails = triggeredGuardrails)
        }

        val best = matchedEvidences.first()
        val bestDoc = best.document
        val bestTier = best.classification.tier

        // Guardrail 1: Distinguish policy principles / resolutions from enacted binding law.
        val evidenceIsNotEnactedLaw = bestDoc.isEnactedLaw == false ||
            containsNonBindingLawMarkers("${bestDoc.title} ${bestDoc.excerpt}")
        if (claim.assertsEnactedLaw && evidenceIsNotEnactedLaw) {
            triggeredGuardrails.add(GuardrailFlag.POLICY_PRINCIPLE_NOT_LAW)
            return buildUnverified(
                claim = claim,
                note = "입법 전 정책 원칙·결의안 문서를 확정 법률로 과잉 해석함(확정 법률 아님; 참고: ${bestDoc.url})",
                guardrails = triggeredGuardrails
            )
        }

        // Guardrail 4: Partial position liquidation/switch cannot be generalized into whole-portfolio strategy.
        if (claim.assertsFullPortfolioStrategy && bestDoc.coversFullPortfolioStrategy == false) {
            triggeredGuardrails.add(GuardrailFlag.PARTIAL_POSITION_OVERGENERALIZATION)
            return buildDiscrepancy(
                claim = claim,
                primary = best,
                note = "원문(${bestDoc.sourceName})은 일부 포지션 청산·전환만 확인하며 전체 전략 방향(타 종목·섹터 숏 유지 등)은 단정 불가",
                guardrails = triggeredGuardrails
            )
        }

        // Guardrail 3: Market data basis (종가/장중/선물) & timezone comparison.
        val marketBasisNote = formatMarketBasisNote(bestDoc)
        val marketDiscrepancy = evaluateMarketDataDiscrepancy(claim, best)
        if (marketDiscrepancy != null) {
            triggeredGuardrails.add(GuardrailFlag.MARKET_DATA_BASIS_OR_TIMEZONE_DIFF)
            return buildDiscrepancy(
                claim = claim,
                primary = best,
                note = marketDiscrepancy,
                guardrails = triggeredGuardrails,
                marketBasisNote = marketBasisNote
            )
        }

        // General numeric or date discrepancy against whitelisted evidence.
        if (!best.metricMatches || !best.dateMatches) {
            val reason = listOfNotNull(best.metricMismatchDetail, best.dateMismatchDetail)
                .joinToString("; ")
                .ifBlank { "원문과 수치·시점·뉘앙스 차이 존재" }
            return buildDiscrepancy(
                claim = claim,
                primary = best,
                note = "원문(${bestDoc.sourceName}, ${bestDoc.publishedDate}) 대비 $reason",
                guardrails = triggeredGuardrails,
                marketBasisNote = marketBasisNote
            )
        }

        // Tiering verification rule:
        // - VERIFIED requires >= 1 matching TIER_1 source OR >= tier2MinDistinctSources distinct TIER_2 wire sources.
        val matchingTier1 = matchedEvidences.filter {
            it.classification.tier == SourceTier.TIER_1 && it.metricMatches && it.dateMatches
        }
        if (matchingTier1.isNotEmpty()) {
            val primary = matchingTier1.first()
            return buildVerified(
                claim = claim,
                primary = primary,
                corroboratingUrls = matchingTier1.map { it.document.url }.distinct(),
                guardrails = triggeredGuardrails,
                marketBasisNote = formatMarketBasisNote(primary.document)
            )
        }

        val matchingTier2 = matchedEvidences.filter {
            it.classification.tier == SourceTier.TIER_2 && it.metricMatches && it.dateMatches
        }
        val distinctTier2Sources = matchingTier2.distinctBy { whitelist.canonicalSourceKey(it.document.url) }
        if (distinctTier2Sources.size >= whitelist.tier2MinDistinctSources) {
            val primary = distinctTier2Sources.first()
            return buildVerified(
                claim = claim,
                primary = primary,
                corroboratingUrls = distinctTier2Sources.map { it.document.url }.distinct(),
                guardrails = triggeredGuardrails,
                marketBasisNote = formatMarketBasisNote(primary.document)
            )
        }

        // Single Tier 2 source without cross-check cannot be VERIFIED.
        return buildUnverified(
            claim = claim,
            note = "단일 Tier 2 매체(${bestDoc.sourceName}) 보도만 존재 — Tier 1 공식 확인 또는 복수 Tier 2(${whitelist.tier2MinDistinctSources}개 이상) 교차 확인 필요",
            guardrails = triggeredGuardrails
        )
    }

    private fun evaluateMarketDataDiscrepancy(claim: ExtractedClaim, best: MatchedEvidence): String? {
        if (claim.claimType != ClaimType.MARKET_DATA) return null
        val doc = best.document
        val docBasisLabel = doc.marketDataBasis.labelKo
        val tzSuffix = doc.timezone?.let { " $it" }.orEmpty()
        val refTime = if (doc.publishedDate.contains(doc.timezone.orEmpty(), ignoreCase = true)) {
            doc.publishedDate
        } else {
            "${doc.publishedDate}$tzSuffix".trim()
        }

        // Case 1: Numeric value differs from official close/intraday/futures record.
        if (!best.metricMatches) {
            val claimBasisLabel = when (claim.marketDataBasis) {
                MarketDataBasis.UNSPECIFIED -> "발언/기준 미명시 수치"
                else -> "${claim.marketDataBasis.labelKo} 수치"
            }
            return "원문(${doc.sourceName} ${docBasisLabel} 기준 $refTime: ${doc.metricOrValue ?: "원문 참조"}) 대비 입력 주장($claimBasisLabel: ${claim.metricOrValue ?: "미상"}) 수치 차이 존재"
        }

        // Case 2: Explicit basis conflict (e.g., claim says FUTURES or INTRADAY while evidence is CLOSE).
        if (claim.marketDataBasis != MarketDataBasis.UNSPECIFIED &&
            doc.marketDataBasis != MarketDataBasis.UNSPECIFIED &&
            claim.marketDataBasis != doc.marketDataBasis
        ) {
            return "시장 데이터 기준 차이(주장: ${claim.marketDataBasis.labelKo} vs 원문: ${doc.sourceName} ${docBasisLabel} 기준 $refTime)"
        }

        return null
    }

    private fun formatMarketBasisNote(doc: EvidenceDocument): String? {
        if (doc.marketDataBasis == MarketDataBasis.UNSPECIFIED && doc.timezone.isNullOrBlank()) return null
        val basis = doc.marketDataBasis.labelKo
        val tz = doc.timezone?.takeIf { !doc.publishedDate.contains(it, ignoreCase = true) }?.let { " ($it)" }.orEmpty()
        return "$basis 기준 · ${doc.publishedDate}$tz"
    }

    private fun containsNonBindingLawMarkers(text: String): Boolean {
        val lower = text.lowercase()
        val markers = listOf(
            "non-binding", "policy principle", "resolution", "draft", "proposal", "framework", "guideline",
            "비구속", "정책 원칙", "결의안", "초안", "입법 전", "권고안"
        )
        return markers.any { lower.contains(it) }
    }

    private fun buildVerified(
        claim: ExtractedClaim,
        primary: MatchedEvidence,
        corroboratingUrls: List<String>,
        guardrails: Set<GuardrailFlag>,
        marketBasisNote: String?
    ): EvaluatedClaim {
        val item = FactCheckResultItem(
            claimText = claim.claimText,
            claimType = claim.claimType.wireValue,
            status = VerificationStatus.VERIFIED.name,
            evidenceTier = primary.classification.tier.name,
            evidenceUrl = primary.document.url,
            evidenceExcerpt = primary.document.excerpt,
            discrepancyNote = null
        )
        return EvaluatedClaim(
            claim = claim,
            result = item,
            statusEnum = VerificationStatus.VERIFIED,
            tierEnum = primary.classification.tier,
            referenceDate = primary.document.publishedDate,
            referenceSourceName = primary.document.sourceName,
            marketDataBasisNote = marketBasisNote,
            corroboratingUrls = corroboratingUrls,
            triggeredGuardrails = guardrails,
            evidenceOrigin = primary.document.origin
        )
    }

    private fun buildDiscrepancy(
        claim: ExtractedClaim,
        primary: MatchedEvidence,
        note: String,
        guardrails: Set<GuardrailFlag>,
        marketBasisNote: String? = null
    ): EvaluatedClaim {
        val item = FactCheckResultItem(
            claimText = claim.claimText,
            claimType = claim.claimType.wireValue,
            status = VerificationStatus.DISCREPANCY.name,
            evidenceTier = primary.classification.tier.name,
            evidenceUrl = primary.document.url,
            evidenceExcerpt = primary.document.excerpt,
            discrepancyNote = note
        )
        return EvaluatedClaim(
            claim = claim,
            result = item,
            statusEnum = VerificationStatus.DISCREPANCY,
            tierEnum = primary.classification.tier,
            referenceDate = primary.document.publishedDate,
            referenceSourceName = primary.document.sourceName,
            marketDataBasisNote = marketBasisNote,
            corroboratingUrls = listOf(primary.document.url),
            triggeredGuardrails = guardrails,
            evidenceOrigin = primary.document.origin
        )
    }

    private fun buildUnverified(
        claim: ExtractedClaim,
        note: String,
        guardrails: Set<GuardrailFlag>
    ): EvaluatedClaim {
        val item = FactCheckResultItem(
            claimText = claim.claimText,
            claimType = claim.claimType.wireValue,
            status = VerificationStatus.UNVERIFIED_OR_OPINION.name,
            evidenceTier = SourceTier.NONE.name,
            evidenceUrl = null,
            evidenceExcerpt = null,
            discrepancyNote = note
        )
        return EvaluatedClaim(
            claim = claim,
            result = item,
            statusEnum = VerificationStatus.UNVERIFIED_OR_OPINION,
            tierEnum = SourceTier.NONE,
            referenceDate = null,
            referenceSourceName = null,
            marketDataBasisNote = null,
            corroboratingUrls = emptyList(),
            triggeredGuardrails = guardrails
        )
    }
}
