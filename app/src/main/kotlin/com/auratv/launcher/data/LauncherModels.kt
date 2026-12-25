package com.auratv.launcher.data

import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.Color

data class AppInfo(
    val packageName: String,
    val label: String,
    val isTvApp: Boolean,
    val isSystemApp: Boolean,
    val banner: Drawable?,
    val icon: Drawable?,
)

data class TvProgramItem(
    val id: Long,
    val title: String,
    val subtitle: String?,
    val posterUri: String?,
    val appPackageName: String,
    val intentUri: String?,
    val channelName: String,
    val progressPercent: Float = 0f,
    val isWatchNext: Boolean = false,
)

data class TvChannelRow(
    val channelId: Long,
    val title: String,
    val packageName: String,
    val programs: List<TvProgramItem>,
)

data class ThemePreset(
    val id: String,
    val name: String,
    val gradientColors: List<Color>,
    val accentColor: Color,
    val cardSurfaceColor: Color,
    val focusBorderColor: Color,
)

enum class NetworkType {
    NONE,
    WIFI,
    ETHERNET,
    CELLULAR,
}

data class SystemStatus(
    val networkType: NetworkType = NetworkType.NONE,
    val networkLabel: String = "Offline",
    val bluetoothEnabled: Boolean = false,
    val timeText: String = "",
    val dateText: String = "",
    val greetingText: String = "Welcome",
    val weatherTemp: String = "22°C",
    val weatherCondition: String = "Clear",
)

data class LauncherPreferences(
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val themePresetId: String = "midnight_aurora",
    val customWallpaperUri: String? = null,
    val blurAmount: Float = 0.35f,
    val dimAmount: Float = 0.40f,
    val use24HourClock: Boolean = false,
    val showWatchNext: Boolean = true,
    val showDemoChannels: Boolean = true,
)
