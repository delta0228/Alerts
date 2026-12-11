package com.example

import com.example.ui.components.ChartViewportMath
import com.example.ui.components.MotionPolicyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3ChartAndMotionTest {

    @Test
    fun chartViewportZoomAndPanRespectBounds() {
        val total = 150
        val zoomedIn = ChartViewportMath.applyZoom(50, zoomFactor = 2.0f, totalBars = total)
        assertEquals(25, zoomedIn)

        val clampedMin = ChartViewportMath.applyZoom(16, zoomFactor = 2.0f, totalBars = total)
        assertEquals(ChartViewportMath.MIN_VISIBLE_BARS, clampedMin)

        val clampedMax = ChartViewportMath.applyZoom(120, zoomFactor = 0.5f, totalBars = total)
        assertEquals(150, clampedMax)

        val panned = ChartViewportMath.applyPan(0, deltaBars = 30, totalBars = total, visibleBars = 50)
        assertEquals(30, panned)

        val overPanned = ChartViewportMath.applyPan(90, deltaBars = 50, totalBars = total, visibleBars = 50)
        assertEquals(100, overPanned)

        val window = ChartViewportMath.computeVisibleWindow(totalBars = total, visibleBars = 50, offsetFromEnd = 20)
        assertEquals(80, window.first)
        assertEquals(129, window.last)
        assertEquals(50, window.count())
    }

    @Test
    fun motionPolicyPausesOrThrottlesInPowerSaveBackgroundAndReducedMotion() {
        val normal = MotionPolicyState(isLifecycleResumed = true, isPowerSaveMode = false, isReducedMotionEnabled = false)
        assertTrue(normal.shouldAnimateBackground)
        assertEquals(32, normal.particleBudget)

        val powerSave = MotionPolicyState(isLifecycleResumed = true, isPowerSaveMode = true, isReducedMotionEnabled = false)
        assertFalse(powerSave.shouldAnimateBackground)
        assertEquals(10, powerSave.particleBudget)

        val reduced = MotionPolicyState(isLifecycleResumed = true, isPowerSaveMode = false, isReducedMotionEnabled = true)
        assertFalse(reduced.shouldAnimateBackground)
        assertEquals(0, reduced.particleBudget)

        val backgrounded = MotionPolicyState(isLifecycleResumed = false, isPowerSaveMode = false, isReducedMotionEnabled = false)
        assertFalse(backgrounded.shouldAnimateBackground)
        assertEquals(0, backgrounded.particleBudget)
    }
}
