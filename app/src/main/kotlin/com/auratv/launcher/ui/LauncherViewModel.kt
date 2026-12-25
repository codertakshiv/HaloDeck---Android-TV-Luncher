package com.auratv.launcher.ui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.data.AppCardStyle
import com.auratv.launcher.data.AppRepository
import com.auratv.launcher.data.AutoWallpaperMode
import com.auratv.launcher.data.DashboardWidgetType
import com.auratv.launcher.data.DateFormatOption
import com.auratv.launcher.data.GeoLocationResult
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.LauncherPreferencesRepository
import com.auratv.launcher.data.LiquidGlassQuality
import com.auratv.launcher.data.MediaPlaybackState
import com.auratv.launcher.data.MediaSessionRepository
import com.auratv.launcher.data.NavigationPerformanceMode
import com.auratv.launcher.data.PerformancePreset
import com.auratv.launcher.data.SystemStatus
import com.auratv.launcher.data.SystemStatusRepository
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.ThemePresets
import com.auratv.launcher.data.TimeSyncRepository
import com.auratv.launcher.data.TimeSyncStatus
import com.auratv.launcher.data.TvChannelRow
import com.auratv.launcher.data.TvChannelsRepository
import com.auratv.launcher.data.TvProgramItem
import com.auratv.launcher.data.WallpaperCatalog
import com.auratv.launcher.data.WallpaperMode
import com.auratv.launcher.data.WeatherInfo
import com.auratv.launcher.data.WeatherRepository
import com.auratv.launcher.data.WidgetSize
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LauncherTab {
    HOME,
    APPS,
    FAVORITES,
    WIDGETS,
    CUSTOMIZE,
}

