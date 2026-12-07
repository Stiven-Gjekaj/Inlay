package io.github.stivengjekaj.inlay.nowplaying

import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.spec.TapAction
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Needs notification access for Inlay:
 * adb shell cmd notification allow_listener io.github.stivengjekaj.inlay/io.github.stivengjekaj.inlay.nowplaying.MediaListener
 */
@RunWith(AndroidJUnit4::class)
class NowPlayingDeviceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var session: MediaSession
    private val paused = CountDownLatch(1)

    @Before
    fun start() {
        assumeTrue("Inlay needs notification access", NowPlaying.hasAccess(context))
        session = MediaSession(context, "inlay-test")
        session.setCallback(
            object : MediaSession.Callback() {
                override fun onPause() {
                    paused.countDown()
                }
            },
            Handler(Looper.getMainLooper())
        )
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "Blue in Green")
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "Test Quartet")
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "Kind of Test")
                .build()
        )
        session.setPlaybackState(
            PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_PAUSE)
                .setState(PlaybackState.STATE_PLAYING, 0, 1f).build()
        )
        session.isActive = true
    }

    @After
    fun stop() {
        if (::session.isInitialized) session.release()
    }

    private fun waitFor(check: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!check() && System.currentTimeMillis() < end) Thread.sleep(100)
    }

    @Test
    fun sessionReachesTheSource() {
        waitFor { NowPlaying.info?.title == "Blue in Green" }
        val v = NowPlaying.source(context).values()
        assertEquals(Value.Str("Blue in Green"), v["media.title"])
        assertEquals(Value.Str("Test Quartet"), v["media.artist"])
        assertEquals(Value.Bool(true), v["media.playing"])
        assertEquals(Value.Bool(true), v["media.permission"])
    }

    @Test
    fun playPauseTapPausesTheSession() {
        waitFor { NowPlaying.controller?.sessionToken == session.sessionToken }
        MediaCommandReceiver().onReceive(context, Intent().putExtra(MediaCommandReceiver.EXTRA_COMMAND, TapAction.Media.PLAY_PAUSE))
        assertTrue("the session got pause", paused.await(5, TimeUnit.SECONDS))
    }
}
