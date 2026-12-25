package com.auratv.launcher.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.auratv.launcher.R
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.WallpaperMode

@Composable
fun AmbientWallpaper(
    themePreset: ThemePreset,
    preferences: LauncherPreferences,
    applyGlassBlur: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val perfMode = preferences.performanceMode
    val blurModifier = if (
        applyGlassBlur &&
        !perfMode &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        preferences.blurAmount > 0.05f
    ) {
        Modifier.blur((preferences.blurAmount * 30f).dp)
    } else {
        Modifier
    }

    val colorFilter = remember(preferences.wallpaperSaturation, preferences.wallpaperBrightness) {
        val sat = ColorMatrix().apply { setToSaturation(preferences.wallpaperSaturation) }
        val b = preferences.wallpaperBrightness
        val bright = ColorMatrix(
            floatArrayOf(
                b, 0f, 0f, 0f, 0f,
                0f, b, 0f, 0f, 0f,
                0f, 0f, b, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        sat.timesAssign(bright)
        ColorFilter.colorMatrix(sat)
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            !perfMode && preferences.wallpaperMode == WallpaperMode.VIDEO && !preferences.customVideoUri.isNullOrBlank() -> {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(Uri.parse(preferences.customVideoUri))
                            setOnPreparedListener { mp: MediaPlayer ->
                                mp.isLooping = true
                                mp.setVolume(0f, 0f)
                                start()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                )
            }

            preferences.wallpaperMode == WallpaperMode.IMAGE && !preferences.customWallpaperUri.isNullOrBlank() -> {
                AsyncImage(
                    model = preferences.customWallpaperUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                )
            }

            preferences.wallpaperMode == WallpaperMode.OCEAN_REEF || preferences.themePresetId == "crystal_glass" -> {
                Image(
                    painter = painterResource(id = R.drawable.ocean_reef_wallpaper),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                )
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                        .drawWithCache {
                            val bgBrush = Brush.verticalGradient(colors = themePreset.gradientColors)
                            val glowCenter = Offset(size.width * 0.5f, size.height * 0.06f)
                            val glowRadius = size.width * 0.65f
                            val glowBrush = Brush.radialGradient(
                                colors = listOf(
                                    themePreset.accentColor.copy(alpha = 0.18f),
                                    Color.Transparent,
                                ),
                                center = glowCenter,
                                radius = glowRadius,
                            )
                            onDrawBehind {
                                drawRect(brush = bgBrush)
                                drawCircle(
                                    brush = glowBrush,
                                    center = glowCenter,
                                    radius = glowRadius,
                                )
                            }
                        }
                )
            }
        }

        if (preferences.dimAmount > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = preferences.dimAmount.coerceIn(0f, 0.85f)))
            )
        }
    }
}

@Composable
private fun OceanReefBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height

            val oceanBase = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF0A6FA8),
                    Color(0xFF0E4D7B),
                    Color(0xFF15385A),
                    Color(0xFF0B2239),
                ),
                start = Offset(w * 0.2f, 0f),
                end = Offset(w * 0.8f, h),
            )

            val sunSurface = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF7DD3FC).copy(alpha = 0.72f),
                    Color(0xFF38BDF8).copy(alpha = 0.35f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.55f, h * 0.04f),
                radius = w * 0.55f,
            )

            val coralWarmGlow = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF97316).copy(alpha = 0.45f),
                    Color(0xFFFB7185).copy(alpha = 0.24f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.78f, h * 0.74f),
                radius = w * 0.42f,
            )

            val sandReefGlow = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFBBF24).copy(alpha = 0.34f),
                    Color(0xFF34D399).copy(alpha = 0.18f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.28f, h * 0.82f),
                radius = w * 0.45f,
            )

            val cyanCaustic = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF22D3EE).copy(alpha = 0.30f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.18f, h * 0.24f),
                radius = w * 0.35f,
            )

            onDrawBehind {
                drawRect(brush = oceanBase)
                drawCircle(brush = sunSurface, center = Offset(w * 0.55f, h * 0.04f), radius = w * 0.55f)
                drawCircle(brush = cyanCaustic, center = Offset(w * 0.18f, h * 0.24f), radius = w * 0.35f)
                drawCircle(brush = coralWarmGlow, center = Offset(w * 0.78f, h * 0.74f), radius = w * 0.42f)
                drawCircle(brush = sandReefGlow, center = Offset(w * 0.28f, h * 0.82f), radius = w * 0.45f)
            }
        }
    )
}
