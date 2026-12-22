package com.example.model

data class TraderGroupPosition(
    val id: String,
    val label: String,
    val subtitle: String,
    val longContracts: Long,
    val shortContracts: Long,
    val prevNetContracts: Long? = null
) {
    val totalContracts: Long get() = (longContracts + shortContracts).coerceAtLeast(1L)
    val longPct: Double get() = (longContracts.toDouble() / totalContracts.toDouble()) * 100.0
    val shortPct: Double get() = (shortContracts.toDouble() / totalContracts.toDouble()) * 100.0
    val netContracts: Long get() = longContracts - shortContracts
    val wowNetDelta: Long? get() = prevNetContracts?.let { netContracts - it }
}

data class CotHistoryPoint(
    val reportDate: String,
    val leveragedNet: Long,
    val assetMgrNet: Long,
    val compositeLongPct: Double
)

data class NasdaqFuturesPositioning(
    val futuresPrice: Double,
    val futuresChangeRate: Double,
    val reportDate: String,
    val openInterest: Long,
    val leveragedFunds: TraderGroupPosition,
    val assetManagers: TraderGroupPosition,
    val dealers: TraderGroupPosition,
    val retailNonReportable: TraderGroupPosition,
    val history12w: List<CotHistoryPoint>,
    val isLiveCftc: Boolean
) {
    /**
     * Institutional smart-money composite Long % (Leveraged Funds + Asset Managers combined).
     */
    val institutionalLongPct: Double
        get() {
            val totalL = leveragedFunds.longContracts + assetManagers.longContracts
            val totalS = leveragedFunds.shortContracts + assetManagers.shortContracts
            val sum = (totalL + totalS).coerceAtLeast(1L)
            return (totalL.toDouble() / sum.toDouble()) * 100.0
        }

    val institutionalShortPct: Double get() = 100.0 - institutionalLongPct
}

enum class HoldingActionTag(val label: String) {
    NEW("신규"),
    ADD("확대"),
    HOLD("유지"),
    TRIM("축소")
}

data class GuruHolding(
    val symbol: String,
    val name: String,
    val weightPct: Double,
    val actionTag: HoldingActionTag,
    val quarterChangeLabel: String,
    val livePrice: Double = 0.0,
    val liveChangeRate: Double = 0.0
)

data class GuruPortfolio(
    val id: String,
    val investorName: String,
    val fundName: String,
    val cik: String,
    val styleTag: String,
    val philosophy: String,
    val latestFilingDate: String,
    val aumLabel: String,
    val holdings: List<GuruHolding>,
    val isLiveSecFiling: Boolean = false,
    val fetchedAtMillis: Long = 0L
) {
    val weightedDailyChangePct: Double
        get() {
            val valid = holdings.filter { it.livePrice > 0.0 }
            if (valid.isEmpty()) return 0.0
            val wSum = valid.sumOf { it.weightPct }.coerceAtLeast(1.0)
            return valid.sumOf { it.liveChangeRate * (it.weightPct / wSum) }
        }
}

data class SmartMoneyUiState(
    val isLoading: Boolean = false,
    val isRefreshingQuotes: Boolean = false,
    val positioning: NasdaqFuturesPositioning? = null,
    val gurus: List<GuruPortfolio> = emptyList(),
    val selectedGuruId: String = "berkshire",
    val errorMessage: String? = null
) {
    val selectedGuru: GuruPortfolio?
        get() = gurus.find { it.id == selectedGuruId } ?: gurus.firstOrNull()
}
