package com.auratv.launcher.data

import android.app.ActivityManager
import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppInfo(
    val packageName: String,
    val label: String,
    val isTvApp: Boolean,
    val isSystemApp: Boolean,
    val banner: Drawable?,
    val icon: Drawable?,
)

@Immutable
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

@Immutable
data class TvChannelRow(
    val channelId: Long,
    val title: String,
    val packageName: String,
    val programs: List<TvProgramItem>,
)

@Immutable
data class ThemePreset(
    val id: String,
    val name: String,
    val backgroundColor: Color,
    val circle1Color: Color,
    val circle2Color: Color,
    val textColor: Color,
    val textMutedColor: Color,
    val accentColor: Color,
    val onAccentColor: Color,
    val selectedFillColor: Color,
    val cardFillColor: Color,
    val surfaceRaisedColor: Color,
    val cardBorderColor: Color,
    val cornerRadiusDp: Int,
    val panelRadiusDp: Int,
    val fontResId: Int,
    val gradientColors: List<Color>,
    val cardSurfaceColor: Color,
    val panelSurfaceColor: Color,
    val focusBorderColor: Color,
    val isLight: Boolean = false,
    val isDynamic: Boolean = false,
)

enum class NetworkType {
    NONE,
    WIFI,
    ETHERNET,
    CELLULAR,
}

enum class DashboardWidgetType(val displayName: String, val defaultWeight: Float) {
    MUSIC("Now Playing", 0.23f),
    WEATHER("Current Weather", 0.47f),
    FORECAST("5-Day Forecast", 0.30f),
    CLOCK("Digital Clock", 0.25f),
    SYSTEM_INFO("System Info", 0.25f),
    DEVICE_HEALTH("Device Health", 0.25f),
    NETWORK("Network Status", 0.25f),
    STORAGE("Storage Info", 0.25f),
}

enum class WidgetSize(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.8f),
    STANDARD("Standard", 1.0f),
    WIDE("Wide", 1.25f),
}

@Immutable
data class WidgetConfig(
    val type: DashboardWidgetType,
    val enabled: Boolean = true,
    val size: WidgetSize = WidgetSize.STANDARD,
)

@Immutable
data class MediaPlaybackState(
    val isPlaying: Boolean = false,
    val title: String = "No media playing",
    val artist: String = "Play music or video on TV",
    val album: String = "",
    val artwork: ImageBitmap? = null,
    val hasActiveSession: Boolean = false,
    val hasPermission: Boolean = false,
)

@Immutable
data class ForecastDay(
    val temp: String,
    val dateLabel: String,
    val weatherCode: Int = 0,
)

@Immutable
data class WeatherInfo(
    val locationName: String = "New Delhi",
    val temp: String = "--°C",
    val feelsLike: String = "--°C",
    val condition: String = "Loading",
    val weatherCode: Int = 0,
    val sunrise: String = "--:--",
    val sunset: String = "--:--",
    val humidity: String = "--%",
    val windSpeed: String = "-- km/h",
    val pressure: String = "-- hPa",
    val uvIndex: String = "--",
    val forecast: List<ForecastDay> = emptyList(),
    val isCached: Boolean = false,
    val lastUpdatedText: String = "",
)

@Immutable
data class SystemStatus(
    val networkType: NetworkType = NetworkType.NONE,
    val networkLabel: String = "Offline",
    val bluetoothEnabled: Boolean = false,
    val timeText: String = "",
    val dayOfWeek: String = "",
    val dateText: String = "",
    val greetingText: String = "Welcome",
    val freeStorageGb: String = "--",
    val totalStorageGb: String = "--",
    val ramSummary: String = "--",
)

enum class WallpaperMode {
    PRESET,
    BUILT_IN,
    IMAGE,
    VIDEO,
}

enum class WallpaperCategory(val label: String) {
    DARK("Dark"),
    BRIGHT("Bright"),
}

@Immutable
data class BuiltInWallpaper(
    val id: String,
    val name: String,
    val category: WallpaperCategory,
    val isBright: Boolean,
)

enum class AutoWallpaperMode(val label: String) {
    OFF("Manual"),
    BY_THEME("Match Theme"),
    DAY_NIGHT("Day / Night Schedule"),
}

enum class ControlCenterTileType(val title: String, val isSystemShortcut: Boolean) {
    WIFI("Wi-Fi", true),
    BLUETOOTH("Bluetooth", true),
    VOLUME("Media Volume", false),
    MEDIA_PLAYBACK("Now Playing", false),
    NIGHT_MODE("Night Mode", false),
    THEME("Theme Preset", false),
    WALLPAPER("Wallpaper", false),
    ANIMATION_QUALITY("Nav Speed", false),
    PERFORMANCE_MODE("Perf Mode", false),
    SLEEP_TIMER("Sleep Timer", false),
    SPEED_TEST("Speed Test", false),
    AMBIENT_MODE("Ambient Mode", false),
    DEVICE_HEALTH("Device Health", false),
    HALO_CONNECT("Halo Connect", false),
    DISPLAY("Display", true),
    SOUND("Sound", true),
    SYSTEM_SETTINGS("All Settings", true),
}

