package com.example.ui.components

import kotlin.math.roundToInt

/**
 * Pure deterministic viewport math for pinch-to-zoom & drag panning in CandlestickChart.
 */
object ChartViewportMath {
    const val MIN_VISIBLE_BARS = 15
    const val MAX_VISIBLE_BARS = 160
    const val DEFAULT_VISIBLE_BARS = 50

    fun applyZoom(
        currentVisibleBars: Int,
        zoomFactor: Float,
        totalBars: Int
    ): Int {
        if (totalBars <= 0) return DEFAULT_VISIBLE_BARS
        val safeZoom = zoomFactor.coerceIn(0.5f, 2.0f)
        val upper = totalBars.coerceIn(MIN_VISIBLE_BARS, MAX_VISIBLE_BARS)
        val next = (currentVisibleBars / safeZoom).roundToInt()
        return next.coerceIn(MIN_VISIBLE_BARS.coerceAtMost(upper), upper)
    }

    fun applyPan(
        currentOffsetFromEnd: Int,
        deltaBars: Int,
        totalBars: Int,
        visibleBars: Int
    ): Int {
        val maxOffset = (totalBars - visibleBars).coerceAtLeast(0)
        return (currentOffsetFromEnd + deltaBars).coerceIn(0, maxOffset)
    }

    fun computeVisibleWindow(
        totalBars: Int,
        visibleBars: Int,
        offsetFromEnd: Int
    ): IntRange {
        if (totalBars <= 0) return IntRange.EMPTY
        val effectiveCount = visibleBars.coerceIn(1, totalBars)
        val clampedOffset = offsetFromEnd.coerceIn(0, (totalBars - effectiveCount).coerceAtLeast(0))
        val endExclusive = (totalBars - clampedOffset).coerceIn(effectiveCount, totalBars)
        val startInclusive = (endExclusive - effectiveCount).coerceAtLeast(0)
        return startInclusive until endExclusive
    }
}
