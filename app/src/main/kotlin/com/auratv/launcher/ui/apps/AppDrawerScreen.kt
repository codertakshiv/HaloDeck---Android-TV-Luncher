package com.auratv.launcher.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.ui.LauncherUiState
import com.auratv.launcher.ui.components.AppCard

private enum class AppFilter(val label: String) {
    ALL("All Apps"),
    TV_ONLY("TV Apps"),
    OTHER("Other Apps"),
    HIDDEN("Hidden"),
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AppDrawerScreen(
    uiState: LauncherUiState,
    favoritesOnly: Boolean = false,
    gridState: LazyGridState = rememberLazyGridState(),
    lastFocusedPackage: String? = null,
    onAppFocused: (String) -> Unit = {},
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppMenu: (AppInfo) -> Unit,
    onMoveLeftToSidebar: () -> Unit = {},
    focusRestoreTrigger: Int = 0,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(AppFilter.ALL) }
    val prefs = uiState.preferences
    val pinnedSet = remember(prefs.pinnedPackages) { prefs.pinnedPackages.toSet() }
    val cols = prefs.gridColumns.coerceIn(3, 6)

    val filteredApps = remember(uiState.visibleApps, uiState.pinnedApps, uiState.hiddenApps, selectedFilter, favoritesOnly) {
        if (favoritesOnly) {
            uiState.pinnedApps
        } else {
            when (selectedFilter) {
                AppFilter.ALL -> uiState.visibleApps
                AppFilter.TV_ONLY -> uiState.visibleApps.filter { it.isTvApp }
                AppFilter.OTHER -> uiState.visibleApps.filter { !it.isTvApp }
                AppFilter.HIDDEN -> uiState.hiddenApps
            }
        }
    }

    val focusRequesters = remember(filteredApps) {
        filteredApps.associate { it.packageName to FocusRequester() }
    }

    LaunchedEffect(focusRestoreTrigger) {
        if (focusRestoreTrigger <= 0) return@LaunchedEffect
        val pkg = lastFocusedPackage?.takeIf { focusRequesters.containsKey(it) }
            ?: filteredApps.firstOrNull()?.packageName
            ?: return@LaunchedEffect
        focusRequesters[pkg]?.let { req ->
            runCatching { req.requestFocus() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (favoritesOnly) "Favorites (${filteredApps.size})" else "${selectedFilter.label} (${filteredApps.size})",
                color = uiState.activeTheme.textColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )

            if (!favoritesOnly) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppFilter.entries.forEach { filter ->
                    val isSelected = selectedFilter == filter
                    Surface(
                        onClick = { selectedFilter = filter },
                        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(50)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = if (isSelected) uiState.activeTheme.selectedFillColor else uiState.activeTheme.cardFillColor,
                            focusedContainerColor = uiState.activeTheme.accentColor,
                            contentColor = uiState.activeTheme.textColor,
                            focusedContentColor = uiState.activeTheme.onAccentColor,
                        ),
                        border = ClickableSurfaceDefaults.border(
                            border = Border(
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.5.dp,
                                    if (isSelected) uiState.activeTheme.textColor else uiState.activeTheme.cardBorderColor,
                                ),
                                shape = RoundedCornerShape(50),
                            ),
                            focusedBorder = Border(
                                border = BorderStroke(2.dp, uiState.activeTheme.accentColor),
                                shape = RoundedCornerShape(50),
                            ),
                        ),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = filter.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (filteredApps.isEmpty()) {
            Text(
                text = if (selectedFilter == AppFilter.HIDDEN) {
                    "No hidden apps. Long-press any app to hide it."
                } else {
                    "No apps found in this category."
                },
                color = Color.White.copy(alpha = 0.60f),
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 32.dp),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                state = gridState,
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                itemsIndexed(filteredApps, key = { _, it -> "drawer_${it.packageName}" }) { index, app ->
                    val cardModifier = (focusRequesters[app.packageName]?.let { Modifier.focusRequester(it) } ?: Modifier)
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when {
                                    event.key == Key.DirectionLeft && index % cols == 0 -> {
                                        onMoveLeftToSidebar()
                                        true
                                    }
                                    event.key == Key.DirectionDown &&
                                        index + cols >= filteredApps.size &&
                                        (index / cols) < ((filteredApps.size - 1) / cols) -> {
                                        val lastPkg = filteredApps.lastOrNull()?.packageName
                                        if (lastPkg != null) {
                                            runCatching { focusRequesters[lastPkg]?.requestFocus() }
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                    AppCard(
                        app = app,
                        isPinned = pinnedSet.contains(app.packageName),
                        themePreset = uiState.activeTheme,
                        preferences = prefs,
                        isBrightWallpaper = uiState.isBrightWallpaper,
                        onFocused = { onAppFocused(app.packageName) },
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onOpenAppMenu(app) },
                        modifier = cardModifier,
                    )
                }
            }
        }
    }
}
