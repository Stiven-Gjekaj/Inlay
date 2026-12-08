package io.github.stivengjekaj.inlay.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** The minute alarm. It draws all widgets again, and the update sets the next alarm. */
class MinuteTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = WidgetUpdater.updateAllAsync(context, goAsync())
}

/** Power connected or disconnected. The scheduler turns this receiver on only while a widget reads the battery. */
class PowerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = WidgetUpdater.updateAllAsync(context, goAsync())
}

/** The 15 minute fallback, and the calendar change trigger. */
class SourceWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        WidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}

/**
 * The ringer mode and the network, while a widget reads device and the app process runs. Android sends neither
 * to a receiver in the manifest, so the 15 minute fallback covers a process that is gone.
 */
object DeviceWatch {
    private var registered: Context? = null
    private val limiter = io.github.stivengjekaj.inlay.sources.plugin.RateLimiter(2_000)

    private val ringer = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = changed(context)
    }

    private val network = object : android.net.ConnectivityManager.NetworkCallback() {
        override fun onAvailable(n: android.net.Network) = registered?.let(::changed) ?: Unit

        override fun onLost(n: android.net.Network) = registered?.let(::changed) ?: Unit
    }

    @Synchronized
    fun apply(context: Context, on: Boolean) {
        val app = context.applicationContext
        if (on && registered == null) {
            registered = app
            app.registerReceiver(ringer, android.content.IntentFilter(android.media.AudioManager.RINGER_MODE_CHANGED_ACTION), Context.RECEIVER_NOT_EXPORTED)
            runCatching { app.getSystemService(android.net.ConnectivityManager::class.java).registerDefaultNetworkCallback(network) }
        } else if (!on && registered != null) {
            runCatching { app.unregisterReceiver(ringer) }
            runCatching { app.getSystemService(android.net.ConnectivityManager::class.java).unregisterNetworkCallback(network) }
            registered = null
        }
    }

    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    /** Updates now, or once at the end of the wait, so that the last ringer mode always shows. */
    private fun changed(context: Context) {
        val app = context.applicationContext
        val run = { Thread { runCatching { WidgetUpdater.updateAll(app) } }.start() }
        when (val d = limiter.offer(KEY)) {
            io.github.stivengjekaj.inlay.sources.plugin.RateLimiter.Decision.Now -> run()

            is io.github.stivengjekaj.inlay.sources.plugin.RateLimiter.Decision.Later -> main.postDelayed({
                limiter.done(KEY)
                run()
            }, (d.atMillis - System.currentTimeMillis()).coerceAtLeast(0))

            io.github.stivengjekaj.inlay.sources.plugin.RateLimiter.Decision.AlreadyWaiting -> Unit
        }
    }

    private const val KEY = "device"
}

/**
 * The wallpaper colors, while a widget reads theme and the app process runs. Android has no broadcast for a
 * wallpaper change, so a process that is gone sees the change at the 15 minute fallback.
 */
object ThemeWatch {
    private var registered: Context? = null
    private val limiter = io.github.stivengjekaj.inlay.sources.plugin.RateLimiter(2_000)
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    private val listener = android.app.WallpaperManager.OnColorsChangedListener { _, which ->
        if (which and android.app.WallpaperManager.FLAG_SYSTEM != 0) registered?.let(::changed)
    }

    @Synchronized
    fun apply(context: Context, on: Boolean) {
        val app = context.applicationContext
        val wallpaper = app.getSystemService(android.app.WallpaperManager::class.java) ?: return
        if (on && registered == null) {
            registered = app
            runCatching { wallpaper.addOnColorsChangedListener(listener, main) }
        } else if (!on && registered != null) {
            runCatching { wallpaper.removeOnColorsChangedListener(listener) }
            registered = null
        }
    }

    private fun changed(context: Context) {
        val run = { Thread { runCatching { WidgetUpdater.updateAll(context) } }.start() }
        when (val d = limiter.offer(KEY)) {
            io.github.stivengjekaj.inlay.sources.plugin.RateLimiter.Decision.Now -> run()

            is io.github.stivengjekaj.inlay.sources.plugin.RateLimiter.Decision.Later -> main.postDelayed({
                limiter.done(KEY)
                run()
            }, (d.atMillis - System.currentTimeMillis()).coerceAtLeast(0))

            io.github.stivengjekaj.inlay.sources.plugin.RateLimiter.Decision.AlreadyWaiting -> Unit
        }
    }

    private const val KEY = "theme"
}
