package com.auratv.launcher.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.auratv.launcher.connect.HaloConnectAuthManager
import com.auratv.launcher.connect.HaloConnectServer
import com.auratv.launcher.connect.HaloRemoteCommandListener
import com.auratv.launcher.connect.NetworkAddressResolver
import com.auratv.launcher.connect.PairingRequest
import com.auratv.launcher.data.AmbientPreset
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.data.AppCardStyle
import com.auratv.launcher.data.AppRepository
import com.auratv.launcher.data.AutoWallpaperMode
import com.auratv.launcher.data.ControlCenterTileType
import com.auratv.launcher.data.DashboardWidgetType
import com.auratv.launcher.data.DateFormatOption
import com.auratv.launcher.data.DeviceHealthRepository
import com.auratv.launcher.data.DeviceHealthSnapshot
import com.auratv.launcher.data.FeatureDiagnostics
import com.auratv.launcher.data.GeoLocationResult
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.LauncherPreferencesRepository
import com.auratv.launcher.data.LiquidGlassQuality
import com.auratv.launcher.data.MediaPlaybackState
import com.auratv.launcher.data.MediaSessionRepository
import com.auratv.launcher.data.NavigationPerformanceMode
import com.auratv.launcher.data.PerformancePreset
import com.auratv.launcher.data.SpeedTestPhase
import com.auratv.launcher.data.SpeedTestProgress
import com.auratv.launcher.data.SpeedTestRecord
import com.auratv.launcher.data.SpeedTestRepository
import com.auratv.launcher.data.SpotlightAction
import com.auratv.launcher.data.SpotlightCategory
import com.auratv.launcher.data.SpotlightItem
import com.auratv.launcher.data.SpotlightSearchEngine
import com.auratv.launcher.data.StartupAnimationPreset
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
import com.auratv.launcher.ui.connect.HaloConnectUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class LauncherTab {
    HOME,
    APPS,
    FAVORITES,
    WIDGETS,
    CONNECT,
    CUSTOMIZE,
}

@Immutable
data class AppsUiState(
    val allApps: List<AppInfo> = emptyList(),
    val visibleApps: List<AppInfo> = emptyList(),
    val pinnedApps: List<AppInfo> = emptyList(),
    val hiddenApps: List<AppInfo> = emptyList(),
    val recentApps: List<AppInfo> = emptyList(),
    val watchNextItems: List<TvProgramItem> = emptyList(),
    val channelRows: List<TvChannelRow> = emptyList(),
    val isUsingDemoChannels: Boolean = false,
)

@Immutable
data class ThemePrefsUiState(
    val preferences: LauncherPreferences = LauncherPreferences(),
    val activeTheme: ThemePreset = ThemePresets.all.first(),
    val isBrightWallpaper: Boolean = true,
    val previewWallpaperId: String? = null,
)

