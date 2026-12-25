package com.auratv.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class TimeSyncStatus(
    val isSynced: Boolean = false,
    val isUsingCorrectedTime: Boolean = false,
    val offsetMillis: Long = 0L,
    val lastSyncLabel: String = "Never",
    val statusMessage: String = "Using device clock",
    val systemAutoTimeEnabled: Boolean = true,
    val systemAutoTimeZoneEnabled: Boolean = true,
)

object SupportedTimeZones {
    val all: List<Pair<String, String>> = listOf(
        "Asia/Kolkata" to "India (IST, UTC+05:30)",
        "UTC" to "UTC (Coordinated Universal Time)",
        "America/New_York" to "US Eastern (New York)",
        "America/Los_Angeles" to "US Pacific (Los Angeles)",
        "Europe/London" to "UK (London)",
        "Europe/Berlin" to "Central Europe (Berlin)",
        "Asia/Dubai" to "UAE (Dubai, UTC+04:00)",
        "Asia/Singapore" to "Singapore (UTC+08:00)",
        "Asia/Tokyo" to "Japan (Tokyo, UTC+09:00)",
        "Australia/Sydney" to "Australia (Sydney)",
    )
}

class TimeSyncRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("halodeck_time_sync", Context.MODE_PRIVATE)

    private val _syncStatus = MutableStateFlow(loadInitialStatus())
    val syncStatus: StateFlow<TimeSyncStatus> = _syncStatus.asStateFlow()

    private val ntpServers = listOf("time.google.com", "time.cloudflare.com", "pool.ntp.org")
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var screenReceiver: BroadcastReceiver? = null

    private fun loadInitialStatus(): TimeSyncStatus {
        val cachedOffset = prefs.getLong("offset_ms", 0L)
        val hasCached = prefs.getBoolean("has_synced", false)
        val lastLabel = prefs.getString("last_sync_label", "Never") ?: "Never"
        val isCorrected = hasCached && abs(cachedOffset) > 10_000L
        return TimeSyncStatus(
            isSynced = hasCached,
            isUsingCorrectedTime = isCorrected,
            offsetMillis = cachedOffset,
            lastSyncLabel = lastLabel,
            statusMessage = when {
                isCorrected -> "Network-corrected time active"
                hasCached -> "Synced with network time"
                else -> "Using device clock"
            },
            systemAutoTimeEnabled = readSystemAutoTime(),
            systemAutoTimeZoneEnabled = readSystemAutoTimeZone(),
        )
    }

    fun registerListeners(onTriggerSync: () -> Unit) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm != null && networkCallback == null) {
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    onTriggerSync()
                }
            }
            runCatching { cm.registerDefaultNetworkCallback(cb) }
            networkCallback = cb
        }

        if (screenReceiver == null) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    if (intent?.action == Intent.ACTION_SCREEN_ON) {
                        onTriggerSync()
                    }
                }
            }
            val filter = IntentFilter(Intent.ACTION_SCREEN_ON)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
            screenReceiver = receiver
        }
    }

    fun unregisterListeners() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        networkCallback?.let { runCatching { cm?.unregisterNetworkCallback(it) } }
        networkCallback = null
        screenReceiver?.let { runCatching { context.unregisterReceiver(it) } }
        screenReceiver = null
    }

    suspend fun syncNow(autoTimeEnabled: Boolean): TimeSyncStatus = withContext(Dispatchers.IO) {
        val sysAutoTime = readSystemAutoTime()
        val sysAutoTz = readSystemAutoTimeZone()

        if (!autoTimeEnabled) {
            val status = _syncStatus.value.copy(
                isUsingCorrectedTime = false,
                offsetMillis = 0L,
                statusMessage = "Using device clock (Auto sync off)",
                systemAutoTimeEnabled = sysAutoTime,
                systemAutoTimeZoneEnabled = sysAutoTz,
            )
            _syncStatus.value = status
            return@withContext status
        }

        val networkUtcMs = queryAnyNtpServer()
        if (networkUtcMs != null) {
            val deviceUtcMs = System.currentTimeMillis()
            val offset = networkUtcMs - deviceUtcMs
            val isCorrected = abs(offset) > 10_000L
            val syncInstant = Instant.ofEpochMilli(networkUtcMs)
            val syncLabel = DateTimeFormatter.ofPattern("h:mm a, d MMM", Locale.getDefault())
                .withZone(ZoneId.systemDefault())
                .format(syncInstant)

            prefs.edit()
                .putLong("offset_ms", offset)
                .putBoolean("has_synced", true)
                .putString("last_sync_label", syncLabel)
                .apply()

            val status = TimeSyncStatus(
                isSynced = true,
                isUsingCorrectedTime = isCorrected,
                offsetMillis = offset,
                lastSyncLabel = syncLabel,
                statusMessage = if (isCorrected) {
                    "Network-corrected (${formatOffsetSummary(offset)})"
                } else {
                    "System clock matches network time"
                },
                systemAutoTimeEnabled = sysAutoTime,
                systemAutoTimeZoneEnabled = sysAutoTz,
            )
            _syncStatus.value = status
            status
        } else {
            val cached = loadInitialStatus().copy(
                systemAutoTimeEnabled = sysAutoTime,
                systemAutoTimeZoneEnabled = sysAutoTz,
                statusMessage = if (_syncStatus.value.isUsingCorrectedTime) {
                    "Offline • Using cached network offset"
                } else {
                    "Offline • Using device clock"
                },
            )
            _syncStatus.value = cached
            cached
        }
    }

    fun getCorrectedZonedDateTime(prefs: LauncherPreferences): ZonedDateTime {
        val offset = if (prefs.autoTimeSync) _syncStatus.value.offsetMillis else 0L
        val correctedMs = System.currentTimeMillis() + offset
        val zone = resolveZoneId(prefs)
        return Instant.ofEpochMilli(correctedMs).atZone(zone)
    }

    fun getCorrectedLocalDate(prefs: LauncherPreferences): LocalDate =
        getCorrectedZonedDateTime(prefs).toLocalDate()

    fun resolveZoneId(prefs: LauncherPreferences): ZoneId {
        if (prefs.autoTimeZone) return ZoneId.systemDefault()
        return runCatching { ZoneId.of(prefs.manualTimeZoneId) }.getOrDefault(ZoneId.systemDefault())
    }

    fun openSystemDateSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_DATE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun readSystemAutoTime(): Boolean =
        runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME, 0) == 1 }
            .getOrDefault(false)

    private fun readSystemAutoTimeZone(): Boolean =
        runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME_ZONE, 0) == 1 }
            .getOrDefault(false)

    private fun queryAnyNtpServer(): Long? {
        for (host in ntpServers) {
            val result = querySntp(host)
            if (result != null) return result
        }
        return null
    }

    companion object {
        private const val NTP_PORT = 123
        private const val NTP_PACKET_SIZE = 48
        private const val NTP_MODE_CLIENT = 3
        private const val NTP_VERSION = 3
        private const val TRANSMIT_TIME_OFFSET = 40
        private const val OFFSET_1900_TO_1970 = 2208988800L

        internal fun querySntp(host: String, timeoutMs: Int = 3000): Long? {
            return runCatching {
                DatagramSocket().use { socket ->
                    socket.soTimeout = timeoutMs
                    val address = InetAddress.getByName(host)
                    val buffer = ByteArray(NTP_PACKET_SIZE)
                    buffer[0] = ((NTP_VERSION shl 3) or NTP_MODE_CLIENT).toByte()

                    val request = DatagramPacket(buffer, buffer.size, address, NTP_PORT)
                    val requestTime = System.currentTimeMillis()
                    socket.send(request)

                    val response = DatagramPacket(buffer, buffer.size)
                    socket.receive(response)
                    val responseTicks = System.currentTimeMillis()

                    val seconds = read32(buffer, TRANSMIT_TIME_OFFSET)
                    val fraction = read32(buffer, TRANSMIT_TIME_OFFSET + 4)
                    if (seconds <= OFFSET_1900_TO_1970) return@runCatching null

                    val ntpTimeMs = ((seconds - OFFSET_1900_TO_1970) * 1000L) + ((fraction * 1000L) / 0x100000000L)
                    val roundTripDelay = (responseTicks - requestTime).coerceAtLeast(0L)
                    ntpTimeMs + (roundTripDelay / 2L)
                }
            }.getOrNull()
        }

        private fun read32(buffer: ByteArray, offset: Int): Long {
            val b0 = buffer[offset].toLong() and 0xFF
            val b1 = buffer[offset + 1].toLong() and 0xFF
            val b2 = buffer[offset + 2].toLong() and 0xFF
            val b3 = buffer[offset + 3].toLong() and 0xFF
            return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
        }

        internal fun formatOffsetSummary(offsetMs: Long): String {
            val totalSec = abs(offsetMs) / 1000L
            val days = totalSec / 86400L
            val hours = (totalSec % 86400L) / 3600L
            val sign = if (offsetMs >= 0) "+" else "-"
            return when {
                days > 0 -> "$sign${days}d ${hours}h"
                hours > 0 -> "$sign${hours}h"
                else -> "$sign${totalSec}s"
            }
        }
    }
}
