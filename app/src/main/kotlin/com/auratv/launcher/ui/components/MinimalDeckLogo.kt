package com.auratv.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

object MinimalDeckColors {
    val MidnightGraphite = Color(0xFF15181E)
    val IceWhite = Color(0xFFF4F7FA)
    val SlateGray = Color(0xFF8B98A8)
    val CyanAccent = Color(0xFF27C6EC)
}

/**
 * Renders the Minimal Deck 120x120 geometric symbol using Compose Canvas (zero raster overhead).
 */
@Composable
fun MinimalDeckLogo(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    lightEdition: Boolean = false,
    accentTileColor: Color? = null,
    outlineAlpha: Float = 1f,
    tilesAlpha: Float = 1f,
    tilesScale: Float = 1f,
) {
    val outlineColor = if (lightEdition) MinimalDeckColors.MidnightGraphite else MinimalDeckColors.IceWhite
    val primaryTileColor = if (lightEdition) MinimalDeckColors.MidnightGraphite else MinimalDeckColors.IceWhite
    val fourthTileColor = accentTileColor ?: MinimalDeckColors.SlateGray

    Canvas(modifier = modifier.size(size)) {
        val unit = this.size.minDimension / 120f

        if (outlineAlpha > 0f) {
            drawRoundRect(
                color = outlineColor.copy(alpha = outlineAlpha),
                topLeft = Offset(18f * unit, 18f * unit),
                size = Size(84f * unit, 84f * unit),
                cornerRadius = CornerRadius(24f * unit, 24f * unit),
                style = Stroke(width = (3f * unit).coerceAtLeast(1.2f)),
            )
        }

        if (tilesAlpha > 0f) {
            val tilePositions = listOf(
                33f to 33f,
                62f to 33f,
                33f to 62f,
                62f to 62f,
            )
            tilePositions.forEachIndexed { idx, (tx, ty) ->
                val baseSize = 25f * unit
                val scaledSize = baseSize * tilesScale
                val inset = (baseSize - scaledSize) * 0.5f
                val col = if (idx == 3) fourthTileColor else primaryTileColor
                drawRoundRect(
                    color = col.copy(alpha = tilesAlpha),
                    topLeft = Offset(tx * unit + inset, ty * unit + inset),
                    size = Size(scaledSize, scaledSize),
                    cornerRadius = CornerRadius(4f * unit * tilesScale, 4f * unit * tilesScale),
                )
            }
        }
    }
}

@Composable
fun MinimalDeckLockup(
    modifier: Modifier = Modifier,
    symbolSize: Dp = 18.dp,
    fontSize: TextUnit = 13.sp,
    lightEdition: Boolean = false,
    accentTileColor: Color? = null,
) {
    val textColor = if (lightEdition) MinimalDeckColors.MidnightGraphite else MinimalDeckColors.IceWhite
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MinimalDeckLogo(
            size = symbolSize,
            lightEdition = lightEdition,
            accentTileColor = accentTileColor,
        )
        Text(
            text = "HaloDeck",
            color = textColor,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
        )
    }
}
