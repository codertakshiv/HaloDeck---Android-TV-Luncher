package com.auratv.launcher.ui.ambient

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.auratv.launcher.data.AmbientPreset
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.MediaPlaybackState
import com.auratv.launcher.data.SystemStatus
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.WallpaperCatalog
import com.auratv.launcher.data.WeatherInfo
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HaloAmbientOverlay(
    preferences: LauncherPreferences,
    themePreset: ThemePreset,
    clockStatus: SystemStatus,
    weatherInfo: WeatherInfo,
    mediaPlayback: MediaPlaybackState,
    onDismiss: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    // Periodic OLED pixel shift every 60s
    var shiftStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(preferences.ambientPixelShift) {
        if (!preferences.ambientPixelShift) {
            shiftStep = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(60_000L)
            shiftStep = (shiftStep + 1) % 4
        }
    }
    val shiftX = if (preferences.ambientPixelShift) listOf(-12, 12, 12, -12)[shiftStep] else 0
    val shiftY = if (preferences.ambientPixelShift) listOf(-8, -8, 8, 8)[shiftStep] else 0

    // Slideshow ticker
    var slideIndex by remember { mutableIntStateOf(0) }
    val preset = preferences.ambientPreset
    LaunchedEffect(preset, preferences.ambientSlideshowSec) {
        if (preset == AmbientPreset.WALLPAPER_SLIDESHOW || preset == AmbientPreset.PHOTO_SLIDESHOW) {
            while (true) {
                delay(preferences.ambientSlideshowSec.coerceIn(5, 60) * 1000L)
                slideIndex = (slideIndex + 1) % WallpaperCatalog.all.size
            }
        }
    }

    val scale = preferences.ambientClockScale.coerceIn(0.75f, 1.4f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                // Consume both KeyDown and KeyUp so the dismissal key never triggers an app underneath
                if (event.type == KeyEventType.KeyUp) {
                    onDismiss()
                }
                true
            }
            .clickable { onDismiss() },
    ) {
        // Background layer per preset
        when (preset) {
            AmbientPreset.OLED_BLACK -> {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black))
            }

            AmbientPreset.FIREPLACE -> {
                FireplaceScene(modifier = Modifier.fillMaxSize())
            }

            AmbientPreset.AQUARIUM -> {
                AquariumScene(modifier = Modifier.fillMaxSize())
            }

            AmbientPreset.WALLPAPER_SLIDESHOW, AmbientPreset.PHOTO_SLIDESHOW -> {
                val context = LocalContext.current
                val asset = WallpaperCatalog.all[slideIndex % WallpaperCatalog.all.size]
                Crossfade(targetState = asset.fullResId, animationSpec = tween(700), label = "ambient_slide") { resId ->
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(resId)
                            .size(1280, 720)
                            .allowRgb565(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = preferences.ambientDimming)))
            }

            else -> {
                val context = LocalContext.current
                val activeWp = WallpaperCatalog.resolveActiveWallpaper(preferences, themePreset.isLight)
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(activeWp.fullResId)
                        .size(1280, 720)
                        .allowRgb565(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = (preferences.ambientDimming + 0.25f).coerceAtMost(0.85f))))
            }
        }

        // Foreground Content with OLED Pixel Shift
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(shiftX, shiftY) }
                .padding(56.dp),
        ) {
            when (preset) {
                AmbientPreset.ANALOG_CLOCK -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AnalogClockCanvas(
                            accentColor = themePreset.accentColor,
                            modifier = Modifier.size((240 * scale).dp),
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "${clockStatus.dayOfWeek}, ${clockStatus.dateText}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = (18 * scale).sp,
                        )
                    }
                }

                AmbientPreset.NOW_PLAYING -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(160.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.White.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (mediaPlayback.artwork != null) {
                                Image(
                                    bitmap = mediaPlayback.artwork,
                                    contentDescription = mediaPlayback.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Rounded.MusicNote, null, tint = themePreset.accentColor, modifier = Modifier.size(64.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(mediaPlayback.title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                        Text(mediaPlayback.artist, color = Color.White.copy(alpha = 0.70f), fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(clockStatus.timeText, color = Color.White.copy(alpha = 0.85f), fontSize = 22.sp)
                    }
                }

                AmbientPreset.CLOCK_WEATHER -> {
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(40.dp),
                    ) {
                        Column {
                            Text(
                                text = clockStatus.timeText.ifBlank { "--:--" },
                                color = Color.White,
                                fontSize = (76 * scale).sp,
                                fontWeight = FontWeight.Light,
                            )
                            Text(
                                text = "${clockStatus.dayOfWeek}, ${clockStatus.dateText}",
                                color = Color.White.copy(alpha = 0.80f),
                                fontSize = (20 * scale).sp,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(bottom = 12.dp),
                        ) {
                            Icon(Icons.Rounded.WbSunny, null, tint = Color(0xFFFACC15), modifier = Modifier.size(44.dp))
                            Column {
                                Text(weatherInfo.temp, color = Color.White, fontSize = (34 * scale).sp, fontWeight = FontWeight.Medium)
                                Text("${weatherInfo.condition} • ${weatherInfo.locationName}", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
                            }
                        }
                    }
                }

                else -> {
                    // MINIMAL_DIGITAL, OLED_BLACK, WALLPAPER_SLIDESHOW, PHOTO_SLIDESHOW, FIREPLACE, AQUARIUM
                    val textAlpha = if (preset == AmbientPreset.OLED_BLACK) 0.65f else 1.0f
                    Column(
                        modifier = Modifier.align(
                            if (preset == AmbientPreset.OLED_BLACK) Alignment.Center else Alignment.BottomStart
                        ),
                        horizontalAlignment = if (preset == AmbientPreset.OLED_BLACK) Alignment.CenterHorizontally else Alignment.Start,
                    ) {
                        Text(
                            text = clockStatus.timeText.ifBlank { "--:--" },
                            color = Color.White.copy(alpha = textAlpha),
                            fontSize = (80 * scale).sp,
                            fontWeight = FontWeight.Light,
                        )
                        Text(
                            text = "${clockStatus.dayOfWeek}, ${clockStatus.dateText}",
                            color = Color.White.copy(alpha = textAlpha * 0.75f),
                            fontSize = (20 * scale).sp,
                        )
                    }
                }
            }

            Text(
                text = "Halo Ambient • Press any key to return",
                color = Color.White.copy(alpha = 0.35f),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun AnalogClockCanvas(accentColor: Color, modifier: Modifier = Modifier) {
    val now = LocalTime.now()
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(color = Color.White.copy(alpha = 0.14f), radius = radius, center = center)
        drawCircle(color = Color.White.copy(alpha = 0.45f), radius = radius, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))

        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30 - 90).toDouble())
            val start = Offset(center.x + (radius * 0.84f * cos(angle)).toFloat(), center.y + (radius * 0.84f * sin(angle)).toFloat())
            val end = Offset(center.x + (radius * 0.94f * cos(angle)).toFloat(), center.y + (radius * 0.94f * sin(angle)).toFloat())
            drawLine(color = Color.White.copy(alpha = 0.75f), start = start, end = end, strokeWidth = 4f, cap = StrokeCap.Round)
        }

        val hourAngle = Math.toRadians((((now.hour % 12) + now.minute / 60.0) * 30.0 - 90.0))
        val minAngle = Math.toRadians((now.minute * 6.0 - 90.0))

        drawLine(
            color = Color.White,
            start = center,
            end = Offset(center.x + (radius * 0.50f * cos(hourAngle)).toFloat(), center.y + (radius * 0.50f * sin(hourAngle)).toFloat()),
            strokeWidth = 8f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = accentColor,
            start = center,
            end = Offset(center.x + (radius * 0.74f * cos(minAngle)).toFloat(), center.y + (radius * 0.74f * sin(minAngle)).toFloat()),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = Color.White, radius = 6f, center = center)
    }
}

@Composable
private fun FireplaceScene(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "fireplace")
    val flicker by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "flicker",
    )
    Canvas(modifier = modifier.background(Color(0xFF140702))) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF6B00).copy(alpha = 0.70f), Color(0xFF9A3412).copy(alpha = 0.35f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.82f),
                radius = size.width * 0.42f * flicker,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.82f),
            radius = size.width * 0.42f * flicker,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFDE047).copy(alpha = 0.65f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.88f),
                radius = size.width * 0.18f * flicker,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.88f),
            radius = size.width * 0.18f * flicker,
        )
    }
}

@Composable
private fun AquariumScene(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "aquarium")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "fish_drift",
    )
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0A4D6E), Color(0xFF082E4A), Color(0xFF04182B))
            )
        )
        // Swimming fish silhouettes
        for (i in 0 until 5) {
            val x = ((drift + i * 0.22f) % 1.2f - 0.1f) * size.width
            val y = size.height * (0.25f + i * 0.12f)
            drawOval(
                color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                topLeft = Offset(x, y),
                size = androidx.compose.ui.geometry.Size(64f, 26f),
            )
        }
    }
}
