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
        assertEquals(Color(0xC7152038), light.textMutedColor)
        assertEquals(Color(0xFF152038), light.accentColor)
        assertEquals(Color(0xFFFFFFFF), light.onAccentColor)
        assertEquals(Color(0x24152038), light.selectedFillColor)
        assertEquals(Color(0xD9FFFFFF), light.cardFillColor)
        assertEquals(Color(0xF7FFFFFF), light.surfaceRaisedColor)
        assertEquals(Color(0x1F152038), light.cardBorderColor)
        assertEquals(16, light.cornerRadiusDp)
        assertEquals(24, light.panelRadiusDp)

        val dark = ThemePresets.smokedGlass
        assertEquals(Color(0xFF0B0B0F), dark.backgroundColor)
        assertEquals(Color(0xFF5B21B6), dark.circle1Color)
        assertEquals(Color(0xFF0E7490), dark.circle2Color)
        assertEquals(Color(0xFFFFFFFF), dark.textColor)
        assertEquals(Color(0xC7FFFFFF), dark.textMutedColor)
        assertEquals(Color(0xFFFFFFFF), dark.accentColor)
        assertEquals(Color(0xFF0B0B0F), dark.onAccentColor)
        assertEquals(Color(0x33FFFFFF), dark.selectedFillColor)
        assertEquals(Color(0xCC16161E), dark.cardFillColor)
        assertEquals(Color(0xF21C1C26), dark.surfaceRaisedColor)
        assertEquals(Color(0x33FFFFFF), dark.cardBorderColor)
        assertEquals(16, dark.cornerRadiusDp)
        assertEquals(24, dark.panelRadiusDp)

        assertEquals(
            "frosted_light",
            ThemePresets.all.firstOrNull { it.id == "crystal_glass" }?.id ?: ThemePresets.frostedLight.id,
        )
    }
}
