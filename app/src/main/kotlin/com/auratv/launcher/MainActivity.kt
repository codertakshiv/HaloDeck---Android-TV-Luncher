package com.auratv.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.auratv.launcher.data.PerformancePreset
import com.auratv.launcher.data.StartupAnimationPreset
import com.auratv.launcher.data.WallpaperCatalog
import com.auratv.launcher.ui.LauncherTab
import com.auratv.launcher.ui.LauncherViewModel
import com.auratv.launcher.ui.ambient.HaloAmbientOverlay
import com.auratv.launcher.ui.apps.AppDrawerScreen
import com.auratv.launcher.ui.components.AmbientWallpaper
import com.auratv.launcher.ui.components.AppActionDialog
import com.auratv.launcher.ui.components.ColdStartTracker
import com.auratv.launcher.ui.components.DashboardHeader
import com.auratv.launcher.ui.components.GlassBox
import com.auratv.launcher.ui.components.SideNavRail
import com.auratv.launcher.ui.components.StartupAnimationOverlay
import com.auratv.launcher.ui.connect.HaloConnectScreen
import com.auratv.launcher.ui.connect.PairingApprovalDialog
import com.auratv.launcher.ui.controlcenter.HaloControlCenterOverlay
import com.auratv.launcher.ui.health.DeviceHealthOverlay
import com.auratv.launcher.ui.home.HomeScreen
import com.auratv.launcher.ui.settings.CustomizeScreen
import com.auratv.launcher.ui.speedtest.SpeedTestOverlay
import com.auratv.launcher.ui.spotlight.HaloSpotlightOverlay
import com.auratv.launcher.ui.theme.AuraTVTheme
import com.auratv.launcher.ui.widgets.WidgetManagerScreen

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    @OptIn(ExperimentalTvMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val prefs = uiState.preferences
            val theme = uiState.activeTheme
            val homeGridState = rememberLazyGridState()
            val appsGridState = rememberLazyGridState()
            val favGridState = rememberLazyGridState()
            var isSidebarExpanded by remember { mutableStateOf(false) }
            val contentFocusRequester = remember { FocusRequester() }
            val railFocusRequester = remember { FocusRequester() }
            var appsLastFocused by remember { mutableStateOf<String?>(null) }
            var favLastFocused by remember { mutableStateOf<String?>(null) }
            var focusRestoreTrigger by remember { mutableStateOf(0) }

            val spotlightOpen by viewModel.isSpotlightOpen.collectAsStateWithLifecycle()
            val spotlightQuery by viewModel.spotlightQuery.collectAsStateWithLifecycle()
            val spotlightResults by viewModel.spotlightResults.collectAsStateWithLifecycle()

            val controlCenterOpen by viewModel.isControlCenterOpen.collectAsStateWithLifecycle()
            val volumePercent by viewModel.volumePercent.collectAsStateWithLifecycle()
            val sleepRemaining by viewModel.sleepTimerMinutesRemaining.collectAsStateWithLifecycle()
            val standbyActive by viewModel.isStandbyActive.collectAsStateWithLifecycle()

            val speedTestOpen by viewModel.isSpeedTestOpen.collectAsStateWithLifecycle()
            val speedProgress by viewModel.speedTestProgress.collectAsStateWithLifecycle()
            val speedHistory by viewModel.speedTestHistory.collectAsStateWithLifecycle()
            val speedLightweight by viewModel.lightweightSpeedTest.collectAsStateWithLifecycle()

            val deviceHealthOpen by viewModel.isDeviceHealthOpen.collectAsStateWithLifecycle()
            val deviceHealthSnapshot by viewModel.deviceHealthSnapshot.collectAsStateWithLifecycle()
            val ambientModeOpen by viewModel.isAmbientModeOpen.collectAsStateWithLifecycle()
            val clockStatus by viewModel.clockStatus.collectAsStateWithLifecycle()
            val haloConnectState by viewModel.haloConnectState.collectAsStateWithLifecycle()
            val pendingPairing by viewModel.pendingPairingRequest.collectAsStateWithLifecycle()

            val anyOverlayOpen = spotlightOpen || controlCenterOpen || speedTestOpen ||
                deviceHealthOpen || ambientModeOpen || uiState.selectedAppForMenu != null
            var wasOverlayOpen by remember { mutableStateOf(false) }
            LaunchedEffect(anyOverlayOpen) {
                if (wasOverlayOpen && !anyOverlayOpen) {
                    focusRestoreTrigger++
                }
                wasOverlayOpen = anyOverlayOpen
            }

            LaunchedEffect(Unit) {
                viewModel.remoteKeyEvents.collect { keyCode ->
                    window.decorView.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode))
                    window.decorView.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode))
                }
            }

            var showStartup by remember {
                val shouldPlay = savedInstanceState == null &&
                    !ColdStartTracker.hasPlayed &&
                    prefs.startupAnimationPreset != StartupAnimationPreset.DISABLED &&
                    !prefs.performanceMode
                ColdStartTracker.hasPlayed = true
                mutableStateOf(shouldPlay)
            }

            BackHandler(
                enabled = ambientModeOpen ||
                    deviceHealthOpen ||
                    standbyActive ||
                    speedTestOpen ||
                    controlCenterOpen ||
                    spotlightOpen ||
                    uiState.previewWallpaperId != null ||
                    uiState.selectedAppForMenu != null ||
                    uiState.activeTab != LauncherTab.HOME,
            ) {
                when {
                    ambientModeOpen -> viewModel.closeAmbientMode()
                    deviceHealthOpen -> viewModel.closeDeviceHealth()
                    standbyActive -> viewModel.dismissStandby()
                    speedTestOpen -> viewModel.closeSpeedTest()
                    controlCenterOpen -> viewModel.closeControlCenter()
                    spotlightOpen -> viewModel.closeSpotlight()
                    uiState.previewWallpaperId != null -> viewModel.previewWallpaper(null)
                    uiState.selectedAppForMenu != null -> viewModel.dismissAppMenu()
                    uiState.activeTab != LauncherTab.HOME -> viewModel.selectTab(LauncherTab.HOME)
                }
            }

            AuraTVTheme(themePreset = theme, accentColor = theme.accentColor) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onKeyEvent { event ->
                            viewModel.onUserInteraction()
                            if (!ambientModeOpen &&
                                event.type == KeyEventType.KeyUp &&
                                (event.key == Key.Search || event.key == Key.F3)
                            ) {
                                viewModel.openSpotlight()
                                true
                            } else {
                                false
                            }
                        },
                ) {
                    AmbientWallpaper(
                        themePreset = theme,
                        preferences = prefs,
                        previewWallpaperId = uiState.previewWallpaperId,
                        applyGlassBlur = false,
                    )

                    if (uiState.previewWallpaperId != null) {
                        // Full-screen Wallpaper Preview Overlay
                        val previewAsset = WallpaperCatalog.findById(uiState.previewWallpaperId!!)
                        val applyFocus = remember { FocusRequester() }
                        LaunchedEffect(uiState.previewWallpaperId) {
                            runCatching { applyFocus.requestFocus() }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                        ) {
                            GlassBox(
                                preferences = prefs,
                                opacity = 0.25f,
                                isBrightWallpaper = true,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 16.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Text(
                                        text = "${previewAsset.info.name} (${previewAsset.info.category.label})",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    PreviewActionBtn(
                                        label = "Apply Wallpaper",
                                        accent = theme.accentColor,
                                        modifier = Modifier.focusRequester(applyFocus),
                                        onClick = {
                                            viewModel.setBuiltInWallpaper(previewAsset.info.id)
                                            viewModel.previewWallpaper(null)
                                        },
                                    )
                                    PreviewActionBtn(
                                        label = "Reset to Default",
                                        accent = theme.accentColor,
                                        onClick = {
                                            viewModel.setWallpaperPresetMode()
                                            viewModel.previewWallpaper(null)
                                        },
                                    )
                                    PreviewActionBtn(
                                        label = "Cancel",
                                        accent = theme.accentColor,
                                        onClick = { viewModel.previewWallpaper(null) },
                                    )
                                }
                            }
                        }
                    } else {
                        // Main content area with fixed left margin so overlay sidebar never shifts the grid
                        val startPadding = if (prefs.hideSidebar) 20.dp else 86.dp
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = startPadding, end = 20.dp, top = 16.dp, bottom = 16.dp),
                        ) {
                            DashboardHeader(
                                showWidgets = prefs.showWidgets,
                                showClock = prefs.showClock,
                                systemStatus = clockStatus,
                                themePreset = theme,
                                onToggleWidgets = { viewModel.selectTab(LauncherTab.WIDGETS) },
                                onOpenSearch = viewModel::openSpotlight,
                                onOpenControlCenter = viewModel::openControlCenter,
                                onOpenWifiSettings = viewModel::openWifiSettings,
                                onOpenSystemSettings = viewModel::openSystemSettings,
                            )

                            val navPerf = prefs.navigationPerformanceMode
                            Crossfade(
                                targetState = uiState.activeTab,
                                animationSpec = tween(durationMillis = navPerf.pageTransitionMs),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(contentFocusRequester),
                                label = "launcher_tab",
                            ) { tab ->
                                when (tab) {
                                    LauncherTab.HOME -> HomeScreen(
                                        uiState = uiState,
                                        gridState = homeGridState,
                                        onLaunchApp = { viewModel.launchApp(it.packageName) },
                                        onOpenAppMenu = viewModel::openAppMenu,
                                        onAppFocused = viewModel::onAppFocused,
                                        onMediaPlayPause = viewModel::mediaPlayPause,
                                        onMediaNext = viewModel::mediaNext,
                                        onMediaPrevious = viewModel::mediaPrevious,
                                        onOpenMediaAccess = viewModel::openMediaAccessSettings,
                                        onMoveLeftToSidebar = { runCatching { railFocusRequester.requestFocus() } },
                                        focusRestoreTrigger = focusRestoreTrigger,
                                    )

                                    LauncherTab.APPS -> AppDrawerScreen(
                                        uiState = uiState,
                                        favoritesOnly = false,
                                        gridState = appsGridState,
                                        lastFocusedPackage = appsLastFocused,
                                        onAppFocused = { appsLastFocused = it },
                                        onLaunchApp = { viewModel.launchApp(it.packageName) },
                                        onOpenAppMenu = viewModel::openAppMenu,
                                        onMoveLeftToSidebar = { runCatching { railFocusRequester.requestFocus() } },
                                        focusRestoreTrigger = focusRestoreTrigger,
                                    )

                                    LauncherTab.FAVORITES -> AppDrawerScreen(
                                        uiState = uiState,
                                        favoritesOnly = true,
                                        gridState = favGridState,
                                        lastFocusedPackage = favLastFocused,
                                        onAppFocused = { favLastFocused = it },
                                        onLaunchApp = { viewModel.launchApp(it.packageName) },
                                        onOpenAppMenu = viewModel::openAppMenu,
                                        onMoveLeftToSidebar = { runCatching { railFocusRequester.requestFocus() } },
                                        focusRestoreTrigger = focusRestoreTrigger,
                                    )

                                    LauncherTab.WIDGETS -> WidgetManagerScreen(
                                        uiState = uiState,
                                        onToggleDashboardWidgets = viewModel::toggleWidgets,
                                        onToggleWidgetEnabled = viewModel::toggleWidgetEnabled,
                                        onCycleWidgetSize = viewModel::cycleWidgetSize,
                                        onMoveWidget = viewModel::moveWidget,
                                        onSearchCity = viewModel::searchWeatherCity,
                                        onSelectCity = viewModel::selectWeatherCity,
                                        onRefreshWeather = viewModel::refreshWeather,
                                    )

                                    LauncherTab.CONNECT -> HaloConnectScreen(
                                        connectState = haloConnectState,
                                        themePreset = theme,
                                        onToggleEnabled = viewModel::toggleHaloConnect,
                                        onRegenerateQr = viewModel::regenerateConnectQr,
                                        onRevokeDevice = viewModel::revokeConnectedDevice,
                                        onForgetAll = viewModel::forgetAllConnectDevices,
                                    )

                                    LauncherTab.CUSTOMIZE -> CustomizeScreen(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                    )
                                }
                            }
                        }

                        // Subtle dimming overlay over main content when expanded sidebar is active
                        if (isSidebarExpanded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(10f)
                                    .background(Color.Black.copy(alpha = 0.48f))
                            )
                        }

                        // Floating overlay sidebar rendered above all other elements
                        if (!prefs.hideSidebar) {
                            SideNavRail(
                                activeTab = uiState.activeTab,
                                themePreset = theme,
                                preferences = prefs,
                                isBrightWallpaper = uiState.isBrightWallpaper,
                                onSelectTab = viewModel::selectTab,
                                onOpenSystemSettings = viewModel::openSystemSettings,
                                onExpandedChanged = { isSidebarExpanded = it },
                                onMoveRightToContent = {
                                    when (uiState.activeTab) {
                                        LauncherTab.HOME, LauncherTab.APPS, LauncherTab.FAVORITES -> focusRestoreTrigger++
                                        else -> runCatching { contentFocusRequester.requestFocus() }
                                    }
                                },
                                railFocusRequester = railFocusRequester,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .zIndex(20f)
                                    .padding(top = 16.dp, bottom = 16.dp),
                            )
                        }

                        uiState.selectedAppForMenu?.let { app ->
                            val pkg = app.packageName
                            AppActionDialog(
                                app = app,
                                isPinned = prefs.pinnedPackages.contains(pkg),
                                isHidden = prefs.hiddenPackages.contains(pkg),
                                themePreset = theme,
                                onOpen = { viewModel.launchApp(pkg) },
                                onTogglePin = { viewModel.togglePin(pkg) },
                                onMoveLeft = { viewModel.movePinnedApp(pkg, -1) },
                                onMoveRight = { viewModel.movePinnedApp(pkg, 1) },
                                onToggleHidden = { viewModel.toggleHidden(pkg) },
                                onAppInfo = { viewModel.openAppInfo(pkg) },
                                onUninstall = { viewModel.uninstallApp(pkg) },
                                onDismiss = viewModel::dismissAppMenu,
                            )
                        }

                        if (spotlightOpen) {
                            Box(modifier = Modifier.fillMaxSize().zIndex(30f)) {
                                HaloSpotlightOverlay(
                                    query = spotlightQuery,
                                    resultsByCategory = spotlightResults,
                                    recentSearches = prefs.recentSearches,
                                    searchHistoryEnabled = prefs.searchHistoryEnabled,
                                    suggestedApps = uiState.visibleApps,
                                    themePreset = theme,
                                    onQueryChange = viewModel::onSpotlightQueryChange,
                                    onSelectItem = viewModel::executeSpotlightItem,
                                    onSelectRecent = viewModel::onSpotlightQueryChange,
                                    onClearHistory = viewModel::clearRecentSearches,
                                    onToggleHistoryEnabled = viewModel::toggleSearchHistoryEnabled,
                                    onLaunchSuggestedApp = {
                                        viewModel.closeSpotlight()
                                        viewModel.launchApp(it.packageName)
                                    },
                                    onDismiss = viewModel::closeSpotlight,
                                )
                            }
                        }

                        if (controlCenterOpen) {
                            Box(modifier = Modifier.fillMaxSize().zIndex(35f)) {
                                HaloControlCenterOverlay(
                                    uiState = uiState,
                                    volumePercent = volumePercent,
                                    sleepTimerMinutesRemaining = sleepRemaining,
                                    onAdjustVolume = viewModel::adjustVolume,
                                    onMediaPlayPause = viewModel::mediaPlayPause,
                                    onToggleNightMode = viewModel::toggleNightMode,
                                    onCycleTheme = viewModel::cycleTheme,
                                    onCycleWallpaper = viewModel::cycleWallpaper,
                                    onCycleNavQuality = viewModel::cycleNavQuality,
                                    onTogglePerformanceMode = viewModel::togglePerformanceMode,
                                    onCycleSleepTimer = viewModel::cycleSleepTimer,
                                    onOpenSpeedTest = viewModel::openSpeedTest,
                                    onOpenAmbientMode = viewModel::openAmbientMode,
                                    onOpenDeviceHealth = viewModel::openDeviceHealth,
                                    onOpenHaloConnect = {
                                        viewModel.closeControlCenter()
                                        viewModel.selectTab(LauncherTab.CONNECT)
                                    },
                                    onOpenWifiSettings = viewModel::openWifiSettings,
                                    onOpenBluetoothSettings = viewModel::openBluetoothSettings,
                                    onOpenDisplaySettings = viewModel::openDisplaySettings,
                                    onOpenSoundSettings = viewModel::openSoundSettings,
                                    onOpenSystemSettings = viewModel::openSystemSettings,
                                    onToggleTileEnabled = viewModel::toggleControlCenterTile,
                                    onMoveTile = viewModel::moveControlCenterTile,
                                    onDismiss = viewModel::closeControlCenter,
                                )
                            }
                        }

                        if (speedTestOpen) {
                            Box(modifier = Modifier.fillMaxSize().zIndex(40f)) {
                                SpeedTestOverlay(
                                    progress = speedProgress,
                                    history = speedHistory,
                                    lightweightMode = speedLightweight,
                                    themePreset = theme,
                                    onToggleLightweight = viewModel::toggleLightweightSpeedTest,
                                    onStartTest = viewModel::startSpeedTest,
                                    onCancelTest = viewModel::cancelSpeedTest,
                                    onClearHistory = viewModel::clearSpeedTestHistory,
                                    onDismiss = viewModel::closeSpeedTest,
                                )
                            }
                        }

                        if (standbyActive) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(50f)
                                    .background(Color.Black.copy(alpha = 0.94f))
                                    .focusable()
                                    .clickable { viewModel.dismissStandby() }
                                    .onKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyUp) {
                                            viewModel.dismissStandby()
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "HaloDeck Standby Mode",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Light,
                                    )
                                    Text(
                                        text = "Press any button to wake",
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                        }

                        if (deviceHealthOpen) {
                            Box(modifier = Modifier.fillMaxSize().zIndex(45f)) {
                                DeviceHealthOverlay(
                                    health = deviceHealthSnapshot,
                                    latestSpeedTest = speedHistory.firstOrNull(),
                                    themePreset = theme,
                                    onOpenSpeedTest = {
                                        viewModel.closeDeviceHealth()
                                        viewModel.openSpeedTest()
                                    },
                                    onOpenStorageSettings = viewModel::openStorageSettings,
                                    onDismiss = viewModel::closeDeviceHealth,
                                )
                            }
                        }

                        if (ambientModeOpen) {
                            Box(modifier = Modifier.fillMaxSize().zIndex(55f)) {
                                HaloAmbientOverlay(
                                    preferences = prefs,
                                    themePreset = theme,
                                    clockStatus = clockStatus,
                                    weatherInfo = uiState.weatherInfo,
                                    mediaPlayback = uiState.mediaPlayback,
                                    onDismiss = viewModel::closeAmbientMode,
                                )
                            }
                        }

                        if (showStartup) {
                            Box(modifier = Modifier.fillMaxSize().zIndex(60f)) {
                                StartupAnimationOverlay(
                                    preset = prefs.startupAnimationPreset,
                                    performanceMode = prefs.performanceMode,
                                    themePreset = theme,
                                    onFinished = { showStartup = false },
                                )
                            }
                        }

                        pendingPairing?.let { req ->
                            Box(modifier = Modifier.fillMaxSize().zIndex(65f)) {
                                PairingApprovalDialog(
                                    request = req,
                                    themePreset = theme,
                                    onAllowRemember = { viewModel.approvePairing(remember = true) },
                                    onAllowOnce = { viewModel.approvePairing(remember = false) },
                                    onDeny = viewModel::denyPairing,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.setForegroundResumed(true)
        viewModel.refreshChannels()
        viewModel.syncTimeNow()
    }

    override fun onPause() {
        super.onPause()
        viewModel.setForegroundResumed(false)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        com.auratv.launcher.data.AppIconCache.onTrimMemory(level)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PreviewActionBtn(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.16f),
            focusedContainerColor = accent,
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)), shape = RoundedCornerShape(12.dp)),
            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(12.dp)),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}
