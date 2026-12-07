package io.github.stivengjekaj.inlay.nowplaying

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.scale
import io.github.stivengjekaj.inlay.sources.MediaInfo
import io.github.stivengjekaj.inlay.sources.MediaSource
import io.github.stivengjekaj.inlay.sources.plugin.RateLimiter
import io.github.stivengjekaj.inlay.widget.WidgetUpdater
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The state of now playing. [MediaListener] keeps it current while Inlay has notification access. A change updates
 * the widgets only while a widget reads media, at most once each 2 seconds.
 */
object NowPlaying {
    /** The image asset of the album art, for a picture layer. */
    const val ART_ASSET = io.github.stivengjekaj.inlay.widget.MEDIA_ART
    private const val ART_MAX_PX = 512

    @Volatile
    var info: MediaInfo? = null
        private set

    @Volatile
    var art: Bitmap? = null
        private set

    @Volatile
    var controller: MediaController? = null
        private set

    /** True while a widget reads media. UpdateScheduler sets it. */
    @Volatile
    var wanted = false

    private val limiter = RateLimiter(2_000)
    private val worker = Executors.newSingleThreadExecutor()

    fun hasAccess(context: Context): Boolean = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    fun source(context: Context) = MediaSource({ hasAccess(context) }, { info })

    fun listenerComponent(context: Context) = ComponentName(context, MediaListener::class.java)

    /** Takes the state of [top], or clears it. Then it updates the widgets if the state changed. */
    fun set(context: Context, top: MediaController?) {
        controller = top
        val metadata = top?.metadata
        val next = if (top == null || metadata == null) {
            null
        } else {
            MediaInfo(
                title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
                artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
                album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
                playing = top.playbackState?.state == PlaybackState.STATE_PLAYING,
                app = appLabel(context, top.packageName)
            )
        }
        val nextArt = metadata?.let { it.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: it.getBitmap(MediaMetadata.METADATA_KEY_ART) }
        val changed = next != info || nextArt?.generationId != art?.generationId
        info = next
        art = nextArt?.let(::small)
        if (changed && wanted) changed(context.applicationContext)
    }

    private fun changed(app: Context) {
        when (val d = limiter.offer("media")) {
            RateLimiter.Decision.Now -> worker.execute { update(app) }

            is RateLimiter.Decision.Later -> worker.execute {
                Thread.sleep((d.atMillis - System.currentTimeMillis()).coerceAtLeast(0))
                limiter.done("media")
                update(app)
            }

            RateLimiter.Decision.AlreadyWaiting -> Unit
        }
    }

    private fun update(app: Context) = runCatching { WidgetUpdater.updateAll(app) }.onFailure { Log.w("Inlay", "Media update failed", it) }

    private fun appLabel(context: Context, pkg: String): String = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    private fun small(b: Bitmap): Bitmap {
        val longest = max(b.width, b.height)
        if (longest <= ART_MAX_PX) return b
        val f = ART_MAX_PX.toFloat() / longest
        return b.scale((b.width * f).roundToInt().coerceAtLeast(1), (b.height * f).roundToInt().coerceAtLeast(1))
    }
}
