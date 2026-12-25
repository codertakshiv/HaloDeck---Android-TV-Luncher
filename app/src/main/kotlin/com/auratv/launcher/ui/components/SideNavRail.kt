package com.auratv.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.NavigationPerformanceMode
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
    onExpandedChanged: (Boolean) -> Unit,
    onMoveRightToContent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var hasFocusWithin by remember { mutableStateOf(false) }
    val expanded = hasFocusWithin && !preferences.keepSidebarCollapsed

    LaunchedEffect(expanded) {
        onExpandedChanged(expanded)
    }

    val navPerf = preferences.navigationPerformanceMode
    val railWidth by animateDpAsState(
        targetValue = if (expanded) 200.dp else 62.dp,
        animationSpec = tween(durationMillis = navPerf.sidebarTransitionMs, easing = FastOutSlowInEasing),
        label = "sidebar_width",
    )

    val railShape = RoundedCornerShape(22.dp)
    val railBg = if (expanded) {
        // 92% opaque dark translucent glass drawer so underlying text/icons never bleed through
        Color(0xEB08111D)
    } else if (isBrightWallpaper) {
        Color(0x4D0A1420)
    } else {
        Color(0x1FFFFFFF)
    }

    Box(
        modifier = modifier
            .padding(start = 16.dp)
            .width(railWidth)
            .fillMaxHeight()
            .clip(railShape)
            .background(railBg)
            .border(1.dp, Color.White.copy(alpha = if (expanded) 0.22f else 0.14f), railShape)
            .onFocusChanged { hasFocusWithin = it.hasFocus }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                    onMoveRightToContent()
                    true
                } else {
                    false
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RailNavItem(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    selected = activeTab == LauncherTab.HOME,
                    expanded = expanded,
                    accentColor = themePreset.accentColor,
                    onClick = { onSelectTab(LauncherTab.HOME) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Apps,
                    label = "All Apps",
                    selected = activeTab == LauncherTab.APPS,
                    expanded = expanded,
                    accentColor = themePreset.accentColor,
                    onClick = { onSelectTab(LauncherTab.APPS) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Star,
                    label = "Favorites",
                    selected = activeTab == LauncherTab.FAVORITES,
                    expanded = expanded,
                    accentColor = themePreset.accentColor,
                    onClick = { onSelectTab(LauncherTab.FAVORITES) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Widgets,
                    label = "Widgets",
                    selected = activeTab == LauncherTab.WIDGETS,
                    expanded = expanded,
                    accentColor = themePreset.accentColor,
                    onClick = { onSelectTab(LauncherTab.WIDGETS) },
                )
                RailNavItem(
                    icon = Icons.Rounded.QrCode2,
                    label = "Halo Connect",
                    selected = activeTab == LauncherTab.CONNECT,
                    expanded = expanded,
                    accentColor = themePreset.accentColor,
                    onClick = { onSelectTab(LauncherTab.CONNECT) },
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RailNavItem(
                    icon = Icons.Rounded.Tune,
                    label = "Appearance",
                    selected = activeTab == LauncherTab.CUSTOMIZE,
                    expanded = expanded,
                    accentColor = themePreset.accentColor,
                    onClick = { onSelectTab(LauncherTab.CUSTOMIZE) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    selected = false,
                    expanded = expanded,
                    accentColor = themePreset.accentColor,
                    onClick = onOpenSystemSettings,
                )
            }
        }
    }
}

@Composable
private fun RailNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    expanded: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)

    val itemBg = if (isFocused) Color.White.copy(alpha = 0.16f) else Color.Transparent
    val itemBorder = if (isFocused) BorderStroke(1.5.dp, Color.White.copy(alpha = 0.90f)) else null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(shape)
            .background(itemBg)
            .then(if (itemBorder != null) Modifier.border(itemBorder, shape) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
    ) {
        // Small cyan indicator for the active page
        if (selected) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accentColor),
            )
            Spacer(modifier = Modifier.width(if (expanded) 8.dp else 4.dp))
        }

        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accentColor else Color.White,
            modifier = Modifier.size(20.dp),
        )

        if (expanded) {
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
