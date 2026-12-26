package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.auratv.launcher.data.SystemStatus
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.ui.LauncherTab

/**
 * Top bar matching the 960x540 mockup:
 * y=24, height=39, side margins=42.
 * Left: 33dp profile circle, Search, Home (selected pill), Apps, Library spaced 27dp.
 * Right: Settings, then time ending at x=918.
 */
@Composable
fun DashboardHeader(
    activeTab: LauncherTab,
    showClock: Boolean = true,
    systemStatus: SystemStatus,
    themePreset: ThemePreset,
    scale: Float = 1f,
    onSelectTab: (LauncherTab) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = scale
    val sideMargin = (42f * s).dp
    val barHeight = (39f * s).dp
    val itemGap = (27f * s).dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = sideMargin, end = sideMargin, top = (24f * s).dp)
            .height(barHeight)
            .focusGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left navigation cluster
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(itemGap),
        ) {
            ProfileCircleButton(
                size = (33f * s).dp,
                selected = activeTab == LauncherTab.CUSTOMIZE,
                themePreset = themePreset,
                onClick = { onSelectTab(LauncherTab.CUSTOMIZE) },
            )

            TopNavPill(
                label = "Search",
                selected = false,
                themePreset = themePreset,
                scale = s,
                onClick = onOpenSearch,
            )

            TopNavPill(
                label = "Home",
                selected = activeTab == LauncherTab.HOME,
                themePreset = themePreset,
                scale = s,
                onClick = { onSelectTab(LauncherTab.HOME) },
            )

            TopNavPill(
                label = "Apps",
                selected = activeTab == LauncherTab.APPS,
                themePreset = themePreset,
                scale = s,
                onClick = { onSelectTab(LauncherTab.APPS) },
            )

            TopNavPill(
                label = "Library",
                selected = activeTab == LauncherTab.FAVORITES,
                themePreset = themePreset,
                scale = s,
                onClick = { onSelectTab(LauncherTab.FAVORITES) },
            )
        }

        // Right cluster: Settings, then time (ending at x=918)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(itemGap),
        ) {
            TopNavPill(
                label = "Settings",
                selected = false,
                themePreset = themePreset,
                scale = s,
                onClick = onOpenSystemSettings,
            )

            if (showClock) {
                val timeOnly = systemStatus.timeText
                    .replace(" AM", "", ignoreCase = true)
                    .replace(" PM", "", ignoreCase = true)
                    .ifBlank { "--:--" }
                Text(
                    text = timeOnly,
                    color = themePreset.textColor,
                    fontSize = (16f * s).sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun ProfileCircleButton(
    size: Dp,
    selected: Boolean,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val fillColor = if (isFocused || selected) themePreset.accentColor else themePreset.textColor
    val borderMod = if (isFocused) {
        Modifier.border(3.dp, themePreset.textColor, CircleShape)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(fillColor)
            .then(borderMod)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
    )
}

@Composable
private fun TopNavPill(
    label: String,
    selected: Boolean,
    themePreset: ThemePreset,
    scale: Float,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val isPillFilled = selected || isFocused
    val bgColor = if (isPillFilled) themePreset.accentColor else Color.Transparent
    val textColor = if (isPillFilled) themePreset.onAccentColor else themePreset.textColor
    val pillShape = RoundedCornerShape(50)
    val borderMod = if (isFocused) {
        Modifier.border(BorderStroke(3.dp, themePreset.textColor), pillShape)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .clip(pillShape)
            .background(bgColor)
            .then(borderMod)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (isPillFilled) (20f * scale).dp else (8f * scale).dp,
                vertical = (7f * scale).dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = (15f * scale).sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}
