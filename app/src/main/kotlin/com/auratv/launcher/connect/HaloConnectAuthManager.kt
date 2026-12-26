package com.auratv.launcher.connect

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class AuthorizedDevice(
    val deviceId: String,
    val clientId: String = "",
    val friendlyName: String,
    val sessionToken: String,
    val remembered: Boolean,
    val lastSeenLabel: String,
    val connected: Boolean = false,
)

data class PairingRequest(
    val requestId: String,
    val clientId: String = "",
    val deviceName: String,
    val clientIp: String,
    val requestedAtMs: Long,
)

enum class PairingPollState {
    PENDING,
    APPROVED,
    DENIED,
    EXPIRED,
}

data class PairingPollResult(
    val state: PairingPollState,
    val deviceId: String? = null,
    val sessionToken: String? = null,
)

class HaloConnectAuthManager(context: Context) {

    private val prefs = context.getSharedPreferences("halodeck_connect_auth", Context.MODE_PRIVATE)
    private val random = SecureRandom()

    private var activePairingToken: String? = null
    private var pairingTokenExpiresAtMs: Long = 0L

    private val pendingRequests = ConcurrentHashMap<String, PairingRequest>()
    private val pollResults = ConcurrentHashMap<String, PairingPollResult>()
    private val failedAttemptsByIp = ConcurrentHashMap<String, MutableList<Long>>()
    private val authorizedDevices = ConcurrentHashMap<String, AuthorizedDevice>()

    init {
        loadRememberedDevices()
    }

