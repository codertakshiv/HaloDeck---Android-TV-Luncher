package com.auratv.launcher.data

import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

enum class SpotlightCategory(val label: String) {
    APPLICATIONS("Applications"),
    SETTINGS("Settings"),
    WIDGETS("Widgets"),
    WALLPAPERS("Wallpapers"),
    MEDIA("Local Media"),
}

sealed interface SpotlightAction {
    data class LaunchApp(val packageName: String) : SpotlightAction
    data class OpenTab(val tabName: String) : SpotlightAction
    data class PreviewWallpaper(val wallpaperId: String) : SpotlightAction
    data object OpenWifiSettings : SpotlightAction
    data object OpenBluetoothSettings : SpotlightAction
    data object OpenDisplaySettings : SpotlightAction
    data object OpenSoundSettings : SpotlightAction
    data object OpenDateSettings : SpotlightAction
    data object OpenSystemSettings : SpotlightAction
    data object OpenControlCenter : SpotlightAction
    data object OpenSpeedTest : SpotlightAction
    data class OpenMediaUri(val uri: String) : SpotlightAction
}

data class SpotlightItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: SpotlightCategory,
    val keywords: List<String> = emptyList(),
    val appInfo: AppInfo? = null,
    val action: SpotlightAction,
)

interface SpotlightSource {
    suspend fun loadItems(): List<SpotlightItem>
}

class SpotlightSearchEngine {

    suspend fun buildIndex(
        context: Context,
        apps: List<AppInfo>,
        widgets: List<WidgetConfig>,
        extraSources: List<SpotlightSource> = emptyList(),
    ): List<SpotlightItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<SpotlightItem>()

        // 1. Installed Applications (TV + Sideloaded)
        apps.forEach { app ->
            items.add(
                SpotlightItem(
                    id = "app_${app.packageName}",
                    title = app.label,
                    subtitle = if (app.isTvApp) "TV Application" else "Application",
                    category = SpotlightCategory.APPLICATIONS,
                    keywords = listOf(app.packageName, if (app.isTvApp) "tv" else "app"),
                    appInfo = app,
                    action = SpotlightAction.LaunchApp(app.packageName),
                )
            )
        }

        // 2. Launcher & System Settings
        items.addAll(
            listOf(
                SpotlightItem(
                    id = "set_wifi",
                    title = "Wi-Fi & Network Settings",
                    subtitle = "Open Android Wi-Fi settings",
                    category = SpotlightCategory.SETTINGS,
                    keywords = listOf("wifi", "wi-fi", "network", "internet", "connection", "hotspot"),
                    action = SpotlightAction.OpenWifiSettings,
                ),
                SpotlightItem(
                    id = "set_bt",
                    title = "Bluetooth Settings",
                    subtitle = "Pair remotes, speakers & accessories",
                    category = SpotlightCategory.SETTINGS,
                    keywords = listOf("bluetooth", "bt", "remote", "speaker", "headphones"),
                    action = SpotlightAction.OpenBluetoothSettings,
                ),
                SpotlightItem(
                    id = "set_speed",
                    title = "Internet Speed Test",
                    subtitle = "Measure download, upload & latency",
                    category = SpotlightCategory.SETTINGS,
                    keywords = listOf("speed", "speedtest", "bandwidth", "mbps", "ping", "latency", "internet"),
                    action = SpotlightAction.OpenSpeedTest,
                ),
                SpotlightItem(
                    id = "set_cc",
                    title = "Halo Control Center",
                    subtitle = "Quick settings, volume, sleep timer & night mode",
                    category = SpotlightCategory.SETTINGS,
                    keywords = listOf("control", "quick", "volume", "sleep", "timer", "night"),
                    action = SpotlightAction.OpenControlCenter,
                ),
                SpotlightItem(
                    id = "set_appearance",
                    title = "Appearance & Themes",
                    subtitle = "Crystal Glass, Liquid Glass, wallpapers & grid",
                    category = SpotlightCategory.SETTINGS,
                    keywords = listOf("appearance", "theme", "crystal", "liquid", "glass", "wallpaper", "wallpapers", "blur"),
                    action = SpotlightAction.OpenTab("CUSTOMIZE"),
                ),
                SpotlightItem(
                    id = "set_date",
                    title = "System Date & Time",
                    subtitle = "Open Android Date & Time settings",
                    category = SpotlightCategory.SETTINGS,
                    keywords = listOf("date", "time", "clock", "timezone", "sntp", "sync"),
                    action = SpotlightAction.OpenDateSettings,
                ),
                SpotlightItem(
                    id = "set_display",
                    title = "Display & Resolution",
                    subtitle = "Open Android Display settings",
                    category = SpotlightCategory.SETTINGS,
                    keywords = listOf("display", "screen", "resolution", "hdr", "hdmi"),
                    action = SpotlightAction.OpenDisplaySettings,
                ),
                SpotlightItem(
                    id = "set_sound",
                    title = "Sound & Audio",
                    subtitle = "Open Android Sound settings",
                    category = SpotlightCategory.SETTINGS,
                    keywords = listOf("sound", "audio", "volume", "surround"),
                    action = SpotlightAction.OpenSoundSettings,
                ),
                SpotlightItem(
                    id = "set_sys",
                    title = "Android System Settings",
                    subtitle = "Open full device settings",
                    category = SpotlightCategory.SETTINGS,
                    keywords = listOf("system", "settings", "android", "device"),
                    action = SpotlightAction.OpenSystemSettings,
                ),
            )
        )

