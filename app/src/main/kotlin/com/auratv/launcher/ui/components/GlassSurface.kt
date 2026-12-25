package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.auratv.launcher.data.BackdropBlurCache
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.ui.theme.LocalHaloTheme

fun Modifier.preBlurredBackdrop(
    theme: ThemePreset,
): Modifier = composed {
    val rootView = LocalView.current
    var boundsInRoot by remember { mutableStateOf<Rect?>(null) }
    val blurred = remember(theme.id) { BackdropBlurCache.getOrCreate(theme) }

    this
        .onGloballyPositioned { coords ->
            boundsInRoot = coords.boundsInRoot()
        }
        .drawBehind {
            val rect = boundsInRoot
            val rootW = rootView.width.toFloat().coerceAtLeast(1f)
            val rootH = rootView.height.toFloat().coerceAtLeast(1f)
            if (rect != null && rect.width > 0f && rect.height > 0f) {
                val srcX = ((rect.left / rootW) * blurred.width).toInt().coerceIn(0, blurred.width - 1)
                val srcY = ((rect.top / rootH) * blurred.height).toInt().coerceIn(0, blurred.height - 1)
                val srcW = ((rect.width / rootW) * blurred.width).toInt().coerceIn(1, blurred.width - srcX)
                val srcH = ((rect.height / rootH) * blurred.height).toInt().coerceIn(1, blurred.height - srcY)
                drawImage(
                    image = blurred,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(srcW, srcH),
                    dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                )
            } else {
                drawImage(
                    image = blurred,
                    dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                )
            }
        }
}

@Composable
fun GlassBox(
    preferences: LauncherPreferences,
    modifier: Modifier = Modifier,
    opacity: Float = preferences.widgetTransparency,
    isBrightWallpaper: Boolean = true,
    cornerRadius: Dp = LocalHaloTheme.current.cornerRadiusDp.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    tintColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = LocalHaloTheme.current
    val fill = tintColor ?: theme.cardFillColor

    Box(
        modifier = modifier
            .shadow(elevation = 10.dp, shape = shape, clip = false)
            .clip(shape)
            .preBlurredBackdrop(theme)
            .background(fill)
            .border(
                border = BorderStroke(1.5.dp, theme.cardBorderColor),
                shape = shape,
            ),
        content = content,
    )
}
