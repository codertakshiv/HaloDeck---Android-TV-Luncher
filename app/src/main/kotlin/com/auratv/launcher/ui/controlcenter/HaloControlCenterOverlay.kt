package com.auratv.launcher.ui.controlcenter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import com.auratv.launcher.ui.theme.LocalHaloTheme
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.auratv.launcher.data.ControlCenterTileType
import com.auratv.launcher.ui.LauncherUiState

@Composable
fun HaloControlCenterOverlay(
    uiState: LauncherUiState,
    volumePercent: Int,
    sleepTimerMinutesRemaining: Int?,
    onAdjustVolume: (Int) -> Unit,
    onMediaPlayPause: () -> Unit,
    onToggleNightMode: () -> Unit,
    onCycleTheme: () -> Unit,
    onCycleWallpaper: () -> Unit,
    onCycleNavQuality: () -> Unit,
    onTogglePerformanceMode: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onOpenSpeedTest: () -> Unit,
    onOpenAmbientMode: () -> Unit,
    onOpenDeviceHealth: () -> Unit,
    onOpenHaloConnect: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onToggleTileEnabled: (ControlCenterTileType) -> Unit,
    onMoveTile: (ControlCenterTileType, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val prefs = uiState.preferences
    val theme = uiState.activeTheme
    val themePreset = theme
    var editMode by remember { mutableStateOf(false) }
    val closeFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { closeFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f))
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Back) {
                    if (editMode) editMode = false else onDismiss()
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.CenterEnd,
    ) {
        val drawerShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
        Column(
            modifier = Modifier
                .width(430.dp)
                .fillMaxHeight()
                .clip(drawerShape)
                .background(themePreset.surfaceRaisedColor)
                .border(1.dp, Color.White.copy(alpha = 0.20f), drawerShape)
                .padding(20.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Halo Control Center",
                        color = themePreset.textColor,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${uiState.systemStatus.networkLabel} • Vol $volumePercent% • ${theme.name}",
                        color = theme.accentColor,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CCIconBtn(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Customize Tiles",
                        accent = theme.accentColor,
                        active = editMode,
                        onClick = { editMode = !editMode },
                    )
                    CCIconBtn(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        accent = theme.accentColor,
                        modifier = Modifier.focusRequester(closeFocus),
                        onClick = onDismiss,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (editMode) {
                Text(
                    text = "Customize & Reorder Controls",
                    color = themePreset.textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(prefs.controlCenterTiles, key = { "cc_edit_${it.type.name}" }) { tile ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(themePreset.cardFillColor)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = tile.type.title,
                                color = if (tile.enabled) Color.White else Color.White.copy(alpha = 0.45f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CCActionChip(
                                    label = if (tile.enabled) "Hide" else "Show",
                                    accent = theme.accentColor,
                                    onClick = { onToggleTileEnabled(tile.type) },
                                )
                                CCIconBtn(
                                    icon = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move Up",
                                    accent = theme.accentColor,
                                    onClick = { onMoveTile(tile.type, -1) },
                                )
                                CCIconBtn(
                                    icon = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move Down",
                                    accent = theme.accentColor,
                                    onClick = { onMoveTile(tile.type, 1) },
                                )
                            }
                        }
                    }
                }
            } else {
                val enabledTiles = prefs.controlCenterTiles.filter { it.enabled }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(enabledTiles, key = { "cc_${it.type.name}" }) { tile ->
                        when (tile.type) {
                            ControlCenterTileType.VOLUME -> VolumeControlCard(
                                volumePercent = volumePercent,
                                accent = theme.accentColor,
                                onDecrease = { onAdjustVolume(-1) },
                                onIncrease = { onAdjustVolume(1) },
                            )

                            ControlCenterTileType.MEDIA_PLAYBACK -> ControlTileRow(
                                icon = if (uiState.mediaPlayback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                title = uiState.mediaPlayback.title,
                                subtitle = "Direct Control • ${uiState.mediaPlayback.artist}",
                                accent = theme.accentColor,
                                active = uiState.mediaPlayback.isPlaying,
                                onClick = onMediaPlayPause,
                            )

                            ControlCenterTileType.NIGHT_MODE -> ControlTileRow(
                                icon = Icons.Rounded.NightsStay,
                                title = "Night Mode",
                                subtitle = if (prefs.nightModeEnabled) "Direct Control • Warm dim filter ON" else "Direct Control • OFF",
                                accent = theme.accentColor,
                                active = prefs.nightModeEnabled,
                                onClick = onToggleNightMode,
                            )

                            ControlCenterTileType.THEME -> ControlTileRow(
                                icon = Icons.Rounded.Palette,
                                title = "Theme: ${theme.name}",
                                subtitle = "Direct Control • Tap to switch",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onCycleTheme,
                            )

                            ControlCenterTileType.WALLPAPER -> ControlTileRow(
                                icon = Icons.Rounded.Image,
                                title = "Wallpaper",
                                subtitle = "Direct Control • Tap to cycle",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onCycleWallpaper,
                            )

                            ControlCenterTileType.ANIMATION_QUALITY -> ControlTileRow(
                                icon = Icons.Rounded.Tune,
                                title = "Navigation: ${prefs.navigationPerformanceMode.label}",
                                subtitle = "Direct Control • Tap to cycle",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onCycleNavQuality,
                            )

                            ControlCenterTileType.PERFORMANCE_MODE -> ControlTileRow(
                                icon = Icons.Rounded.GraphicEq,
                                title = "Performance Mode",
                                subtitle = if (prefs.performanceMode) "Direct Control • ON" else "Direct Control • OFF",
                                accent = theme.accentColor,
                                active = prefs.performanceMode,
                                onClick = onTogglePerformanceMode,
                            )

                            ControlCenterTileType.SLEEP_TIMER -> ControlTileRow(
                                icon = Icons.Rounded.Bedtime,
                                title = if (sleepTimerMinutesRemaining != null) {
                                    "Sleep Timer: ${sleepTimerMinutesRemaining}m left"
                                } else {
                                    "Sleep Timer: Off"
                                },
                                subtitle = "Dims launcher & enters standby screen",
                                accent = theme.accentColor,
                                active = sleepTimerMinutesRemaining != null,
                                onClick = onCycleSleepTimer,
                            )

                            ControlCenterTileType.SPEED_TEST -> ControlTileRow(
                                icon = Icons.Rounded.Speed,
                                title = "Internet Speed Test",
                                subtitle = "Measure real download, upload & ping",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onOpenSpeedTest,
                            )

                            ControlCenterTileType.AMBIENT_MODE -> ControlTileRow(
                                icon = Icons.Rounded.Wallpaper,
                                title = "Halo Ambient Mode",
                                subtitle = "Direct Control • ${prefs.ambientPreset.label}",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onOpenAmbientMode,
                            )

                            ControlCenterTileType.DEVICE_HEALTH -> ControlTileRow(
                                icon = Icons.Rounded.MonitorHeart,
                                title = "Halo Device Health",
                                subtitle = "RAM, storage, uptime & network stats",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onOpenDeviceHealth,
                            )

                            ControlCenterTileType.HALO_CONNECT -> ControlTileRow(
                                icon = Icons.Rounded.QrCode2,
                                title = "Halo Connect",
                                subtitle = if (prefs.haloConnectEnabled) "Phone remote active" else "Disabled • Pair smartphone",
                                accent = theme.accentColor,
                                active = prefs.haloConnectEnabled,
                                onClick = onOpenHaloConnect,
                            )

                            ControlCenterTileType.WIFI -> ControlTileRow(
                                icon = Icons.Rounded.Wifi,
                                title = "Wi-Fi (${uiState.systemStatus.networkLabel})",
                                subtitle = "Opens Android Wi-Fi Settings",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onOpenWifiSettings,
                            )

                            ControlCenterTileType.BLUETOOTH -> ControlTileRow(
                                icon = Icons.Rounded.Bluetooth,
                                title = "Bluetooth",
                                subtitle = "Opens Android Bluetooth Settings",
                                accent = theme.accentColor,
                                active = uiState.systemStatus.bluetoothEnabled,
                                onClick = onOpenBluetoothSettings,
                            )

                            ControlCenterTileType.DISPLAY -> ControlTileRow(
                                icon = Icons.Rounded.DisplaySettings,
                                title = "Display",
                                subtitle = "Opens Android Display Settings",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onOpenDisplaySettings,
                            )

                            ControlCenterTileType.SOUND -> ControlTileRow(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                title = "Sound",
                                subtitle = "Opens Android Sound Settings",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onOpenSoundSettings,
                            )

                            ControlCenterTileType.SYSTEM_SETTINGS -> ControlTileRow(
                                icon = Icons.Rounded.Settings,
                                title = "Android System Settings",
                                subtitle = "Opens full device settings",
                                accent = theme.accentColor,
                                active = false,
                                onClick = onOpenSystemSettings,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VolumeControlCard(
    volumePercent: Int,
    accent: Color,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val themePreset = LocalHaloTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(themePreset.cardFillColor)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text("Media Volume", color = themePreset.textColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Direct Control • $volumePercent%", color = accent, fontSize = 12.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CCIconBtn(Icons.AutoMirrored.Rounded.VolumeDown, "Volume Down", accent, onClick = onDecrease)
            CCIconBtn(Icons.AutoMirrored.Rounded.VolumeUp, "Volume Up", accent, onClick = onIncrease)
        }
    }
}

@Composable
private fun ControlTileRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val themePreset = LocalHaloTheme.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                when {
                    isFocused -> themePreset.cardBorderColor
                    active -> accent.copy(alpha = 0.22f)
                    else -> themePreset.cardFillColor
                }
            )
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) Color.White else if (active) accent.copy(alpha = 0.6f) else themePreset.cardFillColor,
                shape = shape,
            )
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (active) accent else themePreset.textColor,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = themePreset.textColor, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.60f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CCIconBtn(
    icon: ImageVector,
    contentDescription: String,
    accent: Color,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val themePreset = LocalHaloTheme.current
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (isFocused || active) accent else themePreset.cardFillColor)
            .border(1.dp, if (isFocused) Color.White else Color.Transparent, CircleShape)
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
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused || active) com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor else themePreset.textColor,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CCActionChip(
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val themePreset = LocalHaloTheme.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (isFocused) accent else themePreset.cardBorderColor)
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
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = if (isFocused) com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor else themePreset.textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
