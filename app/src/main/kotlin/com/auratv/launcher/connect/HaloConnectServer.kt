package com.auratv.launcher.connect

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.drawable.toBitmap
import com.auratv.launcher.data.AppInfo
import com.auratv.launcher.data.DeviceHealthSnapshot
import com.auratv.launcher.data.LauncherPreferences
import com.auratv.launcher.data.SpeedTestProgress
import com.auratv.launcher.data.ThemePresets
import com.auratv.launcher.data.WallpaperCatalog
import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoWSD
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.CopyOnWriteArraySet

interface HaloRemoteCommandListener {
    fun onRemoteCommand(type: String, payload: JSONObject)
    fun onWallpaperUploaded(localFilePath: String, applyNow: Boolean)
    fun onPairingRequested(request: PairingRequest)
    fun onPairingTokenConsumed()
    fun currentTvName(): String
    fun currentStateJson(includeApps: Boolean): JSONObject
    fun currentAppsVersion(): Int
    fun getAppByPackage(packageName: String): AppInfo?
}

class HaloConnectServer(
    private val context: Context,
    port: Int,
    private val authManager: HaloConnectAuthManager,
    private val listener: HaloRemoteCommandListener,
) : NanoWSD(port) {

    private val activeSockets = CopyOnWriteArraySet<HaloRemoteWebSocket>()
    private val iconPngCache = android.util.LruCache<String, ByteArray>(96)

    @Volatile
    private var lastBroadcastAppsVersion: Int = -1

    fun broadcastState() {
        if (activeSockets.isEmpty()) return
        val ver = listener.currentAppsVersion()
        val includeApps = ver != lastBroadcastAppsVersion
        lastBroadcastAppsVersion = ver
        val msg = JSONObject().apply {
            put("type", if (includeApps) "STATE_SYNC" else "STATE_DELTA")
            put("data", listener.currentStateJson(includeApps = includeApps))
        }.toString()
        activeSockets.forEach { ws ->
            runCatching { ws.send(msg) }
        }
    }

    fun disconnectDevice(deviceId: String) {
        authManager.revokeDevice(deviceId)
        activeSockets.filter { it.device.deviceId == deviceId }.forEach { ws ->
            runCatching { ws.close(WebSocketFrame.CloseCode.PolicyViolation, "Revoked", false) }
            activeSockets.remove(ws)
        }
    }

    fun closeAllSockets() {
        activeSockets.forEach { ws ->
            runCatching { ws.close(WebSocketFrame.CloseCode.NormalClosure, "Server stopped", false) }
        }
        activeSockets.clear()
    }

    override fun serveHttp(session: IHTTPSession): Response {
        val host = session.headers["host"]
        if (!HaloConnectAuthManager.isAllowedLocalHost(host)) {
            return newFixedLengthResponse(Response.Status.FORBIDDEN, MIME_PLAINTEXT, "Forbidden host")
        }

        val uri = session.uri ?: "/"
        if (session.method == Method.OPTIONS) {
            return newFixedLengthResponse(Response.Status.OK, MIME_PLAINTEXT, "")
        }

        return when {
            uri == "/api/pair/request" && session.method == Method.POST -> handlePairRequest(session)
            uri == "/api/pair/status" && session.method == Method.GET -> handlePairStatus(session)
            uri == "/api/state" && session.method == Method.GET -> handleGetState(session)
            uri == "/api/app-icon" && session.method == Method.GET -> handleAppIcon(session)
            uri == "/api/upload-wallpaper" && session.method == Method.POST -> handleUploadWallpaper(session)
            else -> serveAsset(uri)
        }
    }

    override fun openWebSocket(handshake: IHTTPSession): WebSocket {
        val host = handshake.headers["host"]
        val token = handshake.parms["token"]
        val device = if (HaloConnectAuthManager.isAllowedLocalHost(host)) {
            authManager.validateSessionToken(token)
        } else {
            null
        }
        return if (device != null) {
            HaloRemoteWebSocket(handshake, device)
        } else {
            RejectedWebSocket(handshake)
        }
    }

    private fun handlePairRequest(session: IHTTPSession): Response {
        val body = readSmallBody(session, 4096) ?: return jsonError(Response.Status.BAD_REQUEST, "Invalid body")
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return jsonError(Response.Status.BAD_REQUEST, "Invalid JSON")
        val token = json.optString("token")
        val deviceName = json.optString("deviceName", "Smartphone")
        val clientId = json.optString("clientId", "")
        val clientIp = session.remoteIpAddress ?: "unknown"

        if (authManager.isRateLimited(clientIp)) {
            return jsonError(Response.Status.TOO_MANY_REQUESTS, "Too many attempts. Wait 1 minute.")
        }

        val req = authManager.submitPairingRequest(token, deviceName, clientIp, clientId)
            ?: return jsonError(Response.Status.UNAUTHORIZED, "Invalid or expired pairing token")

        listener.onPairingTokenConsumed()
        listener.onPairingRequested(req)
        return jsonOk(JSONObject().apply { put("requestId", req.requestId) })
    }

    private fun handlePairStatus(session: IHTTPSession): Response {
        val requestId = session.parms["requestId"] ?: return jsonError(Response.Status.BAD_REQUEST, "Missing requestId")
        val result = authManager.pollRequest(requestId)
        val obj = JSONObject().apply {
            put("state", result.state.name)
            if (result.sessionToken != null) put("sessionToken", result.sessionToken)
            if (result.deviceId != null) put("deviceId", result.deviceId)
            put("tvName", listener.currentTvName())
        }
        return jsonOk(obj)
    }

    private fun handleGetState(session: IHTTPSession): Response {
        val token = extractBearerToken(session)
        authManager.validateSessionToken(token) ?: return jsonError(Response.Status.UNAUTHORIZED, "Unauthorized")
        return jsonOk(listener.currentStateJson(includeApps = true))
    }

    private fun handleAppIcon(session: IHTTPSession): Response {
        val token = extractBearerToken(session)
        authManager.validateSessionToken(token) ?: return jsonError(Response.Status.UNAUTHORIZED, "Unauthorized")

        val pkg = session.parms["pkg"] ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        val cached = iconPngCache.get(pkg)
        if (cached != null) {
            return newFixedLengthResponse(Response.Status.OK, "image/png", cached.inputStream(), cached.size.toLong()).apply {
                addHeader("Cache-Control", "private, max-age=3600")
            }
        }
        val app = listener.getAppByPackage(pkg) ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        val drawable = app.icon ?: app.banner ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "No icon")
        val bmp = runCatching { drawable.toBitmap(96, 96) }.getOrNull()
            ?: return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "Icon error")
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
        val bytes = out.toByteArray()
        iconPngCache.put(pkg, bytes)
        return newFixedLengthResponse(Response.Status.OK, "image/png", bytes.inputStream(), bytes.size.toLong()).apply {
            addHeader("Cache-Control", "private, max-age=3600")
        }
    }

    private fun handleUploadWallpaper(session: IHTTPSession): Response {
        val token = extractBearerToken(session)
        authManager.validateSessionToken(token) ?: return jsonError(Response.Status.UNAUTHORIZED, "Unauthorized")

        val contentLength = session.headers["content-length"]?.toLongOrNull() ?: -1L
        if (contentLength <= 0 || contentLength > 10L * 1024L * 1024L) {
            return jsonError(Response.Status.BAD_REQUEST, "Image must be under 10 MB")
        }

        val rawBytes = ByteArray(contentLength.toInt())
        var totalRead = 0
        val input = session.inputStream
        while (totalRead < rawBytes.size) {
            val read = input.read(rawBytes, totalRead, rawBytes.size - totalRead)
            if (read == -1) break
            totalRead += read
        }

        if (!isValidImageMagic(rawBytes)) {
            return jsonError(Response.Status.BAD_REQUEST, "Unsupported file format (JPEG, PNG, or WebP only)")
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, totalRead, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || bounds.outWidth > 8192 || bounds.outHeight > 8192) {
            return jsonError(Response.Status.BAD_REQUEST, "Invalid or oversized image dimensions")
        }

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1920, 1080)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, totalRead, decodeOpts)
            ?: return jsonError(Response.Status.BAD_REQUEST, "Malformed image")

        val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
        val outFile = File(dir, "remote_wp_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        decoded.recycle()

        val applyNow = session.parms["apply"] != "false"
        listener.onWallpaperUploaded(outFile.absolutePath, applyNow)

        return jsonOk(JSONObject().apply {
            put("status", "uploaded")
            put("applied", applyNow)
        })
    }

    private fun serveAsset(rawUri: String): Response {
        val clean = rawUri.substringBefore("?").trimStart('/')
        if (clean == "fonts/inter.ttf" || clean == "fonts/space_grotesk.ttf") {
            val resId = if (clean.endsWith("inter.ttf")) com.auratv.launcher.R.font.inter else com.auratv.launcher.R.font.space_grotesk
            return runCatching {
                newChunkedResponse(Response.Status.OK, "font/ttf", context.resources.openRawResource(resId))
            }.getOrElse {
                newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Font not found")
            }
        }

        val assetPath = if (clean.isBlank() || clean == "pair") "haloremote/index.html" else "haloremote/$clean"
        if (assetPath.contains("..")) {
            return newFixedLengthResponse(Response.Status.FORBIDDEN, MIME_PLAINTEXT, "Forbidden")
        }

        val mime = when {
            assetPath.endsWith(".html") -> "text/html; charset=utf-8"
            assetPath.endsWith(".css") -> "text/css; charset=utf-8"
            assetPath.endsWith(".js") -> "application/javascript; charset=utf-8"
            assetPath.endsWith(".webmanifest") -> "application/manifest+json; charset=utf-8"
            assetPath.endsWith(".png") -> "image/png"
            assetPath.endsWith(".svg") -> "image/svg+xml"
            else -> "application/octet-stream"
        }

        return runCatching {
            val stream = context.assets.open(assetPath)
            newChunkedResponse(Response.Status.OK, mime, stream)
        }.getOrElse {
            newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        }
    }

    private fun extractBearerToken(session: IHTTPSession): String? {
        val auth = session.headers["authorization"] ?: return session.parms["token"]
        return if (auth.startsWith("Bearer ", ignoreCase = true)) auth.substring(7).trim() else null
    }

    private fun readSmallBody(session: IHTTPSession, maxBytes: Int): String? {
        val len = session.headers["content-length"]?.toIntOrNull() ?: return null
        if (len <= 0 || len > maxBytes) return null
        val buf = ByteArray(len)
        var readTotal = 0
        while (readTotal < len) {
            val r = session.inputStream.read(buf, readTotal, len - readTotal)
            if (r == -1) break
            readTotal += r
        }
        return String(buf, 0, readTotal, Charsets.UTF_8)
    }

    private fun jsonOk(obj: JSONObject): Response =
        newFixedLengthResponse(Response.Status.OK, "application/json", obj.toString())

    private fun jsonError(status: Response.Status, msg: String): Response =
        newFixedLengthResponse(status, "application/json", JSONObject().apply { put("error", msg) }.toString())

    private inner class HaloRemoteWebSocket(
        handshake: IHTTPSession,
        val device: AuthorizedDevice,
    ) : WebSocket(handshake) {

        override fun onOpen() {
            activeSockets.add(this)
            authManager.markConnected(device.deviceId, true)
            lastBroadcastAppsVersion = listener.currentAppsVersion()
            val sync = JSONObject().apply {
                put("type", "STATE_SYNC")
                put("data", listener.currentStateJson(includeApps = true))
            }.toString()
            runCatching { send(sync) }
        }

        override fun onClose(code: WebSocketFrame.CloseCode?, reason: String?, initiatedByRemote: Boolean) {
            activeSockets.remove(this)
            authManager.markConnected(device.deviceId, false)
        }

        override fun onMessage(message: WebSocketFrame) {
            val text = message.textPayload ?: return
            val json = runCatching { JSONObject(text) }.getOrNull() ?: return
            val cmd = json.optString("cmd")
            if (cmd == "PING") {
                val pong = JSONObject().apply {
                    put("type", "PONG")
                    if (json.has("ts")) put("ts", json.optLong("ts"))
                }.toString()
                runCatching { send(pong) }
                return
            }
            if (cmd.isNotBlank()) {
                listener.onRemoteCommand(cmd, json)
                if (json.has("ts")) {
                    val ack = JSONObject().apply {
                        put("type", "ACK")
                        put("cmd", cmd)
                        put("ts", json.optLong("ts"))
                    }.toString()
                    runCatching { send(ack) }
                }
            }
        }

        override fun onPong(pong: WebSocketFrame?) {}
        override fun onException(exception: IOException?) {
            activeSockets.remove(this)
            authManager.markConnected(device.deviceId, false)
        }
    }

    private inner class RejectedWebSocket(handshake: IHTTPSession) : WebSocket(handshake) {
        override fun onOpen() {
            runCatching { close(WebSocketFrame.CloseCode.PolicyViolation, "Unauthorized", false) }
        }
        override fun onClose(code: WebSocketFrame.CloseCode?, reason: String?, initiatedByRemote: Boolean) {}
        override fun onMessage(message: WebSocketFrame) {}
        override fun onPong(pong: WebSocketFrame?) {}
        override fun onException(exception: IOException?) {}
    }

    companion object {
        fun isValidImageMagic(bytes: ByteArray): Boolean {
            if (bytes.size < 12) return false
            val isJpeg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
            val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
            val isWebp = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() && bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
            return isJpeg || isPng || isWebp
        }

        private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
            var inSampleSize = 1
            if (height > reqHeight || width > reqWidth) {
                val halfHeight = height / 2
                val halfWidth = width / 2
                while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2
                }
            }
            return inSampleSize
        }
    }
}
