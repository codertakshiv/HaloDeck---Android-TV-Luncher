package com.auratv.launcher.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.ThemePresets
import com.auratv.launcher.ui.LauncherUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CustomizeScreen(
    uiState: LauncherUiState,
    onSelectTheme: (String) -> Unit,
    onSetCustomWallpaper: (String?) -> Unit,
    onSetBlurAmount: (Float) -> Unit,
    onSetDimAmount: (Float) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetShowWatchNext: (Boolean) -> Unit,
    onSetShowDemoChannels: (Boolean) -> Unit,
    onOpenHomeSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = uiState.preferences
    val activeTheme = uiState.activeTheme

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onSetCustomWallpaper(uri.toString())
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            Text(
                text = "Appearance & Launcher Settings",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        // Theme Presets Row
        item {
            Text(
                text = "Ambient Theme Presets",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(ThemePresets.all, key = { it.id }) { preset ->
                    ThemePresetCard(
                        preset = preset,
                        selected = preset.id == prefs.themePresetId && prefs.customWallpaperUri == null,
                        onClick = {
                            onSetCustomWallpaper(null)
                            onSelectTheme(preset.id)
                        },
                    )
                }
            }
        }

        // Custom Wallpaper + Blur / Dim Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ActionButtonCard(
                    title = "Pick Custom Wallpaper",
                    subtitle = if (prefs.customWallpaperUri != null) "Custom image active" else "Choose an image from storage",
                    icon = Icons.Rounded.Image,
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onClick = { wallpaperPicker.launch(arrayOf("image/*")) },
                )

                if (prefs.customWallpaperUri != null) {
                    ActionButtonCard(
                        title = "Clear Custom Wallpaper",
                        subtitle = "Return to ambient gradient theme",
                        icon = Icons.Rounded.Close,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { onSetCustomWallpaper(null) },
                    )
                }

                ActionButtonCard(
                    title = "Set HaloDeck as Default Home",
                    subtitle = "Open Android Home App settings",
                    icon = Icons.Rounded.Home,
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHomeSettings,
                )
            }
        }

        // Sliders / Step Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StepperSettingCard(
                    title = "Background Blur",
                    valueText = "${(prefs.blurAmount * 100).roundToInt()}%",
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onDecrease = { onSetBlurAmount((prefs.blurAmount - 0.1f).coerceAtLeast(0f)) },
                    onIncrease = { onSetBlurAmount((prefs.blurAmount + 0.1f).coerceAtMost(1f)) },
                )

                StepperSettingCard(
                    title = "Background Dimming",
                    valueText = "${(prefs.dimAmount * 100).roundToInt()}%",
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onDecrease = { onSetDimAmount((prefs.dimAmount - 0.05f).coerceAtLeast(0.1f)) },
                    onIncrease = { onSetDimAmount((prefs.dimAmount + 0.05f).coerceAtMost(0.85f)) },
                )
            }
        }

        // Toggles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ToggleSettingCard(
                    title = "24-Hour Clock",
                    subtitle = if (prefs.use24HourClock) "Enabled (21:30)" else "Disabled (9:30 PM)",
                    checked = prefs.use24HourClock,
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onClick = { onSetUse24HourClock(!prefs.use24HourClock) },
                )

                ToggleSettingCard(
                    title = "Watch Next & Channels",
                    subtitle = if (prefs.showWatchNext) "Shown on Home" else "Hidden from Home",
                    checked = prefs.showWatchNext,
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onClick = { onSetShowWatchNext(!prefs.showWatchNext) },
                )

                ToggleSettingCard(
                    title = "Preview Channels Fallback",
                    subtitle = if (prefs.showDemoChannels) "Show sample rows when empty" else "Only show device channels",
                    checked = prefs.showDemoChannels,
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onClick = { onSetShowDemoChannels(!prefs.showDemoChannels) },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ThemePresetCard(
    preset: ThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = Color.Transparent,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) preset.accentColor else Color.White.copy(alpha = 0.18f),
                ),
                shape = RoundedCornerShape(16.dp),
            ),
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, Color.White),
                shape = RoundedCornerShape(16.dp),
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Box(
            modifier = Modifier
                .width(180.dp)
                .height(100.dp)
                .background(Brush.linearGradient(preset.gradientColors))
                .padding(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(preset.accentColor),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF06101A),
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            Text(
                text = preset.name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ActionButtonCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    themePreset: ThemePreset,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.08f),
            focusedContainerColor = themePreset.accentColor,
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(16.dp),
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White),
                shape = RoundedCornerShape(16.dp),
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Column {
                Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, fontSize = 12.sp)
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StepperSettingCard(
    title: String,
    valueText: String,
    themePreset: ThemePreset,
    modifier: Modifier = Modifier,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(text = valueText, color = themePreset.accentColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StepButton(icon = Icons.Rounded.Remove, themePreset = themePreset, onClick = onDecrease)
            StepButton(icon = Icons.Rounded.Add, themePreset = themePreset, onClick = onIncrease)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.12f),
            focusedContainerColor = themePreset.accentColor,
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = CircleShape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.10f),
    ) {
        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ToggleSettingCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    themePreset: ThemePreset,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (checked) themePreset.accentColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
            focusedContainerColor = themePreset.accentColor,
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, if (checked) themePreset.accentColor.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(16.dp),
            ),
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(16.dp)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, fontSize = 12.sp)
        }
    }
}
