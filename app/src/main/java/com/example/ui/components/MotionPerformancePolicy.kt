package com.example.ui.components

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Immutable
data class MotionPolicyState(
    val isLifecycleResumed: Boolean = true,
    val isPowerSaveMode: Boolean = false,
    val isReducedMotionEnabled: Boolean = false
) {
    /**
     * Animate ambient backgrounds ONLY when the screen is resumed and neither
     * system Reduce-Motion nor Battery Saver is active.
     */
    val shouldAnimateBackground: Boolean
        get() = isLifecycleResumed && !isPowerSaveMode && !isReducedMotionEnabled

    /**
     * Adaptive particle budget for canvas snow / aurora rendering.
     */
    val particleBudget: Int
        get() = when {
            !isLifecycleResumed || isReducedMotionEnabled -> 0
            isPowerSaveMode -> 10
            else -> 32
        }
}

@Composable
fun rememberMotionPerformanceState(): MotionPolicyState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun queryPowerSave(): Boolean = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isPowerSaveMode == true
    }.getOrDefault(false)

    fun queryReducedMotion(): Boolean = runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    }.getOrDefault(false)

    var state by remember {
        mutableStateOf(
            MotionPolicyState(
                isLifecycleResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED),
                isPowerSaveMode = queryPowerSave(),
                isReducedMotionEnabled = queryReducedMotion()
            )
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    state = MotionPolicyState(
                        isLifecycleResumed = true,
                        isPowerSaveMode = queryPowerSave(),
                        isReducedMotionEnabled = queryReducedMotion()
                    )
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    state = state.copy(isLifecycleResumed = false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return state
}
