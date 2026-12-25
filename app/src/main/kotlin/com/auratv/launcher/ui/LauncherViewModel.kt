package com.auratv.launcher.ui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.data.AppRepository
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.LauncherPreferencesRepository
import com.auratv.launcher.data.SystemStatus
import com.auratv.launcher.data.SystemStatusRepository
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.ThemePresets
import com.auratv.launcher.data.TvChannelRow
import com.auratv.launcher.data.TvChannelsRepository
import com.auratv.launcher.data.TvProgramItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LauncherTab {
    HOME,
    APPS,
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
    val selectedAppForMenu: AppInfo? = null,
    val isUsingDemoChannels: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepo = AppRepository(application)
    private val prefsRepo = LauncherPreferencesRepository(application)
    private val channelsRepo = TvChannelsRepository(application)
    private val statusRepo = SystemStatusRepository(application)

    private val activeTab = MutableStateFlow(LauncherTab.HOME)
    private val selectedAppForMenu = MutableStateFlow<AppInfo?>(null)
    private val realWatchNext = MutableStateFlow<List<TvProgramItem>>(emptyList())
    private val realChannels = MutableStateFlow<List<TvChannelRow>>(emptyList())

    private val systemStatusFlow = prefsRepo.preferences
        .map { it.use24HourClock }
        .distinctUntilChanged()
        .flatMapLatest { use24h -> statusRepo.observeStatus(use24h) }

    init {
        refreshChannels()
        viewModelScope.launch {
            val apps = appRepo.loadInstalledApps()
            val defaults = apps.filter { it.isTvApp }.take(6).ifEmpty { apps.take(6) }.map { it.packageName }
            prefsRepo.setInitialPinnedIfEmpty(defaults)
        }
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        activeTab,
        appRepo.observeInstalledApps(),
        prefsRepo.preferences,
        systemStatusFlow,
        selectedAppForMenu,
        realWatchNext,
        realChannels,
    ) { values ->
        val tab = values[0] as LauncherTab
        @Suppress("UNCHECKED_CAST")
        val apps = values[1] as List<AppInfo>
        val prefs = values[2] as LauncherPreferences
        val status = values[3] as SystemStatus
        val menuApp = values[4] as AppInfo?
        @Suppress("UNCHECKED_CAST")
        val watchNextReal = values[5] as List<TvProgramItem>
        @Suppress("UNCHECKED_CAST")
        val channelsReal = values[6] as List<TvChannelRow>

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

        LauncherUiState(
            activeTab = tab,
            allApps = apps,
            visibleApps = visible,
            pinnedApps = pinned,
            hiddenApps = hidden,
            watchNextItems = watchNext,
            channelRows = channels,
            preferences = prefs,
            activeTheme = ThemePresets.findById(prefs.themePresetId),
            systemStatus = status,
            selectedAppForMenu = menuApp,
            isUsingDemoChannels = useDemo,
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

    fun selectTab(tab: LauncherTab) {
        activeTab.value = tab
    }

    fun openAppMenu(app: AppInfo) {
        selectedAppForMenu.value = app
    }

    fun dismissAppMenu() {
        selectedAppForMenu.value = null
    }

    fun launchApp(packageName: String) {
        appRepo.launchApp(packageName)
    }

    fun launchProgram(item: TvProgramItem) {
        channelsRepo.launchProgram(item) { pkg -> appRepo.launchApp(pkg) }
    }

    fun togglePin(packageName: String) {
        viewModelScope.launch { prefsRepo.togglePin(packageName) }
    }

    fun movePinnedApp(packageName: String, delta: Int) {
        viewModelScope.launch { prefsRepo.movePinnedApp(packageName, delta) }
    }

    fun toggleHidden(packageName: String) {
        viewModelScope.launch { prefsRepo.toggleHidden(packageName) }
    }

    fun openAppInfo(packageName: String) {
        appRepo.openAppInfo(packageName)
    }

    fun uninstallApp(packageName: String) {
        appRepo.uninstallApp(packageName)
    }

    fun selectThemePreset(presetId: String) {
        viewModelScope.launch { prefsRepo.setThemePreset(presetId) }
    }

    fun setCustomWallpaperUri(uri: String?) {
        viewModelScope.launch { prefsRepo.setCustomWallpaperUri(uri) }
    }

    fun setBlurAmount(amount: Float) {
        viewModelScope.launch { prefsRepo.setBlurAmount(amount) }
    }

    fun setDimAmount(amount: Float) {
        viewModelScope.launch { prefsRepo.setDimAmount(amount) }
    }

    fun setUse24HourClock(use24h: Boolean) {
        viewModelScope.launch { prefsRepo.setUse24HourClock(use24h) }
    }

    fun setShowWatchNext(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowWatchNext(show) }
    }

    fun setShowDemoChannels(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowDemoChannels(show) }
    }

    fun openSystemSettings() {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { getApplication<Application>().startActivity(intent) }
    }

    fun openWifiSettings() {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { getApplication<Application>().startActivity(intent) }
    }

    fun openHomeLauncherSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { getApplication<Application>().startActivity(intent) }
    }
}
