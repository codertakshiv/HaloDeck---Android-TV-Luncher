package com.auratv.launcher.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.auratv.launcher.R

object ThemePresets {
    val frostedLight = ThemePreset(
        id = "frosted_light",
        name = "Frosted Light",
        backgroundColor = Color(0xFFE8EEFC),
        circle1Color = Color(0xFFFFB3C7),
        circle2Color = Color(0xFF9ECBFF),
        textColor = Color(0xFF152038),
        accentColor = Color(0xFF152038),
        onAccentColor = Color(0xFFFFFFFF),
        cardFillColor = Color(0x73FFFFFF),
        cardBorderColor = Color(0xF2FFFFFF),
        cornerRadiusDp = 33,
        fontResId = R.font.inter,
        gradientColors = listOf(Color(0xFFE8EEFC), Color(0xFFDCE7FA)),
        cardSurfaceColor = Color(0x73FFFFFF),
        panelSurfaceColor = Color(0xCCFFFFFF),
        focusBorderColor = Color(0xFF152038),
        isLight = true,
    )

    val smokedGlass = ThemePreset(
        id = "smoked_glass",
        name = "Smoked Glass",
        backgroundColor = Color(0xFF0B0B0F),
        circle1Color = Color(0xFF5B21B6),
        circle2Color = Color(0xFF0E7490),
        textColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFFFFFFF),
        onAccentColor = Color(0xFF0B0B0F),
        cardFillColor = Color(0x7314141C),
        cardBorderColor = Color(0x38FFFFFF),
        cornerRadiusDp = 18,
        fontResId = R.font.space_grotesk,
        gradientColors = listOf(Color(0xFF0B0B0F), Color(0xFF111118)),
        cardSurfaceColor = Color(0x7314141C),
        panelSurfaceColor = Color(0xCC14141C),
        focusBorderColor = Color(0xFFFFFFFF),
        isLight = false,
    )

    val all: List<ThemePreset> = listOf(
        frostedLight,
        smokedGlass,
    )

    fun resolve(
        @Suppress("UNUSED_PARAMETER") context: Context,
        id: String,
        @Suppress("UNUSED_PARAMETER") accentOverride: Long? = null,
        @Suppress("UNUSED_PARAMETER") focusOverride: Long? = null,
    ): ThemePreset {
        return all.firstOrNull { it.id == id } ?: frostedLight
    }
}