@Immutable
data class LauncherUiState(
    val activeTab: LauncherTab = LauncherTab.HOME,
    val allApps: List<AppInfo> = emptyList(),
    val visibleApps: List<AppInfo> = emptyList(),
    val pinnedApps: List<AppInfo> = emptyList(),
    val hiddenApps: List<AppInfo> = emptyList(),
    val recentApps: List<AppInfo> = emptyList(),
    val watchNextItems: List<TvProgramItem> = emptyList(),
    val channelRows: List<TvChannelRow> = emptyList(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val activeTheme: ThemePreset = ThemePresets.all.first(),
    val systemStatus: SystemStatus = SystemStatus(),
    val weatherInfo: WeatherInfo = WeatherInfo(),
    val mediaPlayback: MediaPlaybackState = MediaPlaybackState(),
    val citySearchResults: List<GeoLocationResult> = emptyList(),
    val selectedAppForMenu: AppInfo? = null,
    val previewWallpaperId: String? = null,
    val isBrightWallpaper: Boolean = true,
    val isUsingDemoChannels: Boolean = false,
    val timeSyncStatus: TimeSyncStatus = TimeSyncStatus(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepo = AppRepository(application)
    private val prefsRepo = LauncherPreferencesRepository(application)
    private val channelsRepo by lazy { TvChannelsRepository(application) }
    private val statusRepo by lazy { SystemStatusRepository(application) }
    private val weatherRepo by lazy { WeatherRepository(application) }
    private val mediaRepo by lazy { MediaSessionRepository(application) }
    private val timeSyncRepo by lazy { TimeSyncRepository(application) }
    private val spotlightEngine by lazy { SpotlightSearchEngine() }
    private val speedTestRepo by lazy { SpeedTestRepository(application) }
    private val audioManager by lazy { application.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    private val deviceHealthRepo by lazy { DeviceHealthRepository(application) }
    private val connectAuthManager by lazy { HaloConnectAuthManager(application) }

    // Feature Overlays & States
    val isSpotlightOpen = MutableStateFlow(false)
    val spotlightQuery = MutableStateFlow("")
    private val spotlightIndex = MutableStateFlow<List<SpotlightItem>>(emptyList())
    private var spotlightIndexDirty = true
    val spotlightResults = MutableStateFlow<Map<SpotlightCategory, List<SpotlightItem>>>(emptyMap())

    val isControlCenterOpen = MutableStateFlow(false)
    val volumePercent = MutableStateFlow(readVolumePercent())
    val sleepTimerMinutesRemaining = MutableStateFlow<Int?>(null)
    val isStandbyActive = MutableStateFlow(false)
    private var sleepTimerJob: Job? = null

    val isSpeedTestOpen = MutableStateFlow(false)
    val speedTestProgress = MutableStateFlow(SpeedTestProgress())
    val speedTestHistory = MutableStateFlow<List<SpeedTestRecord>>(emptyList())
    val lightweightSpeedTest = MutableStateFlow(true)
    private var speedTestJob: Job? = null

    val isDeviceHealthOpen = MutableStateFlow(false)
    val deviceHealthSnapshot = MutableStateFlow(DeviceHealthSnapshot())
    private var healthMonitorJob: Job? = null

    val isAmbientModeOpen = MutableStateFlow(false)
    private val lastInteractionMs = MutableStateFlow(System.currentTimeMillis())
    private var isForegroundResumed = false

    // Halo Connect & Halo Remote
    private var connectServer: HaloConnectServer? = null
    private var connectPort: Int = 8765
    private var connectQrTimerJob: Job? = null
    val haloConnectState = MutableStateFlow(HaloConnectUiState())
    val pendingPairingRequest = MutableStateFlow<PairingRequest?>(null)
    private val _remoteKeyEvents = MutableSharedFlow<Int>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val remoteKeyEvents: SharedFlow<Int> = _remoteKeyEvents.asSharedFlow()

    private val activeTab = MutableStateFlow(LauncherTab.HOME)
    val activeTabState: StateFlow<LauncherTab> = activeTab.asStateFlow()
    private val selectedAppForMenu = MutableStateFlow<AppInfo?>(null)
    val lastFocusedPackage = MutableStateFlow<String?>(null)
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

    // Isolated media playback StateFlow: active only when Media widget, Control Center, or Ambient Mode is active
    private val mediaPlaybackFlow: StateFlow<MediaPlaybackState> = combine(
        prefsRepo.preferences.map { p ->
            p.showWidgets && p.widgetConfigs.any { it.enabled && it.type == DashboardWidgetType.MUSIC }
        }.distinctUntilChanged(),
        isControlCenterOpen,
        isAmbientModeOpen,
    ) { widgetActive, ccOpen, ambientOpen ->
        widgetActive || ccOpen || ambientOpen
    }.distinctUntilChanged()
        .flatMapLatest { active ->
            if (active) {
                FeatureDiagnostics.markActive("MediaSession")
                mediaRepo.observePlayback()
            } else {
                FeatureDiagnostics.markReleased("MediaSession")
                flowOf(MediaPlaybackState())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MediaPlaybackState(),
        )

    init {
        FeatureDiagnostics.enabled = (application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        timeSyncRepo.registerListeners { syncTimeNow() }
        viewModelScope.launch {
            prefsRepo.preferences.collect { latestPrefs.value = it }
        }
        viewModelScope.launch {
            prefsRepo.preferences.map { it.showWatchNext }.distinctUntilChanged().collect { enabled ->
                if (enabled) {
                    FeatureDiagnostics.markActive("TvChannels")
                    refreshChannels()
                } else {
                    FeatureDiagnostics.markReleased("TvChannels")
                }
            }
        }
        viewModelScope.launch {
            prefsRepo.preferences.map { it.haloConnectEnabled }.distinctUntilChanged().collect { enabled ->
                if (enabled) startHaloConnectServer() else stopHaloConnectServer()
            }
        }
        // Periodic 6-hour SNTP sync; weather only fetches when a weather consumer is active
        viewModelScope.launch {
            while (true) {
                val p = prefsRepo.preferences.first()
                timeSyncRepo.syncNow(p.autoTimeSync)
                if (hasActiveWeatherConsumer(p)) {
                    val baseDate = timeSyncRepo.getCorrectedLocalDate(p)
                    weatherFlow.value = weatherRepo.fetchLiveWeather(p.weatherLocationName, p.weatherLat, p.weatherLon, baseDate)
                    FeatureDiagnostics.markActive("Weather")
                }
                delay(6 * 3_600_000L)
            }
        }
        // Reuse observeInstalledApps() instead of scanning PackageManager twice at cold start
        viewModelScope.launch {
            if (prefsRepo.preferences.first().pinnedPackages.isEmpty()) {
                val apps = appRepo.observeInstalledApps().filter { it.isNotEmpty() }.first()
                val defaults = apps.filter { it.isTvApp }.take(10).ifEmpty { apps.take(10) }.map { it.packageName }
                prefsRepo.setInitialPinnedIfEmpty(defaults)
            }
        }
        // Mark Spotlight index dirty when apps/widgets change; rebuild lazily on openSpotlight()
        viewModelScope.launch {
            combine(appRepo.observeInstalledApps(), prefsRepo.preferences.map { it.widgetConfigs }.distinctUntilChanged()) { _, _ ->
                Unit
            }.collect {
                spotlightIndexDirty = true
                if (isSpotlightOpen.value) {
                    rebuildSpotlightIndex()
                }
            }
        }
        // Fetch weather on location change or when a weather widget becomes enabled (skip duplicate initial emission)
        viewModelScope.launch {
            prefsRepo.preferences
                .map { p ->
                    val enabled = hasActiveWeatherConsumer(p)
                    Quad(enabled, p.weatherLocationName, p.weatherLat, p.weatherLon)
                }
                .distinctUntilChanged()
                .collect { (enabled, name, lat, lon) ->
                    if (enabled) {
                        FeatureDiagnostics.markActive("Weather")
                        val baseDate = timeSyncRepo.getCorrectedLocalDate(latestPrefs.value)
                        weatherFlow.value = weatherRepo.fetchLiveWeather(name, lat, lon, baseDate)
                    } else {
                        FeatureDiagnostics.markReleased("Weather")
                    }
                }
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun hasActiveWeatherConsumer(p: LauncherPreferences): Boolean {
        val widgetEnabled = p.showWidgets && p.widgetConfigs.any {
            it.enabled && (it.type == DashboardWidgetType.WEATHER || it.type == DashboardWidgetType.FORECAST)
        }
        return widgetEnabled || isAmbientModeOpen.value
    }

    override fun onCleared() {
        super.onCleared()
        timeSyncRepo.unregisterListeners()
        stopHaloConnectServer()
    }

    // Split flows so each UI section recomposes only for its own data
    val appsState: StateFlow<AppsUiState> = combine(
        appRepo.observeInstalledApps(),
        prefsRepo.preferences.map { listOf(it.hiddenPackages, it.pinnedPackages, it.recentPackages, it.showDemoChannels, it.showWatchNext) }.distinctUntilChanged(),
        realWatchNext,
        realChannels,
    ) { apps, _, watchNextReal, channelsReal ->
        val prefs = latestPrefs.value
        val appByPkg = apps.associateBy { it.packageName }
        val visible = apps.filterNot { prefs.hiddenPackages.contains(it.packageName) }
        val hidden = apps.filter { prefs.hiddenPackages.contains(it.packageName) }
        val pinned = prefs.pinnedPackages
            .mapNotNull { pkg -> appByPkg[pkg] }
            .filterNot { prefs.hiddenPackages.contains(it.packageName) }
        val recent = prefs.recentPackages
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

        AppsUiState(
            allApps = apps,
            visibleApps = visible,
            pinnedApps = pinned,
            hiddenApps = hidden,
            recentApps = recent,
            watchNextItems = watchNext,
            channelRows = channels,
            isUsingDemoChannels = useDemo,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppsUiState(),
    )

    val themePrefsState: StateFlow<ThemePrefsUiState> = combine(
        prefsRepo.preferences,
        previewWallpaperId,
    ) { prefs, previewId ->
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
        ThemePrefsUiState(
            preferences = prefs,
            activeTheme = resolvedTheme,
            isBrightWallpaper = isBright,
            previewWallpaperId = previewId,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemePrefsUiState(),
    )

    val weatherState: StateFlow<WeatherInfo> = weatherFlow.asStateFlow()
    val mediaState: StateFlow<MediaPlaybackState> = mediaPlaybackFlow

    val uiState: StateFlow<LauncherUiState> = combine(
        activeTab,
        appsState,
        themePrefsState,
        timeSyncRepo.syncStatus,
        selectedAppForMenu,
        weatherFlow,
        mediaPlaybackFlow,
        citySearchResults,
    ) { values ->
        val tab = values[0] as LauncherTab
        val apps = values[1] as AppsUiState
        val tp = values[2] as ThemePrefsUiState
        val syncStatus = values[3] as TimeSyncStatus
        val menuApp = values[4] as AppInfo?
        val weather = values[5] as WeatherInfo
        val media = values[6] as MediaPlaybackState
        @Suppress("UNCHECKED_CAST")
        val cities = values[7] as List<GeoLocationResult>

        LauncherUiState(
            activeTab = tab,
            allApps = apps.allApps,
            visibleApps = apps.visibleApps,
            pinnedApps = apps.pinnedApps,
            hiddenApps = apps.hiddenApps,
            recentApps = apps.recentApps,
            watchNextItems = apps.watchNextItems,
            channelRows = apps.channelRows,
            preferences = tp.preferences,
            activeTheme = tp.activeTheme,
            systemStatus = statusRepo.readCurrentStatus(tp.preferences, timeSyncRepo),
            weatherInfo = weather,
            mediaPlayback = media,
            citySearchResults = cities,
            selectedAppForMenu = menuApp,
            previewWallpaperId = tp.previewWallpaperId,
            isBrightWallpaper = tp.isBrightWallpaper,
            isUsingDemoChannels = apps.isUsingDemoChannels,
            timeSyncStatus = syncStatus,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(),
    )

    init {
        viewModelScope.launch(Dispatchers.Default) {
            uiState.collect {
                connectServer?.broadcastState()
            }
        }
        // Inactivity monitor for Halo Ambient Mode: only runs when timeout > 0
        viewModelScope.launch {
            prefsRepo.preferences
                .map { it.ambientTimeoutMinutes }
                .distinctUntilChanged()
                .collect { timeoutMin ->
                    if (timeoutMin > 0) {
                        FeatureDiagnostics.markActive("AmbientInactivityTimer")
                    } else {
                        FeatureDiagnostics.markReleased("AmbientInactivityTimer")
                    }
                }
        }
        viewModelScope.launch {
            while (true) {
                val timeoutMin = latestPrefs.value.ambientTimeoutMinutes
                if (timeoutMin <= 0) {
                    delay(60_000L)
                    continue
                }
                delay(15_000L)
                if (isForegroundResumed && !isAmbientModeOpen.value) {
                    val idleMs = System.currentTimeMillis() - lastInteractionMs.value
                    if (idleMs >= timeoutMin * 60_000L) {
                        openAmbientMode()
                    }
                }
            }
        }
    }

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
        viewModelScope.launch { prefsRepo.recordRecentApp(packageName) }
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
    fun selectThemePreset(presetId: String) = viewModelScope.launch {
        val resolved = ThemePresets.resolve(getApplication(), presetId)
        prefsRepo.setThemePreset(resolved.id)
        prefsRepo.setCornerRadiusDp(resolved.cornerRadiusDp)
        prefsRepo.setWallpaperMode(WallpaperMode.PRESET)
    }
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

    // Spotlight Search
    private fun rebuildSpotlightIndex() {
        viewModelScope.launch {
            val state = uiState.value
            spotlightIndex.value = FeatureDiagnostics.measureInit("HaloSpotlight") {
                spotlightEngine.buildIndex(getApplication(), state.allApps, state.preferences.widgetConfigs)
            }
            spotlightIndexDirty = false
        }
    }

    fun openSpotlight() {
        isControlCenterOpen.value = false
        isSpeedTestOpen.value = false
        FeatureDiagnostics.markActive("HaloSpotlight")
        if (spotlightIndexDirty || spotlightIndex.value.isEmpty()) {
            rebuildSpotlightIndex()
        }
        isSpotlightOpen.value = true
    }

    fun closeSpotlight() {
        isSpotlightOpen.value = false
        FeatureDiagnostics.markReleased("HaloSpotlight")
    }

    fun onSpotlightQueryChange(q: String) {
        spotlightQuery.value = q
        spotlightResults.value = spotlightEngine.search(q, spotlightIndex.value)
    }

    fun executeSpotlightItem(item: SpotlightItem) {
        val q = spotlightQuery.value.trim()
        if (q.isNotBlank()) {
            viewModelScope.launch { prefsRepo.addRecentSearch(q) }
        }
        isSpotlightOpen.value = false
        when (val act = item.action) {
            is SpotlightAction.LaunchApp -> launchApp(act.packageName)
            is SpotlightAction.OpenTab -> runCatching { selectTab(LauncherTab.valueOf(act.tabName)) }
            is SpotlightAction.PreviewWallpaper -> {
                selectTab(LauncherTab.CUSTOMIZE)
                previewWallpaper(act.wallpaperId)
            }
            SpotlightAction.OpenWifiSettings -> openWifiSettings()
            SpotlightAction.OpenBluetoothSettings -> openBluetoothSettings()
            SpotlightAction.OpenDisplaySettings -> openDisplaySettings()
            SpotlightAction.OpenSoundSettings -> openSoundSettings()
            SpotlightAction.OpenDateSettings -> openSystemDateSettings()
            SpotlightAction.OpenSystemSettings -> openSystemSettings()
            SpotlightAction.OpenControlCenter -> openControlCenter()
            SpotlightAction.OpenSpeedTest -> openSpeedTest()
            is SpotlightAction.OpenMediaUri -> {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(act.uri)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    getApplication<Application>().startActivity(intent)
                }
            }
        }
    }

    fun clearRecentSearches() = viewModelScope.launch { prefsRepo.clearRecentSearches() }
    fun toggleSearchHistoryEnabled() = viewModelScope.launch {
        prefsRepo.setSearchHistoryEnabled(!latestPrefs.value.searchHistoryEnabled)
    }

    // Halo Control Center
    fun openControlCenter() {
        isSpotlightOpen.value = false
        volumePercent.value = readVolumePercent()
        isControlCenterOpen.value = true
        FeatureDiagnostics.markActive("HaloControlCenter")
    }

    fun closeControlCenter() {
        isControlCenterOpen.value = false
        FeatureDiagnostics.markReleased("HaloControlCenter")
    }

    private fun readVolumePercent(): Int {
        val am = audioManager ?: return 50
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return ((cur.toFloat() / max.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    fun adjustVolume(delta: Int) {
        val am = audioManager ?: return
        val dir = if (delta >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
        volumePercent.value = readVolumePercent()
    }

    fun toggleNightMode() = viewModelScope.launch {
        prefsRepo.setNightModeEnabled(!latestPrefs.value.nightModeEnabled)
    }

    fun cycleTheme() {
        val list = ThemePresets.all
        val idx = list.indexOfFirst { it.id == latestPrefs.value.themePresetId }
        val next = list[(idx + 1) % list.size]
        selectThemePreset(next.id)
    }

    fun cycleWallpaper() {
        val list = WallpaperCatalog.all
        val idx = list.indexOfFirst { it.info.id == latestPrefs.value.selectedBuiltInWallpaperId }
        val next = list[(idx + 1) % list.size]
        setBuiltInWallpaper(next.info.id)
    }

    fun cycleNavQuality() {
        val list = NavigationPerformanceMode.entries
        val idx = list.indexOf(latestPrefs.value.navigationPerformanceMode)
        setNavigationPerformanceMode(list[(idx + 1) % list.size])
    }

    fun togglePerformanceMode() {
        setPerformanceMode(!latestPrefs.value.performanceMode)
    }

    fun cycleSleepTimer() {
        val durations = listOf<Int?>(null, 15, 30, 45, 60, 120)
        val cur = sleepTimerMinutesRemaining.value
        val next = when {
            cur == null -> 15
            cur <= 15 -> 30
            cur <= 30 -> 45
            cur <= 45 -> 60
            cur <= 60 -> 120
            else -> null
        }
        sleepTimerJob?.cancel()
        sleepTimerMinutesRemaining.value = next
        if (next != null) {
            sleepTimerJob = viewModelScope.launch {
                var rem = next
                while (rem > 0) {
                    delay(60_000L)
                    rem--
                    sleepTimerMinutesRemaining.value = if (rem > 0) rem else null
                }
                isStandbyActive.value = true
                isControlCenterOpen.value = false
            }
        }
    }

    fun dismissStandby() {
        isStandbyActive.value = false
    }

    fun toggleControlCenterTile(type: ControlCenterTileType) {
        val updated = latestPrefs.value.controlCenterTiles.map {
            if (it.type == type) it.copy(enabled = !it.enabled) else it
        }
        viewModelScope.launch { prefsRepo.updateControlCenterTiles(updated) }
    }

    fun moveControlCenterTile(type: ControlCenterTileType, delta: Int) {
        val list = latestPrefs.value.controlCenterTiles.toMutableList()
        val idx = list.indexOfFirst { it.type == type }
        if (idx == -1) return
        val newIdx = (idx + delta).coerceIn(0, list.lastIndex)
        if (newIdx != idx) {
            val item = list.removeAt(idx)
            list.add(newIdx, item)
            viewModelScope.launch { prefsRepo.updateControlCenterTiles(list) }
        }
    }

    // Internet Speed Test
    fun openSpeedTest() {
        isControlCenterOpen.value = false
        isSpotlightOpen.value = false
        FeatureDiagnostics.markInitialized("InternetSpeedTest")
        speedTestHistory.value = speedTestRepo.loadHistory()
        isSpeedTestOpen.value = true
    }

    fun closeSpeedTest() {
        cancelSpeedTest()
        isSpeedTestOpen.value = false
        FeatureDiagnostics.markReleased("InternetSpeedTest")
    }

    fun toggleLightweightSpeedTest() {
        lightweightSpeedTest.value = !lightweightSpeedTest.value
    }

    fun startSpeedTest() {
        if (speedTestJob?.isActive == true) return
        speedTestJob = viewModelScope.launch {
            speedTestRepo.runSpeedTest(lightweightSpeedTest.value).collect { prog ->
                speedTestProgress.value = prog
                if (prog.phase == SpeedTestPhase.COMPLETED) {
                    speedTestHistory.value = speedTestRepo.loadHistory()
                }
            }
        }
    }

    fun cancelSpeedTest() {
        speedTestJob?.cancel()
        speedTestJob = null
        if (speedTestProgress.value.phase == SpeedTestPhase.LATENCY ||
            speedTestProgress.value.phase == SpeedTestPhase.DOWNLOAD ||
            speedTestProgress.value.phase == SpeedTestPhase.UPLOAD
        ) {
            speedTestProgress.value = speedTestProgress.value.copy(phase = SpeedTestPhase.CANCELLED)
        }
    }

    fun clearSpeedTestHistory() {
        speedTestRepo.clearHistory()
        speedTestHistory.value = emptyList()
    }

    // Halo Ambient Mode
    fun onUserInteraction() {
        lastInteractionMs.value = System.currentTimeMillis()
    }

    fun setForegroundResumed(resumed: Boolean) {
        isForegroundResumed = resumed
        if (resumed) {
            onUserInteraction()
        }
    }

    fun openAmbientMode() {
        isControlCenterOpen.value = false
        isSpotlightOpen.value = false
        FeatureDiagnostics.markActive("HaloAmbient")
        isAmbientModeOpen.value = true
    }

    fun closeAmbientMode() {
        isAmbientModeOpen.value = false
        FeatureDiagnostics.markReleased("HaloAmbient")
        onUserInteraction()
    }

    fun setAmbientPreset(preset: AmbientPreset) = viewModelScope.launch { prefsRepo.setAmbientPreset(preset) }
    fun setAmbientTimeoutMinutes(mins: Int) = viewModelScope.launch { prefsRepo.setAmbientTimeoutMinutes(mins) }
    fun setAmbientPixelShift(v: Boolean) = viewModelScope.launch { prefsRepo.setAmbientPixelShift(v) }
    fun setAmbientDimming(v: Float) = viewModelScope.launch { prefsRepo.setAmbientDimming(v) }
    fun setAmbientSlideshowSec(sec: Int) = viewModelScope.launch { prefsRepo.setAmbientSlideshowSec(sec) }
    fun setAmbientClockScale(v: Float) = viewModelScope.launch { prefsRepo.setAmbientClockScale(v) }
    fun setStartupAnimationPreset(preset: StartupAnimationPreset) =
        viewModelScope.launch { prefsRepo.setStartupAnimationPreset(preset) }

    // Halo Device Health (only monitors while dashboard is open)
    fun openDeviceHealth() {
        isControlCenterOpen.value = false
        isSpotlightOpen.value = false
        isDeviceHealthOpen.value = true
        FeatureDiagnostics.markActive("DeviceHealth")
        healthMonitorJob?.cancel()
        healthMonitorJob = viewModelScope.launch {
            deviceHealthRepo.observeHealth().collect { snap ->
                deviceHealthSnapshot.value = snap
            }
        }
    }

    fun closeDeviceHealth() {
        isDeviceHealthOpen.value = false
        healthMonitorJob?.cancel()
        healthMonitorJob = null
        FeatureDiagnostics.markReleased("DeviceHealth")
    }

    fun openStorageSettings() = deviceHealthRepo.openStorageSettings()

    // Halo Connect & Halo Remote
    fun toggleHaloConnect() {
        val next = !latestPrefs.value.haloConnectEnabled
        viewModelScope.launch { prefsRepo.setHaloConnectEnabled(next) }
    }

    fun regenerateConnectQr() {
        val token = connectAuthManager.generatePairingToken()
        val ip = NetworkAddressResolver.findLocalIpv4Address()
        val baseUrl = ip?.let { "http://$it:$connectPort" }
        haloConnectState.value = haloConnectState.value.copy(
            localUrl = baseUrl,
            pairingUrl = baseUrl?.let { "$it/?pair=$token" },
            devices = connectAuthManager.listDevices(),
        )
    }

    fun approvePairing(remember: Boolean) {
        val req = pendingPairingRequest.value ?: return
        connectAuthManager.approveRequest(req.requestId, remember)
        pendingPairingRequest.value = connectAuthManager.getFirstPendingRequest()
        refreshConnectDevices()
    }

    fun denyPairing() {
        val req = pendingPairingRequest.value ?: return
        connectAuthManager.denyRequest(req.requestId)
        pendingPairingRequest.value = connectAuthManager.getFirstPendingRequest()
    }

    fun revokeConnectedDevice(deviceId: String) {
        connectServer?.disconnectDevice(deviceId)
        connectAuthManager.revokeDevice(deviceId)
        refreshConnectDevices()
    }

    fun forgetAllConnectDevices() {
        connectServer?.closeAllSockets()
        connectAuthManager.forgetAllDevices()
        refreshConnectDevices()
    }

    private fun refreshConnectDevices() {
        haloConnectState.value = haloConnectState.value.copy(devices = connectAuthManager.listDevices())
    }

    private fun startHaloConnectServer() {
        if (connectServer != null) return
        viewModelScope.launch(Dispatchers.IO) {
            val listener = object : HaloRemoteCommandListener {
                override fun onRemoteCommand(type: String, payload: JSONObject) = handleRemoteCommand(type, payload)
                override fun onWallpaperUploaded(localFilePath: String, applyNow: Boolean) {
                    if (applyNow) setCustomWallpaperUri(Uri.fromFile(java.io.File(localFilePath)).toString())
                }
                override fun onPairingRequested(request: PairingRequest) {
                    pendingPairingRequest.value = request
                }
                override fun onPairingTokenConsumed() {
                    viewModelScope.launch { regenerateConnectQr() }
                }
                override fun currentTvName(): String = "${Build.MANUFACTURER} ${Build.MODEL}"
                override fun currentStateJson(includeApps: Boolean): JSONObject = buildRemoteStateJson(includeApps)
                override fun currentAppsVersion(): Int {
                    val apps = appsState.value.allApps
                    val prefs = themePrefsState.value.preferences
                    return (apps.size * 31 + prefs.pinnedPackages.hashCode()) * 31 + prefs.hiddenPackages.hashCode()
                }
                override fun getAppByPackage(packageName: String): AppInfo? =
                    appsState.value.allApps.firstOrNull { it.packageName == packageName }
            }

            var started = false
            for (p in 8765..8775) {
                val server = HaloConnectServer(getApplication(), p, connectAuthManager, listener)
                val ok = runCatching { server.start(60_000, false); true }.getOrDefault(false)
                if (ok) {
                    connectServer = server
                    connectPort = p
                    started = true
                    break
                }
            }
            val token = connectAuthManager.generatePairingToken()
            val ip = NetworkAddressResolver.findLocalIpv4Address()
            val baseUrl = ip?.let { "http://$it:$connectPort" }
            haloConnectState.value = HaloConnectUiState(
                enabled = true,
                serverRunning = started,
                localUrl = baseUrl,
                pairingUrl = baseUrl?.let { "$it/?pair=$token" },
                port = connectPort,
                devices = connectAuthManager.listDevices(),
            )
            if (started) {
                FeatureDiagnostics.markActive("HaloConnect")
                connectQrTimerJob?.cancel()
                connectQrTimerJob = viewModelScope.launch {
                    while (true) {
                        delay(60_000L)
                        connectAuthManager.expireStalePendingRequests()
                        pendingPairingRequest.value = connectAuthManager.getFirstPendingRequest()
                    }
                }
                viewModelScope.launch {
                    while (connectServer != null) {
                        delay(5 * 60_000L)
                        if (connectServer != null) regenerateConnectQr()
                    }
                }
            }
        }
    }

    private fun stopHaloConnectServer() {
        connectQrTimerJob?.cancel()
        connectQrTimerJob = null
        connectServer?.closeAllSockets()
        runCatching { connectServer?.stop() }
        connectServer = null
        pendingPairingRequest.value = null
        haloConnectState.value = HaloConnectUiState(enabled = false, devices = connectAuthManager.listDevices())
        FeatureDiagnostics.markReleased("HaloConnect")
    }

    private fun handleRemoteCommand(cmd: String, payload: JSONObject) {
        onUserInteraction()
        if (isAmbientModeOpen.value) closeAmbientMode()
        when (cmd) {
            "DPAD_UP" -> _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_UP)
            "DPAD_DOWN" -> _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_DOWN)
            "DPAD_LEFT" -> _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_LEFT)
            "DPAD_RIGHT" -> _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_RIGHT)
            "DPAD_CENTER" -> _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_DPAD_CENTER)
            "BACK" -> _remoteKeyEvents.tryEmit(KeyEvent.KEYCODE_BACK)
            "HOME" -> viewModelScope.launch {
                closeSpotlight()
                closeControlCenter()
                closeSpeedTest()
                closeDeviceHealth()
                selectTab(LauncherTab.HOME)
            }
            "VOLUME_UP" -> adjustVolume(1)
            "VOLUME_DOWN" -> adjustVolume(-1)
            "VOLUME_MUTE" -> audioManager?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, 0)
            "MEDIA_PLAY_PAUSE" -> mediaPlayPause()
            "MEDIA_NEXT" -> mediaNext()
            "MEDIA_PREV" -> mediaPrevious()
            "OPEN_SPOTLIGHT" -> openSpotlight()
            "OPEN_CONTROL_CENTER" -> openControlCenter()
            "OPEN_AMBIENT" -> openAmbientMode()
            "OPEN_HEALTH" -> openDeviceHealth()
            "OPEN_SPEEDTEST" -> openSpeedTest()
            "TEXT_INPUT" -> {
                if (!isSpotlightOpen.value) openSpotlight()
                onSpotlightQueryChange(payload.optString("text"))
            }
            "TEXT_SUBMIT" -> {
                val text = payload.optString("text")
                viewModelScope.launch {
                    if (!isSpotlightOpen.value) isSpotlightOpen.value = true
                    if (spotlightIndexDirty || spotlightIndex.value.isEmpty()) {
                        val apps = appsState.value.allApps
                        val widgets = themePrefsState.value.preferences.widgetConfigs
                        spotlightIndex.value = spotlightEngine.buildIndex(getApplication(), apps, widgets)
                        spotlightIndexDirty = false
                    }
                    spotlightQuery.value = text
                    val results = spotlightEngine.search(text, spotlightIndex.value)
                    spotlightResults.value = results
                    val first = results.values.flatten().firstOrNull()
                    if (first != null) executeSpotlightItem(first)
                }
            }
            "LAUNCH_APP" -> launchApp(payload.optString("packageName"))
            "TOGGLE_PIN" -> togglePin(payload.optString("packageName"))
            "REORDER_PIN" -> movePinnedApp(payload.optString("packageName"), payload.optInt("delta", 0))
            "TOGGLE_HIDE" -> toggleHidden(payload.optString("packageName"))
            "SET_THEME" -> selectThemePreset(payload.optString("id"))
            "SET_WALLPAPER" -> setBuiltInWallpaper(payload.optString("id"))
            "TOGGLE_CARD_STYLE" -> {
                val next = if (latestPrefs.value.appCardStyle == AppCardStyle.ORIGINAL_BANNERS) {
                    AppCardStyle.GLASS_CARDS
                } else {
                    AppCardStyle.ORIGINAL_BANNERS
                }
                setAppCardStyle(next)
            }
            "CYCLE_NAV_MODE" -> cycleNavQuality()
            "RESET_APPEARANCE" -> viewModelScope.launch {
                prefsRepo.setThemePreset("frosted_light")
                prefsRepo.setCornerRadiusDp(ThemePresets.frostedLight.cornerRadiusDp)
                prefsRepo.setWallpaperMode(WallpaperMode.PRESET)
                prefsRepo.setAppCardStyle(AppCardStyle.ORIGINAL_BANNERS)
            }
            "START_SPEEDTEST" -> {
                openSpeedTest()
                startSpeedTest()
            }
        }
    }

    private fun buildRemoteStateJson(includeApps: Boolean): JSONObject {
        val apps = appsState.value
        val tp = themePrefsState.value
        val prefs = tp.preferences
        val sp = speedTestProgress.value

        return JSONObject().apply {
            put("activeThemeId", prefs.themePresetId)
            put("isLightTheme", tp.activeTheme.isLight)
            put("activeWallpaperId", prefs.selectedBuiltInWallpaperId)
            put("appCardStyle", prefs.appCardStyle.label)
            put("navMode", prefs.navigationPerformanceMode.label)
            if (includeApps) {
                val pinnedSet = prefs.pinnedPackages.toSet()
                val hiddenSet = prefs.hiddenPackages
                val appsArr = JSONArray()
                apps.allApps.forEach { app ->
                    appsArr.put(
                        JSONObject().apply {
                            put("packageName", app.packageName)
                            put("label", app.label)
                            put("isTvApp", app.isTvApp)
                            put("pinned", pinnedSet.contains(app.packageName))
                            put("hidden", hiddenSet.contains(app.packageName))
                        }
                    )
                }
                put("apps", appsArr)
            }
            val themesArr = JSONArray()
            ThemePresets.all.forEach { t ->
                themesArr.put(JSONObject().apply { put("id", t.id); put("name", t.name) })
            }
            val wpArr = JSONArray()
            WallpaperCatalog.all.forEach { w ->
                wpArr.put(JSONObject().apply { put("id", w.info.id); put("name", w.info.name) })
            }
            put("themes", themesArr)
            put("wallpapers", wpArr)
            put("speedTest", JSONObject().apply {
                put("phase", sp.phase.name)
                put("downloadMbps", String.format(Locale.US, "%.1f", sp.downloadMbps))
                put("uploadMbps", String.format(Locale.US, "%.1f", sp.uploadMbps))
                put("latencyMs", sp.latencyMs)
            })
        }
    }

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

    fun openBluetoothSettings() {
        runCatching {
            getApplication<Application>().startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openDisplaySettings() {
        runCatching {
            getApplication<Application>().startActivity(
                Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openSoundSettings() {
        runCatching {
            getApplication<Application>().startActivity(
                Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
