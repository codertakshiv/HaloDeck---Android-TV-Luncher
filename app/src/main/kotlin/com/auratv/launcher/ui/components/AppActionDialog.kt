package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.data.ThemePreset

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AppActionDialog(
    app: AppInfo,
    isPinned: Boolean,
    isHidden: Boolean,
    themePreset: ThemePreset,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(app.packageName) {
        firstFocus.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Back) {
                    onDismiss()
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(themePreset.panelRadiusDp.dp))
                .background(themePreset.surfaceRaisedColor)
                .border(1.5.dp, themePreset.cardBorderColor, RoundedCornerShape(themePreset.panelRadiusDp.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = app.label,
                color = themePreset.textColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = app.packageName,
                color = Color.White.copy(alpha = 0.50f),
                fontSize = 12.sp,
            )

            Spacer(modifier = Modifier.height(6.dp))

            DialogActionItem(
                label = "Open App",
                icon = Icons.Rounded.PlayArrow,
                themePreset = themePreset,
                modifier = Modifier.focusRequester(firstFocus),
                onClick = {
                    onDismiss()
                    onOpen()
                },
            )

            DialogActionItem(
                label = if (isPinned) "Remove from Favorites" else "Pin to Favorites",
                icon = if (isPinned) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                themePreset = themePreset,
                onClick = {
                    onTogglePin()
                    onDismiss()
                },
            )

            if (isPinned) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DialogActionItem(
                        label = "Move Left",
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        themePreset = themePreset,
                        modifier = Modifier.weight(1f),
                        onClick = onMoveLeft,
                    )
                    DialogActionItem(
                        label = "Move Right",
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        themePreset = themePreset,
                        modifier = Modifier.weight(1f),
                        onClick = onMoveRight,
                    )
                }
            }

            DialogActionItem(
                label = if (isHidden) "Unhide App" else "Hide App",
                icon = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                themePreset = themePreset,
                onClick = {
                    onToggleHidden()
                    onDismiss()
                },
            )

            DialogActionItem(
                label = "App Info",
                icon = Icons.Rounded.Info,
                themePreset = themePreset,
                onClick = {
                    onDismiss()
                    onAppInfo()
                },
            )

            if (!app.isSystemApp) {
                DialogActionItem(
                    label = "Uninstall",
                    icon = Icons.Rounded.DeleteOutline,
                    themePreset = themePreset,
                    tint = Color(0xFFF87171),
                    onClick = {
                        onDismiss()
                        onUninstall()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DialogActionItem(
    label: String,
    icon: ImageVector,
    themePreset: ThemePreset,
    modifier: Modifier = Modifier,
    tint: Color = themePreset.textColor,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = themePreset.cardFillColor,
            focusedContainerColor = themePreset.accentColor,
            contentColor = tint,
            focusedContentColor = themePreset.onAccentColor,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.5.dp, themePreset.cardBorderColor),
                shape = RoundedCornerShape(16.dp),
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, themePreset.accentColor),
                shape = RoundedCornerShape(16.dp),
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
