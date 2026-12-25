package com.auratv.launcher.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.auratv.launcher.data.StartupAnimationPreset
import com.auratv.launcher.data.ThemePreset
import kotlinx.coroutines.delay

object ColdStartTracker {
    var hasPlayed: Boolean = false
}

@Composable
fun StartupAnimationOverlay(
    preset: StartupAnimationPreset,
    performanceMode: Boolean,
    themePreset: ThemePreset,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val animatorScale = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)
        }.getOrDefault(1.0f)
    }

    if (preset == StartupAnimationPreset.DISABLED || performanceMode || animatorScale == 0f) {
        LaunchedEffect(Unit) { onFinished() }
        return
    }

    var outlineVisible by remember { mutableStateOf(false) }
    var tilesVisible by remember { mutableStateOf(false) }
    var fadeOut by remember { mutableStateOf(false) }

    val totalMs = preset.durationMs.coerceIn(500, 800)
    val isMinimal = preset == StartupAnimationPreset.MINIMAL_FADE

    val outlineAlpha by animateFloatAsState(
        targetValue = if (outlineVisible) 1f else 0f,
        animationSpec = tween(durationMillis = (totalMs * 0.35f).toInt(), easing = FastOutSlowInEasing),
        label = "startup_outline_alpha",
    )
    val tilesAlpha by animateFloatAsState(
        targetValue = if (tilesVisible) 1f else 0f,
        animationSpec = tween(durationMillis = (totalMs * 0.35f).toInt(), easing = FastOutSlowInEasing),
        label = "startup_tiles_alpha",
    )
    val tilesScale by animateFloatAsState(
        targetValue = if (tilesVisible || isMinimal) 1f else 0.78f,
        animationSpec = tween(durationMillis = (totalMs * 0.35f).toInt(), easing = FastOutSlowInEasing),
        label = "startup_tiles_scale",
    )
    val containerAlpha by animateFloatAsState(
        targetValue = if (fadeOut) 0f else 1f,
        animationSpec = tween(durationMillis = (totalMs * 0.30f).toInt(), easing = FastOutSlowInEasing),
        label = "startup_fade_out",
    )

    LaunchedEffect(Unit) {
        outlineVisible = true
        if (isMinimal) {
            tilesVisible = true
            delay((totalMs * 0.65f).toLong())
        } else {
            delay((totalMs * 0.25f).toLong())
            tilesVisible = true
            delay((totalMs * 0.45f).toLong())
        }
        fadeOut = true
        delay((totalMs * 0.30f).toLong())
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = containerAlpha }
            .background(MinimalDeckColors.MidnightGraphite),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            MinimalDeckLogo(
                size = 112.dp,
                outlineAlpha = outlineAlpha,
                tilesAlpha = tilesAlpha,
                tilesScale = tilesScale,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "HaloDeck",
                color = MinimalDeckColors.IceWhite.copy(alpha = outlineAlpha),
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
            )
        }
    }
}