data class LauncherUiState(
    val activeTab: LauncherTab = LauncherTab.HOME,
    val allApps: List<AppInfo> = emptyList(),
    val visibleApps: List<AppInfo> = emptyList(),
    val pinnedApps: List<AppInfo> = emptyList(),
    val hiddenApps: List<AppInfo> = emptyList(),
    val watchNextItems: List<TvProgramItem> = emptyList(),
    val channelRows: List<TvChannelRow> = emptyList(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val activeTheme: ThemePreset = ThemePresets.all.first(),
    val systemStatus: SystemStatus = SystemStatus(),
    val weatherInfo: WeatherInfo = WeatherInfo(),
    val mediaPlayback: MediaPlaybackState = MediaPlaybackState(),
    val citySearchResults: List<GeoLocationResult> = emptyList(),
    val selectedAppForMenu: AppInfo? = null,
    val lastFocusedPackage: String? = null,
    val previewWallpaperId: String? = null,
    val isBrightWallpaper: Boolean = true,
    val isUsingDemoChannels: Boolean = false,
    val timeSyncStatus: TimeSyncStatus = TimeSyncStatus(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepo = AppRepository(application)
    private val prefsRepo = LauncherPreferencesRepository(application)
    private val channelsRepo = TvChannelsRepository(application)
    private val statusRepo = SystemStatusRepository(application)
    private val weatherRepo = WeatherRepository(application)
    private val mediaRepo = MediaSessionRepository(application)
    private val timeSyncRepo = TimeSyncRepository(application)

    private val activeTab = MutableStateFlow(LauncherTab.HOME)
    private val selectedAppForMenu = MutableStateFlow<AppInfo?>(null)
    private val lastFocusedPackage = MutableStateFlow<String?>(null)
    private val previewWallpaperId = MutableStateFlow<String?>(null)
    private val realWatchNext = MutableStateFlow<List<TvProgramItem>>(emptyList())
    private val realChannels = MutableStateFlow<List<TvChannelRow>>(emptyList())
    private val weatherFlow = MutableStateFlow(weatherRepo.loadCachedOrDefault("New Delhi"))
    private val citySearchResults = MutableStateFlow<List<GeoLocationResult>>(emptyList())
    private val latestPrefs = MutableStateFlow(LauncherPreferences())

    // Isolated clock StateFlow so ticking never recomposes the entire Home/Apps grid
    val clockStatus: StateFlow<SystemStatus> = prefsRepo.preferences
        .map { listOf(it.use24HourClock, it.showSeconds, it.dateFormatOption, it.autoTimeSync, it.autoTimeZone, it.manualTimeZoneId) }
        .distinctUntilChanged()
        .flatMapLatest {
            statusRepo.observeStatus(
                prefsProvider = { latestPrefs.value },
                timeSyncRepo = timeSyncRepo,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = statusRepo.readCurrentStatus(LauncherPreferences(), timeSyncRepo),
        )

    init {
        refreshChannels()
        timeSyncRepo.registerListeners { syncTimeNow() }
        viewModelScope.launch {
            prefsRepo.preferences.collect { latestPrefs.value = it }
        }
        // Periodic 6-hour SNTP sync (runs immediately on start too)
        viewModelScope.launch {
            while (true) {
                val p = prefsRepo.preferences.first()
                timeSyncRepo.syncNow(p.autoTimeSync)
                val baseDate = timeSyncRepo.getCorrectedLocalDate(p)
                weatherFlow.value = weatherRepo.fetchLiveWeather(p.weatherLocationName, p.weatherLat, p.weatherLon, baseDate)
                delay(6 * 3_600_000L)
            }
        }
        viewModelScope.launch {
            val apps = appRepo.loadInstalledApps()
            val defaults = apps.filter { it.isTvApp }.take(10).ifEmpty { apps.take(10) }.map { it.packageName }
            prefsRepo.setInitialPinnedIfEmpty(defaults)
        }
        viewModelScope.launch {
            prefsRepo.preferences
                .map { Triple(it.weatherLocationName, it.weatherLat, it.weatherLon) }
                .distinctUntilChanged()
                .collect { (name, lat, lon) ->
                    val baseDate = timeSyncRepo.getCorrectedLocalDate(latestPrefs.value)
                    weatherFlow.value = weatherRepo.fetchLiveWeather(name, lat, lon, baseDate)
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timeSyncRepo.unregisterListeners()
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        activeTab,
        appRepo.observeInstalledApps(),
        prefsRepo.preferences,
        timeSyncRepo.syncStatus,
        selectedAppForMenu,
        realWatchNext,
        realChannels,
        weatherFlow,
        mediaRepo.observePlayback(),
        citySearchResults,
        lastFocusedPackage,
        previewWallpaperId,
    ) { values ->
        val tab = values[0] as LauncherTab
        @Suppress("UNCHECKED_CAST")
        val apps = values[1] as List<AppInfo>
        val prefs = values[2] as LauncherPreferences
        val syncStatus = values[3] as TimeSyncStatus
        val menuApp = values[4] as AppInfo?
        @Suppress("UNCHECKED_CAST")
        val watchNextReal = values[5] as List<TvProgramItem>
        @Suppress("UNCHECKED_CAST")
        val channelsReal = values[6] as List<TvChannelRow>
        val weather = values[7] as WeatherInfo
        val media = values[8] as MediaPlaybackState
        @Suppress("UNCHECKED_CAST")
        val cities = values[9] as List<GeoLocationResult>
        val lastFocused = values[10] as String?
        val previewId = values[11] as String?

        val appByPkg = apps.associateBy { it.packageName }
        val visible = apps.filterNot { prefs.hiddenPackages.contains(it.packageName) }
        val hidden = apps.filter { prefs.hiddenPackages.contains(it.packageName) }
        val pinned = prefs.pinnedPackages
            .mapNotNull { pkg -> appByPkg[pkg] }
            .filterNot { prefs.hiddenPackages.contains(it.packageName) }

        val useDemo = prefs.showDemoChannels && watchNextReal.isEmpty() && channelsReal.isEmpty()
        val watchNext = when {
            !prefs.showWatchNext -> emptyList()
            watchNextReal.isNotEmpty() -> watchNextReal
            useDemo -> channelsRepo.demoWatchNext()
            else -> emptyList()
        }
        val channels = when {
            !prefs.showWatchNext -> emptyList()
            channelsReal.isNotEmpty() -> channelsReal
            useDemo -> channelsRepo.demoChannels()
            else -> emptyList()
        }

        val resolvedTheme = ThemePresets.resolve(
            context = getApplication(),
            id = prefs.themePresetId,
            accentOverride = prefs.accentColorOverride,
            focusOverride = prefs.focusColorOverride,
        )

        val activeBuiltIn = WallpaperCatalog.resolveActiveWallpaper(prefs, resolvedTheme.isLight)
        val isBright = when (prefs.wallpaperMode) {
            WallpaperMode.BUILT_IN -> activeBuiltIn.info.isBright
            WallpaperMode.PRESET -> resolvedTheme.isLight
            else -> false
        }

        LauncherUiState(
            activeTab = tab,
            allApps = apps,
            visibleApps = visible,
            pinnedApps = pinned,
            hiddenApps = hidden,
            watchNextItems = watchNext,
            channelRows = channels,
            preferences = prefs,
            activeTheme = resolvedTheme,
            systemStatus = statusRepo.readCurrentStatus(prefs, timeSyncRepo),
            weatherInfo = weather,
            mediaPlayback = media,
            citySearchResults = cities,
            selectedAppForMenu = menuApp,
            lastFocusedPackage = lastFocused,
            previewWallpaperId = previewId,
            isBrightWallpaper = isBright,
            isUsingDemoChannels = useDemo,
            timeSyncStatus = syncStatus,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(),
    )

    fun refreshChannels() {
        viewModelScope.launch {
            realWatchNext.value = channelsRepo.loadWatchNext()
            realChannels.value = channelsRepo.loadChannels()
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val p = uiState.value.preferences
            weatherFlow.value = weatherRepo.fetchLiveWeather(p.weatherLocationName, p.weatherLat, p.weatherLon)
        }
    }

    fun searchWeatherCity(query: String) {
        viewModelScope.launch {
            citySearchResults.value = weatherRepo.searchCity(query)
        }
    }

    fun selectWeatherCity(city: GeoLocationResult) {
        citySearchResults.value = emptyList()
        viewModelScope.launch {
            prefsRepo.setWeatherLocation("${city.name}, ${city.country}", city.latitude, city.longitude)
        }
    }

    fun selectTab(tab: LauncherTab) {
        activeTab.value = tab
    }

    fun onAppFocused(packageName: String) {
        lastFocusedPackage.value = packageName
    }

    fun openAppMenu(app: AppInfo) {
        selectedAppForMenu.value = app
    }

    fun dismissAppMenu() {
        selectedAppForMenu.value = null
    }

    fun launchApp(packageName: String) {
        lastFocusedPackage.value = packageName
        appRepo.launchApp(packageName)
    }

    fun launchProgram(item: TvProgramItem) {
        channelsRepo.launchProgram(item) { pkg -> appRepo.launchApp(pkg) }
    }

    fun togglePin(packageName: String) = viewModelScope.launch { prefsRepo.togglePin(packageName) }
    fun movePinnedApp(packageName: String, delta: Int) = viewModelScope.launch { prefsRepo.movePinnedApp(packageName, delta) }
    fun toggleHidden(packageName: String) = viewModelScope.launch { prefsRepo.toggleHidden(packageName) }
    fun openAppInfo(packageName: String) = appRepo.openAppInfo(packageName)
    fun uninstallApp(packageName: String) = appRepo.uninstallApp(packageName)

    // Media controls
    fun mediaPlayPause() = mediaRepo.playPause()
    fun mediaNext() = mediaRepo.skipNext()
    fun mediaPrevious() = mediaRepo.skipPrevious()
    fun openMediaAccessSettings() = mediaRepo.openNotificationAccessSettings()

    // Widget management
    fun toggleWidgetEnabled(type: DashboardWidgetType) {
        val updated = uiState.value.preferences.widgetConfigs.map {
            if (it.type == type) it.copy(enabled = !it.enabled) else it
        }
        viewModelScope.launch { prefsRepo.updateWidgetConfigs(updated) }
    }

    fun cycleWidgetSize(type: DashboardWidgetType) {
        val sizes = WidgetSize.entries
        val updated = uiState.value.preferences.widgetConfigs.map {
            if (it.type == type) {
                val next = sizes[(sizes.indexOf(it.size) + 1) % sizes.size]
                it.copy(size = next)
            } else {
                it
            }
        }
        viewModelScope.launch { prefsRepo.updateWidgetConfigs(updated) }
    }

    fun moveWidget(type: DashboardWidgetType, delta: Int) {
        val list = uiState.value.preferences.widgetConfigs.toMutableList()
        val idx = list.indexOfFirst { it.type == type }
        if (idx == -1) return
        val newIdx = (idx + delta).coerceIn(0, list.lastIndex)
        if (newIdx != idx) {
            val item = list.removeAt(idx)
            list.add(newIdx, item)
            viewModelScope.launch { prefsRepo.updateWidgetConfigs(list) }
        }
    }

    // Appearance & Preferences
    fun selectThemePreset(presetId: String) = viewModelScope.launch { prefsRepo.setThemePreset(presetId) }
    fun setWallpaperMode(mode: WallpaperMode) = viewModelScope.launch { prefsRepo.setWallpaperMode(mode) }
    fun setBuiltInWallpaper(id: String) = viewModelScope.launch { prefsRepo.setBuiltInWallpaper(id) }
    fun setDarkThemeWallpaper(id: String) = viewModelScope.launch { prefsRepo.setDarkThemeWallpaper(id) }
    fun setBrightThemeWallpaper(id: String) = viewModelScope.launch { prefsRepo.setBrightThemeWallpaper(id) }
    fun setAutoWallpaperMode(mode: AutoWallpaperMode) = viewModelScope.launch { prefsRepo.setAutoWallpaperMode(mode) }
    fun setNavigationPerformanceMode(mode: NavigationPerformanceMode) = viewModelScope.launch { prefsRepo.setNavigationPerformanceMode(mode) }
    fun setPerformancePreset(preset: PerformancePreset) = viewModelScope.launch { prefsRepo.setPerformancePreset(preset) }
    fun setKeepSidebarCollapsed(v: Boolean) = viewModelScope.launch { prefsRepo.setKeepSidebarCollapsed(v) }
    fun setFocusScale(v: Float) = viewModelScope.launch { prefsRepo.setFocusScale(v) }
    fun setAnimationDurationMs(v: Int) = viewModelScope.launch { prefsRepo.setAnimationDurationMs(v) }
    fun setWallpaperTransitionMs(v: Int) = viewModelScope.launch { prefsRepo.setWallpaperTransitionMs(v) }
    fun setLiquidGlassQuality(q: LiquidGlassQuality) = viewModelScope.launch { prefsRepo.setLiquidGlassQuality(q) }
    fun setLiquidRefraction(v: Float) = viewModelScope.launch { prefsRepo.setLiquidRefraction(v) }
    fun setLiquidEdgeCurvature(v: Float) = viewModelScope.launch { prefsRepo.setLiquidEdgeCurvature(v) }
    fun setLiquidReflection(v: Float) = viewModelScope.launch { prefsRepo.setLiquidReflection(v) }
    fun setLiquidSpecular(v: Float) = viewModelScope.launch { prefsRepo.setLiquidSpecular(v) }
    fun previewWallpaper(id: String?) { previewWallpaperId.value = id }
    fun setWallpaperPresetMode() = viewModelScope.launch { prefsRepo.setWallpaperPresetMode() }
    fun setAppCardStyle(style: AppCardStyle) = viewModelScope.launch { prefsRepo.setAppCardStyle(style) }
    fun setCustomWallpaperUri(uri: String?) = viewModelScope.launch { prefsRepo.setCustomWallpaperUri(uri) }
    fun setCustomVideoUri(uri: String?) = viewModelScope.launch { prefsRepo.setCustomVideoUri(uri) }
    fun setBlurAmount(v: Float) = viewModelScope.launch { prefsRepo.setBlurAmount(v) }
    fun setDimAmount(v: Float) = viewModelScope.launch { prefsRepo.setDimAmount(v) }
    fun setWallpaperBrightness(v: Float) = viewModelScope.launch { prefsRepo.setWallpaperBrightness(v) }
    fun setWallpaperSaturation(v: Float) = viewModelScope.launch { prefsRepo.setWallpaperSaturation(v) }
    fun setPanelTransparency(v: Float) = viewModelScope.launch { prefsRepo.setPanelTransparency(v) }
    fun setCardTransparency(v: Float) = viewModelScope.launch { prefsRepo.setCardTransparency(v) }
    fun setWidgetTransparency(v: Float) = viewModelScope.launch { prefsRepo.setWidgetTransparency(v) }
    fun setGlassTintHex(hex: Long) = viewModelScope.launch { prefsRepo.setGlassTintHex(hex) }
    fun setBorderOpacity(v: Float) = viewModelScope.launch { prefsRepo.setBorderOpacity(v) }
    fun setBorderThicknessDp(v: Float) = viewModelScope.launch { prefsRepo.setBorderThicknessDp(v) }
    fun setInnerHighlightIntensity(v: Float) = viewModelScope.launch { prefsRepo.setInnerHighlightIntensity(v) }
    fun setShadowIntensity(v: Float) = viewModelScope.launch { prefsRepo.setShadowIntensity(v) }
    fun setFocusGlowIntensity(v: Float) = viewModelScope.launch { prefsRepo.setFocusGlowIntensity(v) }
    fun setCornerRadiusDp(v: Int) = viewModelScope.launch { prefsRepo.setCornerRadiusDp(v) }
    fun setGridColumns(v: Int) = viewModelScope.launch { prefsRepo.setGridColumns(v) }
    fun setGridSpacingDp(v: Int) = viewModelScope.launch { prefsRepo.setGridSpacingDp(v) }
    fun setShowAppLabels(v: Boolean) = viewModelScope.launch { prefsRepo.setShowAppLabels(v) }
    fun setPreferTvBanners(v: Boolean) = viewModelScope.launch { prefsRepo.setPreferTvBanners(v) }
    fun setFontScale(v: Float) = viewModelScope.launch { prefsRepo.setFontScale(v) }
    fun setAnimationSpeed(v: Float) = viewModelScope.launch { prefsRepo.setAnimationSpeed(v) }
    fun setAccentColorOverride(c: Long?) = viewModelScope.launch { prefsRepo.setAccentColorOverride(c) }
    fun setFocusColorOverride(c: Long?) = viewModelScope.launch { prefsRepo.setFocusColorOverride(c) }
    fun syncTimeNow() {
        viewModelScope.launch {
            val p = latestPrefs.value
            timeSyncRepo.syncNow(p.autoTimeSync)
            val baseDate = timeSyncRepo.getCorrectedLocalDate(p)
            weatherFlow.value = weatherRepo.fetchLiveWeather(p.weatherLocationName, p.weatherLat, p.weatherLon, baseDate)
        }
    }

    fun openSystemDateSettings() = timeSyncRepo.openSystemDateSettings()
    fun setAutoTimeSync(v: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoTimeSync(v)
            timeSyncRepo.syncNow(v)
        }
    }
    fun setAutoTimeZone(v: Boolean) = viewModelScope.launch { prefsRepo.setAutoTimeZone(v) }
    fun setManualTimeZoneId(id: String) = viewModelScope.launch { prefsRepo.setManualTimeZoneId(id) }
    fun setShowClock(v: Boolean) = viewModelScope.launch { prefsRepo.setShowClock(v) }
    fun setShowSeconds(v: Boolean) = viewModelScope.launch { prefsRepo.setShowSeconds(v) }
    fun setDateFormatOption(opt: DateFormatOption) = viewModelScope.launch { prefsRepo.setDateFormatOption(opt) }

    fun setUse24HourClock(v: Boolean) = viewModelScope.launch { prefsRepo.setUse24HourClock(v) }
    fun toggleWidgets() = viewModelScope.launch { prefsRepo.setShowWidgets(!uiState.value.preferences.showWidgets) }
    fun setHideSidebar(v: Boolean) = viewModelScope.launch { prefsRepo.setHideSidebar(v) }
    fun setPerformanceMode(v: Boolean) = viewModelScope.launch { prefsRepo.setPerformanceMode(v) }
    fun setShowWatchNext(v: Boolean) = viewModelScope.launch { prefsRepo.setShowWatchNext(v) }
    fun setShowDemoChannels(v: Boolean) = viewModelScope.launch { prefsRepo.setShowDemoChannels(v) }

    fun openSystemSettings() {
        runCatching {
            getApplication<Application>().startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openWifiSettings() {
        runCatching {
            getApplication<Application>().startActivity(
                Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openHomeLauncherSettings() {
        runCatching {
            getApplication<Application>().startActivity(
                Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
