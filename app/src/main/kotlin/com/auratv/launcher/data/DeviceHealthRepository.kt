package com.auratv.launcher.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.util.Locale

data class DeviceHealthSnapshot(
    val manufacturer: String = Build.MANUFACTURER,
    val model: String = Build.MODEL,
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val processorInfo: String = "${Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM"} • ${Runtime.getRuntime().availableProcessors()} cores",
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val ramUsedPercent: Float = 0f,
    val totalStorageGb: Double = 0.0,
    val availableStorageGb: Double = 0.0,
    val storageUsedPercent: Float = 0f,
    val uptimeFormatted: String = "--",
    val networkType: String = "Offline",
    val rxKbps: Double = 0.0,
    val txKbps: Double = 0.0,
    val cpuUsageLabel: String = "Not Available",
    val gpuInfoLabel: String = "Not Available",
    val temperatureLabel: String = "Not Available",
    val ramHistory: List<Float> = emptyList(),
    val netHistoryKbps: List<Float> = emptyList(),
)

class DeviceHealthRepository(private val context: Context) {

    fun observeHealth(): Flow<DeviceHealthSnapshot> = flow {
        val ramHist = ArrayDeque<Float>(20)
        val netHist = ArrayDeque<Float>(20)
        var prevRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        var prevTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        var prevTimeMs = SystemClock.elapsedRealtime()

        while (true) {
            val nowMs = SystemClock.elapsedRealtime()
            val dtSec = ((nowMs - prevTimeMs) / 1000.0).coerceAtLeast(1.0)
            val curRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            val curTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)

            val rxKbps = ((curRx - prevRx).coerceAtLeast(0L) * 8.0) / (dtSec * 1000.0)
            val txKbps = ((curTx - prevTx).coerceAtLeast(0L) * 8.0) / (dtSec * 1000.0)
            prevRx = curRx
            prevTx = curTx
            prevTimeMs = nowMs

            val snap = readSnapshot(rxKbps, txKbps)
            if (ramHist.size >= 20) ramHist.removeFirst()
            ramHist.addLast(snap.ramUsedPercent)
            if (netHist.size >= 20) netHist.removeFirst()
            netHist.addLast((rxKbps + txKbps).toFloat())

            emit(snap.copy(ramHistory = ramHist.toList(), netHistoryKbps = netHist.toList()))
            delay(3_000L)
        }
    }.flowOn(Dispatchers.IO)

    fun readSnapshot(rxKbps: Double = 0.0, txKbps: Double = 0.0): DeviceHealthSnapshot {
        val (totalRam, availRam, ramPct) = readRam()
        val (totalSto, availSto, stoPct) = readStorage()
        val uptime = formatUptime(SystemClock.elapsedRealtime())
        val netType = readNetworkType()
        val temp = readThermalZoneTemp()

        return DeviceHealthSnapshot(
            totalRamMb = totalRam,
            availableRamMb = availRam,
            ramUsedPercent = ramPct,
            totalStorageGb = totalSto,
            availableStorageGb = availSto,
            storageUsedPercent = stoPct,
            uptimeFormatted = uptime,
            networkType = netType,
            rxKbps = rxKbps,
            txKbps = txKbps,
            cpuUsageLabel = "Not Available",
            gpuInfoLabel = "Not Available",
            temperatureLabel = temp,
        )
    }

    private fun readRam(): Triple<Long, Long, Float> {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val total = (mi.totalMem / (1024 * 1024)).coerceAtLeast(1L)
            val avail = mi.availMem / (1024 * 1024)
            val usedPct = ((total - avail).toFloat() / total.toFloat()).coerceIn(0f, 1f)
            Triple(total, avail, usedPct)
        }.getOrDefault(Triple(0L, 0L, 0f))
    }

    private fun readStorage(): Triple<Double, Double, Float> {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
            val avail = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
            val usedPct = if (total > 0) ((total - avail) / total).toFloat().coerceIn(0f, 1f) else 0f
            Triple(total, avail, usedPct)
        }.getOrDefault(Triple(0.0, 0.0, 0f))
    }

    private fun readNetworkType(): String {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return "Offline"
            val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                else -> "Offline"
            }
        }.getOrDefault("Offline")
    }

    private fun readThermalZoneTemp(): String {
        return runCatching {
            val file = File("/sys/class/thermal/thermal_zone0/temp")
            if (!file.exists() || !file.canRead()) return "Not Available"
            val raw = file.readText().trim().toDoubleOrNull() ?: return "Not Available"
            val celsius = if (raw > 1000) raw / 1000.0 else raw
            if (celsius in 10.0..120.0) String.format(Locale.US, "%.1f °C", celsius) else "Not Available"
        }.getOrDefault("Not Available")
    }

    fun openStorageSettings() {
        val intent = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching { context.startActivity(intent); true }.getOrDefault(false)
        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    companion object {
        internal fun formatUptime(elapsedMs: Long): String {
            val totalMin = (elapsedMs / 60_000L).coerceAtLeast(0L)
            val days = totalMin / 1440L
            val hours = (totalMin % 1440L) / 60L
            val mins = totalMin % 60L
            return when {
                days > 0 -> "${days}d ${hours}h ${mins}m"
                hours > 0 -> "${hours}h ${mins}m"
                else -> "${mins}m"
            }
        }
    }
}
