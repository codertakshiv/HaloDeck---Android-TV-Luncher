package com.auratv.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "halodeck_prefs")

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages_ordered")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val RECENT_PACKAGES = stringPreferencesKey("recent_packages")
        val THEME_PRESET_ID = stringPreferencesKey("theme_preset_id")
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val BUILT_IN_WALLPAPER_ID = stringPreferencesKey("built_in_wallpaper_id")
        val DARK_THEME_WALLPAPER_ID = stringPreferencesKey("dark_theme_wallpaper_id")
        val BRIGHT_THEME_WALLPAPER_ID = stringPreferencesKey("bright_theme_wallpaper_id")
        val AUTO_WALLPAPER_MODE = stringPreferencesKey("auto_wallpaper_mode")
        val NAVIGATION_PERF_MODE = stringPreferencesKey("navigation_perf_mode")
        val PERFORMANCE_PRESET = stringPreferencesKey("performance_preset")
        val APP_CARD_STYLE = stringPreferencesKey("app_card_style")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val CUSTOM_VIDEO_URI = stringPreferencesKey("custom_video_uri")
        val BLUR_AMOUNT = floatPreferencesKey("blur_amount")
        val DIM_AMOUNT = floatPreferencesKey("dim_amount")
        val WALLPAPER_BRIGHTNESS = floatPreferencesKey("wallpaper_brightness")
        val WALLPAPER_SATURATION = floatPreferencesKey("wallpaper_saturation")
        val PANEL_TRANSPARENCY = floatPreferencesKey("panel_transparency")
        val CARD_TRANSPARENCY = floatPreferencesKey("card_transparency")
        val WIDGET_TRANSPARENCY = floatPreferencesKey("widget_transparency")
        val GLASS_TINT_HEX = longPreferencesKey("glass_tint_hex")
        val BORDER_OPACITY = floatPreferencesKey("border_opacity")
        val BORDER_THICKNESS_DP = floatPreferencesKey("border_thickness_dp")
        val INNER_HIGHLIGHT_INTENSITY = floatPreferencesKey("inner_highlight_intensity")
        val SHADOW_INTENSITY = floatPreferencesKey("shadow_intensity")
        val FOCUS_GLOW_INTENSITY = floatPreferencesKey("focus_glow_intensity")
        val FOCUS_SCALE = floatPreferencesKey("focus_scale")
        val ANIMATION_DURATION_MS = intPreferencesKey("animation_duration_ms")
        val WALLPAPER_TRANSITION_MS = intPreferencesKey("wallpaper_transition_ms")
        val LIQUID_GLASS_QUALITY = stringPreferencesKey("liquid_glass_quality")
        val LIQUID_REFRACTION = floatPreferencesKey("liquid_refraction")
        val LIQUID_EDGE_CURVATURE = floatPreferencesKey("liquid_edge_curvature")
        val LIQUID_REFLECTION = floatPreferencesKey("liquid_reflection")
        val LIQUID_SPECULAR = floatPreferencesKey("liquid_specular")
        val CORNER_RADIUS_DP = intPreferencesKey("corner_radius_dp")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_SPACING_DP = intPreferencesKey("grid_spacing_dp")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val PREFER_TV_BANNERS = booleanPreferencesKey("prefer_tv_banners")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val ACCENT_COLOR_OVERRIDE = longPreferencesKey("accent_color_override")
        val FOCUS_COLOR_OVERRIDE = longPreferencesKey("focus_color_override")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val AUTO_TIME_SYNC = booleanPreferencesKey("auto_time_sync")
        val AUTO_TIME_ZONE = booleanPreferencesKey("auto_time_zone")
        val MANUAL_TIME_ZONE_ID = stringPreferencesKey("manual_time_zone_id")
        val SHOW_CLOCK = booleanPreferencesKey("show_clock")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val DATE_FORMAT_OPTION = stringPreferencesKey("date_format_option")
        val SEARCH_HISTORY_ENABLED = booleanPreferencesKey("search_history_enabled")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val NIGHT_MODE_ENABLED = booleanPreferencesKey("night_mode_enabled")
        val CONTROL_CENTER_TILES = stringPreferencesKey("control_center_tiles")
        val AMBIENT_PRESET = stringPreferencesKey("ambient_preset")
        val AMBIENT_TIMEOUT_MINUTES = intPreferencesKey("ambient_timeout_minutes")
        val AMBIENT_PIXEL_SHIFT = booleanPreferencesKey("ambient_pixel_shift")
        val AMBIENT_DIMMING = floatPreferencesKey("ambient_dimming")
        val AMBIENT_SLIDESHOW_SEC = intPreferencesKey("ambient_slideshow_sec")
        val AMBIENT_CLOCK_SCALE = floatPreferencesKey("ambient_clock_scale")
        val STARTUP_ANIMATION_PRESET = stringPreferencesKey("startup_animation_preset")
        val HALO_CONNECT_ENABLED = booleanPreferencesKey("halo_connect_enabled")
        val SHOW_WIDGETS = booleanPreferencesKey("show_widgets")
        val HIDE_SIDEBAR = booleanPreferencesKey("hide_sidebar")
        val KEEP_SIDEBAR_COLLAPSED = booleanPreferencesKey("keep_sidebar_collapsed")
        val PERFORMANCE_MODE = booleanPreferencesKey("performance_mode")
        val SHOW_WATCH_NEXT = booleanPreferencesKey("show_watch_next")
        val SHOW_DEMO_CHANNELS = booleanPreferencesKey("show_demo_channels")
        val WEATHER_LOCATION_NAME = stringPreferencesKey("weather_location_name")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
        val WIDGET_CONFIGS = stringPreferencesKey("widget_configs")
    }

    val preferences: Flow<LauncherPreferences> = context.launcherDataStore.data.map { prefs ->
        val pinnedList = prefs[Keys.PINNED_PACKAGES]
            ?.split("|")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        val recentList = prefs[Keys.RECENT_PACKAGES]
            ?.split("|")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        val wallpaperMode = runCatching {
            val raw = prefs[Keys.WALLPAPER_MODE] ?: WallpaperMode.PRESET.name
            if (raw == "OCEAN_REEF") WallpaperMode.BUILT_IN else WallpaperMode.valueOf(raw)
        }.getOrDefault(WallpaperMode.PRESET)

        val autoWallpaperMode = runCatching {
            AutoWallpaperMode.valueOf(prefs[Keys.AUTO_WALLPAPER_MODE] ?: AutoWallpaperMode.OFF.name)
        }.getOrDefault(AutoWallpaperMode.OFF)

        val navPerfMode = runCatching {
            NavigationPerformanceMode.valueOf(prefs[Keys.NAVIGATION_PERF_MODE] ?: NavigationPerformanceMode.SMOOTH.name)
        }.getOrDefault(NavigationPerformanceMode.SMOOTH)

        val perfPreset = runCatching {
            when (val raw = prefs[Keys.PERFORMANCE_PRESET] ?: PerformancePreset.AUTO.name) {
                "PERFORMANCE" -> PerformancePreset.LITE
                "FLUID" -> PerformancePreset.ULTRA
                else -> PerformancePreset.valueOf(raw)
            }
        }.getOrDefault(PerformancePreset.AUTO)

        val liquidQuality = runCatching {
            LiquidGlassQuality.valueOf(prefs[Keys.LIQUID_GLASS_QUALITY] ?: LiquidGlassQuality.BALANCED.name)
        }.getOrDefault(LiquidGlassQuality.BALANCED)

        val dateFormatOption = runCatching {
            DateFormatOption.valueOf(prefs[Keys.DATE_FORMAT_OPTION] ?: DateFormatOption.FULL_DAY_MONTH_YEAR.name)
        }.getOrDefault(DateFormatOption.FULL_DAY_MONTH_YEAR)

        val ambientPreset = runCatching {
            AmbientPreset.valueOf(prefs[Keys.AMBIENT_PRESET] ?: AmbientPreset.CLOCK_WEATHER.name)
        }.getOrDefault(AmbientPreset.CLOCK_WEATHER)

        val startupPreset = runCatching {
            StartupAnimationPreset.valueOf(prefs[Keys.STARTUP_ANIMATION_PRESET] ?: StartupAnimationPreset.CLASSIC_HALO.name)
        }.getOrDefault(StartupAnimationPreset.CLASSIC_HALO)

        val appCardStyle = runCatching {
            AppCardStyle.valueOf(prefs[Keys.APP_CARD_STYLE] ?: AppCardStyle.ORIGINAL_BANNERS.name)
        }.getOrDefault(AppCardStyle.ORIGINAL_BANNERS)

        LauncherPreferences(
            pinnedPackages = pinnedList,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            recentPackages = recentList,
            themePresetId = prefs[Keys.THEME_PRESET_ID] ?: "frosted_light",
            wallpaperMode = wallpaperMode,
            selectedBuiltInWallpaperId = prefs[Keys.BUILT_IN_WALLPAPER_ID] ?: "ocean_reef",
            darkThemeWallpaperId = prefs[Keys.DARK_THEME_WALLPAPER_ID] ?: "midnight_lake",
            brightThemeWallpaperId = prefs[Keys.BRIGHT_THEME_WALLPAPER_ID] ?: "ocean_reef",
            autoWallpaperMode = autoWallpaperMode,
            navigationPerformanceMode = navPerfMode,
            performancePreset = perfPreset,
            appCardStyle = appCardStyle,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI]?.takeIf { it.isNotBlank() },
            customVideoUri = prefs[Keys.CUSTOM_VIDEO_URI]?.takeIf { it.isNotBlank() },
            blurAmount = prefs[Keys.BLUR_AMOUNT] ?: 0.0f,
            dimAmount = prefs[Keys.DIM_AMOUNT] ?: 0.15f,
            wallpaperBrightness = prefs[Keys.WALLPAPER_BRIGHTNESS] ?: 1.0f,
            wallpaperSaturation = prefs[Keys.WALLPAPER_SATURATION] ?: 1.0f,
            panelTransparency = prefs[Keys.PANEL_TRANSPARENCY] ?: 0.11f,
            cardTransparency = prefs[Keys.CARD_TRANSPARENCY] ?: 0.12f,
            widgetTransparency = prefs[Keys.WIDGET_TRANSPARENCY] ?: 0.12f,
            glassTintHex = prefs[Keys.GLASS_TINT_HEX] ?: 0xFFFFFFFFL,
            borderOpacity = prefs[Keys.BORDER_OPACITY] ?: 0.14f,
            borderThicknessDp = prefs[Keys.BORDER_THICKNESS_DP] ?: 1.0f,
            innerHighlightIntensity = prefs[Keys.INNER_HIGHLIGHT_INTENSITY] ?: 0.0f,
            shadowIntensity = prefs[Keys.SHADOW_INTENSITY] ?: 0.0f,
            focusGlowIntensity = prefs[Keys.FOCUS_GLOW_INTENSITY] ?: 0.0f,
            focusScale = prefs[Keys.FOCUS_SCALE] ?: 1.025f,
            animationDurationMs = prefs[Keys.ANIMATION_DURATION_MS] ?: 110,
            wallpaperTransitionMs = prefs[Keys.WALLPAPER_TRANSITION_MS] ?: 300,
            liquidGlassQuality = liquidQuality,
            liquidRefraction = prefs[Keys.LIQUID_REFRACTION] ?: 0.45f,
            liquidEdgeCurvature = prefs[Keys.LIQUID_EDGE_CURVATURE] ?: 0.50f,
            liquidReflection = prefs[Keys.LIQUID_REFLECTION] ?: 0.55f,
            liquidSpecular = prefs[Keys.LIQUID_SPECULAR] ?: 0.50f,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS_DP] ?: 33,
            gridColumns = prefs[Keys.GRID_COLUMNS] ?: 5,
            gridSpacingDp = prefs[Keys.GRID_SPACING_DP] ?: 16,
            showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
            preferTvBanners = prefs[Keys.PREFER_TV_BANNERS] ?: true,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            animationSpeed = prefs[Keys.ANIMATION_SPEED] ?: 1.0f,
            accentColorOverride = prefs[Keys.ACCENT_COLOR_OVERRIDE],
            focusColorOverride = prefs[Keys.FOCUS_COLOR_OVERRIDE],
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: false,
            autoTimeSync = prefs[Keys.AUTO_TIME_SYNC] ?: true,
            autoTimeZone = prefs[Keys.AUTO_TIME_ZONE] ?: true,
            manualTimeZoneId = prefs[Keys.MANUAL_TIME_ZONE_ID] ?: "Asia/Kolkata",
            showClock = prefs[Keys.SHOW_CLOCK] ?: true,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: false,
            dateFormatOption = dateFormatOption,
            searchHistoryEnabled = prefs[Keys.SEARCH_HISTORY_ENABLED] ?: true,
            recentSearches = prefs[Keys.RECENT_SEARCHES]?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
            nightModeEnabled = prefs[Keys.NIGHT_MODE_ENABLED] ?: false,
            controlCenterTiles = parseControlCenterTiles(prefs[Keys.CONTROL_CENTER_TILES]),
            ambientPreset = ambientPreset,
            ambientTimeoutMinutes = prefs[Keys.AMBIENT_TIMEOUT_MINUTES] ?: 0,
            ambientPixelShift = prefs[Keys.AMBIENT_PIXEL_SHIFT] ?: true,
            ambientDimming = prefs[Keys.AMBIENT_DIMMING] ?: 0.25f,
            ambientSlideshowSec = prefs[Keys.AMBIENT_SLIDESHOW_SEC] ?: 12,
            ambientClockScale = prefs[Keys.AMBIENT_CLOCK_SCALE] ?: 1.0f,
            startupAnimationPreset = startupPreset,
            haloConnectEnabled = prefs[Keys.HALO_CONNECT_ENABLED] ?: false,
            showWidgets = prefs[Keys.SHOW_WIDGETS] ?: true,
            hideSidebar = prefs[Keys.HIDE_SIDEBAR] ?: false,
            keepSidebarCollapsed = prefs[Keys.KEEP_SIDEBAR_COLLAPSED] ?: false,
            performanceMode = prefs[Keys.PERFORMANCE_MODE] ?: false,
            showWatchNext = prefs[Keys.SHOW_WATCH_NEXT] ?: true,
            showDemoChannels = prefs[Keys.SHOW_DEMO_CHANNELS] ?: false,
            weatherLocationName = prefs[Keys.WEATHER_LOCATION_NAME] ?: "New Delhi",
            weatherLat = prefs[Keys.WEATHER_LAT] ?: 28.6139,
            weatherLon = prefs[Keys.WEATHER_LON] ?: 77.2090,
            widgetConfigs = parseWidgetConfigs(prefs[Keys.WIDGET_CONFIGS]),
        )
    }

    private fun parseWidgetConfigs(raw: String?): List<WidgetConfig> {
        if (raw.isNullOrBlank()) return defaultWidgetConfigs()
        val parsed = raw.split("|").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size != 3) return@mapNotNull null
            val type = runCatching { DashboardWidgetType.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            val enabled = parts[1].toBooleanStrictOrNull() ?: true
            val size = runCatching { WidgetSize.valueOf(parts[2]) }.getOrDefault(WidgetSize.STANDARD)
            WidgetConfig(type = type, enabled = enabled, size = size)
        }
        val existingTypes = parsed.map { it.type }.toSet()
        val missing = defaultWidgetConfigs().filterNot { existingTypes.contains(it.type) }
        return (parsed + missing).ifEmpty { defaultWidgetConfigs() }
    }

    private fun parseControlCenterTiles(raw: String?): List<ControlCenterTileConfig> {
        if (raw.isNullOrBlank()) return defaultControlCenterTiles()
        val parsed = raw.split("|").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size != 2) return@mapNotNull null
            val type = runCatching { ControlCenterTileType.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            val enabled = parts[1].toBooleanStrictOrNull() ?: true
            ControlCenterTileConfig(type, enabled)
        }
        val existing = parsed.map { it.type }.toSet()
        val missing = defaultControlCenterTiles().filterNot { existing.contains(it.type) }
        return (parsed + missing).ifEmpty { defaultControlCenterTiles() }
    }

    private fun serializeWidgetConfigs(configs: List<WidgetConfig>): String =
        configs.joinToString("|") { "${it.type.name}:${it.enabled}:${it.size.name}" }

    suspend fun togglePin(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]?.split("|")?.filter { it.isNotBlank() }?.toMutableList()
                ?: mutableListOf()
            if (current.contains(packageName)) current.remove(packageName) else current.add(packageName)
            prefs[Keys.PINNED_PACKAGES] = current.joinToString("|")
        }
    }

    suspend fun movePinnedApp(packageName: String, delta: Int) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]?.split("|")?.filter { it.isNotBlank() }?.toMutableList()
                ?: return@edit
            val index = current.indexOf(packageName)
            if (index == -1) return@edit
            val newIndex = (index + delta).coerceIn(0, current.lastIndex)
            if (newIndex != index) {
                current.removeAt(index)
                current.add(newIndex, packageName)
                prefs[Keys.PINNED_PACKAGES] = current.joinToString("|")
            }
        }
    }

    suspend fun setInitialPinnedIfEmpty(defaultPackages: List<String>) {
        context.launcherDataStore.edit { prefs ->
            if (!prefs.contains(Keys.PINNED_PACKAGES) && defaultPackages.isNotEmpty()) {
                prefs[Keys.PINNED_PACKAGES] = defaultPackages.joinToString("|")
            }
        }
    }

    suspend fun recordRecentApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_PACKAGES]?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(packageName) + current.filter { it != packageName }).take(12)
            prefs[Keys.RECENT_PACKAGES] = updated.joinToString("|")
        }
    }

    suspend fun toggleHidden(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = (prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()).toMutableSet()
            if (current.contains(packageName)) current.remove(packageName) else current.add(packageName)
            prefs[Keys.HIDDEN_PACKAGES] = current
        }
    }

    suspend fun setThemePreset(presetId: String) {
        context.launcherDataStore.edit { it[Keys.THEME_PRESET_ID] = presetId }
    }

    suspend fun setWallpaperMode(mode: WallpaperMode) {
        context.launcherDataStore.edit {
            it[Keys.WALLPAPER_MODE] = mode.name
            if (mode == WallpaperMode.PRESET || mode == WallpaperMode.BUILT_IN) {
                it.remove(Keys.CUSTOM_WALLPAPER_URI)
                it.remove(Keys.CUSTOM_VIDEO_URI)
            }
        }
    }

    suspend fun setBuiltInWallpaper(id: String) {
        context.launcherDataStore.edit {
            it[Keys.BUILT_IN_WALLPAPER_ID] = id
            it[Keys.WALLPAPER_MODE] = WallpaperMode.BUILT_IN.name
            it.remove(Keys.CUSTOM_WALLPAPER_URI)
            it.remove(Keys.CUSTOM_VIDEO_URI)
        }
    }

    suspend fun setDarkThemeWallpaper(id: String) {
        context.launcherDataStore.edit { it[Keys.DARK_THEME_WALLPAPER_ID] = id }
    }

    suspend fun setBrightThemeWallpaper(id: String) {
        context.launcherDataStore.edit { it[Keys.BRIGHT_THEME_WALLPAPER_ID] = id }
    }

    suspend fun setAutoWallpaperMode(mode: AutoWallpaperMode) {
        context.launcherDataStore.edit { it[Keys.AUTO_WALLPAPER_MODE] = mode.name }
    }

    suspend fun setNavigationPerformanceMode(mode: NavigationPerformanceMode) {
        context.launcherDataStore.edit {
            it[Keys.NAVIGATION_PERF_MODE] = mode.name
            it[Keys.ANIMATION_DURATION_MS] = mode.focusDurationMs
            it[Keys.FOCUS_SCALE] = mode.focusScale
        }
    }

    suspend fun setPerformancePreset(preset: PerformancePreset) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val isLowRam = am?.isLowRamDevice == true || (am?.memoryClass ?: 256) <= 128
        val effective = if (preset == PerformancePreset.AUTO) {
            if (isLowRam) PerformancePreset.LITE else PerformancePreset.BALANCED
        } else {
            preset
        }
        context.launcherDataStore.edit {
            it[Keys.PERFORMANCE_PRESET] = preset.name
            it[Keys.ANIMATION_DURATION_MS] = effective.animDurationMs
            it[Keys.FOCUS_SCALE] = effective.focusScale
            it[Keys.FOCUS_GLOW_INTENSITY] = effective.focusGlow
            it[Keys.PERFORMANCE_MODE] = (effective == PerformancePreset.LITE)
        }
    }

    suspend fun setWallpaperPresetMode() {
        context.launcherDataStore.edit { it[Keys.WALLPAPER_MODE] = WallpaperMode.PRESET.name }
    }

    suspend fun setAppCardStyle(style: AppCardStyle) {
        context.launcherDataStore.edit { it[Keys.APP_CARD_STYLE] = style.name }
    }

    suspend fun setCustomWallpaperUri(uri: String?) {
        context.launcherDataStore.edit {
            if (uri.isNullOrBlank()) {
                it.remove(Keys.CUSTOM_WALLPAPER_URI)
                it[Keys.WALLPAPER_MODE] = WallpaperMode.PRESET.name
            } else {
                it[Keys.CUSTOM_WALLPAPER_URI] = uri
                it[Keys.WALLPAPER_MODE] = WallpaperMode.IMAGE.name
            }
        }
    }

    suspend fun setCustomVideoUri(uri: String?) {
        context.launcherDataStore.edit {
            if (uri.isNullOrBlank()) {
                it.remove(Keys.CUSTOM_VIDEO_URI)
                it[Keys.WALLPAPER_MODE] = WallpaperMode.PRESET.name
            } else {
                it[Keys.CUSTOM_VIDEO_URI] = uri
                it[Keys.WALLPAPER_MODE] = WallpaperMode.VIDEO.name
            }
        }
    }

    suspend fun setBlurAmount(v: Float) = editFloat(Keys.BLUR_AMOUNT, v.coerceIn(0f, 1f))
    suspend fun setDimAmount(v: Float) = editFloat(Keys.DIM_AMOUNT, v.coerceIn(0f, 0.85f))
    suspend fun setWallpaperBrightness(v: Float) = editFloat(Keys.WALLPAPER_BRIGHTNESS, v.coerceIn(0.4f, 1.4f))
    suspend fun setWallpaperSaturation(v: Float) = editFloat(Keys.WALLPAPER_SATURATION, v.coerceIn(0f, 1.6f))
    suspend fun setPanelTransparency(v: Float) = editFloat(Keys.PANEL_TRANSPARENCY, v.coerceIn(0.1f, 0.95f))
    suspend fun setCardTransparency(v: Float) = editFloat(Keys.CARD_TRANSPARENCY, v.coerceIn(0.15f, 0.95f))
    suspend fun setWidgetTransparency(v: Float) = editFloat(Keys.WIDGET_TRANSPARENCY, v.coerceIn(0.08f, 0.90f))
    suspend fun setGlassTintHex(hex: Long) {
        context.launcherDataStore.edit { it[Keys.GLASS_TINT_HEX] = hex }
    }
    suspend fun setBorderOpacity(v: Float) = editFloat(Keys.BORDER_OPACITY, v.coerceIn(0.05f, 0.70f))
    suspend fun setBorderThicknessDp(v: Float) = editFloat(Keys.BORDER_THICKNESS_DP, v.coerceIn(0.5f, 2.5f))
    suspend fun setInnerHighlightIntensity(v: Float) = editFloat(Keys.INNER_HIGHLIGHT_INTENSITY, v.coerceIn(0f, 0.6f))
    suspend fun setShadowIntensity(v: Float) = editFloat(Keys.SHADOW_INTENSITY, v.coerceIn(0f, 0.8f))
    suspend fun setFocusGlowIntensity(v: Float) = editFloat(Keys.FOCUS_GLOW_INTENSITY, v.coerceIn(0f, 1.0f))
    suspend fun setFocusScale(v: Float) = editFloat(Keys.FOCUS_SCALE, v.coerceIn(1.01f, 1.08f))
    suspend fun setAnimationDurationMs(v: Int) = editInt(Keys.ANIMATION_DURATION_MS, v.coerceIn(50, 350))
    suspend fun setWallpaperTransitionMs(v: Int) = editInt(Keys.WALLPAPER_TRANSITION_MS, v.coerceIn(100, 800))
    suspend fun setLiquidGlassQuality(quality: LiquidGlassQuality) {
        context.launcherDataStore.edit {
            it[Keys.LIQUID_GLASS_QUALITY] = quality.name
            it[Keys.LIQUID_REFRACTION] = quality.refraction
            it[Keys.LIQUID_REFLECTION] = quality.reflection
            it[Keys.LIQUID_SPECULAR] = quality.specular
        }
    }
    suspend fun setLiquidRefraction(v: Float) = editFloat(Keys.LIQUID_REFRACTION, v.coerceIn(0f, 1f))
    suspend fun setLiquidEdgeCurvature(v: Float) = editFloat(Keys.LIQUID_EDGE_CURVATURE, v.coerceIn(0.1f, 1f))
    suspend fun setLiquidReflection(v: Float) = editFloat(Keys.LIQUID_REFLECTION, v.coerceIn(0f, 1f))
    suspend fun setLiquidSpecular(v: Float) = editFloat(Keys.LIQUID_SPECULAR, v.coerceIn(0f, 1f))
    suspend fun setCornerRadiusDp(v: Int) = editInt(Keys.CORNER_RADIUS_DP, v.coerceIn(6, 36))
    suspend fun setGridColumns(v: Int) = editInt(Keys.GRID_COLUMNS, v.coerceIn(3, 6))
    suspend fun setGridSpacingDp(v: Int) = editInt(Keys.GRID_SPACING_DP, v.coerceIn(8, 24))
    suspend fun setShowAppLabels(v: Boolean) = editBool(Keys.SHOW_APP_LABELS, v)
    suspend fun setPreferTvBanners(v: Boolean) = editBool(Keys.PREFER_TV_BANNERS, v)
    suspend fun setFontScale(v: Float) = editFloat(Keys.FONT_SCALE, v.coerceIn(0.85f, 1.25f))
    suspend fun setAnimationSpeed(v: Float) = editFloat(Keys.ANIMATION_SPEED, v.coerceIn(0.5f, 1.5f))
    suspend fun setUse24HourClock(v: Boolean) = editBool(Keys.USE_24H_CLOCK, v)
    suspend fun setAutoTimeSync(v: Boolean) = editBool(Keys.AUTO_TIME_SYNC, v)
    suspend fun setAutoTimeZone(v: Boolean) = editBool(Keys.AUTO_TIME_ZONE, v)
    suspend fun setManualTimeZoneId(id: String) {
        context.launcherDataStore.edit { it[Keys.MANUAL_TIME_ZONE_ID] = id }
    }
    suspend fun setShowClock(v: Boolean) = editBool(Keys.SHOW_CLOCK, v)
    suspend fun setShowSeconds(v: Boolean) = editBool(Keys.SHOW_SECONDS, v)
    suspend fun setDateFormatOption(option: DateFormatOption) {
        context.launcherDataStore.edit { it[Keys.DATE_FORMAT_OPTION] = option.name }
    }
    suspend fun setSearchHistoryEnabled(v: Boolean) = editBool(Keys.SEARCH_HISTORY_ENABLED, v)
    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        context.launcherDataStore.edit { prefs ->
            if (prefs[Keys.SEARCH_HISTORY_ENABLED] == false) return@edit
            val current = prefs[Keys.RECENT_SEARCHES]?.split("|")?.filter { it.isNotBlank() }?.toMutableList()
                ?: mutableListOf()
            current.removeAll { it.equals(clean, ignoreCase = true) }
            current.add(0, clean)
            prefs[Keys.RECENT_SEARCHES] = current.take(8).joinToString("|")
        }
    }
    suspend fun clearRecentSearches() {
        context.launcherDataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }
    suspend fun setNightModeEnabled(v: Boolean) = editBool(Keys.NIGHT_MODE_ENABLED, v)
    suspend fun updateControlCenterTiles(tiles: List<ControlCenterTileConfig>) {
        context.launcherDataStore.edit {
            it[Keys.CONTROL_CENTER_TILES] = tiles.joinToString("|") { t -> "${t.type.name}:${t.enabled}" }
        }
    }
    suspend fun setAmbientPreset(preset: AmbientPreset) {
        context.launcherDataStore.edit { it[Keys.AMBIENT_PRESET] = preset.name }
    }
    suspend fun setAmbientTimeoutMinutes(mins: Int) = editInt(Keys.AMBIENT_TIMEOUT_MINUTES, mins)
    suspend fun setAmbientPixelShift(v: Boolean) = editBool(Keys.AMBIENT_PIXEL_SHIFT, v)
    suspend fun setAmbientDimming(v: Float) = editFloat(Keys.AMBIENT_DIMMING, v.coerceIn(0f, 0.85f))
    suspend fun setAmbientSlideshowSec(sec: Int) = editInt(Keys.AMBIENT_SLIDESHOW_SEC, sec.coerceIn(5, 60))
    suspend fun setAmbientClockScale(v: Float) = editFloat(Keys.AMBIENT_CLOCK_SCALE, v.coerceIn(0.75f, 1.4f))
    suspend fun setStartupAnimationPreset(preset: StartupAnimationPreset) {
        context.launcherDataStore.edit { it[Keys.STARTUP_ANIMATION_PRESET] = preset.name }
    }
    suspend fun setHaloConnectEnabled(v: Boolean) = editBool(Keys.HALO_CONNECT_ENABLED, v)
    suspend fun setShowWidgets(v: Boolean) = editBool(Keys.SHOW_WIDGETS, v)
    suspend fun setHideSidebar(v: Boolean) = editBool(Keys.HIDE_SIDEBAR, v)
    suspend fun setKeepSidebarCollapsed(v: Boolean) = editBool(Keys.KEEP_SIDEBAR_COLLAPSED, v)
    suspend fun setPerformanceMode(v: Boolean) = editBool(Keys.PERFORMANCE_MODE, v)
    suspend fun setShowWatchNext(v: Boolean) = editBool(Keys.SHOW_WATCH_NEXT, v)
    suspend fun setShowDemoChannels(v: Boolean) = editBool(Keys.SHOW_DEMO_CHANNELS, v)

    suspend fun setAccentColorOverride(colorLong: Long?) {
        context.launcherDataStore.edit {
            if (colorLong == null) it.remove(Keys.ACCENT_COLOR_OVERRIDE) else it[Keys.ACCENT_COLOR_OVERRIDE] = colorLong
        }
    }

    suspend fun setFocusColorOverride(colorLong: Long?) {
        context.launcherDataStore.edit {
            if (colorLong == null) it.remove(Keys.FOCUS_COLOR_OVERRIDE) else it[Keys.FOCUS_COLOR_OVERRIDE] = colorLong
        }
    }

    suspend fun setWeatherLocation(name: String, lat: Double, lon: Double) {
        context.launcherDataStore.edit {
            it[Keys.WEATHER_LOCATION_NAME] = name
            it[Keys.WEATHER_LAT] = lat
            it[Keys.WEATHER_LON] = lon
        }
    }

    suspend fun updateWidgetConfigs(configs: List<WidgetConfig>) {
        context.launcherDataStore.edit {
            it[Keys.WIDGET_CONFIGS] = serializeWidgetConfigs(configs)
        }
    }

    private suspend fun editFloat(key: Preferences.Key<Float>, value: Float) {
        context.launcherDataStore.edit { it[key] = value }
    }

    private suspend fun editInt(key: Preferences.Key<Int>, value: Int) {
        context.launcherDataStore.edit { it[key] = value }
    }

    private suspend fun editBool(key: Preferences.Key<Boolean>, value: Boolean) {
        context.launcherDataStore.edit { it[key] = value }
    }
}
