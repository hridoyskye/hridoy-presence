package com.hridoy.presence.media

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.media.session.MediaController
import android.media.session.MediaSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaTrack(
    val title: String,
    val artist: String?,
    val album: String?,
    val packageName: String,
    val isPlaying: Boolean
)

object MediaState {
    private val mutableTrack = MutableStateFlow<MediaTrack?>(null)
    val track: StateFlow<MediaTrack?> = mutableTrack.asStateFlow()
    internal fun update(track: MediaTrack?) { mutableTrack.value = track }
}

class MediaAccessService : NotificationListenerService() {
    private var controllers = emptyList<MediaController>()

    override fun onListenerConnected() {
        refreshTrack()
    }

    override fun onListenerDisconnected() {
        controllers = emptyList()
        MediaState.update(null)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshTrack()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshTrack()
    }

    private fun refreshTrack() {
        val component = android.content.ComponentName(this, javaClass)
        controllers = runCatching {
            getSystemService(android.media.session.MediaSessionManager::class.java)
                .getActiveSessions(component)
        }.getOrDefault(emptyList())
        val active = controllers.firstOrNull {
            it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()
        val metadata = active?.metadata
        val title = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)
        MediaState.update(
            if (active == null || title.isNullOrBlank()) null else MediaTrack(
                title = title,
                artist = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST),
                album = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_ALBUM),
                packageName = active.packageName,
                isPlaying = active.playbackState?.state ==
                    android.media.session.PlaybackState.STATE_PLAYING
            )
        )
    }
}
