package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.auratv.launcher.data.DashboardWidgetType
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.MediaPlaybackState
import com.auratv.launcher.data.NetworkType
import com.auratv.launcher.data.SystemStatus
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.WeatherInfo

@Composable
fun BentoWidgetsRow(
    weather: WeatherInfo,
    media: MediaPlaybackState,
    systemStatus: SystemStatus,
    preferences: LauncherPreferences,
    themePreset: ThemePreset,
    isBrightWallpaper: Boolean,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onOpenMediaAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabledWidgets = preferences.widgetConfigs.filter { it.enabled }
    if (enabledWidgets.isEmpty()) return

    val primaryText = themePreset.textColor
    val secondaryText = themePreset.textColor.copy(alpha = 0.78f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp),
        horizontalArrangement = Arrangement.spacedBy(preferences.gridSpacingDp.dp),
    ) {
        enabledWidgets.take(4).forEach { config ->
            val weight = (config.type.defaultWeight * config.size.multiplier).coerceAtLeast(0.15f)
            GlassBox(
                preferences = preferences,
                opacity = preferences.widgetTransparency,
                isBrightWallpaper = isBrightWallpaper,
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight(),
            ) {
                when (config.type) {
                    DashboardWidgetType.MUSIC -> MusicWidgetCard(
                        media = media,
                        themePreset = themePreset,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onPlayPause = onMediaPlayPause,
                        onNext = onMediaNext,
                        onPrevious = onMediaPrevious,
                        onGrantAccess = onOpenMediaAccess,
                    )

                    DashboardWidgetType.WEATHER -> WeatherWidgetCard(
                        weather = weather,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                    )

                    DashboardWidgetType.FORECAST -> ForecastWidgetCard(
                        weather = weather,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                    )

                    DashboardWidgetType.CLOCK -> SimpleInfoWidget(
                        icon = Icons.Rounded.Schedule,
                        title = systemStatus.timeText.ifBlank { "--:--" },
                        subtitle = "${systemStatus.dayOfWeek}, ${systemStatus.dateText}",
                        accentColor = themePreset.accentColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                    )

                    DashboardWidgetType.SYSTEM_INFO -> SimpleInfoWidget(
                        icon = Icons.Rounded.Memory,
                        title = "System Memory",
                        subtitle = systemStatus.ramSummary,
                        accentColor = themePreset.accentColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                    )

                    DashboardWidgetType.DEVICE_HEALTH -> SimpleInfoWidget(
                        icon = Icons.Rounded.MonitorHeart,
                        title = "Device Health",
                        subtitle = "${systemStatus.ramSummary} • ${systemStatus.freeStorageGb} free",
                        accentColor = themePreset.accentColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                    )

                    DashboardWidgetType.NETWORK -> SimpleInfoWidget(
                        icon = if (systemStatus.networkType == NetworkType.NONE) Icons.Rounded.WifiOff else Icons.Rounded.Wifi,
                        title = systemStatus.networkLabel,
                        subtitle = if (systemStatus.bluetoothEnabled) "Bluetooth On" else "Bluetooth Off",
                        accentColor = themePreset.accentColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                    )

                    DashboardWidgetType.STORAGE -> SimpleInfoWidget(
                        icon = Icons.Rounded.Storage,
                        title = "${systemStatus.freeStorageGb} free",
                        subtitle = "of ${systemStatus.totalStorageGb} internal",
                        accentColor = themePreset.accentColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MusicWidgetCard(
    media: MediaPlaybackState,
    themePreset: ThemePreset,
    primaryText: Color,
    secondaryText: Color,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onGrantAccess: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFA855F7), Color(0xFF6366F1))
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (media.artwork != null) {
                Image(
                    bitmap = media.artwork,
                    contentDescription = media.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = "Media",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = media.title,
                color = primaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (media.album.isNotBlank()) "${media.artist} • ${media.album}" else media.artist,
                color = secondaryText,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (!media.hasPermission && !media.hasActiveSession) {
            Surface(
                onClick = onGrantAccess,
                shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(50)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = Color.White.copy(alpha = 0.12f),
                    focusedContainerColor = themePreset.accentColor,
                    contentColor = primaryText,
                    focusedContentColor = com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor,
                ),
                border = ClickableSurfaceDefaults.border(
                    focusedBorder = Border(BorderStroke(2.dp, themePreset.focusBorderColor), shape = RoundedCornerShape(50)),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(imageVector = Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text(text = "Enable Media", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaControlBtn(Icons.Rounded.SkipPrevious, "Previous", themePreset, primaryText, onPrevious)
                MediaControlBtn(
                    if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    "Play or Pause",
                    themePreset,
                    primaryText,
                    onPlayPause,
                )
                MediaControlBtn(Icons.Rounded.SkipNext, "Next", themePreset, primaryText, onNext)
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MediaControlBtn(
    icon: ImageVector,
    contentDescription: String,
    themePreset: ThemePreset,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.10f),
            focusedContainerColor = themePreset.accentColor,
            contentColor = tint,
            focusedContentColor = com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(2.dp, themePreset.focusBorderColor), shape = CircleShape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.12f),
    ) {
        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun WeatherWidgetCard(
    weather: WeatherInfo,
    primaryText: Color,
    secondaryText: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = weather.temp,
                    color = primaryText,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Feels like: ${weather.feelsLike}",
                    color = secondaryText,
                    fontSize = 12.sp,
                )
                Text(
                    text = if (weather.isCached) "${weather.locationName} (Offline)" else weather.locationName,
                    color = secondaryText.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SunRow(label = "Sunrise", time = weather.sunrise, textColor = secondaryText)
                SunRow(label = "Sunset", time = weather.sunset, textColor = secondaryText)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            WeatherIllustration(
                weatherCode = weather.weatherCode,
                modifier = Modifier.size(66.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = weather.condition,
                color = primaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                MetricTile(Icons.Rounded.WaterDrop, weather.humidity, "Humidity", primaryText, secondaryText)
                MetricTile(Icons.Rounded.Air, weather.windSpeed, "Wind", primaryText, secondaryText)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                MetricTile(Icons.Rounded.Compress, weather.pressure, "Pressure", primaryText, secondaryText)
                MetricTile(Icons.Rounded.WbSunny, weather.uvIndex, "UV", primaryText, secondaryText)
            }
        }
    }
}

@Composable
private fun ForecastWidgetCard(
    weather: WeatherInfo,
    primaryText: Color,
    secondaryText: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        weather.forecast.take(5).forEach { day ->
            val (icon, tint) = weatherIconForCode(day.weatherCode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = day.temp,
                    color = primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(40.dp),
                )
                Text(
                    text = day.dateLabel,
                    color = secondaryText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SimpleInfoWidget(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    primaryText: Color,
    secondaryText: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(34.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = title, color = primaryText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = subtitle, color = secondaryText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SunRow(label: String, time: String, textColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.WbTwilight,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(13.dp),
        )
        Text(text = "$label $time", color = textColor, fontSize = 11.sp)
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    value: String,
    label: String,
    primaryText: Color,
    secondaryText: Color,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(68.dp),
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = primaryText, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, color = primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(text = label, color = secondaryText, fontSize = 10.sp)
    }
}

private fun weatherIconForCode(code: Int): Pair<ImageVector, Color> = when (code) {
    0 -> Icons.Rounded.WbSunny to Color(0xFFFACC15)
    1, 2, 3, 45, 48 -> Icons.Rounded.WbCloudy to Color(0xFF93C5FD)
    51, 53, 55, 61, 63, 65 -> Icons.Rounded.WaterDrop to Color(0xFF38BDF8)
    71, 73, 75 -> Icons.Rounded.AcUnit to Color(0xFFE0F2FE)
    95, 96, 99 -> Icons.Rounded.Thunderstorm to Color(0xFFFBBF24)
    else -> Icons.Rounded.WbSunny to Color(0xFFFACC15)
}

@Composable
private fun WeatherIllustration(
    weatherCode: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        when (weatherCode) {
            0 -> {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color.Transparent)
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = "Clear",
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(46.dp),
                    )
                }
            }
            1, 2 -> {
                Box(modifier = Modifier.size(58.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = Color(0xFFFACC15),
                        modifier = Modifier
                            .size(38.dp)
                            .align(Alignment.TopEnd),
                    )
                    Icon(
                        imageVector = Icons.Rounded.WbCloudy,
                        contentDescription = null,
                        tint = Color(0xFFF8FAFC),
                        modifier = Modifier
                            .size(42.dp)
                            .align(Alignment.BottomStart),
                    )
                }
            }
            else -> {
                val (icon, tint) = weatherIconForCode(weatherCode)
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(52.dp),
                )
            }
        }
    }
}
