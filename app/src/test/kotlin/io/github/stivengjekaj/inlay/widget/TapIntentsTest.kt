package io.github.stivengjekaj.inlay.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.stivengjekaj.inlay.nowplaying.MediaCommandReceiver
import io.github.stivengjekaj.inlay.spec.TapAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TapIntentsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun mediaCommand() {
        val pending = TapIntents.forAction(context, TapAction.Media(TapAction.Media.PLAY_PAUSE))
        val shadow = shadowOf(pending)
        assertTrue(shadow.isBroadcast)
        assertEquals(MediaCommandReceiver::class.java.name, shadow.savedIntent.component?.className)
        assertEquals(TapAction.Media.PLAY_PAUSE, shadow.savedIntent.getStringExtra(MediaCommandReceiver.EXTRA_COMMAND))
    }

    @Test
    fun differentCommandsHaveDifferentIntents() {
        val a = TapIntents.forAction(context, TapAction.Media(TapAction.Media.NEXT))
        val b = TapIntents.forAction(context, TapAction.Media(TapAction.Media.PREVIOUS))
        assertEquals(TapAction.Media.NEXT, shadowOf(a).savedIntent.getStringExtra(MediaCommandReceiver.EXTRA_COMMAND))
        assertEquals(TapAction.Media.PREVIOUS, shadowOf(b).savedIntent.getStringExtra(MediaCommandReceiver.EXTRA_COMMAND))
    }
}
