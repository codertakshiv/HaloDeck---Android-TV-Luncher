package com.auratv.launcher.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.auratv.launcher.data.ThemePreset

@Composable
fun AmbientWallpaper(
    themePreset: ThemePreset,
    customWallpaperUri: String?,
    blurAmount: Float,
    dimAmount: Float,
    modifier: Modifier = Modifier,
) {
    val c0 by animateColorAsState(themePreset.gradientColors[0], tween(600), label = "c0")
    val c1 by animateColorAsState(themePreset.gradientColors[1], tween(600), label = "c1")
    val c2 by animateColorAsState(themePreset.gradientColors[2], tween(600), label = "c2")
    val c3 by animateColorAsState(themePreset.gradientColors[3], tween(600), label = "c3")
    val accent by animateColorAsState(themePreset.accentColor, tween(600), label = "accent")

    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift",
    )

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurAmount > 0.02f) {
        Modifier.blur((blurAmount * 28f).dp)
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (!customWallpaperUri.isNullOrBlank()) {
            AsyncImage(
                model = customWallpaperUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(c0, c1, c2, c3),
                            start = Offset(0f, 0f),
                            end = Offset(1920f, 1080f),
                        )
                    )
            )
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * (0.25f + 0.12f * drift), size.height * 0.22f),
                        radius = size.width * 0.45f,
                    ),
                    center = Offset(size.width * (0.25f + 0.12f * drift), size.height * 0.22f),
                    radius = size.width * 0.45f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c2.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(size.width * (0.78f - 0.10f * drift), size.height * 0.72f),
                        radius = size.width * 0.50f,
                    ),
                    center = Offset(size.width * (0.78f - 0.10f * drift), size.height * 0.72f),
                    radius = size.width * 0.50f,
                )
            }
        }

        // Dimming scrim for crisp 10-foot readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAmount.coerceIn(0.1f, 0.85f)))
        )
    }
}