@Immutable
data class ControlCenterTileConfig(
    val type: ControlCenterTileType,
    val enabled: Boolean = true,
)

fun defaultControlCenterTiles(): List<ControlCenterTileConfig> =
    ControlCenterTileType.entries.map { ControlCenterTileConfig(it, enabled = true) }

enum class AmbientPreset(val label: String) {
    MINIMAL_DIGITAL("Minimal Digital"),
    ANALOG_CLOCK("Analog Clock"),
    CLOCK_WEATHER("Clock & Weather"),
    WALLPAPER_SLIDESHOW("Wallpaper Slideshow"),
    OLED_BLACK("OLED Black Clock"),
    PHOTO_SLIDESHOW("Photo Slideshow"),
    FIREPLACE("Fireplace Scene"),
    AQUARIUM("Aquarium Scene"),
    NOW_PLAYING("Now Playing"),
}

enum class StartupAnimationPreset(val label: String, val durationMs: Int) {
    CLASSIC_HALO("Classic Halo", 850),
    LIQUID_REVEAL("Liquid Reveal", 900),
    CRYSTAL_PULSE("Crystal Pulse", 850),
    MINIMAL_FADE("Minimal Fade", 450),
    DISABLED("Disabled", 0),
}

enum class DateFormatOption(val label: String, val pattern: String) {
    FULL_DAY_MONTH_YEAR("9 October 2026", "d MMMM yyyy"),
    SHORT_MONTH_DAY("Fri, Oct 9", "EEE, MMM d"),
    NUMERIC_DMY("09/10/2026", "dd/MM/yyyy"),
    NUMERIC_MDY("10/09/2026", "MM/dd/yyyy"),
}

enum class NavigationPerformanceMode(
    val label: String,
    val focusDurationMs: Int,
    val focusScale: Float,
    val pageTransitionMs: Int,
    val sidebarTransitionMs: Int,
) {
    INSTANT("Instant", 0, 1.0f, 0, 0),
    SMOOTH("Smooth", 110, 1.025f, 140, 150),
    CINEMATIC("Cinematic", 170, 1.04f, 180, 170),
}

enum class LiquidGlassQuality(
    val label: String,
    val useShader: Boolean,
    val refraction: Float,
    val reflection: Float,
    val specular: Float,
) {
    LITE("Lite", false, 0.0f, 0.25f, 0.20f),
    BALANCED("Balanced", true, 0.45f, 0.55f, 0.50f),
    ULTRA("Ultra", true, 0.85f, 0.85f, 0.80f),
}

enum class PerformancePreset(
    val label: String,
    val description: String,
    val animDurationMs: Int,
    val focusScale: Float,
    val focusGlow: Float,
    val blurEnabled: Boolean,
) {
    AUTO("Auto", "Adapts to device RAM & API level", 140, 1.03f, 0.25f, true),
    LITE("Lite", "Low-end TVs: no blur, fast static glass", 80, 1.02f, 0.0f, false),
    BALANCED("Balanced", "Recommended everyday smoothness", 140, 1.03f, 0.25f, true),
    ULTRA("Ultra", "Full effects & AGSL shaders on API 33+", 190, 1.04f, 0.65f, true);

    companion object {
        fun resolveEffective(preset: PerformancePreset, context: Context): PerformancePreset {
            if (preset != AUTO) return preset
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            val isLowRam = am?.isLowRamDevice == true
            val totalMb = if (am != null) {
                am.getMemoryInfo(memInfo)
                memInfo.totalMem / (1024L * 1024L)
            } else {
                2048L
            }
            return resolveEffective(isLowRam, totalMb, Build.VERSION.SDK_INT)
        }

        fun resolveEffective(isLowRam: Boolean, totalMemMb: Long, sdkInt: Int): PerformancePreset {
            return when {
                isLowRam || totalMemMb <= 2048L || sdkInt < Build.VERSION_CODES.O -> LITE
                totalMemMb >= 4096L && sdkInt >= Build.VERSION_CODES.TIRAMISU -> ULTRA
                else -> BALANCED
            }
        }
    }
}

enum class AppCardStyle(val label: String) {
    GLASS_CARDS("Glass Cards"),
    ORIGINAL_BANNERS("Original Banners"),
}

@Immutable
data class GlassStyle(
    val glassOpacity: Float = 0.16f,
    val glassBlurDp: Float = 26f,
    val glassTint: Color = Color(0xFFFFFFFF),
    val borderOpacity: Float = 0.32f,
    val borderThicknessDp: Float = 1.25f,
    val cornerRadiusDp: Int = 22,
    val innerHighlightIntensity: Float = 0.22f,
    val shadowIntensity: Float = 0.35f,
    val focusGlowIntensity: Float = 0.85f,
    val navFocusColor: Color = Color(0xFF22D3EE),
    val cardFocusColor: Color = Color(0xFFFACC15),
    val animationDurationMs: Int = 180,
)

