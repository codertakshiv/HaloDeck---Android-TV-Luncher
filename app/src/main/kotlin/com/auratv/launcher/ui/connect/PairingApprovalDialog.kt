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
        val shape = RoundedCornerShape(themePreset.panelRadiusDp.dp)
        Column(
            modifier = Modifier
                .width(460.dp)
                .clip(shape)
                .background(themePreset.surfaceRaisedColor)
                .border(1.5.dp, themePreset.cardBorderColor, shape)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Halo Remote Pairing Request", color = themePreset.textColor, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "\"${request.deviceName}\" (${request.clientIp}) wants to connect to HaloDeck.",
                color = themePreset.textMutedColor,
                fontSize = 14.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))

            ApprovalBtn(
                label = "Allow & Remember This Device",
                themePreset = themePreset,
                onClick = onAllowRemember,
            )
            ApprovalBtn(
                label = "Allow Once",
                themePreset = themePreset,
                onClick = onAllowOnce,
            )
            ApprovalBtn(
                label = "Deny",
                themePreset = themePreset,
                isDestructive = true,
                modifier = Modifier.focusRequester(allowFocus),
                onClick = onDeny,
            )
        }
    }
}

@Composable
private fun ApprovalBtn(
    label: String,
    themePreset: ThemePreset,
    isDestructive: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        isFocused && isDestructive -> Color(0xFFDC2626)
        isFocused -> themePreset.accentColor
        else -> themePreset.cardFillColor
    }
    val fg = when {
        isFocused && isDestructive -> Color.White
        isFocused -> themePreset.onAccentColor
        isDestructive -> Color(0xFFEF4444)
        else -> themePreset.textColor
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.5.dp, if (isFocused) Color.Transparent else themePreset.cardBorderColor, shape)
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
            color = fg,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
