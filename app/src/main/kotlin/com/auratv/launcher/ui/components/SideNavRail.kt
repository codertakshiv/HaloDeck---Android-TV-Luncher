package com.auratv.launcher.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
    railFocusRequester: FocusRequester = remember { FocusRequester() },
) {
    var hasFocusWithin by remember { mutableStateOf(false) }
    val expanded = hasFocusWithin && !preferences.keepSidebarCollapsed

    LaunchedEffect(expanded) {
        onExpandedChanged(expanded)
    }

    val navPerf = preferences.navigationPerformanceMode
    val expandProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(durationMillis = navPerf.sidebarTransitionMs, easing = FastOutSlowInEasing),
        label = "sidebar_expand",
    )

    val railBg = if (expanded) {
        // 92% opaque dark translucent glass drawer so underlying text/icons never bleed through
        Color(0xEB08111D)
    } else if (isBrightWallpaper) {
        Color(0x4D0A1420)
    } else {
        Color(0x1FFFFFFF)
    }
    val borderColor = Color.White.copy(alpha = if (expanded) 0.22f else 0.14f)

    // Fixed 200.dp overlay width eliminates layout remeasurement/relayout during expansion/collapse.
    Box(
        modifier = modifier
            .padding(start = 16.dp)
            .width(200.dp)
            .fillMaxHeight()
            .drawBehind {
                val collapsedPx = 62.dp.toPx()
                val expandedPx = 200.dp.toPx()
                val currentWidth = collapsedPx + (expandedPx - collapsedPx) * expandProgress
                val radius = CornerRadius(22.dp.toPx(), 22.dp.toPx())
                drawRoundRect(
                    color = railBg,
                    size = Size(currentWidth, size.height),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = borderColor,
                    size = Size(currentWidth, size.height),
                    cornerRadius = radius,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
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
                .focusGroup()
                .padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RailNavItem(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    selected = activeTab == LauncherTab.HOME,
                    expandProgress = expandProgress,
                    accentColor = themePreset.accentColor,
                    modifier = if (activeTab == LauncherTab.HOME) Modifier.focusRequester(railFocusRequester) else Modifier,
                    onClick = { onSelectTab(LauncherTab.HOME) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Apps,
                    label = "All Apps",
                    selected = activeTab == LauncherTab.APPS,
                    expandProgress = expandProgress,
                    accentColor = themePreset.accentColor,
                    modifier = if (activeTab == LauncherTab.APPS) Modifier.focusRequester(railFocusRequester) else Modifier,
                    onClick = { onSelectTab(LauncherTab.APPS) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Star,
                    label = "Favorites",
                    selected = activeTab == LauncherTab.FAVORITES,
                    expandProgress = expandProgress,
                    accentColor = themePreset.accentColor,
                    modifier = if (activeTab == LauncherTab.FAVORITES) Modifier.focusRequester(railFocusRequester) else Modifier,
                    onClick = { onSelectTab(LauncherTab.FAVORITES) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Widgets,
                    label = "Widgets",
                    selected = activeTab == LauncherTab.WIDGETS,
                    expandProgress = expandProgress,
                    accentColor = themePreset.accentColor,
                    modifier = if (activeTab == LauncherTab.WIDGETS) Modifier.focusRequester(railFocusRequester) else Modifier,
                    onClick = { onSelectTab(LauncherTab.WIDGETS) },
                )
                RailNavItem(
                    icon = Icons.Rounded.QrCode2,
                    label = "Halo Connect",
                    selected = activeTab == LauncherTab.CONNECT,
                    expandProgress = expandProgress,
                    accentColor = themePreset.accentColor,
                    modifier = if (activeTab == LauncherTab.CONNECT) Modifier.focusRequester(railFocusRequester) else Modifier,
                    onClick = { onSelectTab(LauncherTab.CONNECT) },
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RailNavItem(
                    icon = Icons.Rounded.Tune,
                    label = "Appearance",
                    selected = activeTab == LauncherTab.CUSTOMIZE,
                    expandProgress = expandProgress,
                    accentColor = themePreset.accentColor,
                    modifier = if (activeTab == LauncherTab.CUSTOMIZE) Modifier.focusRequester(railFocusRequester) else Modifier,
                    onClick = { onSelectTab(LauncherTab.CUSTOMIZE) },
                )
                RailNavItem(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    selected = false,
                    expandProgress = expandProgress,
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
    expandProgress: Float,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .drawBehind {
                if (isFocused) {
                    val collapsedItemPx = 42.dp.toPx()
                    val expandedItemPx = size.width
                    val itemWidth = collapsedItemPx + (expandedItemPx - collapsedItemPx) * expandProgress
                    val radius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.16f),
                        size = Size(itemWidth, size.height),
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.90f),
                        size = Size(itemWidth, size.height),
                        cornerRadius = radius,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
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
            Spacer(modifier = Modifier.width(6.dp))
        } else {
            Spacer(modifier = Modifier.width(2.dp))
        }

        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accentColor else Color.White,
            modifier = Modifier.size(20.dp),
        )

        if (expandProgress > 0.02f) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { alpha = expandProgress },
            )
        }
    }
}
