package com.auratv.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme
import com.auratv.launcher.data.ThemePreset
import com.auratv.launcher.data.ThemePresets

val LocalHaloTheme = staticCompositionLocalOf { ThemePresets.frostedLight }

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AuraTVTheme(
    themePreset: ThemePreset = ThemePresets.frostedLight,
    accentColor: Color = themePreset.accentColor,
    content: @Composable () -> Unit,
) {
    val fontFamily = remember(themePreset.fontResId) {
        FontFamily(Font(themePreset.fontResId))
    }

    val baseTypography = Typography()
    val tvTypography = remember(fontFamily) {
        Typography(
            displayLarge = baseTypography.displayLarge.copy(fontFamily = fontFamily),
            displayMedium = baseTypography.displayMedium.copy(fontFamily = fontFamily),
            displaySmall = baseTypography.displaySmall.copy(fontFamily = fontFamily),
            headlineLarge = baseTypography.headlineLarge.copy(fontFamily = fontFamily),
            headlineMedium = baseTypography.headlineMedium.copy(fontFamily = fontFamily),
            headlineSmall = baseTypography.headlineSmall.copy(fontFamily = fontFamily),
            titleLarge = baseTypography.titleLarge.copy(fontFamily = fontFamily),
            titleMedium = baseTypography.titleMedium.copy(fontFamily = fontFamily),
            titleSmall = baseTypography.titleSmall.copy(fontFamily = fontFamily),
            bodyLarge = baseTypography.bodyLarge.copy(fontFamily = fontFamily),
            bodyMedium = baseTypography.bodyMedium.copy(fontFamily = fontFamily),
            bodySmall = baseTypography.bodySmall.copy(fontFamily = fontFamily),
            labelLarge = baseTypography.labelLarge.copy(fontFamily = fontFamily),
            labelMedium = baseTypography.labelMedium.copy(fontFamily = fontFamily),
            labelSmall = baseTypography.labelSmall.copy(fontFamily = fontFamily),
        )
    }

    val tvColorScheme = if (themePreset.isLight) {
        lightColorScheme(
            primary = accentColor,
            onPrimary = themePreset.onAccentColor,
            primaryContainer = accentColor.copy(alpha = 0.14f),
            onPrimaryContainer = themePreset.textColor,
            secondary = Color(0xFF475569),
            onSecondary = Color.White,
            background = themePreset.backgroundColor,
            onBackground = themePreset.textColor,
            surface = themePreset.cardFillColor,
            onSurface = themePreset.textColor,
            surfaceVariant = themePreset.cardFillColor,
            onSurfaceVariant = themePreset.textColor.copy(alpha = 0.78f),
            border = themePreset.cardBorderColor,
        )
    } else {
        darkColorScheme(
            primary = accentColor,
            onPrimary = themePreset.onAccentColor,
            primaryContainer = accentColor.copy(alpha = 0.18f),
            onPrimaryContainer = themePreset.textColor,
            secondary = Color(0xFF94A3B8),
            onSecondary = Color(0xFF0B0B0F),
            background = themePreset.backgroundColor,
            onBackground = themePreset.textColor,
            surface = themePreset.cardFillColor,
            onSurface = themePreset.textColor,
            surfaceVariant = themePreset.cardFillColor,
            onSurfaceVariant = themePreset.textColor.copy(alpha = 0.80f),
            border = themePreset.cardBorderColor,
        )
    }

    CompositionLocalProvider(
        LocalHaloTheme provides themePreset,
        LocalContentColor provides themePreset.textColor,
        LocalTextStyle provides TextStyle(fontFamily = fontFamily),
    ) {
        MaterialTheme(
            colorScheme = tvColorScheme,
            typography = tvTypography,
            content = content,
        )
    }
}
