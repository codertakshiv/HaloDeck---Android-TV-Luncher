package com.auratv.launcher.data

import androidx.compose.ui.graphics.Color

object ThemePresets {
    val all: List<ThemePreset> = listOf(
        ThemePreset(
            id = "midnight_aurora",
            name = "Midnight Aurora",
            gradientColors = listOf(
                Color(0xFF060B18),
                Color(0xFF0F1E3D),
                Color(0xFF1A1438),
                Color(0xFF070B14),
            ),
            accentColor = Color(0xFF38BDF8),
            cardSurfaceColor = Color(0x24FFFFFF),
            focusBorderColor = Color(0xFF7DD3FC),
        ),
        ThemePreset(
            id = "obsidian_glass",
            name = "Obsidian Glass",
            gradientColors = listOf(
                Color(0xFF07080A),
                Color(0xFF13161C),
                Color(0xFF1B1F28),
                Color(0xFF090A0D),
            ),
            accentColor = Color(0xFFE2E8F0),
            cardSurfaceColor = Color(0x1FFFFFFF),
            focusBorderColor = Color(0xFFF8FAFC),
        ),
        ThemePreset(
            id = "nordic_emerald",
            name = "Nordic Emerald",
            gradientColors = listOf(
                Color(0xFF041210),
                Color(0xFF0A2923),
                Color(0xFF0D2130),
                Color(0xFF050E0E),
            ),
            accentColor = Color(0xFF34D399),
            cardSurfaceColor = Color(0x22FFFFFF),
            focusBorderColor = Color(0xFF6EE7B7),
        ),
        ThemePreset(
            id = "cyber_dusk",
            name = "Cyber Dusk",
            gradientColors = listOf(
                Color(0xFF12081E),
                Color(0xFF28113E),
                Color(0xFF3A1233),
                Color(0xFF0D0614),
            ),
            accentColor = Color(0xFFF472B6),
            cardSurfaceColor = Color(0x22FFFFFF),
            focusBorderColor = Color(0xFFF9A8D4),
        ),
        ThemePreset(
            id = "warm_amber",
            name = "Warm Cinema",
            gradientColors = listOf(
                Color(0xFF140B06),
                Color(0xFF2B160B),
                Color(0xFF1E1318),
                Color(0xFF0C0705),
            ),
            accentColor = Color(0xFFFBBF24),
            cardSurfaceColor = Color(0x22FFFFFF),
            focusBorderColor = Color(0xFFFDE68A),
        ),
    )

    fun findById(id: String): ThemePreset = all.firstOrNull { it.id == id } ?: all.first()
}
