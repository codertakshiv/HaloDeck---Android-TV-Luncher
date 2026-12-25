package com.auratv.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auratv.launcher.ui.LauncherTab
import com.auratv.launcher.ui.LauncherViewModel
import com.auratv.launcher.ui.apps.AppDrawerScreen
import com.auratv.launcher.ui.components.AmbientWallpaper
import com.auratv.launcher.ui.components.AppActionDialog
import com.auratv.launcher.ui.components.DashboardHeader
import com.auratv.launcher.ui.components.SideNavRail
import com.auratv.launcher.ui.home.HomeScreen
import com.auratv.launcher.ui.settings.CustomizeScreen
import com.auratv.launcher.ui.theme.AuraTVTheme
import com.auratv.launcher.ui.widgets.WidgetManagerScreen

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val prefs = uiState.preferences
            val theme = uiState.activeTheme

            BackHandler(enabled = uiState.selectedAppForMenu != null || uiState.activeTab != LauncherTab.HOME) {
                when {
                    uiState.selectedAppForMenu != null -> viewModel.dismissAppMenu()
                    uiState.activeTab != LauncherTab.HOME -> viewModel.selectTab(LauncherTab.HOME)
                }
            }

            AuraTVTheme(accentColor = theme.accentColor) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AmbientWallpaper(
                        themePreset = theme,
                        preferences = prefs,
                        applyGlassBlur = false,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = if (prefs.hideSidebar) 20.dp else 0.dp,
                                end = 20.dp,
                                top = 16.dp,
                                bottom = 16.dp,
                            ),
                    ) {
                        if (!prefs.hideSidebar) {
                            SideNavRail(
                                activeTab = uiState.activeTab,
                                themePreset = theme,
                                preferences = prefs,
                                onSelectTab = viewModel::selectTab,
                            )
                        }

                        // Transparent main container so widgets, cards & sidebar float directly above the wallpaper
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            DashboardHeader(
                                showWidgets = prefs.showWidgets,
                                systemStatus = uiState.systemStatus,
                                themePreset = theme,
                                onToggleWidgets = { viewModel.selectTab(LauncherTab.WIDGETS) },
                                onOpenWifiSettings = viewModel::openWifiSettings,
                                onOpenSystemSettings = viewModel::openSystemSettings,
                            )

                            val animMs = (180f / prefs.animationSpeed.coerceIn(0.5f, 1.5f)).toInt()
                            Crossfade(
                                targetState = uiState.activeTab,
                                animationSpec = tween(durationMillis = animMs),
                                modifier = Modifier.weight(1f),
                                label = "launcher_tab",
                            ) { tab ->
                                when (tab) {
                                    LauncherTab.HOME -> HomeScreen(
                                        uiState = uiState,
                                        onLaunchApp = { viewModel.launchApp(it.packageName) },
                                        onOpenAppMenu = viewModel::openAppMenu,
                                        onAppFocused = viewModel::onAppFocused,
                                        onMediaPlayPause = viewModel::mediaPlayPause,
                                        onMediaNext = viewModel::mediaNext,
                                        onMediaPrevious = viewModel::mediaPrevious,
                                        onOpenMediaAccess = viewModel::openMediaAccessSettings,
                                    )

                                    LauncherTab.APPS -> AppDrawerScreen(
                                        uiState = uiState,
                                        onLaunchApp = { viewModel.launchApp(it.packageName) },
                                        onOpenAppMenu = viewModel::openAppMenu,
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

                                    LauncherTab.CUSTOMIZE -> CustomizeScreen(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                    )
                                }
                            }
                        }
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
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshChannels()
    }
}
