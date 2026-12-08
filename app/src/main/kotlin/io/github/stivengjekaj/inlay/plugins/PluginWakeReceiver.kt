package io.github.stivengjekaj.inlay.plugins

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.stivengjekaj.inlay.plugin.PluginContract
import io.github.stivengjekaj.inlay.sources.plugin.RateLimiter
import io.github.stivengjekaj.inlay.widget.WidgetUpdater

/**
 * A plugin sends this broadcast when it has new values and Inlay is not bound. The broadcast carries no data. Inlay
 * updates the widgets, and the update binds the plugins again. Any app can send it, so it runs at most once each
 * 30 seconds.
 */
class PluginWakeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PluginContract.ACTION_CHANGED) return
        if (!limiter.tryNow(KEY)) return
        WidgetUpdater.updateAllAsync(context, goAsync())
    }

    private companion object {
        const val KEY = "wake"
        val limiter = RateLimiter()
    }
}

/** A package was added, replaced, or removed. A plugin may have come or gone, so the plugin list is read again. */
class PackageChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Plugins.packagesChanged()
    }
}
