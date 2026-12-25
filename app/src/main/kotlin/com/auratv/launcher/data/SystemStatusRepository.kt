package com.auratv.launcher.data

import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class SystemStatusRepository(private val context: Context) {

    fun observeStatus(use24HourClock: Boolean): Flow<SystemStatus> = flow {
        while (true) {
            emit(readCurrentStatus(use24HourClock))
            delay(15_000L)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    fun readCurrentStatus(use24HourClock: Boolean): SystemStatus {
        val now = LocalDateTime.now()
        val timePattern = if (use24HourClock) "HH:mm" else "hh:mm a"
        val timeText = now.format(DateTimeFormatter.ofPattern(timePattern, Locale.getDefault()))
        val dayOfWeek = now.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
        val dateText = now.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault()))
        val greeting = when (now.hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Late Night"
        }

        val (netType, netLabel) = readNetworkStatus()
        val btEnabled = readBluetoothEnabled()
        val (freeGb, totalGb) = readStorageInfo()
        val ramSummary = readRamSummary()

        return SystemStatus(
            networkType = netType,
            networkLabel = netLabel,
            bluetoothEnabled = btEnabled,
            timeText = timeText,
            dayOfWeek = dayOfWeek,
            dateText = dateText,
            greetingText = greeting,
            freeStorageGb = freeGb,
            totalStorageGb = totalGb,
            ramSummary = ramSummary,
        )
    }

    private fun readNetworkStatus(): Pair<NetworkType, String> {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return NetworkType.NONE to "Offline"
            val caps = cm.getNetworkCapabilities(network) ?: return NetworkType.NONE to "Offline"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkType.ETHERNET to "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI to "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.CELLULAR to "Cellular"
                else -> NetworkType.NONE to "Offline"
            }
        }.getOrDefault(NetworkType.NONE to "Offline")
    }

    private fun readBluetoothEnabled(): Boolean {
        return runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter?.isEnabled == true
        }.getOrDefault(false)
    }

    private fun readStorageInfo(): Pair<String, String> {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
            val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
            String.format(Locale.US, "%.1f GB", freeGb) to String.format(Locale.US, "%.1f GB", totalGb)
        }.getOrDefault("--" to "--")
    }

    private fun readRamSummary(): String {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            val availMb = memInfo.availMem / (1024 * 1024)
            val totalMb = memInfo.totalMem / (1024 * 1024)
            "${availMb}MB free / ${totalMb}MB"
        }.getOrDefault("--")
    }
}
