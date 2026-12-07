package com.example.util

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Utility functions for scaling animation durations and transitions
 * based on user animation speed and curve settings.
 */
object AnimationHelper {

    fun getDurationMultiplier(speedSetting: String, enableAnimations: Boolean): Float {
        if (!enableAnimations || speedSetting.equals("Disabled (0x)", ignoreCase = true) || speedSetting == "0x") {
            return 0f
        }
        return when (speedSetting) {
            "Fast (0.5x)", "0.5x" -> 0.5f
            "Slow (1.5x)", "1.5x" -> 1.5f
            "Very Slow (2.0x)", "2.0x" -> 2.0f
            else -> 1.0f
        }
    }

    fun scaleDuration(baseDurationMs: Int, speedSetting: String, enableAnimations: Boolean): Int {
        val multiplier = getDurationMultiplier(speedSetting, enableAnimations)
        if (multiplier == 0f) return 0
        return (baseDurationMs * multiplier).toInt().coerceAtLeast(1)
    }

    fun <T> getTweenSpec(
        baseDurationMs: Int,
        speedSetting: String,
        enableAnimations: Boolean,
        easing: androidx.compose.animation.core.Easing = FastOutSlowInEasing
    ): FiniteAnimationSpec<T> {
        val duration = scaleDuration(baseDurationMs, speedSetting, enableAnimations)
        return if (duration <= 0) {
            tween(durationMillis = 0)
        } else {
            tween(durationMillis = duration, easing = easing)
        }
    }

    fun <T> getDrawerTransitionSpec(
        curveSetting: String,
        speedSetting: String,
        enableAnimations: Boolean
    ): FiniteAnimationSpec<T> {
        val multiplier = getDurationMultiplier(speedSetting, enableAnimations)
        if (multiplier == 0f || !enableAnimations) {
            return tween(durationMillis = 0)
        }
        return when (curveSetting) {
            "Linear Slide", "Linear" -> {
                val dur = (300 * multiplier).toInt().coerceAtLeast(1)
                tween(durationMillis = dur, easing = LinearEasing)
            }
            "Instant", "None" -> {
                tween(durationMillis = 0)
            }
            else -> {
                // Smooth Spring with NO overshoot (DampingRatioNoBouncy)
                val stiffness = when {
                    multiplier <= 0.5f -> Spring.StiffnessMedium
                    multiplier >= 1.5f -> Spring.StiffnessLow
                    else -> Spring.StiffnessMediumLow
                }
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)
            }
        }
    }
}
