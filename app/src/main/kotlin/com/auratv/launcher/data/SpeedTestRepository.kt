package com.auratv.launcher.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

enum class SpeedTestPhase {
    IDLE,
    LATENCY,
    DOWNLOAD,
    UPLOAD,
    COMPLETED,
    CANCELLED,
    ERROR,
}

data class SpeedTestProgress(
    val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
    val progressFraction: Float = 0f,
    val liveSpeedMbps: Double = 0.0,
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val latencyMs: Long = 0L,
    val jitterMs: Long = 0L,
    val connectionType: String = "Unknown",
    val completedAt: String = "",
    val errorMessage: String? = null,
)

data class SpeedTestRecord(
    val timestamp: String,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val latencyMs: Long,
    val jitterMs: Long,
    val connectionType: String,
    val isLightweight: Boolean,
)

class SpeedTestRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("halodeck_speedtest_history", Context.MODE_PRIVATE)

    fun loadHistory(): List<SpeedTestRecord> {
        val raw = prefs.getString("records_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                SpeedTestRecord(
                    timestamp = obj.getString("timestamp"),
                    downloadMbps = obj.getDouble("downloadMbps"),
                    uploadMbps = obj.getDouble("uploadMbps"),
                    latencyMs = obj.getLong("latencyMs"),
                    jitterMs = obj.getLong("jitterMs"),
                    connectionType = obj.getString("connectionType"),
                    isLightweight = obj.optBoolean("isLightweight", false),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveRecord(record: SpeedTestRecord) {
        val updated = (listOf(record) + loadHistory()).take(6)
        val arr = JSONArray()
        updated.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("timestamp", r.timestamp)
                    put("downloadMbps", r.downloadMbps)
                    put("uploadMbps", r.uploadMbps)
                    put("latencyMs", r.latencyMs)
                    put("jitterMs", r.jitterMs)
                    put("connectionType", r.connectionType)
                    put("isLightweight", r.isLightweight)
                }
            )
        }
        prefs.edit().putString("records_json", arr.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit().remove("records_json").apply()
    }

    fun runSpeedTest(lightweight: Boolean): Flow<SpeedTestProgress> = flow {
        val connType = readConnectionType()
        if (connType == "Offline") {
            emit(
                SpeedTestProgress(
                    phase = SpeedTestPhase.ERROR,
                    connectionType = connType,
                    errorMessage = "No active internet connection.",
                )
            )
            return@flow
        }

        // 1. Latency & Jitter (4 small RTT probes to Cloudflare speed endpoint)
        emit(SpeedTestProgress(phase = SpeedTestPhase.LATENCY, progressFraction = 0.05f, connectionType = connType))
        val rtts = mutableListOf<Long>()
        for (i in 0 until 4) {
            if (!currentCoroutineContext().isActive) return@flow
            val rtt = measureRtt("https://speed.cloudflare.com/__down?bytes=0")
            if (rtt != null) rtts.add(rtt)
            emit(
                SpeedTestProgress(
                    phase = SpeedTestPhase.LATENCY,
                    progressFraction = 0.05f + (i + 1) * 0.04f,
                    latencyMs = if (rtts.isNotEmpty()) rtts.average().toLong() else 0L,
                    jitterMs = computeJitter(rtts),
                    connectionType = connType,
                )
            )
        }

        if (rtts.isEmpty()) {
            emit(
                SpeedTestProgress(
                    phase = SpeedTestPhase.ERROR,
                    connectionType = connType,
                    errorMessage = "Speed test server unreachable or timed out.",
                )
            )
            return@flow
        }

        val latencyMs = rtts.average().toLong()
        val jitterMs = computeJitter(rtts)

        // 2. Download Throughput
        val dlBytes = if (lightweight) 5_000_000L else 20_000_000L
        var downloadMbps = 0.0
        val dlResult = measureDownload(dlBytes) { frac, liveMbps ->
            downloadMbps = liveMbps
            emit(
                SpeedTestProgress(
                    phase = SpeedTestPhase.DOWNLOAD,
                    progressFraction = 0.22f + frac * 0.40f,
                    liveSpeedMbps = liveMbps,
                    downloadMbps = liveMbps,
                    latencyMs = latencyMs,
                    jitterMs = jitterMs,
                    connectionType = connType,
                )
            )
        }

        if (dlResult == null) {
            emit(
                SpeedTestProgress(
                    phase = SpeedTestPhase.ERROR,
                    latencyMs = latencyMs,
                    jitterMs = jitterMs,
                    connectionType = connType,
                    errorMessage = "Download measurement failed or timed out.",
                )
            )
            return@flow
        }
        downloadMbps = dlResult

        // 3. Upload Throughput
        val ulBytes = if (lightweight) 2_000_000L else 8_000_000L
        var uploadMbps = 0.0
        val ulResult = measureUpload(ulBytes) { frac, liveMbps ->
            uploadMbps = liveMbps
            emit(
                SpeedTestProgress(
                    phase = SpeedTestPhase.UPLOAD,
                    progressFraction = 0.62f + frac * 0.35f,
                    liveSpeedMbps = liveMbps,
                    downloadMbps = downloadMbps,
                    uploadMbps = liveMbps,
                    latencyMs = latencyMs,
                    jitterMs = jitterMs,
                    connectionType = connType,
                )
            )
        }

        if (ulResult == null) {
            emit(
                SpeedTestProgress(
                    phase = SpeedTestPhase.ERROR,
                    downloadMbps = downloadMbps,
                    latencyMs = latencyMs,
                    jitterMs = jitterMs,
                    connectionType = connType,
                    errorMessage = "Upload measurement failed or timed out.",
                )
            )
            return@flow
        }
        uploadMbps = ulResult

        val completedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("h:mm a, d MMM", Locale.getDefault()))
        saveRecord(
            SpeedTestRecord(
                timestamp = completedAt,
                downloadMbps = downloadMbps,
                uploadMbps = uploadMbps,
                latencyMs = latencyMs,
                jitterMs = jitterMs,
                connectionType = connType,
                isLightweight = lightweight,
            )
        )

        emit(
            SpeedTestProgress(
                phase = SpeedTestPhase.COMPLETED,
                progressFraction = 1.0f,
                liveSpeedMbps = downloadMbps,
                downloadMbps = downloadMbps,
                uploadMbps = uploadMbps,
                latencyMs = latencyMs,
                jitterMs = jitterMs,
                connectionType = connType,
                completedAt = completedAt,
            )
        )
    }.flowOn(Dispatchers.IO)

    private fun readConnectionType(): String {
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

    private fun measureRtt(endpoint: String): Long? {
        return runCatching {
            val start = System.nanoTime()
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                useCaches = false
            }
            conn.inputStream.use { it.read() }
            conn.disconnect()
            ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
        }.getOrNull()
    }

    private suspend fun measureDownload(
        totalBytes: Long,
        onProgress: suspend (Float, Double) -> Unit,
    ): Double? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL("https://speed.cloudflare.com/__down?bytes=$totalBytes").openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 12000
                useCaches = false
            }
            val buffer = ByteArray(32 * 1024)
            var downloaded = 0L
            val startNs = System.nanoTime()
            var lastEmitNs = startNs

            conn!!.inputStream.use { input ->
                while (currentCoroutineContext().isActive) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    downloaded += read
                    val nowNs = System.nanoTime()
                    if (nowNs - lastEmitNs >= 180_000_000L) {
                        val elapsedSec = ((nowNs - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                        val mbps = (downloaded * 8.0) / (elapsedSec * 1_000_000.0)
                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f), mbps)
                        lastEmitNs = nowNs
                    }
                }
            }
            val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            (downloaded * 8.0) / (totalSec * 1_000_000.0)
        }.also {
            runCatching { conn?.disconnect() }
        }.getOrNull()
    }

    private suspend fun measureUpload(
        totalBytes: Long,
        onProgress: suspend (Float, Double) -> Unit,
    ): Double? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL("https://speed.cloudflare.com/__up").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 6000
                readTimeout = 12000
                setFixedLengthStreamingMode(totalBytes)
                setRequestProperty("Content-Type", "application/octet-stream")
            }
            val chunk = ByteArray(32 * 1024)
            var uploaded = 0L
            val startNs = System.nanoTime()
            var lastEmitNs = startNs

            conn!!.outputStream.use { out ->
                while (uploaded < totalBytes && currentCoroutineContext().isActive) {
                    val toWrite = minOf(chunk.size.toLong(), totalBytes - uploaded).toInt()
                    out.write(chunk, 0, toWrite)
                    uploaded += toWrite
                    val nowNs = System.nanoTime()
                    if (nowNs - lastEmitNs >= 180_000_000L) {
                        val elapsedSec = ((nowNs - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                        val mbps = (uploaded * 8.0) / (elapsedSec * 1_000_000.0)
                        onProgress((uploaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f), mbps)
                        lastEmitNs = nowNs
                    }
                }
                out.flush()
            }
            val code = conn!!.responseCode
            if (code !in 200..299) return@runCatching null
            val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            (uploaded * 8.0) / (totalSec * 1_000_000.0)
        }.also {
            runCatching { conn?.disconnect() }
        }.getOrNull()
    }

    companion object {
        internal fun computeJitter(rtts: List<Long>): Long {
            if (rtts.size < 2) return 0L
            var diffSum = 0L
            for (i in 1 until rtts.size) {
                diffSum += abs(rtts[i] - rtts[i - 1])
            }
            return diffSum / (rtts.size - 1)
        }
    }
}
