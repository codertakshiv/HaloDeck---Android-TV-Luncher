package com.auratv.launcher.ui.health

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.auratv.launcher.data.DeviceHealthSnapshot
import com.auratv.launcher.data.SpeedTestRecord
import com.auratv.launcher.data.ThemePreset
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DeviceHealthOverlay(
    health: DeviceHealthSnapshot,
    latestSpeedTest: SpeedTestRecord?,
    themePreset: ThemePreset,
    onOpenSpeedTest: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { closeFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Back) {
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
                .width(840.dp)
                .clip(shape)
                .background(themePreset.surfaceRaisedColor)
                .border(1.dp, themePreset.cardBorderColor, shape)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Halo Device Health", color = themePreset.textColor, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${health.manufacturer} ${health.model} • ${health.androidVersion}",
                        color = themePreset.accentColor,
                        fontSize = 13.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HealthBtn("App Storage Settings", themePreset.accentColor, onClick = onOpenStorageSettings)
                    HealthBtn("Speed Test", themePreset.accentColor, onClick = onOpenSpeedTest)
                    HealthBtn("Close", themePreset.accentColor, Modifier.focusRequester(closeFocus), onClick = onDismiss)
                }
            }

            // Circular Gauges + Live Charts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CircularMetricGauge(
                    title = "RAM Usage",
                    percent = health.ramUsedPercent,
                    detail = "${health.availableRamMb} MB free / ${health.totalRamMb} MB",
                    accent = themePreset.accentColor,
                    modifier = Modifier.weight(1f),
                )
                CircularMetricGauge(
                    title = "Internal Storage",
                    percent = health.storageUsedPercent,
                    detail = String.format(Locale.US, "%.1f GB free / %.1f GB", health.availableStorageGb, health.totalStorageGb),
                    accent = Color(0xFF34D399),
                    modifier = Modifier.weight(1f),
                )
                LiveSparklineCard(
                    title = "RAM Trend (3s)",
                    currentLabel = "${(health.ramUsedPercent * 100).roundToInt()}%",
                    samples = health.ramHistory,
                    maxVal = 1.0f,
                    color = themePreset.accentColor,
                    modifier = Modifier.weight(1f),
                )
                LiveSparklineCard(
                    title = "Network Traffic",
                    currentLabel = String.format(Locale.US, "↓ %.0f  ↑ %.0f kbps", health.rxKbps, health.txKbps),
                    samples = health.netHistoryKbps,
                    maxVal = (health.netHistoryKbps.maxOrNull() ?: 100f).coerceAtLeast(100f),
                    color = Color(0xFFFACC15),
                    modifier = Modifier.weight(1f),
                )
            }

            // Hardware & System Info Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoBox("Processor", health.processorInfo, Modifier.weight(1f))
                InfoBox("Uptime", health.uptimeFormatted, Modifier.weight(1f))
                InfoBox("Network", health.networkType, Modifier.weight(1f))
                InfoBox("Temperature", health.temperatureLabel, Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoBox("CPU Usage", health.cpuUsageLabel, Modifier.weight(1f))
                InfoBox("GPU Info", health.gpuInfoLabel, Modifier.weight(1f))
                InfoBox(
                    "Latest Speed Test",
                    if (latestSpeedTest != null) {
                        String.format(
                            Locale.US,
                            "↓ %.1f / ↑ %.1f Mbps • %d ms",
                            latestSpeedTest.downloadMbps,
                            latestSpeedTest.uploadMbps,
                            latestSpeedTest.latencyMs,
                        )
                    } else {
                        "No test run yet"
                    },
                    Modifier.weight(2f),
                )
            }
        }
    }
}

@Composable
private fun CircularMetricGauge(
    title: String,
    percent: Float,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val themePreset = LocalHaloTheme.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(themePreset.cardFillColor)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = themePreset.cardBorderColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = percent.coerceIn(0f, 1f) * 360f,
                    useCenter = false,
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            Text("${(percent * 100).roundToInt()}%", color = themePreset.textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(title, color = themePreset.textColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(detail, color = themePreset.textMutedColor, fontSize = 11.sp)
    }
}

@Composable
private fun LiveSparklineCard(
    title: String,
    currentLabel: String,
    samples: List<Float>,
    maxVal: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val themePreset = LocalHaloTheme.current
    Column(
        modifier = modifier
            .height(144.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(themePreset.cardFillColor)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(title, color = themePreset.textColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(currentLabel, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
            if (samples.size >= 2) {
                val path = Path()
                val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
                samples.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = size.height - ((v / maxVal).coerceIn(0f, 1f) * size.height)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path = path, color = color, style = Stroke(width = 3f, cap = StrokeCap.Round))
            } else {
                drawLine(
                    color = color.copy(alpha = 0.4f),
                    start = Offset(0f, size.height * 0.5f),
                    end = Offset(size.width, size.height * 0.5f),
                    strokeWidth = 2f,
                )
            }
        }
    }
}

@Composable
private fun InfoBox(label: String, value: String, modifier: Modifier = Modifier) {
    val themePreset = LocalHaloTheme.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(themePreset.cardFillColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
        Text(value, color = themePreset.textColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun HealthBtn(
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (isFocused) com.auratv.launcher.ui.theme.LocalHaloTheme.current.onAccentColor else themePreset.textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
