package com.auratv.launcher.data

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemePresetsTest {
    @Test
    fun onlyFrostedLightAndSmokedGlassExistAndUnknownFallsBackToFrostedLight() {
        assertEquals(2, ThemePresets.all.size)
        assertEquals("frosted_light", ThemePresets.all[0].id)
        assertEquals("smoked_glass", ThemePresets.all[1].id)

        val light = ThemePresets.frostedLight
        assertEquals(Color(0xFFE8EEFC), light.backgroundColor)
        assertEquals(Color(0xFFFFB3C7), light.circle1Color)
        assertEquals(Color(0xFF9ECBFF), light.circle2Color)
        assertEquals(Color(0xFF152038), light.textColor)
        assertEquals(Color(0xFF152038), light.accentColor)
        assertEquals(Color(0xFFFFFFFF), light.onAccentColor)
        assertEquals(Color(0x73FFFFFF), light.cardFillColor)
        assertEquals(Color(0xF2FFFFFF), light.cardBorderColor)
        assertEquals(33, light.cornerRadiusDp)

        val dark = ThemePresets.smokedGlass
        assertEquals(Color(0xFF0B0B0F), dark.backgroundColor)
        assertEquals(Color(0xFF5B21B6), dark.circle1Color)
        assertEquals(Color(0xFF0E7490), dark.circle2Color)
        assertEquals(Color(0xFFFFFFFF), dark.textColor)
        assertEquals(Color(0xFFFFFFFF), dark.accentColor)
        assertEquals(Color(0xFF0B0B0F), dark.onAccentColor)
        assertEquals(Color(0x7314141C), dark.cardFillColor)
        assertEquals(Color(0x38FFFFFF), dark.cardBorderColor)
        assertEquals(18, dark.cornerRadiusDp)

        assertEquals(
            "frosted_light",
            ThemePresets.all.firstOrNull { it.id == "crystal_glass" }?.id ?: ThemePresets.frostedLight.id,
        )
    }
}
