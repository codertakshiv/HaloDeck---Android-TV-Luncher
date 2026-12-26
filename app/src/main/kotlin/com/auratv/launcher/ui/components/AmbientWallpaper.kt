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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.PerformancePreset
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.WallpaperCatalog
import com.auratv.launcher.data.WallpaperMode

@Composable
fun AmbientWallpaper(
    themePreset: ThemePreset,
    preferences: LauncherPreferences,
    previewWallpaperId: String? = null,
    applyGlassBlur: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val effectivePreset = remember(preferences.performancePreset) {
        PerformancePreset.resolveEffective(preferences.performancePreset, context)
    }
    val isPerf = effectivePreset == PerformancePreset.LITE || preferences.performanceMode
    val blurModifier = if (
        applyGlassBlur &&
        !isPerf &&
        effectivePreset.blurEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        preferences.blurAmount > 0.05f
    ) {
        Modifier.blur((preferences.blurAmount * 14f).dp)
    } else {
        Modifier
    }

    val colorFilter = remember(preferences.wallpaperSaturation, preferences.wallpaperBrightness) {
        if (preferences.wallpaperSaturation == 1.0f && preferences.wallpaperBrightness == 1.0f) {
            null
        } else {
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
    }

    val activeAsset = remember(
        previewWallpaperId,
        preferences.selectedBuiltInWallpaperId,
        preferences.darkThemeWallpaperId,
        preferences.brightThemeWallpaperId,
        preferences.autoWallpaperMode,
        themePreset.isLight,
    ) {
        if (previewWallpaperId != null) {
            WallpaperCatalog.findById(previewWallpaperId)
        } else {
            WallpaperCatalog.resolveActiveWallpaper(preferences, themePreset.isLight)
        }
    }

    val transitionMs = if (isPerf) 80 else preferences.wallpaperTransitionMs.coerceIn(100, 800)

    Box(modifier = modifier.fillMaxSize()) {
        when {
            previewWallpaperId == null && !isPerf && preferences.wallpaperMode == WallpaperMode.VIDEO && !preferences.customVideoUri.isNullOrBlank() -> {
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
                    onRelease = { it.stopPlayback() },
                )
            }

            previewWallpaperId == null && preferences.wallpaperMode == WallpaperMode.IMAGE && !preferences.customWallpaperUri.isNullOrBlank() -> {
                val targetW = if (effectivePreset == PerformancePreset.ULTRA) 1920 else 1280
                val targetH = if (effectivePreset == PerformancePreset.ULTRA) 1080 else 720
                val request = remember(preferences.customWallpaperUri, targetW, transitionMs) {
                    ImageRequest.Builder(context)
                        .data(preferences.customWallpaperUri)
                        .size(targetW, targetH)
                        .allowRgb565(true)
                        .crossfade(transitionMs)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                )
            }

            previewWallpaperId != null || preferences.wallpaperMode == WallpaperMode.BUILT_IN -> {
                val targetW = if (effectivePreset == PerformancePreset.ULTRA) 1920 else 1280
                val targetH = if (effectivePreset == PerformancePreset.ULTRA) 1080 else 720
                val request = remember(activeAsset.fullResId, targetW, transitionMs) {
                    ImageRequest.Builder(context)
                        .data(activeAsset.fullResId)
                        .size(targetW, targetH)
                        .allowRgb565(true)
                        .crossfade(transitionMs)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                )
            }

            else -> {
                // Pre-rendered softened ~60% opacity wide-blurred circles so no hard edge cuts behind text
                val blurredBg = rememberPreBlurredBackdrop(
                    theme = themePreset,
                    preferences = preferences.copy(wallpaperMode = WallpaperMode.PRESET),
                )
                if (blurredBg != null) {
                    Image(
                        bitmap = blurredBg,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(themePreset.backgroundColor),
                    )
                }
            }
        }

        val isImageWallpaper = previewWallpaperId != null ||
            preferences.wallpaperMode == WallpaperMode.BUILT_IN ||
            preferences.wallpaperMode == WallpaperMode.IMAGE ||
            preferences.wallpaperMode == WallpaperMode.VIDEO
        val adaptiveDim = if (isImageWallpaper) {
            preferences.dimAmount.coerceAtLeast(0.62f)
        } else {
            0f
        }
        val hasDim = adaptiveDim > 0.02f
        val hasNight = preferences.nightModeEnabled
        if (hasDim || hasNight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val scrimColor = if (hasDim) themePreset.backgroundColor.copy(alpha = adaptiveDim.coerceIn(0f, 0.85f)) else null
                        val nightColor = if (hasNight) Color(0x552B1404) else null
                        onDrawBehind {
                            if (scrimColor != null) drawRect(scrimColor)
                            if (nightColor != null) drawRect(nightColor)
                        }
                    }
            )
        }
    }
}
