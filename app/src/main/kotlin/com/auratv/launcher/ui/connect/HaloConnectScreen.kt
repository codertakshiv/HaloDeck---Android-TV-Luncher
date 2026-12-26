package com.auratv.launcher.ui.connect

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.auratv.launcher.ui.theme.LocalHaloTheme
import com.auratv.launcher.connect.AuthorizedDevice
import com.auratv.launcher.connect.QrCodeGenerator
import com.auratv.launcher.data.ThemePreset

data class HaloConnectUiState(
    val enabled: Boolean = false,
    val serverRunning: Boolean = false,
    val localUrl: String? = null,
    val pairingUrl: String? = null,
    val port: Int = 8765,
    val devices: List<AuthorizedDevice> = emptyList(),
)

@Composable
fun HaloConnectScreen(
    connectState: HaloConnectUiState,
    themePreset: ThemePreset,
    onToggleEnabled: () -> Unit,
    onRegenerateQr: () -> Unit,
    onRevokeDevice: (String) -> Unit,
    onForgetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAdvanced by remember { mutableStateOf(false) }

    val qrBitmap: ImageBitmap? = remember(connectState.pairingUrl) {
        connectState.pairingUrl?.let { QrCodeGenerator.generateQrBitmap(it, 360) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Halo Connect & Halo Remote", color = themePreset.textColor, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (connectState.enabled && connectState.serverRunning) {
                            "Local server active • Connected devices: ${connectState.devices.count { it.connected }}"
                        } else if (connectState.enabled) {
                            "Waiting for local Wi-Fi or Ethernet connection..."
                        } else {
                            "Disabled by default • Enable to control HaloDeck from your smartphone"
                        },
                        color = themePreset.accentColor,
                        fontSize = 13.sp,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ConnectBtn(
                        label = if (connectState.enabled) "Disable Halo Connect" else "Enable Halo Connect",
                        accent = themePreset.accentColor,
                        highlighted = connectState.enabled,
                        onClick = onToggleEnabled,
                    )
                    if (connectState.enabled) {
                        ConnectBtn(
                            label = "New QR",
                            accent = themePreset.accentColor,
                            onClick = onRegenerateQr,
                        )
                    }
                }
            }
        }

        if (connectState.enabled) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(themePreset.cardFillColor)
                        .border(1.dp, themePreset.cardBorderColor, RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // QR Panel
                    Box(
                        modifier = Modifier
                            .size(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (qrBitmap != null) {
                            Image(bitmap = qrBitmap, contentDescription = "Pairing QR Code", modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Rounded.QrCode2, null, tint = Color.Black, modifier = Modifier.size(72.dp))
                        }
                    }

                    // 4-Step Beginner Instructions
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Connect Your Phone", color = themePreset.textColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        StepText("Step 1: Connect your phone and television to the same network.")
                        StepText("Step 2: Scan the QR code using your phone camera.")
                        StepText("Step 3: Approve the connection on your television.")
                        StepText("Step 4: Start using Halo Remote.")
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Note: Local HTTP is used on your private home network without internet or external servers.",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }

        // Connected & Remembered Devices
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Connected & Remembered Devices (${connectState.devices.size})",
                    color = themePreset.textColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (connectState.devices.isNotEmpty()) {
                    ConnectBtn(label = "Forget All Devices", accent = Color(0xFFF87171), onClick = onForgetAll)
                }
            }
        }

        if (connectState.devices.isEmpty()) {
            item {
                Text(
                    text = "No phones paired yet. Scan the QR code above after enabling Halo Connect.",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                )
            }
        } else {
            items(connectState.devices, key = { it.deviceId }) { dev ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(themePreset.cardFillColor)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Devices,
                            contentDescription = null,
                            tint = if (dev.connected) Color(0xFF34D399) else themePreset.textMutedColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(dev.friendlyName, color = themePreset.textColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${if (dev.connected) "Connected now" else "Remembered"} • Last seen: ${dev.lastSeenLabel}",
                                color = Color.White.copy(alpha = 0.60f),
                                fontSize = 12.sp,
                            )
                        }
                    }
                    ConnectBtn(
                        label = if (dev.connected) "Disconnect & Revoke" else "Forget",
                        accent = Color(0xFFF87171),
                        onClick = { onRevokeDevice(dev.deviceId) },
                    )
                }
            }
        }

        // Help & Troubleshooting + Optional Advanced Diagnostics
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Help & Troubleshooting", color = themePreset.textColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    ConnectBtn(
                        label = if (showAdvanced) "Hide Advanced Diagnostics" else "Advanced Diagnostics",
                        accent = themePreset.accentColor,
                        onClick = { showAdvanced = !showAdvanced },
                    )
                }
                Text(
                    text = "• Make sure both TV and phone are on the same home Wi-Fi or Ethernet network (avoid Guest Wi-Fi).",
                    color = themePreset.textMutedColor,
                    fontSize = 12.sp,
                )
                Text(
                    text = "• If your TV's IP address changed, tap 'New QR' and scan again.",
                    color = themePreset.textMutedColor,
                    fontSize = 12.sp,
                )
                if (showAdvanced) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Manual URL: ${connectState.localUrl ?: "Not available"} • Port: ${connectState.port}",
                        color = themePreset.accentColor,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun StepText(text: String) {
    Text(text = text, color = Color.White.copy(alpha = 0.88f), fontSize = 13.sp)
}

@Composable
private fun ConnectBtn(
    label: String,
    accent: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val themePreset = LocalHaloTheme.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                when {
                    isFocused -> accent
                    highlighted -> accent.copy(alpha = 0.25f)
                    else -> themePreset.cardFillColor
                }
            )
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) Color.White else themePreset.cardBorderColor,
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (isFocused) com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor else themePreset.textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
