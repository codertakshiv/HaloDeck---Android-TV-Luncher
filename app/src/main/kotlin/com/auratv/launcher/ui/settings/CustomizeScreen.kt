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
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.auratv.launcher.data.AppCardStyle
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.ThemePresets
import com.auratv.launcher.data.WallpaperMode
import com.auratv.launcher.ui.LauncherUiState
import com.auratv.launcher.ui.LauncherViewModel
import kotlin.math.roundToInt

private val colorSwatches = listOf(
    0xFF38BDF8L to "Cyan",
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
                text = "Appearance & System Customization",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
            )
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

        // Accent & Focus Colors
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

        // Wallpapers & Home Launcher
        item {
            SectionLabel("Wallpaper & System")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ActionButtonCard(
                    title = "Static Wallpaper",
                    subtitle = if (prefs.wallpaperMode == WallpaperMode.IMAGE) "Image active" else "Choose image",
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
                if (prefs.wallpaperMode != WallpaperMode.PRESET) {
                    ActionButtonCard(
                        title = "Reset Wallpaper",
                        subtitle = "Use built-in theme",
                        icon = Icons.Rounded.Close,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setWallpaperPresetMode() },
                    )
                }
                ActionButtonCard(
                    title = "Set HaloDeck as Default Home",
                    subtitle = "Open Home App settings",
                    icon = Icons.Rounded.Home,
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.openHomeLauncherSettings() },
                )
            }
        }

        // Wallpaper Tuning
        item {
            SectionLabel("Wallpaper & Glass Tuning")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StepperSettingCard(
                        title = "Background Blur",
                        valueText = "${(prefs.blurAmount * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setBlurAmount(prefs.blurAmount - 0.1f) },
                        onIncrease = { viewModel.setBlurAmount(prefs.blurAmount + 0.1f) },
                    )
                    StepperSettingCard(
                        title = "Wallpaper Dimming",
                        valueText = "${(prefs.dimAmount * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setDimAmount(prefs.dimAmount - 0.05f) },
                        onIncrease = { viewModel.setDimAmount(prefs.dimAmount + 0.05f) },
                    )
                    StepperSettingCard(
                        title = "Brightness",
                        valueText = "${(prefs.wallpaperBrightness * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setWallpaperBrightness(prefs.wallpaperBrightness - 0.1f) },
                        onIncrease = { viewModel.setWallpaperBrightness(prefs.wallpaperBrightness + 0.1f) },
                    )
                    StepperSettingCard(
                        title = "Saturation",
                        valueText = "${(prefs.wallpaperSaturation * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setWallpaperSaturation(prefs.wallpaperSaturation - 0.1f) },
                        onIncrease = { viewModel.setWallpaperSaturation(prefs.wallpaperSaturation + 0.1f) },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StepperSettingCard(
                        title = "Panel Opacity",
                        valueText = "${(prefs.panelTransparency * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setPanelTransparency(prefs.panelTransparency - 0.04f) },
                        onIncrease = { viewModel.setPanelTransparency(prefs.panelTransparency + 0.04f) },
                    )
                    StepperSettingCard(
                        title = "Card Opacity",
                        valueText = "${(prefs.cardTransparency * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setCardTransparency(prefs.cardTransparency - 0.04f) },
                        onIncrease = { viewModel.setCardTransparency(prefs.cardTransparency + 0.04f) },
                    )
                    StepperSettingCard(
                        title = "Widget Opacity",
                        valueText = "${(prefs.widgetTransparency * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setWidgetTransparency(prefs.widgetTransparency - 0.04f) },
                        onIncrease = { viewModel.setWidgetTransparency(prefs.widgetTransparency + 0.04f) },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StepperSettingCard(
                        title = "Border Opacity",
                        valueText = "${(prefs.borderOpacity * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setBorderOpacity(prefs.borderOpacity - 0.05f) },
                        onIncrease = { viewModel.setBorderOpacity(prefs.borderOpacity + 0.05f) },
                    )
                    StepperSettingCard(
                        title = "Border Thickness",
                        valueText = "${prefs.borderThicknessDp} dp",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setBorderThicknessDp(prefs.borderThicknessDp - 0.25f) },
                        onIncrease = { viewModel.setBorderThicknessDp(prefs.borderThicknessDp + 0.25f) },
                    )
                    StepperSettingCard(
                        title = "Inner Highlights",
                        valueText = "${(prefs.innerHighlightIntensity * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setInnerHighlightIntensity(prefs.innerHighlightIntensity - 0.05f) },
                        onIncrease = { viewModel.setInnerHighlightIntensity(prefs.innerHighlightIntensity + 0.05f) },
                    )
                    StepperSettingCard(
                        title = "Focus Glow",
                        valueText = "${(prefs.focusGlowIntensity * 100).roundToInt()}%",
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onDecrease = { viewModel.setFocusGlowIntensity(prefs.focusGlowIntensity - 0.1f) },
                        onIncrease = { viewModel.setFocusGlowIntensity(prefs.focusGlowIntensity + 0.1f) },
                    )
                }
            }
        }

        // Grid & Typography
        item {
            SectionLabel("Grid & Typography")
            Spacer(modifier = Modifier.height(10.dp))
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
                    title = "Grid Spacing",
                    valueText = "${prefs.gridSpacingDp} dp",
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onDecrease = { viewModel.setGridSpacingDp(prefs.gridSpacingDp - 2) },
                    onIncrease = { viewModel.setGridSpacingDp(prefs.gridSpacingDp + 2) },
                )
                StepperSettingCard(
                    title = "Corner Radius",
                    valueText = "${prefs.cornerRadiusDp} dp",
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onDecrease = { viewModel.setCornerRadiusDp(prefs.cornerRadiusDp - 2) },
                    onIncrease = { viewModel.setCornerRadiusDp(prefs.cornerRadiusDp + 2) },
                )
                StepperSettingCard(
                    title = "Font Size",
                    valueText = "${(prefs.fontScale * 100).roundToInt()}%",
                    themePreset = activeTheme,
                    modifier = Modifier.weight(1f),
                    onDecrease = { viewModel.setFontScale(prefs.fontScale - 0.05f) },
                    onIncrease = { viewModel.setFontScale(prefs.fontScale + 0.05f) },
                )
            }
        }

        // Toggles & Performance Mode
        item {
            SectionLabel("Behavior & Performance")
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ToggleSettingCard(
                        title = "Performance Mode",
                        subtitle = if (prefs.performanceMode) "ON — Blur & video disabled" else "OFF — Full glass effects",
                        checked = prefs.performanceMode,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setPerformanceMode(!prefs.performanceMode) },
                    )
                    ToggleSettingCard(
                        title = "Hide Sidebar",
                        subtitle = if (prefs.hideSidebar) "Collapsed for minimal UI" else "Floating sidebar visible",
                        checked = prefs.hideSidebar,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setHideSidebar(!prefs.hideSidebar) },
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
                        title = "App Card Style: ${prefs.appCardStyle.label}",
                        subtitle = if (prefs.appCardStyle == AppCardStyle.GLASS_CARDS) "Frosted glass behind logos" else "Native wide TV banners",
                        checked = prefs.appCardStyle == AppCardStyle.GLASS_CARDS,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val next = if (prefs.appCardStyle == AppCardStyle.GLASS_CARDS) {
                                AppCardStyle.ORIGINAL_BANNERS
                            } else {
                                AppCardStyle.GLASS_CARDS
                            }
                            viewModel.setAppCardStyle(next)
                        },
                    )
                    ToggleSettingCard(
                        title = "Show App Labels",
                        subtitle = if (prefs.showAppLabels) "Names shown below cards" else "Icons/banners only",
                        checked = prefs.showAppLabels,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setShowAppLabels(!prefs.showAppLabels) },
                    )
                    ToggleSettingCard(
                        title = "Ocean Reef Wallpaper",
                        subtitle = if (prefs.wallpaperMode == WallpaperMode.OCEAN_REEF) "Scenic Ocean Reef active" else "Tap to use Ocean Reef",
                        checked = prefs.wallpaperMode == WallpaperMode.OCEAN_REEF,
                        themePreset = activeTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setWallpaperMode(WallpaperMode.OCEAN_REEF) },
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.88f),
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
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
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color.Transparent),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) preset.accentColor else Color.White.copy(alpha = 0.18f)),
                shape = RoundedCornerShape(16.dp),
            ),
            focusedBorder = Border(BorderStroke(2.5.dp, Color.White), shape = RoundedCornerShape(16.dp)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
    ) {
        Box(
            modifier = Modifier
                .width(164.dp)
                .height(92.dp)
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
                    Icon(Icons.Rounded.Check, "Selected", tint = Color(0xFF06101A), modifier = Modifier.size(12.dp))
                }
            }
            Text(
                text = preset.name,
                color = if (preset.isLight) Color(0xFF0F172A) else Color.White,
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
            containerColor = if (selected) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
            focusedContainerColor = themePreset.accentColor,
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (selected) color else Color.White.copy(alpha = 0.14f)), shape = RoundedCornerShape(50)),
            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(50)),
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
            containerColor = Color.White.copy(alpha = 0.08f),
            focusedContainerColor = themePreset.accentColor,
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), shape = RoundedCornerShape(14.dp)),
            focusedBorder = Border(BorderStroke(2.dp, themePreset.focusBorderColor), shape = RoundedCornerShape(14.dp)),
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
            .background(Color.White.copy(alpha = 0.08f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
            containerColor = Color.White.copy(alpha = 0.12f),
            focusedContainerColor = themePreset.accentColor,
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(border = BorderStroke(2.dp, themePreset.focusBorderColor), shape = CircleShape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.10f),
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
            containerColor = if (checked) themePreset.accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
            focusedContainerColor = themePreset.accentColor,
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, if (checked) themePreset.accentColor.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(14.dp),
            ),
            focusedBorder = Border(border = BorderStroke(2.dp, themePreset.focusBorderColor), shape = RoundedCornerShape(14.dp)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = subtitle, fontSize = 11.sp)
        }
    }
}
