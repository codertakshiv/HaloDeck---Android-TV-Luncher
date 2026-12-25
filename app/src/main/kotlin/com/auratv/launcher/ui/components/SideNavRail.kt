package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.ui.LauncherTab

@Composable
fun SideNavRail(
    activeTab: LauncherTab,
    themePreset: ThemePreset,
    preferences: LauncherPreferences,
    onSelectTab: (LauncherTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassBox(
        preferences = preferences,
        opacity = preferences.panelTransparency,
        cornerRadius = 26.dp,
        shape = RoundedCornerShape(26.dp),
        modifier = modifier
            .padding(start = 16.dp, end = 12.dp)
            .width(62.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RailIconButton(
                    icon = Icons.Rounded.GridView,
                    contentDescription = "Home",
                    selected = activeTab == LauncherTab.HOME,
                    themePreset = themePreset,
                    preferences = preferences,
                    onClick = { onSelectTab(LauncherTab.HOME) },
                )
                RailIconButton(
                    icon = Icons.Rounded.Apps,
                    contentDescription = "All Apps",
                    selected = activeTab == LauncherTab.APPS,
                    themePreset = themePreset,
                    preferences = preferences,
                    onClick = { onSelectTab(LauncherTab.APPS) },
                )
                RailIconButton(
                    icon = Icons.Rounded.Widgets,
                    contentDescription = "Widgets",
                    selected = activeTab == LauncherTab.WIDGETS,
                    themePreset = themePreset,
                    preferences = preferences,
                    onClick = { onSelectTab(LauncherTab.WIDGETS) },
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            RailIconButton(
                icon = Icons.Rounded.Tune,
                contentDescription = "Customize",
                selected = activeTab == LauncherTab.CUSTOMIZE,
                themePreset = themePreset,
                preferences = preferences,
                onClick = { onSelectTab(LauncherTab.CUSTOMIZE) },
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun RailIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    themePreset: ThemePreset,
    preferences: LauncherPreferences,
    onClick: () -> Unit,
) {
    val cyanColor = themePreset.accentColor
    val glowModifier = if (selected && !preferences.performanceMode) {
        Modifier.shadow(
            elevation = 6.dp,
            shape = CircleShape,
            ambientColor = cyanColor,
            spotColor = cyanColor,
        )
    } else {
        Modifier
    }

    Surface(
        onClick = onClick,
        modifier = glowModifier,
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) cyanColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f),
            focusedContainerColor = cyanColor,
            contentColor = if (selected) Color(0xFF04131E) else Color.White,
            focusedContentColor = Color(0xFF04131E),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                ),
                shape = CircleShape,
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White),
                shape = CircleShape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .then(
                    if (selected) {
                        Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF67E8F9),
                                    cyanColor,
                                )
                            )
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
