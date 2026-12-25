package com.auratv.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auratv.launcher.data.LauncherPreferences

@Composable
fun GlassBox(
    preferences: LauncherPreferences,
    modifier: Modifier = Modifier,
    opacity: Float = preferences.widgetTransparency,
    isBrightWallpaper: Boolean = true,
    cornerRadius: Dp = preferences.cornerRadiusDp.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    tintColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    if (preferences.themePresetId == "liquid_glass" && tintColor == null) {
        LiquidGlassBox(
            preferences = preferences,
            modifier = modifier,
            opacity = opacity,
            isBrightWallpaper = isBrightWallpaper,
            cornerRadius = cornerRadius,
            shape = shape,
            content = content,
        )
        return
    }

    val adaptiveTint = tintColor ?: if (isBrightWallpaper) {
        Color(0xFF0A1420)
    } else {
        Color(preferences.glassTintHex)
    }
    val safeOpacity = if (isBrightWallpaper) {
        (opacity + 0.14f).coerceIn(0.18f, 0.72f)
    } else {
        opacity.coerceIn(0.08f, 0.75f)
    }
    val borderAlpha = preferences.borderOpacity.coerceIn(0.06f, 0.40f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(adaptiveTint.copy(alpha = safeOpacity))
            .border(
                border = BorderStroke(preferences.borderThicknessDp.dp, Color.White.copy(alpha = borderAlpha)),
                shape = shape,
            ),
        content = content,
    )
}
