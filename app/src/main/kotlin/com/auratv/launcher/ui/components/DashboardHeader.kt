package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DashboardHeader(
    showWidgets: Boolean,
    showClock: Boolean = true,
    systemStatus: SystemStatus,
    themePreset: ThemePreset,
    onToggleWidgets: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left: Widgets toggle, Settings, Network, Language/Brand pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeaderPillButton(
                label = "Search",
                icon = Icons.Rounded.Search,
                selected = false,
                themePreset = themePreset,
                onClick = onOpenSearch,
            )

            HeaderPillButton(
                label = "Widgets",
                icon = Icons.Rounded.Widgets,
                selected = showWidgets,
                themePreset = themePreset,
                onClick = onToggleWidgets,
            )

            HeaderIconButton(
                icon = Icons.Rounded.Tune,
                contentDescription = "Halo Control Center",
                themePreset = themePreset,
                onClick = onOpenControlCenter,
            )

            HeaderIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "System Settings",
                themePreset = themePreset,
                onClick = onOpenSystemSettings,
            )

            val netIcon = when (systemStatus.networkType) {
                NetworkType.WIFI -> Icons.Rounded.Wifi
                NetworkType.ETHERNET -> Icons.Rounded.SettingsEthernet
                NetworkType.CELLULAR -> Icons.Rounded.Wifi
                NetworkType.NONE -> Icons.Rounded.WifiOff
            }
            HeaderIconButton(
                icon = netIcon,
                contentDescription = systemStatus.networkLabel,
                tint = if (systemStatus.networkType == NetworkType.NONE) Color(0xFFDC2626) else themePreset.textColor,
                themePreset = themePreset,
                onClick = onOpenWifiSettings,
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(themePreset.cardFillColor)
                    .border(1.5.dp, themePreset.cardBorderColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                MinimalDeckLockup(
                    symbolSize = 18.dp,
                    fontSize = 12.sp,
                    lightEdition = themePreset.isLight,
                )
            }
        }

        // Right: Bluetooth, Wi-Fi indicator, Clock + Day/Date
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (systemStatus.bluetoothEnabled) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = "Bluetooth",
                    tint = themePreset.textColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
            }

            Icon(
                imageVector = if (systemStatus.networkType == NetworkType.NONE) Icons.Rounded.WifiOff else Icons.Rounded.Wifi,
                contentDescription = systemStatus.networkLabel,
                tint = if (systemStatus.networkType == NetworkType.NONE) Color(0xFFDC2626) else themePreset.textColor.copy(alpha = 0.9f),
                modifier = Modifier.size(18.dp),
            )

            if (showClock) {
                Spacer(modifier = Modifier.width(2.dp))

                Text(
                    text = systemStatus.timeText.ifBlank { "--:--" },
                    color = themePreset.textColor,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = systemStatus.dayOfWeek,
                        color = themePreset.textColor.copy(alpha = 0.90f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 13.sp,
                    )
                    Text(
                        text = systemStatus.dateText,
                        color = themePreset.textColor.copy(alpha = 0.70f),
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HeaderPillButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    themePreset: ThemePreset,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) themePreset.accentColor else themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = if (selected) themePreset.onAccentColor else themePreset.textColor,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.5.dp, themePreset.cardBorderColor),
                shape = RoundedCornerShape(12.dp),
            ),
            focusedBorder = Border(
                border = BorderStroke(4.dp, themePreset.textColor),
                shape = RoundedCornerShape(12.dp),
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(15.dp))
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    themePreset: ThemePreset,
    tint: Color = themePreset.textColor,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = tint,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.5.dp, themePreset.cardBorderColor),
                shape = CircleShape,
            ),
            focusedBorder = Border(
                border = BorderStroke(4.dp, themePreset.textColor),
                shape = CircleShape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(16.dp))
        }
    }
}
