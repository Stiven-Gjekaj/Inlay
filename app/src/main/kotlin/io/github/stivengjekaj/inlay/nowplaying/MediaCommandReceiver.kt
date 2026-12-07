package io.github.stivengjekaj.inlay.nowplaying

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.session.PlaybackState
import io.github.stivengjekaj.inlay.spec.TapAction

/** A media tap of a widget. It sends the command to the session that plays now. Without a session, it does nothing. */
class MediaCommandReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val controls = NowPlaying.controller?.transportControls ?: return
        when (intent.getStringExtra(EXTRA_COMMAND)) {
            TapAction.Media.PLAY_PAUSE ->
                if (NowPlaying.controller?.playbackState?.state == PlaybackState.STATE_PLAYING) controls.pause() else controls.play()

            TapAction.Media.NEXT -> controls.skipToNext()

            TapAction.Media.PREVIOUS -> controls.skipToPrevious()
        }
    }

    companion object {
        const val EXTRA_COMMAND = "command"
    }
}
