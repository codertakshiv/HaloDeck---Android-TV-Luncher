package com.auratv.launcher.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.PerformancePreset

@Immutable
data class FocusVisualState(
    val scale: Float,
    val borderAlpha: Float,
    val glowAlpha: Float,
)

@Composable
fun rememberFocusVisualState(
    isFocused: Boolean,
    preferences: LauncherPreferences,
    targetScale: Float = preferences.focusScale,
): FocusVisualState {
    val isPerf = preferences.performancePreset == PerformancePreset.PERFORMANCE || preferences.performanceMode
    val duration = if (isPerf) 60 else preferences.animationDurationMs.coerceIn(60, 300)
    val spec = tween<Float>(durationMillis = duration, easing = FastOutSlowInEasing)

    val animScale by animateFloatAsState(
        targetValue = if (isFocused) (if (isPerf) 1.02f else targetScale) else 1.0f,
        animationSpec = spec,
        label = "focus_scale",
    )
    val animBorder by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = spec,
        label = "focus_border",
    )
    val animGlow by animateFloatAsState(
        targetValue = if (isFocused && !isPerf) preferences.focusGlowIntensity else 0f,
        animationSpec = spec,
        label = "focus_glow",
    )

    return FocusVisualState(
        scale = animScale,
        borderAlpha = animBorder,
        glowAlpha = animGlow,
    )
}
