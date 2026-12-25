package com.auratv.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.ui.LauncherTab

@Composable
fun SideNavRail(
    activeTab: LauncherTab,
    themePreset: ThemePreset,
    preferences: LauncherPreferences,
    isBrightWallpaper: Boolean,
    onSelectTab: (LauncherTab) -> Unit,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var hasFocusWithin by remember { mutableStateOf(false) }
    val expanded = hasFocusWithin && !preferences.keepSidebarCollapsed
    val railWidth by animateDpAsState(
        targetValue = if (expanded) 184.dp else 62.dp,
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        label = "sidebar_width",
    )

    GlassBox(
        preferences = preferences,
        opacity = if (expanded) 0.78f else preferences.panelTransparency,
        isBrightWallpaper = isBrightWallpaper,
        tintColor = if (expanded) Color(0xFF081422) else null,
        cornerRadius = 24.dp,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .padding(start = 16.dp)
            .width(railWidth)
            .fillMaxHeight()
            .onFocusChanged { hasFocusWithin = it.hasFocus },
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RailNavItem(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    selected = activeTab == LauncherTab.HOME,
                    expanded = expanded,
                    themePreset = themePreset,
                    onClick = { onSelectTab(LauncherTab.HOME) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Apps,
                    label = "All Apps",
                    selected = activeTab == LauncherTab.APPS,
                    expanded = expanded,
                    themePreset = themePreset,
                    onClick = { onSelectTab(LauncherTab.APPS) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Star,
                    label = "Favorites",
                    selected = activeTab == LauncherTab.FAVORITES,
                    expanded = expanded,
                    themePreset = themePreset,
                    onClick = { onSelectTab(LauncherTab.FAVORITES) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Widgets,
                    label = "Widgets",
                    selected = activeTab == LauncherTab.WIDGETS,
                    expanded = expanded,
                    themePreset = themePreset,
                    onClick = { onSelectTab(LauncherTab.WIDGETS) },
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RailNavItem(
                    icon = Icons.Rounded.Tune,
                    label = "Appearance",
                    selected = activeTab == LauncherTab.CUSTOMIZE,
                    expanded = expanded,
                    themePreset = themePreset,
                    onClick = { onSelectTab(LauncherTab.CUSTOMIZE) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    selected = false,
                    expanded = expanded,
                    themePreset = themePreset,
                    onClick = onOpenSystemSettings,
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun RailNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    expanded: Boolean,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    val cyan = themePreset.accentColor
    val shape = RoundedCornerShape(16.dp)

    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            // Active page: subtle cyan background; Focused: crisp outline
            containerColor = if (selected) cyan.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
            focusedContainerColor = if (selected) cyan.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.20f),
            contentColor = Color.White,
            focusedContentColor = Color.White,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) cyan.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.14f),
                ),
                shape = shape,
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White),
                shape = shape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) cyan else Color.White,
                modifier = Modifier.size(20.dp),
            )
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(100)),
            ) {
                Row {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
