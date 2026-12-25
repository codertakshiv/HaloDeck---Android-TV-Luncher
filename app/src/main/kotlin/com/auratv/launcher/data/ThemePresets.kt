package com.auratv.launcher.data

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.ui.graphics.Color

object ThemePresets {
    val all: List<ThemePreset> = listOf(
        ThemePreset(
            id = "crystal_glass",
            name = "Crystal Glass",
            gradientColors = listOf(
                Color(0xFF0A4D6E),
                Color(0xFF0E6BA8),
                Color(0xFF1F4E78),
                Color(0xFF092338),
            ),
            accentColor = Color(0xFF22D3EE),
            cardSurfaceColor = Color(0xFFFFFFFF),
            panelSurfaceColor = Color(0xFF0F2438),
            focusBorderColor = Color(0xFFFACC15),
        ),
        ThemePreset(
            id = "liquid_glass",
            name = "Liquid Glass",
            gradientColors = listOf(
                Color(0xFF0B3B5B),
                Color(0xFF135D88),
                Color(0xFF1C4366),
                Color(0xFF081B2C),
            ),
            accentColor = Color(0xFF38BDF8),
            cardSurfaceColor = Color(0xFFFFFFFF),
            panelSurfaceColor = Color(0xFF0C1E30),
            focusBorderColor = Color(0xFFFACC15),
        ),
        ThemePreset(
            id = "glass",
            name = "Glass",
            gradientColors = listOf(
                Color(0xFF0A2E4D),
                Color(0xFF164E78),
                Color(0xFF283E56),
                Color(0xFF0A1929),
            ),
            accentColor = Color(0xFF38BDF8),
            cardSurfaceColor = Color(0xFF142234),
            panelSurfaceColor = Color(0xFF0B1522),
            focusBorderColor = Color(0xFFFACC15),
        ),
        ThemePreset(
            id = "amoled",
            name = "AMOLED Black",
            gradientColors = listOf(
                Color(0xFF000000),
                Color(0xFF050608),
                Color(0xFF000000),
            ),
            accentColor = Color(0xFF38BDF8),
            cardSurfaceColor = Color(0xFF0E1015),
            panelSurfaceColor = Color(0xFF050608),
            focusBorderColor = Color(0xFF38BDF8),
        ),
        ThemePreset(
            id = "minimal",
            name = "Minimal",
            gradientColors = listOf(
                Color(0xFF0E1116),
                Color(0xFF161B22),
                Color(0xFF0D1117),
            ),
            accentColor = Color(0xFFE2E8F0),
            cardSurfaceColor = Color(0xFF1C2128),
            panelSurfaceColor = Color(0xFF12161C),
            focusBorderColor = Color(0xFFFFFFFF),
        ),
        ThemePreset(
            id = "dark",
            name = "Dark Slate",
            gradientColors = listOf(
                Color(0xFF090C12),
                Color(0xFF131A29),
                Color(0xFF0B0F18),
            ),
            accentColor = Color(0xFF818CF8),
            cardSurfaceColor = Color(0xFF182032),
            panelSurfaceColor = Color(0xFF0E1420),
            focusBorderColor = Color(0xFFFACC15),
        ),
        ThemePreset(
            id = "light",
            name = "Light Frost",
            gradientColors = listOf(
                Color(0xFFDCE7F3),
                Color(0xFFC4D7ED),
                Color(0xFFE2E8F0),
            ),
            accentColor = Color(0xFF0284C7),
            cardSurfaceColor = Color(0xFFF1F5F9),
            panelSurfaceColor = Color(0xFFE2E8F0),
            focusBorderColor = Color(0xFF0284C7),
            isLight = true,
        ),
        ThemePreset(
            id = "dynamic",
            name = "Dynamic Color",
            gradientColors = listOf(
                Color(0xFF0B192C),
                Color(0xFF1E3A5F),
                Color(0xFF0F2038),
            ),
            accentColor = Color(0xFF38BDF8),
            cardSurfaceColor = Color(0xFF162840),
            panelSurfaceColor = Color(0xFF0D1A2B),
            focusBorderColor = Color(0xFFFACC15),
            isDynamic = true,
        ),
    )

    fun resolve(
        context: Context,
        id: String,
        accentOverride: Long? = null,
        focusOverride: Long? = null,
    ): ThemePreset {
        val base = all.firstOrNull { it.id == id } ?: all.first()
        val resolved = if (base.isDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dyn = dynamicDarkColorScheme(context)
            base.copy(
                gradientColors = listOf(dyn.background, dyn.surfaceVariant, dyn.background),
                accentColor = dyn.primary,
                cardSurfaceColor = dyn.surfaceVariant,
                panelSurfaceColor = dyn.surface,
                focusBorderColor = dyn.primary,
            )
        } else {
            base
        }
        return resolved.copy(
            accentColor = accentOverride?.let { Color(it) } ?: resolved.accentColor,
            focusBorderColor = focusOverride?.let { Color(it) } ?: resolved.focusBorderColor,
        )
    }
}
