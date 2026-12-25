package com.auratv.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class HaloMediaListenerService : NotificationListenerService()

class MediaSessionRepository(private val context: Context) {

    private val componentName = ComponentName(context, HaloMediaListenerService::class.java)
    private val sessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun observePlayback(): Flow<MediaPlaybackState> = flow {
        while (true) {
            emit(readCurrentPlayback())
            delay(2_500L)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    fun hasNotificationAccess(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ).orEmpty()
        return enabled.contains(context.packageName)
    }

    fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun readCurrentPlayback(): MediaPlaybackState {
        val hasPerm = hasNotificationAccess()
        if (!hasPerm || sessionManager == null) {
            val isMusicActive = audioManager?.isMusicActive == true
            return MediaPlaybackState(
                isPlaying = isMusicActive,
                title = if (isMusicActive) "Audio Playing" else "No media playing",
                artist = if (hasPerm) "Play music or video on TV" else "Tap to grant Media Access",
                hasActiveSession = isMusicActive,
                hasPermission = hasPerm,
            )
        }

        return runCatching {
            val controllers = sessionManager?.getActiveSessions(componentName).orEmpty()
            val active = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()

            if (active == null) {
                MediaPlaybackState(hasPermission = true)
            } else {
                val meta = active.metadata
                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                    ?: "Unknown Track"
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                    ?: ""
                val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
                val artBitmap = (meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON))
                    ?.asImageBitmap()
                val isPlaying = active.playbackState?.state == PlaybackState.STATE_PLAYING

                MediaPlaybackState(
                    isPlaying = isPlaying,
                    title = title,
                    artist = artist.ifBlank { "Playing on TV" },
                    album = album,
                    artwork = artBitmap,
                    hasActiveSession = true,
                    hasPermission = true,
                )
            }
        }.getOrDefault(MediaPlaybackState(hasPermission = hasPerm))
    }

    fun playPause() {
        val controller = getActiveController()
        if (controller != null) {
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) controller.transportControls.pause() else controller.transportControls.play()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun skipNext() {
        val controller = getActiveController()
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun skipPrevious() {
        val controller = getActiveController()
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    private fun getActiveController(): MediaController? {
        if (!hasNotificationAccess() || sessionManager == null) return null
        return runCatching {
            val list = sessionManager?.getActiveSessions(componentName).orEmpty()
            list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
        }.getOrNull()
    }

    private fun dispatchMediaKey(keyCode: Int) {
        audioManager?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}
