package com.example.engine

import com.example.model.MarketType
import java.util.Calendar
import java.util.TimeZone

enum class MarketSessionStatus(
    val label: String,
    val shortBadge: String,
    val isLiveTrading: Boolean
) {
    REGULAR("정규장", "LIVE", true),
    PRE_MARKET("프리마켓", "PRE", true),
    AFTER_HOURS("애프터마켓", "AFTER", true),
    CRYPTO_24H("24시간 거래", "24H", true),
    CLOSED("휴장", "CLOSED", false)
}

/**
 * API-24-compatible DST-aware market session classifier for KR, US, and 24/7 Crypto markets.
 */
object MarketSessionHelper {

    fun currentSession(
        market: MarketType,
        nowMillis: Long = System.currentTimeMillis()
    ): MarketSessionStatus {
        return when (market) {
            MarketType.CRYPTO -> MarketSessionStatus.CRYPTO_24H
            MarketType.KOSPI, MarketType.KOSDAQ -> evaluateKoreaSession(nowMillis)
            MarketType.US -> evaluateUsSession(nowMillis)
            MarketType.ALL -> {
                val kr = evaluateKoreaSession(nowMillis)
                if (kr.isLiveTrading) return kr
                val us = evaluateUsSession(nowMillis)
                if (us.isLiveTrading) return us
                MarketSessionStatus.CRYPTO_24H
            }
        }
    }

    private fun evaluateKoreaSession(nowMillis: Long): MarketSessionStatus {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Seoul")).apply {
            timeInMillis = nowMillis
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
            return MarketSessionStatus.CLOSED
        }
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return when {
            minuteOfDay in (9 * 60)..(15 * 60 + 30) -> MarketSessionStatus.REGULAR
            minuteOfDay in (8 * 60 + 30) until (9 * 60) -> MarketSessionStatus.PRE_MARKET
            minuteOfDay in (15 * 60 + 31)..(18 * 60) -> MarketSessionStatus.AFTER_HOURS
            else -> MarketSessionStatus.CLOSED
        }
    }

    private fun evaluateUsSession(nowMillis: Long): MarketSessionStatus {
        // America/New_York automatically handles EST/EDT daylight saving time
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/New_York")).apply {
            timeInMillis = nowMillis
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
            return MarketSessionStatus.CLOSED
        }
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return when {
            minuteOfDay in (9 * 60 + 30) until (16 * 60) -> MarketSessionStatus.REGULAR
            minuteOfDay in (4 * 60) until (9 * 60 + 30) -> MarketSessionStatus.PRE_MARKET
            minuteOfDay in (16 * 60) until (20 * 60) -> MarketSessionStatus.AFTER_HOURS
            else -> MarketSessionStatus.CLOSED
        }
    }

    fun isMarketOpenForPolling(
        market: MarketType,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = currentSession(market, nowMillis).isLiveTrading
}
