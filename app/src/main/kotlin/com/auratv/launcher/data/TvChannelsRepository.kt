package com.auratv.launcher.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.tvprovider.media.tv.TvContractCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TvChannelsRepository(private val context: Context) {

    @SuppressLint("RestrictedApi")
    suspend fun loadWatchNext(): List<TvProgramItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<TvProgramItem>()
        runCatching {
            val projection = arrayOf(
                TvContractCompat.WatchNextPrograms._ID,
                TvContractCompat.WatchNextPrograms.COLUMN_TITLE,
                TvContractCompat.WatchNextPrograms.COLUMN_SHORT_DESCRIPTION,
                TvContractCompat.WatchNextPrograms.COLUMN_POSTER_ART_URI,
                TvContractCompat.WatchNextPrograms.COLUMN_PACKAGE_NAME,
                TvContractCompat.WatchNextPrograms.COLUMN_INTENT_URI,
                TvContractCompat.WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS,
                TvContractCompat.WatchNextPrograms.COLUMN_DURATION_MILLIS,
            )
            context.contentResolver.query(
                TvContractCompat.WatchNextPrograms.CONTENT_URI,
                projection,
                null,
                null,
                null,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms._ID)
                val titleIdx = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_TITLE)
                val descIdx = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_SHORT_DESCRIPTION)
                val posterIdx = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_POSTER_ART_URI)
                val pkgIdx = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_PACKAGE_NAME)
                val intentIdx = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_INTENT_URI)
                val posIdx = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS)
                val durIdx = cursor.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_DURATION_MILLIS)

                while (cursor.moveToNext()) {
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx) else null
                    if (title.isNullOrBlank()) continue
                    val pos = if (posIdx >= 0) cursor.getLong(posIdx) else 0L
                    val dur = if (durIdx >= 0) cursor.getLong(durIdx) else 0L
                    val progress = if (dur > 0L && pos > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f

                    items.add(
                        TvProgramItem(
                            id = if (idIdx >= 0) cursor.getLong(idIdx) else items.size.toLong(),
                            title = title,
                            subtitle = if (descIdx >= 0) cursor.getString(descIdx) else null,
                            posterUri = if (posterIdx >= 0) cursor.getString(posterIdx) else null,
                            appPackageName = if (pkgIdx >= 0) cursor.getString(pkgIdx).orEmpty() else "",
                            intentUri = if (intentIdx >= 0) cursor.getString(intentIdx) else null,
                            channelName = "Watch Next",
                            progressPercent = progress,
                            isWatchNext = true,
                        )
                    )
                }
            }
        }
        items
    }

    @SuppressLint("RestrictedApi")
    suspend fun loadChannels(): List<TvChannelRow> = withContext(Dispatchers.IO) {
        val rows = mutableListOf<TvChannelRow>()
        runCatching {
            val channelProjection = arrayOf(
                TvContractCompat.Channels._ID,
                TvContractCompat.Channels.COLUMN_DISPLAY_NAME,
                TvContractCompat.Channels.COLUMN_PACKAGE_NAME,
            )
            context.contentResolver.query(
                TvContractCompat.Channels.CONTENT_URI,
                channelProjection,
                null,
                null,
                null,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(TvContractCompat.Channels._ID)
                val nameIdx = cursor.getColumnIndex(TvContractCompat.Channels.COLUMN_DISPLAY_NAME)
                val pkgIdx = cursor.getColumnIndex(TvContractCompat.Channels.COLUMN_PACKAGE_NAME)

                while (cursor.moveToNext()) {
                    val channelId = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val channelName = if (nameIdx >= 0) cursor.getString(nameIdx) else "Channel"
                    val pkg = if (pkgIdx >= 0) cursor.getString(pkgIdx).orEmpty() else ""
                    val programs = loadProgramsForChannel(channelId, channelName ?: "Channel")
                    if (programs.isNotEmpty()) {
                        rows.add(
                            TvChannelRow(
                                channelId = channelId,
                                title = channelName ?: "Channel",
                                packageName = pkg,
                                programs = programs,
                            )
                        )
                    }
                }
            }
        }
        rows
    }

    @SuppressLint("RestrictedApi")
    private fun loadProgramsForChannel(channelId: Long, channelName: String): List<TvProgramItem> {
        val items = mutableListOf<TvProgramItem>()
        runCatching {
            val uri = TvContractCompat.buildPreviewProgramsUriForChannel(channelId)
            val projection = arrayOf(
                TvContractCompat.PreviewPrograms._ID,
                TvContractCompat.PreviewPrograms.COLUMN_TITLE,
                TvContractCompat.PreviewPrograms.COLUMN_SHORT_DESCRIPTION,
                TvContractCompat.PreviewPrograms.COLUMN_POSTER_ART_URI,
                TvContractCompat.PreviewPrograms.COLUMN_PACKAGE_NAME,
                TvContractCompat.PreviewPrograms.COLUMN_INTENT_URI,
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(TvContractCompat.PreviewPrograms._ID)
                val titleIdx = cursor.getColumnIndex(TvContractCompat.PreviewPrograms.COLUMN_TITLE)
                val descIdx = cursor.getColumnIndex(TvContractCompat.PreviewPrograms.COLUMN_SHORT_DESCRIPTION)
                val posterIdx = cursor.getColumnIndex(TvContractCompat.PreviewPrograms.COLUMN_POSTER_ART_URI)
                val pkgIdx = cursor.getColumnIndex(TvContractCompat.PreviewPrograms.COLUMN_PACKAGE_NAME)
                val intentIdx = cursor.getColumnIndex(TvContractCompat.PreviewPrograms.COLUMN_INTENT_URI)

                while (cursor.moveToNext()) {
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx) else null
                    if (title.isNullOrBlank()) continue
                    items.add(
                        TvProgramItem(
                            id = if (idIdx >= 0) cursor.getLong(idIdx) else items.size.toLong(),
                            title = title,
                            subtitle = if (descIdx >= 0) cursor.getString(descIdx) else null,
                            posterUri = if (posterIdx >= 0) cursor.getString(posterIdx) else null,
                            appPackageName = if (pkgIdx >= 0) cursor.getString(pkgIdx).orEmpty() else "",
                            intentUri = if (intentIdx >= 0) cursor.getString(intentIdx) else null,
                            channelName = channelName,
                        )
                    )
                }
            }
        }
        return items
    }

    fun launchProgram(item: TvProgramItem, fallbackLaunch: (String) -> Boolean) {
        if (!item.intentUri.isNullOrBlank()) {
            val launched = runCatching {
                val intent = Intent.parseUri(item.intentUri, Intent.URI_INTENT_SCHEME).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return
        }
        if (item.appPackageName.isNotBlank()) {
            fallbackLaunch(item.appPackageName)
        }
    }

    fun demoWatchNext(): List<TvProgramItem> = listOf(
        TvProgramItem(
            id = 1001L,
            title = "Cosmos: Possible Worlds",
            subtitle = "S1 E4 • 24m left",
            posterUri = null,
            appPackageName = "",
            intentUri = null,
            channelName = "Watch Next",
            progressPercent = 0.62f,
            isWatchNext = true,
        ),
        TvProgramItem(
            id = 1002L,
            title = "Android TV Design Lab",
            subtitle = "10-Foot UI & Compose",
            posterUri = null,
            appPackageName = "",
            intentUri = null,
            channelName = "Watch Next",
            progressPercent = 0.35f,
            isWatchNext = true,
        ),
        TvProgramItem(
            id = 1003L,
            title = "Ambient Fireplace 4K",
            subtitle = "HDR • Surround",
            posterUri = null,
            appPackageName = "",
            intentUri = null,
            channelName = "Watch Next",
            progressPercent = 0.85f,
            isWatchNext = true,
        ),
    )

    fun demoChannels(): List<TvChannelRow> = listOf(
        TvChannelRow(
            channelId = 2001L,
            title = "Featured Channels",
            packageName = "",
            programs = listOf(
                TvProgramItem(201L, "Evening Cinema", "Curated 4K Picks", null, "", null, "Featured"),
                TvProgramItem(202L, "Lo-Fi Chill Radio", "Live Visual Stream", null, "", null, "Featured"),
                TvProgramItem(203L, "Tech & Science", "Documentaries", null, "", null, "Featured"),
                TvProgramItem(204L, "Live Sports Hub", "Highlights & Replays", null, "", null, "Featured"),
            ),
        )
    )
}
