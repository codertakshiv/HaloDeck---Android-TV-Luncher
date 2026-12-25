package com.auratv.launcher.data

import android.bluetooth.BluetoothManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class SystemStatusRepository(private val context: Context) {

    fun observeStatus(use24HourClock: Boolean): Flow<SystemStatus> = flow {
        while (true) {
            emit(readCurrentStatus(use24HourClock))
            delay(15_000L)
        }
    }

    fun readCurrentStatus(use24HourClock: Boolean): SystemStatus {
        val now = LocalDateTime.now()
        val timePattern = if (use24HourClock) "HH:mm" else "h:mm a"
        val timeText = now.format(DateTimeFormatter.ofPattern(timePattern, Locale.getDefault()))
        val dateText = now.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
        val greeting = when (now.hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Late Night"
        }

        val (netType, netLabel) = readNetworkStatus()
        val btEnabled = readBluetoothEnabled()

        return SystemStatus(
            networkType = netType,
            networkLabel = netLabel,
            bluetoothEnabled = btEnabled,
            timeText = timeText,
            dateText = dateText,
            greetingText = greeting,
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
}
