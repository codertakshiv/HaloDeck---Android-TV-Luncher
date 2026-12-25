package com.auratv.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AuraTVTheme(
    accentColor: Color = Color(0xFF38BDF8),
    content: @Composable () -> Unit,
) {
    val tvColorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = Color(0xFF04131D),
        primaryContainer = accentColor.copy(alpha = 0.22f),
        onPrimaryContainer = Color.White,
        secondary = Color(0xFF94A3B8),
        onSecondary = Color(0xFF0F172A),
        background = Color(0xFF060911),
        onBackground = Color(0xFFF8FAFC),
        surface = Color(0xFF0F172A),
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFF1E293B),
        onSurfaceVariant = Color(0xFFCBD5E1),
        border = Color.White.copy(alpha = 0.16f),
    )

    MaterialTheme(
        colorScheme = tvColorScheme,
        content = content,
    )
}