        // 3. Widgets
        widgets.forEach { w ->
            items.add(
                SpotlightItem(
                    id = "widget_${w.type.name}",
                    title = "${w.type.displayName} Widget",
                    subtitle = if (w.enabled) "Enabled on Dashboard" else "Disabled • Open Widget Manager",
                    category = SpotlightCategory.WIDGETS,
                    keywords = listOf("widget", "widgets", w.type.displayName.lowercase(), "dashboard"),
                    action = SpotlightAction.OpenTab("WIDGETS"),
                )
            )
        }

        // 4. Wallpapers
        WallpaperCatalog.all.forEach { wp ->
            items.add(
                SpotlightItem(
                    id = "wp_${wp.info.id}",
                    title = wp.info.name,
                    subtitle = "${wp.info.category.label} Wallpaper • Click to preview",
                    category = SpotlightCategory.WALLPAPERS,
                    keywords = listOf("wallpaper", "wallpapers", "background", wp.info.category.label.lowercase()),
                    action = SpotlightAction.PreviewWallpaper(wp.info.id),
                )
            )
        }

        // 5. Local Media (best-effort MediaStore query if permitted)
        runCatching {
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.TITLE,
                MediaStore.Video.Media.DISPLAY_NAME,
            )
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(MediaStore.Video.Media._ID)
                val titleIdx = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                var count = 0
                while (cursor.moveToNext() && count < 12) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx) else "Video $id"
                    val uri = "${MediaStore.Video.Media.EXTERNAL_CONTENT_URI}/$id"
                    items.add(
                        SpotlightItem(
                            id = "media_v_$id",
                            title = title ?: "Video",
                            subtitle = "Local Video",
                            category = SpotlightCategory.MEDIA,
                            keywords = listOf("video", "movie", "media"),
                            action = SpotlightAction.OpenMediaUri(uri),
                        )
                    )
                    count++
                }
            }
        }

        // 6. Extensible external/custom sources
        extraSources.forEach { source ->
            runCatching { items.addAll(source.loadItems()) }
        }

        items
    }

    fun search(query: String, index: List<SpotlightItem>): Map<SpotlightCategory, List<SpotlightItem>> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyMap()

        val scored = index.mapNotNull { item ->
            val score = scoreItem(q, item)
            if (score > 0) item to score else null
        }.sortedByDescending { it.second }

        return scored
            .map { it.first }
            .groupBy { it.category }
    }

    internal fun scoreItem(query: String, item: SpotlightItem): Int {
        val title = item.title.lowercase()
        val subtitle = item.subtitle.lowercase()

        if (title == query) return 100
        if (title.startsWith(query)) return 90
        if (title.contains(query)) return 75

        val keywordExact = item.keywords.any { it.lowercase() == query }
        if (keywordExact) return 70

        val keywordPartial = item.keywords.any { it.lowercase().contains(query) }
        if (keywordPartial) return 55

        if (subtitle.contains(query)) return 40

        // Fuzzy match for spelling mistakes (e.g., "ntflix" -> "netflix", "walpaper" -> "wallpaper")
        if (query.length >= 4) {
            val titleWords = title.split(" ", "-", "_")
            val maxDist = if (query.length >= 7) 2 else 1
            for (word in titleWords) {
                if (word.length >= 4 && levenshtein(query, word) <= maxDist) {
                    return 35
                }
            }
            for (kw in item.keywords) {
                val k = kw.lowercase()
                if (k.length >= 4 && levenshtein(query, k) <= maxDist) {
                    return 30
                }
            }
        }
        return 0
    }

    internal fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                dp[j] = if (a[i - 1] == b[j - 1]) {
                    prev
                } else {
                    1 + min(prev, min(dp[j], dp[j - 1]))
                }
                prev = temp
            }
        }
        return dp[b.length]
    }
}
