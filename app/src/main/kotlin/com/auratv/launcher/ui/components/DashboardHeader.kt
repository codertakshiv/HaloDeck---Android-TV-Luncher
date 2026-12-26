package com.auratv.launcher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.auratv.launcher.data.SystemStatus
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.ui.LauncherTab

@Composable
fun DashboardHeader(
    activeTab: LauncherTab,
    showClock: Boolean = true,
    isScrolled: Boolean = false,
    systemStatus: SystemStatus,
    themePreset: ThemePreset,
    scale: Float = 1f,
    onSelectTab: (LauncherTab) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = scale
    val sideMargin = (48f * s).dp
    val itemGap = (16f * s).dp
    val bgAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "header_scroll_bg",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(themePreset.surfaceRaisedColor.copy(alpha = bgAlpha * 0.94f))
            .padding(start = sideMargin, end = sideMargin, top = (20f * s).dp, bottom = (10f * s).dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height((42f * s).dp)
                .focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(itemGap),
            ) {
                ProfileCircleButton(
                    size = (36f * s).dp,
                    selected = activeTab == LauncherTab.CUSTOMIZE,
                    themePreset = themePreset,
                    scale = s,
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
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileCircleButton(
    size: Dp,
    selected: Boolean,
    themePreset: ThemePreset,
    scale: Float,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isFocused -> themePreset.accentColor
        selected -> themePreset.selectedFillColor
        else -> themePreset.cardFillColor
    }
    val iconTint = if (isFocused) themePreset.onAccentColor else themePreset.textColor
    val borderMod = when {
        isFocused -> Modifier.border((2f * scale).dp, themePreset.textColor, CircleShape)
        selected -> Modifier.border((2f * scale).dp, themePreset.textColor, CircleShape)
        else -> Modifier.border((1.5f * scale).dp, themePreset.cardBorderColor, CircleShape)
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                val sc = if (isFocused) 1.06f else 1f
                scaleX = sc
                scaleY = sc
            }
            .then(if (isFocused) Modifier.shadow((8f * scale).dp, CircleShape, clip = false) else Modifier)
            .clip(CircleShape)
            .background(bgColor)
            .then(borderMod)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = "Appearance & Profile",
            tint = iconTint,
            modifier = Modifier.size(size * 0.56f),
        )
    }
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
    val pillShape = RoundedCornerShape(50)

    val bgColor = when {
        isFocused -> themePreset.accentColor
        selected -> themePreset.selectedFillColor
        else -> Color.Transparent
    }
    val textColor = if (isFocused) themePreset.onAccentColor else themePreset.textColor
    val borderMod = when {
        selected && !isFocused -> Modifier.border(BorderStroke((2f * scale).dp, themePreset.textColor), pillShape)
        else -> Modifier
    }

    Box(
        modifier = Modifier
            .graphicsLayer {
                val sc = if (isFocused) 1.06f else 1f
                scaleX = sc
                scaleY = sc
            }
            .then(if (isFocused) Modifier.shadow((8f * scale).dp, pillShape, clip = false) else Modifier)
            .clip(pillShape)
            .background(bgColor)
            .then(borderMod)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(
                horizontal = (18f * scale).dp,
                vertical = (8f * scale).dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = (15f * scale).sp,
            fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}