@Immutable
data class LauncherPreferences(
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val recentPackages: List<String> = emptyList(),
    val themePresetId: String = "frosted_light",
    val wallpaperMode: WallpaperMode = WallpaperMode.PRESET,
    val selectedBuiltInWallpaperId: String = "ocean_reef",
    val darkThemeWallpaperId: String = "midnight_lake",
    val brightThemeWallpaperId: String = "ocean_reef",
    val autoWallpaperMode: AutoWallpaperMode = AutoWallpaperMode.OFF,
    val navigationPerformanceMode: NavigationPerformanceMode = NavigationPerformanceMode.SMOOTH,
    val performancePreset: PerformancePreset = PerformancePreset.AUTO,
    val appCardStyle: AppCardStyle = AppCardStyle.ORIGINAL_BANNERS,
    val customWallpaperUri: String? = null,
    val customVideoUri: String? = null,
    val blurAmount: Float = 0.0f,
    val dimAmount: Float = 0.15f,
    val wallpaperBrightness: Float = 1.0f,
    val wallpaperSaturation: Float = 1.0f,
    val panelTransparency: Float = 0.11f,
    val cardTransparency: Float = 0.12f,
    val widgetTransparency: Float = 0.12f,
    val glassTintHex: Long = 0xFFFFFFFFL,
    val borderOpacity: Float = 0.14f,
    val borderThicknessDp: Float = 1.0f,
    val innerHighlightIntensity: Float = 0.0f,
    val shadowIntensity: Float = 0.0f,
    val focusGlowIntensity: Float = 0.0f,
    val focusScale: Float = 1.025f,
    val animationDurationMs: Int = 110,
    val wallpaperTransitionMs: Int = 300,
    val liquidGlassQuality: LiquidGlassQuality = LiquidGlassQuality.LITE,
    val liquidRefraction: Float = 0.45f,
    val liquidEdgeCurvature: Float = 0.50f,
    val liquidReflection: Float = 0.55f,
    val liquidSpecular: Float = 0.50f,
    val cornerRadiusDp: Int = 33,
    val gridColumns: Int = 5,
    val gridSpacingDp: Int = 16,
    val showAppLabels: Boolean = true,
    val preferTvBanners: Boolean = true,
    val fontScale: Float = 1.0f,
    val animationSpeed: Float = 1.0f,
    val accentColorOverride: Long? = null,
    val focusColorOverride: Long? = null,
    val use24HourClock: Boolean = false,
    val autoTimeSync: Boolean = true,
    val autoTimeZone: Boolean = true,
    val manualTimeZoneId: String = "Asia/Kolkata",
    val showClock: Boolean = true,
    val showSeconds: Boolean = false,
    val dateFormatOption: DateFormatOption = DateFormatOption.FULL_DAY_MONTH_YEAR,
    val searchHistoryEnabled: Boolean = true,
    val recentSearches: List<String> = emptyList(),
    val nightModeEnabled: Boolean = false,
    val controlCenterTiles: List<ControlCenterTileConfig> = defaultControlCenterTiles(),
    val ambientPreset: AmbientPreset = AmbientPreset.CLOCK_WEATHER,
    val ambientTimeoutMinutes: Int = 0, // 0 = Off, else 1,3,5,10,15,30
    val ambientPixelShift: Boolean = true,
    val ambientDimming: Float = 0.25f,
    val ambientSlideshowSec: Int = 12,
    val ambientClockScale: Float = 1.0f,
    val startupAnimationPreset: StartupAnimationPreset = StartupAnimationPreset.CLASSIC_HALO,
    val haloConnectEnabled: Boolean = false,
    val showWidgets: Boolean = true,
    val hideSidebar: Boolean = false,
    val keepSidebarCollapsed: Boolean = false,
    val performanceMode: Boolean = false,
    val showWatchNext: Boolean = true,
    val showDemoChannels: Boolean = false,
    val weatherLocationName: String = "New Delhi",
    val weatherLat: Double = 28.6139,
    val weatherLon: Double = 77.2090,
    val widgetConfigs: List<WidgetConfig> = defaultWidgetConfigs(),
)

fun defaultWidgetConfigs(): List<WidgetConfig> = listOf(
    WidgetConfig(DashboardWidgetType.MUSIC, enabled = true, size = WidgetSize.STANDARD),
    WidgetConfig(DashboardWidgetType.WEATHER, enabled = true, size = WidgetSize.STANDARD),
    WidgetConfig(DashboardWidgetType.FORECAST, enabled = true, size = WidgetSize.STANDARD),
    WidgetConfig(DashboardWidgetType.CLOCK, enabled = false, size = WidgetSize.STANDARD),
    WidgetConfig(DashboardWidgetType.SYSTEM_INFO, enabled = false, size = WidgetSize.STANDARD),
    WidgetConfig(DashboardWidgetType.NETWORK, enabled = false, size = WidgetSize.STANDARD),
    WidgetConfig(DashboardWidgetType.STORAGE, enabled = false, size = WidgetSize.STANDARD),
)
