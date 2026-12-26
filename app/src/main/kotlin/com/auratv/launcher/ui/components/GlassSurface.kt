package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.auratv.launcher.data.BackdropBlurCache
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.ui.theme.LocalHaloTheme

/**
 * Draws the aligned pre-blurred background image behind a card using positionInRoot() and the
 * card's full size (not boundsInRoot(), which clips at viewport edges). Implemented as a
 * Modifier.Node with zero composed {} wrapper overhead.
 */
@Composable
fun rememberPreBlurredBackdrop(
    theme: ThemePreset,
    preferences: LauncherPreferences,
): ImageBitmap? {
    val context = LocalContext.current
    val key = BackdropBlurCache.cacheKey(theme, preferences)
    var bitmap by remember(key) { mutableStateOf(BackdropBlurCache.getCached(key)) }

    LaunchedEffect(key) {
        if (bitmap == null) {
            bitmap = BackdropBlurCache.getOrCreateAsync(context, theme, preferences)
        }
    }
    return bitmap
}

fun Modifier.preBlurredBackdrop(
    blurredBitmap: ImageBitmap?,
    rootWidthPx: Float,
    rootHeightPx: Float,
): Modifier = this.then(
    PreBlurredBackdropElement(
        blurredBitmap = blurredBitmap,
        rootWidthPx = rootWidthPx,
        rootHeightPx = rootHeightPx,
    )
)

@Composable
fun Modifier.preBlurredBackdrop(
    theme: ThemePreset,
    preferences: LauncherPreferences = LauncherPreferences(wallpaperMode = com.auratv.launcher.data.WallpaperMode.PRESET),
): Modifier {
    val rootView = LocalView.current
    val bmp = rememberPreBlurredBackdrop(theme, preferences)
    return this.preBlurredBackdrop(
        blurredBitmap = bmp,
        rootWidthPx = rootView.width.toFloat().coerceAtLeast(1f),
        rootHeightPx = rootView.height.toFloat().coerceAtLeast(1f),
    )
}

private data class PreBlurredBackdropElement(
    val blurredBitmap: ImageBitmap?,
    val rootWidthPx: Float,
    val rootHeightPx: Float,
) : ModifierNodeElement<PreBlurredBackdropNode>() {
    override fun create() = PreBlurredBackdropNode(blurredBitmap, rootWidthPx, rootHeightPx)

    override fun update(node: PreBlurredBackdropNode) {
        node.blurredBitmap = blurredBitmap
        node.rootWidthPx = rootWidthPx
        node.rootHeightPx = rootHeightPx
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "preBlurredBackdrop"
    }
}

private class PreBlurredBackdropNode(
    var blurredBitmap: ImageBitmap?,
    var rootWidthPx: Float,
    var rootHeightPx: Float,
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    private var posInRoot: Offset = Offset.Zero
    private var cardSize: IntSize = IntSize.Zero

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val newPos = coordinates.positionInRoot()
        val newSize = coordinates.size
        if (newPos != posInRoot || newSize != cardSize) {
            posInRoot = newPos
            cardSize = newSize
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        val bmp = blurredBitmap
        if (bmp != null && cardSize.width > 0 && cardSize.height > 0) {
            val rw = rootWidthPx.coerceAtLeast(1f)
            val rh = rootHeightPx.coerceAtLeast(1f)
            val srcX = ((posInRoot.x / rw) * bmp.width).toInt().coerceIn(0, bmp.width - 1)
            val srcY = ((posInRoot.y / rh) * bmp.height).toInt().coerceIn(0, bmp.height - 1)
            val srcW = ((cardSize.width / rw) * bmp.width).toInt().coerceIn(1, bmp.width - srcX)
            val srcH = ((cardSize.height / rh) * bmp.height).toInt().coerceIn(1, bmp.height - srcY)
            drawImage(
                image = bmp,
                srcOffset = IntOffset(srcX, srcY),
                srcSize = IntSize(srcW, srcH),
                dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
            )
        }
        drawContent()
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
    val rootView = LocalView.current
    val blurred = rememberPreBlurredBackdrop(theme, preferences)

    Box(
        modifier = modifier
            .shadow(elevation = 2.dp, shape = shape, clip = false)
            .clip(shape)
            .preBlurredBackdrop(
                blurredBitmap = blurred,
                rootWidthPx = rootView.width.toFloat().coerceAtLeast(1f),
                rootHeightPx = rootView.height.toFloat().coerceAtLeast(1f),
            )
            .background(fill)
            .border(
                border = BorderStroke(1.5.dp, theme.cardBorderColor),
                shape = shape,
            ),
        content = content,
    )
}
