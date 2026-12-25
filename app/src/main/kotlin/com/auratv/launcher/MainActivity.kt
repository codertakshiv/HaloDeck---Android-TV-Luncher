package com.auratv.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auratv.launcher.ui.LauncherTab
import com.auratv.launcher.ui.LauncherViewModel
import com.auratv.launcher.ui.apps.AppDrawerScreen
import com.auratv.launcher.ui.components.AmbientWallpaper
import com.auratv.launcher.ui.components.AppActionDialog
import com.auratv.launcher.ui.components.TopStatusBar
import com.auratv.launcher.ui.home.HomeScreen
import com.auratv.launcher.ui.settings.CustomizeScreen
import com.auratv.launcher.ui.theme.AuraTVTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BackHandler(enabled = uiState.selectedAppForMenu != null || uiState.activeTab != LauncherTab.HOME) {
                when {
                    uiState.selectedAppForMenu != null -> viewModel.dismissAppMenu()
                    uiState.activeTab != LauncherTab.HOME -> viewModel.selectTab(LauncherTab.HOME)
                }
            }

            AuraTVTheme(accentColor = uiState.activeTheme.accentColor) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AmbientWallpaper(
                        themePreset = uiState.activeTheme,
                        customWallpaperUri = uiState.preferences.customWallpaperUri,
                        blurAmount = uiState.preferences.blurAmount,
                        dimAmount = uiState.preferences.dimAmount,
                    )

                    Column(modifier = Modifier.fillMaxSize()) {
                        TopStatusBar(
                            activeTab = uiState.activeTab,
                            systemStatus = uiState.systemStatus,
                            themePreset = uiState.activeTheme,
                            onSelectTab = viewModel::selectTab,
                            onOpenWifiSettings = viewModel::openWifiSettings,
                            onOpenSystemSettings = viewModel::openSystemSettings,
                        )

                        Crossfade(
                            targetState = uiState.activeTab,
                            modifier = Modifier.weight(1f),
                            label = "launcher_tab",
                        ) { tab ->
                            when (tab) {
                                LauncherTab.HOME -> HomeScreen(
                                    uiState = uiState,
                                    onLaunchApp = { viewModel.launchApp(it.packageName) },
                                    onOpenAppMenu = viewModel::openAppMenu,
                                    onLaunchProgram = viewModel::launchProgram,
                                    onNavigateTab = viewModel::selectTab,
                                )

                                LauncherTab.APPS -> AppDrawerScreen(
                                    uiState = uiState,
                                    onLaunchApp = { viewModel.launchApp(it.packageName) },
                                    onOpenAppMenu = viewModel::openAppMenu,
                                )

                                LauncherTab.CUSTOMIZE -> CustomizeScreen(
                                    uiState = uiState,
                                    onSelectTheme = viewModel::selectThemePreset,
                                    onSetCustomWallpaper = viewModel::setCustomWallpaperUri,
                                    onSetBlurAmount = viewModel::setBlurAmount,
                                    onSetDimAmount = viewModel::setDimAmount,
                                    onSetUse24HourClock = viewModel::setUse24HourClock,
                                    onSetShowWatchNext = viewModel::setShowWatchNext,
                                    onSetShowDemoChannels = viewModel::setShowDemoChannels,
                                    onOpenHomeSettings = viewModel::openHomeLauncherSettings,
                                )
                            }
                        }
                    }

                    uiState.selectedAppForMenu?.let { app ->
                        val pkg = app.packageName
                        AppActionDialog(
                            app = app,
                            isPinned = uiState.preferences.pinnedPackages.contains(pkg),
                            isHidden = uiState.preferences.hiddenPackages.contains(pkg),
                            themePreset = uiState.activeTheme,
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
