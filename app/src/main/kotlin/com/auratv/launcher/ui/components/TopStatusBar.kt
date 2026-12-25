package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.auratv.launcher.data.NetworkType
import com.auratv.launcher.data.SystemStatus
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.ui.LauncherTab

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TopStatusBar(
    activeTab: LauncherTab,
    systemStatus: SystemStatus,
    themePreset: ThemePreset,
    onSelectTab: (LauncherTab) -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left: Brand + Navigation Pills
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(themePreset.accentColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "HaloDeck",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                )
            }

            NavPill(
                label = "Home",
                icon = Icons.Rounded.Home,
                selected = activeTab == LauncherTab.HOME,
                themePreset = themePreset,
                onClick = { onSelectTab(LauncherTab.HOME) },
            )
            NavPill(
                label = "Apps",
                icon = Icons.Rounded.Apps,
                selected = activeTab == LauncherTab.APPS,
                themePreset = themePreset,
                onClick = { onSelectTab(LauncherTab.APPS) },
            )
            NavPill(
                label = "Customize",
                icon = Icons.Rounded.Palette,
                selected = activeTab == LauncherTab.CUSTOMIZE,
                themePreset = themePreset,
                onClick = { onSelectTab(LauncherTab.CUSTOMIZE) },
            )
        }

        // Right: Weather, Connectivity, Settings, Clock
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Weather chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = "Weather",
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${systemStatus.weatherTemp} • ${systemStatus.weatherCondition}",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                )
            }

            // Network status button
            val netIcon = when (systemStatus.networkType) {
                NetworkType.WIFI -> Icons.Rounded.Wifi
                NetworkType.ETHERNET -> Icons.Rounded.SettingsEthernet
                NetworkType.CELLULAR -> Icons.Rounded.Wifi
                NetworkType.NONE -> Icons.Rounded.WifiOff
            }
            StatusIconButton(
                icon = netIcon,
                contentDescription = systemStatus.networkLabel,
                tint = if (systemStatus.networkType == NetworkType.NONE) Color(0xFFF87171) else Color.White,
                themePreset = themePreset,
                onClick = onOpenWifiSettings,
            )

            if (systemStatus.bluetoothEnabled) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = "Bluetooth On",
                        tint = themePreset.accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            StatusIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "System Settings",
                tint = Color.White,
                themePreset = themePreset,
                onClick = onOpenSystemSettings,
            )

            Spacer(modifier = Modifier.width(4.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = systemStatus.timeText.ifBlank { "--:--" },
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = systemStatus.dateText,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NavPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) themePreset.accentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
            focusedContainerColor = themePreset.accentColor.copy(alpha = 0.90f),
            contentColor = Color.White,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) themePreset.accentColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                ),
                shape = RoundedCornerShape(50),
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White),
                shape = RoundedCornerShape(50),
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StatusIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.08f),
            focusedContainerColor = themePreset.accentColor,
            contentColor = tint,
            focusedContentColor = Color(0xFF06101A),
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White),
                shape = CircleShape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.10f),
    ) {
        Box(
            modifier = Modifier.size(38.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
