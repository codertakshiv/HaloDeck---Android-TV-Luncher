package com.auratv.launcher.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.auratv.launcher.data.AmbientPreset
import com.auratv.launcher.data.AppCardStyle
import com.auratv.launcher.data.AutoWallpaperMode
import com.auratv.launcher.data.DateFormatOption
import com.auratv.launcher.data.LiquidGlassQuality
import com.auratv.launcher.data.NavigationPerformanceMode
import com.auratv.launcher.data.PerformancePreset
import com.auratv.launcher.data.StartupAnimationPreset
import com.auratv.launcher.data.SupportedTimeZones
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.ThemePresets
import com.auratv.launcher.data.WallpaperAsset
import com.auratv.launcher.data.WallpaperCatalog
import com.auratv.launcher.data.WallpaperCategory
import com.auratv.launcher.data.WallpaperMode
import com.auratv.launcher.ui.LauncherUiState
import com.auratv.launcher.ui.LauncherViewModel
import kotlin.math.roundToInt

private enum class GalleryTab(val label: String) {
    DARK("Dark"),
    BRIGHT("Bright"),
    CUSTOM("Custom"),
}

private val colorSwatches = listOf(
    0xFF22D3EEL to "Cyan",
    0xFFFACC15L to "Gold",
    0xFF818CF8L to "Indigo",
    0xFF34D399L to "Emerald",
    0xFFF472B6L to "Rose",
    0xFFFFFFFFL to "White",
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CustomizeScreen(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = uiState.preferences
    val activeTheme = uiState.activeTheme
    var galleryTab by remember { mutableStateOf(GalleryTab.DARK) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.setCustomWallpaperUri(uri.toString())
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.setCustomVideoUri(uri.toString())
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text(
                text = "Appearance & Performance",
                color = activeTheme.textColor,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Wallpaper Gallery
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel("Wallpaper Gallery (Click to Preview)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GalleryTab.entries.forEach { tab ->
                        SimpleChip(
                            label = tab.label,
                            selected = galleryTab == tab,
                            themePreset = activeTheme,
                            onClick = { galleryTab = tab },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (galleryTab) {
                GalleryTab.DARK, GalleryTab.BRIGHT -> {
                    val cat = if (galleryTab == GalleryTab.DARK) WallpaperCategory.DARK else WallpaperCategory.BRIGHT
                    val wallpapers = remember(cat) { WallpaperCatalog.all.filter { it.info.category == cat } }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(wallpapers, key = { it.info.id }) { asset ->
                            WallpaperThumbnailCard(
                                asset = asset,
                                selected = prefs.wallpaperMode == WallpaperMode.BUILT_IN &&
                                    prefs.selectedBuiltInWallpaperId == asset.info.id,
                                themePreset = activeTheme,
                                onClick = { viewModel.previewWallpaper(asset.info.id) },
                            )
                        }
                    }
                }

                GalleryTab.CUSTOM -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ActionButtonCard(
                            title = "Static Image",
                            subtitle = if (prefs.wallpaperMode == WallpaperMode.IMAGE) "Custom image active" else "Choose local image",
                            icon = Icons.Rounded.Image,
                            themePreset = activeTheme,
                            modifier = Modifier.weight(1f),
                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                        )
                        ActionButtonCard(
                            title = "Video Wallpaper",
                            subtitle = if (prefs.wallpaperMode == WallpaperMode.VIDEO) "Video active" else "Choose MP4/video",
                            icon = Icons.Rounded.Movie,
                            themePreset = activeTheme,
                            modifier = Modifier.weight(1f),
                            onClick = { videoPicker.launch(arrayOf("video/*")) },
                        )
                        ActionButtonCard(
                            title = "Reset to Ocean Reef",
                            subtitle = "Restore default wallpaper",
                            icon = Icons.Rounded.Home,
                            themePreset = activeTheme,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setWallpaperPresetMode() },
                        )
                    }
                }
            }
        }

        // Auto Wallpaper Switching
        item {
            SectionLabel("Automatic Wallpaper Switching")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AutoWallpaperMode.entries.forEach { mode ->
                    SimpleChip(
                        label = mode.label,
                        selected = prefs.autoWallpaperMode == mode,
                        themePreset = activeTheme,
                        onClick = { viewModel.setAutoWallpaperMode(mode) },
                    )
                }
            }
        }

        // Theme Presets
        item {
            SectionLabel("Theme Presets")
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(ThemePresets.all, key = { it.id }) { preset ->
                    ThemePresetCard(
                        preset = preset,
                        selected = preset.id == prefs.themePresetId,
                        onClick = { viewModel.selectThemePreset(preset.id) },
                    )
                }
            }
        }

        // Navigation Performance Mode
        item {
            SectionLabel("Navigation Performance Mode")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                NavigationPerformanceMode.entries.forEach { mode ->
                    ToggleSettingCard(
                        title = mode.label,
                        subtitle = if (mode.focusDurationMs == 0) "0ms • Immediate highlight" else "${mode.focusDurationMs}ms • ${mode.focusScale}x scale",
                        checked = prefs.navigationPerformanceMode == mode,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setNavigationPerformanceMode(mode) },
                    )
                }
            }
        }

        // Performance Presets
        item {
            SectionLabel("Performance & Animation Quality")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PerformancePreset.entries.forEach { preset ->
                    ToggleSettingCard(
                        title = preset.label,
                        subtitle = "${preset.animDurationMs}ms • ${preset.focusScale}x scale" + if (!preset.blurEnabled) " • No blur" else "",
                        checked = prefs.performancePreset == preset,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setPerformancePreset(preset) },
                    )
                }
            }
        }

        // Liquid Glass Quality & Optical Controls
        item {
            SectionLabel("Liquid Glass Optical Quality & Tuning")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LiquidGlassQuality.entries.forEach { quality ->
                        ToggleSettingCard(
                            title = "Liquid: ${quality.label}",
                            subtitle = if (quality.useShader) "AGSL optical refraction" else "Lightweight glass",
                            checked = prefs.liquidGlassQuality == quality,
                            themePreset = activeTheme,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.setLiquidGlassQuality(quality) },
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StepperSettingCard(
                        title = "Refraction",
                        valueText = "${(prefs.liquidRefraction * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setLiquidRefraction(prefs.liquidRefraction - 0.1f) },
                        onIncrease = { viewModel.setLiquidRefraction(prefs.liquidRefraction + 0.1f) },
                    )
                    StepperSettingCard(
                        title = "Edge Curvature",
                        valueText = "${(prefs.liquidEdgeCurvature * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setLiquidEdgeCurvature(prefs.liquidEdgeCurvature - 0.1f) },
                        onIncrease = { viewModel.setLiquidEdgeCurvature(prefs.liquidEdgeCurvature + 0.1f) },
                    )
                    StepperSettingCard(
                        title = "Reflection",
                        valueText = "${(prefs.liquidReflection * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setLiquidReflection(prefs.liquidReflection - 0.1f) },
                        onIncrease = { viewModel.setLiquidReflection(prefs.liquidReflection + 0.1f) },
                    )
                    StepperSettingCard(
                        title = "Specular",
                        valueText = "${(prefs.liquidSpecular * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setLiquidSpecular(prefs.liquidSpecular - 0.1f) },
                        onIncrease = { viewModel.setLiquidSpecular(prefs.liquidSpecular + 0.1f) },
                    )
                }
            }
        }

        // Fine-Grained Animation & Glass Controls
        item {
            SectionLabel("Fine-Grained Glass & Focus Tuning")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StepperSettingCard(
                        title = "Glass Opacity",
                        valueText = "${(prefs.cardTransparency * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = {
                            viewModel.setCardTransparency(prefs.cardTransparency - 0.03f)
                            viewModel.setWidgetTransparency(prefs.widgetTransparency - 0.03f)
                        },
                        onIncrease = {
                            viewModel.setCardTransparency(prefs.cardTransparency + 0.03f)
                            viewModel.setWidgetTransparency(prefs.widgetTransparency + 0.03f)
                        },
                    )
                    StepperSettingCard(
                        title = "Wallpaper Dim",
                        valueText = "${(prefs.dimAmount * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setDimAmount(prefs.dimAmount - 0.05f) },
                        onIncrease = { viewModel.setDimAmount(prefs.dimAmount + 0.05f) },
                    )
                    StepperSettingCard(
                        title = "Glass Blur",
                        valueText = "${(prefs.blurAmount * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setBlurAmount(prefs.blurAmount - 0.1f) },
                        onIncrease = { viewModel.setBlurAmount(prefs.blurAmount + 0.1f) },
                    )
                    StepperSettingCard(
                        title = "Border Opacity",
                        valueText = "${(prefs.borderOpacity * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setBorderOpacity(prefs.borderOpacity - 0.04f) },
                        onIncrease = { viewModel.setBorderOpacity(prefs.borderOpacity + 0.04f) },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StepperSettingCard(
                        title = "Focus Scale",
                        valueText = "${String.format("%.2f", prefs.focusScale)}x",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setFocusScale(prefs.focusScale - 0.01f) },
                        onIncrease = { viewModel.setFocusScale(prefs.focusScale + 0.01f) },
                    )
                    StepperSettingCard(
                        title = "Anim Duration",
                        valueText = "${prefs.animationDurationMs} ms",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setAnimationDurationMs(prefs.animationDurationMs - 20) },
                        onIncrease = { viewModel.setAnimationDurationMs(prefs.animationDurationMs + 20) },
                    )
                    StepperSettingCard(
                        title = "Focus Glow",
                        valueText = "${(prefs.focusGlowIntensity * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setFocusGlowIntensity(prefs.focusGlowIntensity - 0.1f) },
                        onIncrease = { viewModel.setFocusGlowIntensity(prefs.focusGlowIntensity + 0.1f) },
                    )
                    StepperSettingCard(
                        title = "Wallpaper Fade",
                        valueText = "${prefs.wallpaperTransitionMs} ms",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setWallpaperTransitionMs(prefs.wallpaperTransitionMs - 50) },
                        onIncrease = { viewModel.setWallpaperTransitionMs(prefs.wallpaperTransitionMs + 50) },
                    )
                }
            }
        }

        // Focus Color Swatches
        item {
            SectionLabel("Focus Border Color")
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    ColorChip(
                        label = "Theme Default",
                        color = activeTheme.focusBorderColor,
                        selected = prefs.focusColorOverride == null,
                        themePreset = activeTheme,
                        onClick = { viewModel.setFocusColorOverride(null) },
                    )
                }
                items(colorSwatches, key = { it.first }) { (hex, name) ->
                    ColorChip(
                        label = name,
                        color = Color(hex),
                        selected = prefs.focusColorOverride == hex,
                        themePreset = activeTheme,
                        onClick = { viewModel.setFocusColorOverride(hex) },
                    )
                }
            }
        }

        // Layout & System Toggles
        item {
            SectionLabel("Grid, Sidebar & System")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StepperSettingCard(
                        title = "Grid Columns",
                        valueText = "${prefs.gridColumns} cols",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setGridColumns(prefs.gridColumns - 1) },
                        onIncrease = { viewModel.setGridColumns(prefs.gridColumns + 1) },
                    )
                    StepperSettingCard(
                        title = "Corner Radius",
                        valueText = "${prefs.cornerRadiusDp} dp",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setCornerRadiusDp(prefs.cornerRadiusDp - 2) },
                        onIncrease = { viewModel.setCornerRadiusDp(prefs.cornerRadiusDp + 2) },
                    )
                    ToggleSettingCard(
                        title = "App Card Style: ${prefs.appCardStyle.label}",
                        subtitle = if (prefs.appCardStyle == AppCardStyle.ORIGINAL_BANNERS) "Native wide TV banners" else "Frosted glass logos",
                        checked = prefs.appCardStyle == AppCardStyle.ORIGINAL_BANNERS,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val next = if (prefs.appCardStyle == AppCardStyle.ORIGINAL_BANNERS) {
                                AppCardStyle.GLASS_CARDS
                            } else {
                                AppCardStyle.ORIGINAL_BANNERS
                            }
                            viewModel.setAppCardStyle(next)
                        },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ToggleSettingCard(
                        title = "Keep Sidebar Collapsed",
                        subtitle = if (prefs.keepSidebarCollapsed) "Icons only (no auto-expand)" else "Expands on focus",
                        checked = prefs.keepSidebarCollapsed,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setKeepSidebarCollapsed(!prefs.keepSidebarCollapsed) },
                    )
                    ActionButtonCard(
                        title = "Set HaloDeck as Default Home",
                        subtitle = "Open Android Home settings",
                        icon = Icons.Rounded.Home,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.openHomeLauncherSettings() },
                    )
                }
            }
        }

        // Date & Time Settings
        item {
            SectionLabel("Date, Time & SNTP Synchronization")
            Spacer(modifier = Modifier.height(10.dp))
            val sync = uiState.timeSyncStatus
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = sync.statusMessage,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Last sync: ${sync.lastSyncLabel} • System Auto-Time: ${if (sync.systemAutoTimeEnabled) "ON" else "OFF"}",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SimpleChip(
                            label = "Sync Now",
                            selected = true,
                            themePreset = activeTheme,
                            onClick = { viewModel.syncTimeNow() },
                        )
                        SimpleChip(
                            label = "System Date & Time",
                            selected = false,
                            themePreset = activeTheme,
                            onClick = { viewModel.openSystemDateSettings() },
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ToggleSettingCard(
                        title = "Automatic Network Time",
                        subtitle = if (prefs.autoTimeSync) "SNTP offset correction active" else "Using raw device clock",
                        checked = prefs.autoTimeSync,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setAutoTimeSync(!prefs.autoTimeSync) },
                    )
                    ToggleSettingCard(
                        title = "Automatic Time Zone",
                        subtitle = if (prefs.autoTimeZone) "Follows Android system zone" else "Manual: ${prefs.manualTimeZoneId}",
                        checked = prefs.autoTimeZone,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setAutoTimeZone(!prefs.autoTimeZone) },
                    )
                    ToggleSettingCard(
                        title = "24-Hour Clock",
                        subtitle = if (prefs.use24HourClock) "21:30 format" else "9:30 PM format",
                        checked = prefs.use24HourClock,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setUse24HourClock(!prefs.use24HourClock) },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ToggleSettingCard(
                        title = "Show Clock",
                        subtitle = if (prefs.showClock) "Visible in status bar" else "Hidden",
                        checked = prefs.showClock,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setShowClock(!prefs.showClock) },
                    )
                    ToggleSettingCard(
                        title = "Show Seconds",
                        subtitle = if (prefs.showSeconds) "12:30:45" else "12:30",
                        checked = prefs.showSeconds,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setShowSeconds(!prefs.showSeconds) },
                    )
                }

                SectionLabel("Date Format")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(DateFormatOption.entries, key = { it.name }) { opt ->
                        SimpleChip(
                            label = opt.label,
                            selected = prefs.dateFormatOption == opt,
                            themePreset = activeTheme,
                            onClick = { viewModel.setDateFormatOption(opt) },
                        )
                    }
                }

                if (!prefs.autoTimeZone) {
                    SectionLabel("Manual Time Zone")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(SupportedTimeZones.all, key = { it.first }) { (zoneId, zoneLabel) ->
                            SimpleChip(
                                label = zoneLabel,
                                selected = prefs.manualTimeZoneId == zoneId,
                                themePreset = activeTheme,
                                onClick = { viewModel.setManualTimeZoneId(zoneId) },
                            )
                        }
                    }
                }
            }
        }

        // Halo Ambient Display Mode
        item {
            SectionLabel("Halo Ambient Display Mode")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AmbientPreset.entries, key = { it.name }) { preset ->
                        SimpleChip(
                            label = preset.label,
                            selected = prefs.ambientPreset == preset,
                            themePreset = activeTheme,
                            onClick = { viewModel.setAmbientPreset(preset) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 1, 3, 5, 10, 15, 30).forEach { mins ->
                        SimpleChip(
                            label = if (mins == 0) "Auto: Off" else "${mins}m",
                            selected = prefs.ambientTimeoutMinutes == mins,
                            themePreset = activeTheme,
                            onClick = { viewModel.setAmbientTimeoutMinutes(mins) },
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ToggleSettingCard(
                        title = "OLED Pixel Shift",
                        subtitle = if (prefs.ambientPixelShift) "Periodic subtle shift ON" else "Static position",
                        checked = prefs.ambientPixelShift,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setAmbientPixelShift(!prefs.ambientPixelShift) },
                    )
                    StepperSettingCard(
                        title = "Slideshow Interval",
                        valueText = "${prefs.ambientSlideshowSec}s",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setAmbientSlideshowSec(prefs.ambientSlideshowSec - 3) },
                        onIncrease = { viewModel.setAmbientSlideshowSec(prefs.ambientSlideshowSec + 3) },
                    )
                    ActionButtonCard(
                        title = "Launch Ambient Now",
                        subtitle = "Preview ${prefs.ambientPreset.label}",
                        icon = Icons.Rounded.Image,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.openAmbientMode() },
                    )
                }
            }
        }

        // Startup Animation & Device Health
        item {
            SectionLabel("Startup Animation & System Diagnostics")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(StartupAnimationPreset.entries, key = { it.name }) { preset ->
                        SimpleChip(
                            label = preset.label,
                            selected = prefs.startupAnimationPreset == preset,
                            themePreset = activeTheme,
                            onClick = { viewModel.setStartupAnimationPreset(preset) },
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionButtonCard(
                        title = "Open Halo Device Health",
                        subtitle = "Inspect RAM, storage, uptime & network stats",
                        icon = Icons.Rounded.Schedule,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.openDeviceHealth() },
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WallpaperThumbnailCard(
    asset: WallpaperAsset,
    selected: Boolean,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(14.dp)),
            colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) themePreset.accentColor else Color.White.copy(alpha = 0.22f)),
                    shape = RoundedCornerShape(14.dp),
                ),
                focusedBorder = Border(BorderStroke(2.5.dp, themePreset.focusBorderColor), shape = RoundedCornerShape(14.dp)),
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        ) {
            Box(
                modifier = Modifier
                    .width(196.dp)
                    .aspectRatio(16f / 9f),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(asset.fullResId)
                        .size(320, 180)
                        .crossfade(true)
                        .build(),
                    contentDescription = asset.info.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(themePreset.accentColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Check, "Selected", tint = themePreset.onAccentColor, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = asset.info.name, color = themePreset.textColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SimpleChip(
    label: String,
    selected: Boolean,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) themePreset.selectedFillColor else themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = themePreset.textColor,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(if (selected) 2.dp else 1.5.dp, if (selected) themePreset.textColor else themePreset.cardBorderColor), shape = RoundedCornerShape(50)),
            focusedBorder = Border(BorderStroke(2.dp, themePreset.accentColor), shape = RoundedCornerShape(50)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selected) {
                Icon(Icons.Rounded.Check, null, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = com.auratv.launcher.ui.theme.LocalHaloTheme.current.textColor,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
    )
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
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(14.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) preset.accentColor else Color.White.copy(alpha = 0.18f)),
                shape = RoundedCornerShape(14.dp),
            ),
            focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(14.dp)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
    ) {
        Box(
            modifier = Modifier
                .width(156.dp)
                .height(84.dp)
                .background(Brush.linearGradient(preset.gradientColors))
                .padding(12.dp),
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
                    Icon(Icons.Rounded.Check, "Selected", tint = preset.onAccentColor, modifier = Modifier.size(12.dp))
                }
            }
            Text(
                text = preset.name,
                color = preset.textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ColorChip(
    label: String,
    color: Color,
    selected: Boolean,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) themePreset.accentColor else themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = if (selected) themePreset.onAccentColor else themePreset.textColor,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.5.dp, if (selected) color else themePreset.cardBorderColor), shape = RoundedCornerShape(50)),
            focusedBorder = Border(BorderStroke(4.dp, themePreset.textColor), shape = RoundedCornerShape(50)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ActionButtonCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    themePreset: ThemePreset,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(14.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = themePreset.textColor,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.5.dp, themePreset.cardBorderColor), shape = RoundedCornerShape(14.dp)),
            focusedBorder = Border(BorderStroke(4.dp, themePreset.textColor), shape = RoundedCornerShape(14.dp)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Column {
                Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, fontSize = 11.sp)
            }
        }
    }
}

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
            .clip(RoundedCornerShape(14.dp))
            .background(themePreset.cardFillColor)
            .border(1.5.dp, themePreset.cardBorderColor, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(text = title, color = themePreset.textColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(text = valueText, color = themePreset.accentColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepButton(icon = Icons.Rounded.Remove, themePreset = themePreset, onClick = onDecrease)
            StepButton(icon = Icons.Rounded.Add, themePreset = themePreset, onClick = onIncrease)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StepButton(
    icon: ImageVector,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = themePreset.textColor,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(border = BorderStroke(4.dp, themePreset.textColor), shape = CircleShape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
    ) {
        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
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
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(14.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (checked) themePreset.selectedFillColor else themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = themePreset.textColor,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(if (checked) 2.dp else 1.5.dp, if (checked) themePreset.textColor else themePreset.cardBorderColor),
                shape = RoundedCornerShape(16.dp),
            ),
            focusedBorder = Border(border = BorderStroke(2.dp, themePreset.accentColor), shape = RoundedCornerShape(16.dp)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = subtitle, fontSize = 14.sp)
            }
            if (checked) {
                Icon(Icons.Rounded.Check, "Selected", modifier = Modifier.size(18.dp))
            }
        }
    }
}
