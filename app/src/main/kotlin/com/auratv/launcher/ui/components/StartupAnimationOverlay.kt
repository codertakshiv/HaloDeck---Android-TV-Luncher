package com.auratv.launcher.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.auratv.launcher.R
import com.auratv.launcher.data.StartupAnimationPreset
import com.auratv.launcher.data.ThemePreset
import kotlinx.coroutines.delay

object ColdStartTracker {
    var hasPlayed: Boolean = false
}

@Composable
fun StartupAnimationOverlay(
    preset: StartupAnimationPreset,
    performanceMode: Boolean,
    themePreset: ThemePreset,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val animatorScale = remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)
        }.getOrDefault(1.0f)
    }

    if (preset == StartupAnimationPreset.DISABLED || performanceMode || animatorScale == 0f) {
        LaunchedEffect(Unit) { onFinished() }
        return
    }

    var reveal by remember { mutableStateOf(false) }
    var fadeOut by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (reveal) 1.0f else 0.86f,
        animationSpec = tween(durationMillis = (preset.durationMs * 0.55f).toInt(), easing = FastOutSlowInEasing),
        label = "startup_scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (fadeOut) 0f else if (reveal) 1f else 0f,
        animationSpec = tween(durationMillis = (preset.durationMs * 0.45f).toInt(), easing = FastOutSlowInEasing),
        label = "startup_alpha",
    )

    LaunchedEffect(Unit) {
        reveal = true
        delay((preset.durationMs * 0.65f).toLong())
        fadeOut = true
        delay((preset.durationMs * 0.45f).toLong())
        onFinished()
    }

    val bgBrush = when (preset) {
        StartupAnimationPreset.LIQUID_REVEAL -> Brush.radialGradient(
            colors = listOf(themePreset.accentColor.copy(alpha = 0.30f), Color(0xFF060E18))
        )
        StartupAnimationPreset.CRYSTAL_PULSE -> Brush.linearGradient(
            colors = listOf(Color(0xFF081422), themePreset.accentColor.copy(alpha = 0.22f), Color(0xFF060E18))
        )
        else -> Brush.verticalGradient(colors = listOf(Color(0xFF060C14), Color(0xFF091320)))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .background(bgBrush),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "HaloDeck",
                modifier = Modifier.size(124.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "HaloDeck",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp,
            )
        }
    }
}
