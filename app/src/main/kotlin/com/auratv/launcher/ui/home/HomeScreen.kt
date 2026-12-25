package com.auratv.launcher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.ui.LauncherUiState
import com.auratv.launcher.ui.components.AppCard
import com.auratv.launcher.ui.components.BentoWidgetsRow

@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    gridState: LazyGridState = rememberLazyGridState(),
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppMenu: (AppInfo) -> Unit,
    onAppFocused: (String) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onOpenMediaAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = uiState.activeTheme
    val prefs = uiState.preferences
    val pinnedSet = remember(prefs.pinnedPackages) { prefs.pinnedPackages.toSet() }
    val cols = prefs.gridColumns.coerceIn(3, 6)

    val homeApps = remember(uiState.pinnedApps, uiState.visibleApps) {
        if (uiState.pinnedApps.isNotEmpty()) uiState.pinnedApps else uiState.visibleApps
    }

    val focusRequesters = remember(homeApps) {
        homeApps.associate { it.packageName to FocusRequester() }
    }

    // Restore focus only once when HomeScreen enters composition
    LaunchedEffect(Unit) {
        val pkg = uiState.lastFocusedPackage ?: homeApps.firstOrNull()?.packageName ?: return@LaunchedEffect
        focusRequesters[pkg]?.let { req ->
            runCatching { req.requestFocus() }
        }
    }

    val hasEnabledWidgets = prefs.showWidgets && prefs.widgetConfigs.any { it.enabled }

    LazyVerticalGrid(
        columns = GridCells.Fixed(cols),
        state = gridState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(prefs.gridSpacingDp.dp),
        verticalArrangement = Arrangement.spacedBy(prefs.gridSpacingDp.dp),
    ) {
        if (hasEnabledWidgets) {
            item(
                key = "bento_widgets",
                span = { GridItemSpan(cols) },
            ) {
                BentoWidgetsRow(
                    weather = uiState.weatherInfo,
                    media = uiState.mediaPlayback,
                    systemStatus = uiState.systemStatus,
                    preferences = prefs,
                    themePreset = theme,
                    isBrightWallpaper = uiState.isBrightWallpaper,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext,
                    onMediaPrevious = onMediaPrevious,
                    onOpenMediaAccess = onOpenMediaAccess,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }

        items(
            items = homeApps,
            key = { "dash_${it.packageName}" },
        ) { app ->
            AppCard(
                app = app,
                isPinned = pinnedSet.contains(app.packageName),
                themePreset = theme,
                preferences = prefs,
                isBrightWallpaper = uiState.isBrightWallpaper,
                onFocused = { onAppFocused(app.packageName) },
                onClick = { onLaunchApp(app) },
                onLongClick = { onOpenAppMenu(app) },
                modifier = focusRequesters[app.packageName]?.let { Modifier.focusRequester(it) } ?: Modifier,
            )
        }
    }
}
