package io.github.stivengjekaj.inlay.nowplaying

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService

/**
 * Android binds this service when the person gives Inlay notification access. Inlay reads no notification. It
 * needs the access only to see the media sessions.
 */
class MediaListener : NotificationListenerService() {
    private var sessions: MediaSessionManager? = null
    private var watched: MediaController? = null

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()

        override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()

        override fun onSessionDestroyed() = pick(sessions?.getActiveSessions(NowPlaying.listenerComponent(this@MediaListener)).orEmpty())
    }

    private val changed = MediaSessionManager.OnActiveSessionsChangedListener { list -> pick(list.orEmpty()) }

    override fun onListenerConnected() {
        val manager = getSystemService(MediaSessionManager::class.java)
        sessions = manager
        val component = NowPlaying.listenerComponent(this)
        runCatching {
            manager.addOnActiveSessionsChangedListener(changed, component)
            pick(manager.getActiveSessions(component))
        }
    }

    override fun onListenerDisconnected() {
        runCatching { sessions?.removeOnActiveSessionsChangedListener(changed) }
        watched?.unregisterCallback(callback)
        watched = null
        NowPlaying.set(this, null)
    }

    /** The session that plays, else the first one. */
    private fun pick(list: List<MediaController>) {
        val top = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
        if (top?.sessionToken != watched?.sessionToken) {
            watched?.unregisterCallback(callback)
            top?.registerCallback(callback)
            watched = top
        }
        NowPlaying.set(this, top)
    }

    private fun refresh() {
        val list = sessions?.getActiveSessions(NowPlaying.listenerComponent(this)).orEmpty()
        pick(list)
    }
}
