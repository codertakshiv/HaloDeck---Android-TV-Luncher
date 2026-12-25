package com.auratv.launcher.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.PerformancePreset

private const val LIQUID_GLASS_AGSL = """
    uniform float2 uSize;
    uniform float uRadius;
    uniform float uRefraction;
    uniform float uReflection;
    uniform float uSpecular;
    uniform float uBaseAlpha;
    uniform float uIsBright;

    float sdRoundBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + float2(r);
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = uSize * 0.5;
        float2 p = fragCoord - halfSize;
        float d = sdRoundBox(p, halfSize, uRadius);
        float edgeDist = clamp(-d / max(uRadius, 12.0), 0.0, 1.0);

        // Optical curvature near edges, clear center
        float rim = pow(1.0 - edgeDist, 2.2);
        float2 n = normalize(p + float2(0.0001));

        // Top-left specular light source & bottom-right secondary reflection
        float topLeftSpec = pow(max(dot(-n, normalize(float2(0.7, 0.7))), 0.0), 2.0) * rim;
        float bottomRightRefl = pow(max(dot(n, normalize(float2(0.6, 0.8))), 0.0), 2.5) * rim;

        float3 baseColor = uIsBright > 0.5 ? float3(0.05, 0.10, 0.16) : float3(0.92, 0.96, 1.0);
        float alpha = uBaseAlpha + rim * (0.14 * uRefraction) + topLeftSpec * (0.28 * uSpecular);

        float3 specColor = float3(1.0, 1.0, 1.0) * (topLeftSpec * uSpecular * 0.55 + bottomRightRefl * uReflection * 0.25);
        float3 finalRgb = mix(baseColor, float3(1.0), clamp(rim * uReflection * 0.35, 0.0, 0.6)) + specColor;

        return half4(finalRgb * clamp(alpha, 0.0, 0.85), clamp(alpha, 0.0, 0.85));
    }
"""

@Composable
fun LiquidGlassBox(
    preferences: LauncherPreferences,
    modifier: Modifier = Modifier,
    opacity: Float = preferences.widgetTransparency,
    isBrightWallpaper: Boolean = true,
    cornerRadius: Dp = preferences.cornerRadiusDp.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val effectivePreset = remember(preferences.performancePreset) {
        PerformancePreset.resolveEffective(preferences.performancePreset, context)
    }
    val isPerf = effectivePreset == PerformancePreset.LITE || preferences.performanceMode
    val useAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        preferences.liquidGlassQuality.useShader &&
        !isPerf

    val baseAlpha = if (isBrightWallpaper) {
        (opacity + 0.14f).coerceIn(0.18f, 0.62f)
    } else {
        opacity.coerceIn(0.08f, 0.45f)
    }

    val surfaceModifier = if (useAgsl) {
        Modifier.liquidAgslModifier(
            cornerRadius = cornerRadius,
            refraction = preferences.liquidRefraction,
            reflection = preferences.liquidReflection,
            specular = preferences.liquidSpecular,
            baseAlpha = baseAlpha,
            isBrightWallpaper = isBrightWallpaper,
        )
    } else {
        // Lightweight fallback for Android < 13 or Lite quality
        val tint = if (isBrightWallpaper) Color(0xFF0A1420) else Color.White
        Modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    tint.copy(alpha = (baseAlpha + 0.08f * preferences.liquidSpecular).coerceAtMost(0.75f)),
                    tint.copy(alpha = baseAlpha),
                    tint.copy(alpha = (baseAlpha + 0.05f * preferences.liquidReflection).coerceAtMost(0.75f)),
                ),
                start = Offset(0f, 0f),
                end = Offset(700f, 700f),
            )
        )
    }

    val borderAlpha = (preferences.borderOpacity + 0.12f * preferences.liquidSpecular).coerceIn(0.10f, 0.55f)
    val rimBrush = remember(borderAlpha) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (borderAlpha + 0.16f).coerceAtMost(0.75f)),
                Color.White.copy(alpha = borderAlpha * 0.45f),
                Color.White.copy(alpha = (borderAlpha + 0.08f).coerceAtMost(0.65f)),
            ),
            start = Offset(0f, 0f),
            end = Offset(800f, 800f),
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(surfaceModifier)
            .border(
                border = BorderStroke(preferences.borderThicknessDp.dp, rimBrush),
                shape = shape,
            ),
        content = content,
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Modifier.liquidAgslModifier(
    cornerRadius: Dp,
    refraction: Float,
    reflection: Float,
    specular: Float,
    baseAlpha: Float,
    isBrightWallpaper: Boolean,
): Modifier = drawWithCache {
    val shader = RuntimeShader(LIQUID_GLASS_AGSL).apply {
        setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
        setFloatUniform("uRadius", cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f))
        setFloatUniform("uRefraction", refraction)
        setFloatUniform("uReflection", reflection)
        setFloatUniform("uSpecular", specular)
        setFloatUniform("uBaseAlpha", baseAlpha)
        setFloatUniform("uIsBright", if (isBrightWallpaper) 1f else 0f)
    }
    val brush = ShaderBrush(shader)
    onDrawBehind {
        drawRect(brush = brush)
    }
}
