package com.auratv.launcher.ui.home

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.auratv.launcher.data.TvProgramItem
import com.auratv.launcher.ui.LauncherTab
import com.auratv.launcher.ui.LauncherUiState
import com.auratv.launcher.ui.components.AppCard
import com.auratv.launcher.ui.components.ProgramCard

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppMenu: (AppInfo) -> Unit,
    onLaunchProgram: (TvProgramItem) -> Unit,
    onNavigateTab: (LauncherTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = uiState.activeTheme
    val pinnedSet = uiState.preferences.pinnedPackages.toSet()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        // Minimalist Hero Greeting Strip
        item(key = "hero_greeting") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = uiState.systemStatus.greetingText,
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Light,
                    )
                    Text(
                        text = "Long-press or press Menu on any app to pin, reorder, or hide",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 13.sp,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionPill(
                        label = "All Apps (${uiState.visibleApps.size})",
                        icon = Icons.Rounded.Apps,
                        accentColor = theme.accentColor,
                        onClick = { onNavigateTab(LauncherTab.APPS) },
                    )
                    QuickActionPill(
                        label = "Themes",
                        icon = Icons.Rounded.Palette,
                        accentColor = theme.accentColor,
                        onClick = { onNavigateTab(LauncherTab.CUSTOMIZE) },
                    )
                }
            }
        }

        // Favorites / Pinned Apps Row
        if (uiState.pinnedApps.isNotEmpty()) {
            item(key = "favorites_row") {
                SectionHeader(title = "Favorites")
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(uiState.pinnedApps, key = { "fav_${it.packageName}" }) { app ->
                        AppCard(
                            app = app,
                            isPinned = true,
                            themePreset = theme,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onOpenAppMenu(app) },
                        )
                    }
                }
            }
        }

        // Watch Next Row
        if (uiState.watchNextItems.isNotEmpty()) {
            item(key = "watch_next_row") {
                SectionHeader(
                    title = if (uiState.isUsingDemoChannels) "Watch Next (Preview)" else "Watch Next",
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(uiState.watchNextItems, key = { "wn_${it.id}" }) { program ->
                        ProgramCard(
                            program = program,
                            themePreset = theme,
                            onClick = { onLaunchProgram(program) },
                        )
                    }
                }
            }
        }

        // TV Channels Rows
        uiState.channelRows.forEach { channel ->
            item(key = "channel_${channel.channelId}") {
                SectionHeader(
                    title = if (uiState.isUsingDemoChannels) "${channel.title} (Preview)" else channel.title,
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(channel.programs, key = { "ch_${channel.channelId}_${it.id}" }) { program ->
                        ProgramCard(
                            program = program,
                            themePreset = theme,
                            onClick = { onLaunchProgram(program) },
                        )
                    }
                }
            }
        }

        // Recent / All Installed Apps Row
        if (uiState.visibleApps.isNotEmpty()) {
            item(key = "all_apps_row") {
                SectionHeader(title = "Installed Apps")
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(uiState.visibleApps, key = { "all_${it.packageName}" }) { app ->
                        AppCard(
                            app = app,
                            isPinned = pinnedSet.contains(app.packageName),
                            themePreset = theme,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onOpenAppMenu(app) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        color = Color.White.copy(alpha = 0.92f),
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 48.dp),
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(14.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.08f),
            focusedContainerColor = accentColor,
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(14.dp),
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White),
                shape = RoundedCornerShape(14.dp),
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}