    fun generatePairingToken(ttlMs: Long = 5 * 60_000L): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        activePairingToken = token
        pairingTokenExpiresAtMs = System.currentTimeMillis() + ttlMs
        return token
    }

    fun isRateLimited(clientIp: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val list = failedAttemptsByIp[clientIp] ?: return false
        synchronized(list) {
            list.removeAll { nowMs - it > 60_000L }
            return list.size >= 5
        }
    }

    private fun recordFailedAttempt(clientIp: String, nowMs: Long = System.currentTimeMillis()) {
        val list = failedAttemptsByIp.getOrPut(clientIp) { mutableListOf() }
        synchronized(list) {
            list.removeAll { nowMs - it > 60_000L }
            list.add(nowMs)
        }
    }

    fun submitPairingRequest(
        token: String,
        deviceName: String,
        clientIp: String,
        clientId: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): PairingRequest? {
        expireStalePendingRequests(nowMs)
        if (isRateLimited(clientIp, nowMs)) return null
        val expected = activePairingToken
        if (expected.isNullOrBlank() || token != expected || nowMs > pairingTokenExpiresAtMs) {
            recordFailedAttempt(clientIp, nowMs)
            return null
        }
        // Single-use pairing token: invalidate immediately once consumed
        activePairingToken = null
        pairingTokenExpiresAtMs = 0L

        val reqId = randomToken(12)
        val safeName = deviceName.trim().take(40).ifBlank { "Smartphone" }
        val req = PairingRequest(
            requestId = reqId,
            clientId = clientId.trim().take(64),
            deviceName = safeName,
            clientIp = clientIp,
            requestedAtMs = nowMs,
        )
        pendingRequests[reqId] = req
        pollResults[reqId] = PairingPollResult(PairingPollState.PENDING)
        return req
    }

    fun expireStalePendingRequests(nowMs: Long = System.currentTimeMillis()) {
        val expiredIds = pendingRequests.values
            .filter { nowMs - it.requestedAtMs > 60_000L }
            .map { it.requestId }
        expiredIds.forEach { id ->
            pendingRequests.remove(id)
            pollResults[id] = PairingPollResult(PairingPollState.EXPIRED)
        }
    }

    fun getFirstPendingRequest(): PairingRequest? {
        expireStalePendingRequests()
        return pendingRequests.values.firstOrNull()
    }

    fun approveRequest(requestId: String, rememberDevice: Boolean): AuthorizedDevice? {
        expireStalePendingRequests()
        val req = pendingRequests.remove(requestId) ?: return null
        val deviceId = "dev_${randomToken(8)}"
        val sessionToken = randomToken(32)
        val nowLabel = LocalDateTime.now().format(DateTimeFormatter.ofPattern("h:mm a, d MMM", Locale.getDefault()))

        if (req.clientId.isNotBlank()) {
            authorizedDevices.values
                .filter { it.clientId == req.clientId }
                .map { it.deviceId }
                .forEach { authorizedDevices.remove(it) }
        }

        val device = AuthorizedDevice(
            deviceId = deviceId,
            clientId = req.clientId,
            friendlyName = req.deviceName,
            sessionToken = sessionToken,
            remembered = rememberDevice,
            lastSeenLabel = nowLabel,
            connected = false,
        )
        authorizedDevices[deviceId] = device
        if (rememberDevice) saveRememberedDevices()

        pollResults[requestId] = PairingPollResult(
            state = PairingPollState.APPROVED,
            deviceId = deviceId,
            sessionToken = sessionToken,
        )
        return device
    }

    fun denyRequest(requestId: String) {
        pendingRequests.remove(requestId)
        pollResults[requestId] = PairingPollResult(PairingPollState.DENIED)
    }

    fun pollRequest(requestId: String): PairingPollResult {
        expireStalePendingRequests()
        return pollResults[requestId] ?: PairingPollResult(PairingPollState.EXPIRED)
    }

    fun validateSessionToken(token: String?): AuthorizedDevice? {
        if (token.isNullOrBlank()) return null
        return authorizedDevices.values.firstOrNull { it.sessionToken == token }
    }

    fun markConnected(deviceId: String, connected: Boolean) {
        val existing = authorizedDevices[deviceId] ?: return
        val nowLabel = LocalDateTime.now().format(DateTimeFormatter.ofPattern("h:mm a, d MMM", Locale.getDefault()))
        authorizedDevices[deviceId] = existing.copy(connected = connected, lastSeenLabel = nowLabel)
        if (existing.remembered) saveRememberedDevices()
    }

    fun revokeDevice(deviceId: String) {
        authorizedDevices.remove(deviceId)
        saveRememberedDevices()
    }

    fun forgetAllDevices() {
        authorizedDevices.clear()
        pendingRequests.clear()
        pollResults.clear()
        prefs.edit().remove("remembered_devices").apply()
    }

    fun listDevices(): List<AuthorizedDevice> = authorizedDevices.values.sortedByDescending { it.connected }

    private fun randomToken(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun saveRememberedDevices() {
        val arr = JSONArray()
        authorizedDevices.values.filter { it.remembered }.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("deviceId", d.deviceId)
                    put("clientId", d.clientId)
                    put("friendlyName", d.friendlyName)
                    put("sessionToken", d.sessionToken)
                    put("lastSeenLabel", d.lastSeenLabel)
                }
            )
        }
        prefs.edit().putString("remembered_devices", arr.toString()).apply()
    }

    private fun loadRememberedDevices() {
        val raw = prefs.getString("remembered_devices", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val d = AuthorizedDevice(
                    deviceId = obj.getString("deviceId"),
                    clientId = obj.optString("clientId", ""),
                    friendlyName = obj.getString("friendlyName"),
                    sessionToken = obj.getString("sessionToken"),
                    remembered = true,
                    lastSeenLabel = obj.optString("lastSeenLabel", "Previously"),
                    connected = false,
                )
                authorizedDevices[d.deviceId] = d
            }
        }
    }

    companion object {
        fun isAllowedLocalHost(hostHeader: String?): Boolean {
            if (hostHeader.isNullOrBlank()) return false
            val host = hostHeader.substringBefore(":").lowercase(Locale.US).trim()
            if (host == "localhost" || host == "127.0.0.1" || host.endsWith(".local")) return true
            val parts = host.split(".")
            if (parts.size != 4) return false
            val octets = parts.mapNotNull { it.toIntOrNull() }
            if (octets.size != 4 || octets.any { it !in 0..255 }) return false
            val (a, b) = octets[0] to octets[1]
            return a == 10 ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168)
        }
    }
}
