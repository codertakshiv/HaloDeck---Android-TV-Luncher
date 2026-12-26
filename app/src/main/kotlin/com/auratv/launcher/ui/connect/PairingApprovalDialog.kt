package com.auratv.launcher.ui.connect

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.auratv.launcher.connect.PairingRequest
import com.auratv.launcher.data.ThemePreset

@Composable
fun PairingApprovalDialog(
    request: PairingRequest,
    themePreset: ThemePreset,
    onAllowRemember: () -> Unit,
    onAllowOnce: () -> Unit,
    onDeny: () -> Unit,
) {
    val allowFocus = remember { FocusRequester() }
    LaunchedEffect(request.requestId) {
        runCatching { allowFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Back) {
                    onDeny()
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
                .width(460.dp)
                .clip(shape)
                .background(Color(0xF208111D))
                .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Halo Remote Pairing Request", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "\"${request.deviceName}\" (${request.clientIp}) wants to connect to HaloDeck.",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))

            ApprovalBtn(
                label = "Allow & Remember This Device",
                accent = themePreset.accentColor,
                modifier = Modifier.focusRequester(allowFocus),
                onClick = onAllowRemember,
            )
            ApprovalBtn(
                label = "Allow Once",
                accent = themePreset.accentColor,
                onClick = onAllowOnce,
            )
            ApprovalBtn(
                label = "Deny",
                accent = Color(0xFFF87171),
                onClick = onDeny,
            )
        }
    }
}

@Composable
private fun ApprovalBtn(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isFocused) accent else Color.White.copy(alpha = 0.12f))
            .border(1.dp, if (isFocused) Color.White else Color.White.copy(alpha = 0.18f), shape)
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (isFocused) com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor else Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
