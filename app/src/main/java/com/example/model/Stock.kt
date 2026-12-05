package com.example.model

enum class MarketType(val displayName: String) {
    ALL("전체"),
    KOSPI("코스피"),
    KOSDAQ("코스닥"),
    US("해외(US)"),
    CRYPTO("코인");

    val isUsdPriced: Boolean
        get() = this == US || this == CRYPTO
}

fun formatAssetPrice(price: Double, market: MarketType, includeUnit: Boolean = true): String {
    if (price <= 0.0) return "조회 중..."
    return if (market.isUsdPriced) {
        val prefix = if (includeUnit) "$" else ""
        when {
            price < 1.0 -> "$prefix%,.4f".format(price)
            price < 10.0 -> "$prefix%,.3f".format(price)
            else -> "$prefix%,.2f".format(price)
        }
    } else {
        if (includeUnit) "%,.0f원".format(price) else "%,.0f".format(price)
    }
}

fun formatAssetDelta(changePrice: Double, changeRate: Double, market: MarketType): String {
    return if (market.isUsdPriced) {
        val absPrice = kotlin.math.abs(changePrice)
        when {
            absPrice < 0.1 -> "%+,.4f (%+,.2f%%)".format(changePrice, changeRate)
            absPrice < 1.0 -> "%+,.3f (%+,.2f%%)".format(changePrice, changeRate)
            else -> "%+,.2f (%+,.2f%%)".format(changePrice, changeRate)
        }
    } else {
        "%+,.0f (%+,.2f%%)".format(changePrice, changeRate)
    }
}

data class Stock(
    val symbol: String,
    val name: String,
    val market: MarketType,
    val currentPrice: Double,
    val changePrice: Double,
    val changeRate: Double,
    val openPrice: Double,
    val highPrice: Double,
    val lowPrice: Double,
    val prevClosePrice: Double,
    val volume: Long,
    val tradingValue: Long, // 거래대금
    val high52w: Double = currentPrice * 1.35,
    val low52w: Double = currentPrice * 0.72,
    val per: Double = 12.4,
    val pbr: Double = 1.15,
    val marketCap: Long = (currentPrice * 5969782550).toLong(), // 시가총액
    val isFavorite: Boolean = false
) {
    val isRising: Boolean get() = changeRate > 0
    val isFalling: Boolean get() = changeRate < 0
    val isFlat: Boolean get() = changeRate == 0.0
}

data class Candle(
    val timestamp: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
) {
    val isBullish: Boolean get() = close >= open
}

enum class ChartTimeframe(val label: String, val minutes: Int) {
    M1("1분", 1),
    M5("5분", 5),
    M15("15분", 15),
    H1("1시간", 60),
    DAILY("일봉", 1440),
    D2("2일", 2880),
    D3("3일", 4320),
    D5("5일", 7200),
    D10("10일", 14400),
    WEEKLY("주봉", 10080),
    MONTHLY("월봉", 43200),
    YEARLY("연봉", 525600),
    CUSTOM_DAYS("N일", 1440);

    fun getDisplayLabel(customDays: Int = 1): String {
        return when (this) {
            CUSTOM_DAYS -> "${customDays}일"
            else -> label
        }
    }
}

data class MarketIndex(
    val symbol: String,
    val title: String,
    val price: Double,
    val changeRate: Double,
    val sparkline: List<Double> = emptyList()
) {
    val isUp: Boolean get() = changeRate >= 0.0
}

data class MarketSyncStatus(
    val isLoading: Boolean = false,
    val lastUpdatedMillis: Long? = null,
    val nextAutoRefreshMillis: Long? = null,
    val errorMessage: String? = null,
    val cooldownNotice: String? = null,
    val isLiveConnected: Boolean = false
)

