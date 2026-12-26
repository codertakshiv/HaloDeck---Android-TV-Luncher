package com.auratv.launcher.ui.speedtest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.auratv.launcher.ui.theme.LocalHaloTheme
import com.auratv.launcher.data.SpeedTestPhase
import com.auratv.launcher.data.SpeedTestProgress
import com.auratv.launcher.data.SpeedTestRecord
import com.auratv.launcher.data.ThemePreset
import java.util.Locale

@Composable
fun SpeedTestOverlay(
    progress: SpeedTestProgress,
    history: List<SpeedTestRecord>,
    lightweightMode: Boolean,
    themePreset: ThemePreset,
    onToggleLightweight: () -> Unit,
    onStartTest: () -> Unit,
    onCancelTest: () -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val startFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { startFocus.requestFocus() }
    }

    val isRunning = progress.phase == SpeedTestPhase.LATENCY ||
        progress.phase == SpeedTestPhase.DOWNLOAD ||
        progress.phase == SpeedTestPhase.UPLOAD

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Back) {
                    if (isRunning) onCancelTest()
                    onDismiss()
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
                .width(740.dp)
                .clip(shape)
                .background(themePreset.surfaceRaisedColor)
                .border(1.dp, themePreset.cardBorderColor, shape)
                .padding(24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Internet Speed Test", color = themePreset.textColor, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Uses Cloudflare speed endpoints • Consumes internet data (${if (lightweightMode) "~7 MB" else "~28 MB"})",
                        color = themePreset.textMutedColor,
                        fontSize = 12.sp,
                    )
                }

                SpeedBtn(
                    label = if (lightweightMode) "Lightweight: ON" else "Lightweight: OFF",
                    accent = themePreset.accentColor,
                    onClick = onToggleLightweight,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Arc Gauge
                Box(
                    modifier = Modifier.size(190.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val sweep = (progress.liveSpeedMbps / 150.0).toFloat().coerceIn(0.05f, 1f) * 240f
                    Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        drawArc(
                            color = themePreset.cardBorderColor,
                            startAngle = 150f,
                            sweepAngle = 240f,
                            useCenter = false,
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = themePreset.accentColor,
                            startAngle = 150f,
                            sweepAngle = if (progress.phase == SpeedTestPhase.IDLE) 0f else sweep,
                            useCenter = false,
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(Locale.US, "%.1f", progress.liveSpeedMbps),
                            color = themePreset.textColor,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(text = "Mbps", color = themePreset.accentColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (progress.phase) {
                                SpeedTestPhase.IDLE -> "Ready"
                                SpeedTestPhase.LATENCY -> "Measuring Ping..."
                                SpeedTestPhase.DOWNLOAD -> "Downloading..."
                                SpeedTestPhase.UPLOAD -> "Uploading..."
                                SpeedTestPhase.COMPLETED -> "Completed"
                                SpeedTestPhase.CANCELLED -> "Cancelled"
                                SpeedTestPhase.ERROR -> "Error"
                            },
                            color = themePreset.textMutedColor,
                            fontSize = 12.sp,
                        )
                    }
                }

                // Metrics Grid
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricBox("Download", String.format(Locale.US, "%.1f Mbps", progress.downloadMbps), Modifier.weight(1f))
                        MetricBox("Upload", String.format(Locale.US, "%.1f Mbps", progress.uploadMbps), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricBox("Latency", "${progress.latencyMs} ms", Modifier.weight(1f))
                        MetricBox("Jitter", "${progress.jitterMs} ms", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricBox("Connection", progress.connectionType, Modifier.weight(1f))
                        MetricBox("Completed", progress.completedAt.ifBlank { "--" }, Modifier.weight(1f))
                    }
                }
            }

            if (progress.errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = progress.errorMessage, color = Color(0xFFF87171), fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Actions
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isRunning) {
                    SpeedBtn(
                        label = "Cancel Test",
                        accent = Color(0xFFF87171),
                        modifier = Modifier.focusRequester(startFocus),
                        onClick = onCancelTest,
                    )
                } else {
                    SpeedBtn(
                        label = if (progress.phase == SpeedTestPhase.COMPLETED) "Test Again" else "Start Test",
                        accent = themePreset.accentColor,
                        modifier = Modifier.focusRequester(startFocus),
                        onClick = onStartTest,
                    )
                }
                if (history.isNotEmpty()) {
                    SpeedBtn(label = "Clear History", accent = themePreset.accentColor, onClick = onClearHistory)
                }
                SpeedBtn(label = "Close", accent = themePreset.accentColor, onClick = onDismiss)
            }

            if (history.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text("Recent Tests", color = themePreset.textColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    modifier = Modifier.height(92.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(history) { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${rec.timestamp} (${rec.connectionType})",
                                color = themePreset.textMutedColor,
                                fontSize = 12.sp,
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "↓ %.1f Mbps  ↑ %.1f Mbps  • %d ms",
                                    rec.downloadMbps,
                                    rec.uploadMbps,
                                    rec.latencyMs,
                                ),
                                color = themePreset.accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    val themePreset = LocalHaloTheme.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(themePreset.cardFillColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.60f), fontSize = 11.sp)
        Text(text = value, color = themePreset.textColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SpeedBtn(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val themePreset = LocalHaloTheme.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isFocused) accent else themePreset.cardBorderColor)
            .border(1.dp, if (isFocused) Color.White else Color.White.copy(alpha = 0.20f), shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            color = if (isFocused) com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor else themePreset.textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
