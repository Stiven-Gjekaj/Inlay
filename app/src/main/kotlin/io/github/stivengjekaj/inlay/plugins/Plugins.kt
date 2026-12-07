package io.github.stivengjekaj.inlay.plugins

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import io.github.stivengjekaj.inlay.plugin.IInlayCallback
import io.github.stivengjekaj.inlay.plugin.IInlayDataSource
import io.github.stivengjekaj.inlay.plugin.PluginContract
import io.github.stivengjekaj.inlay.plugin.PluginValues
import io.github.stivengjekaj.inlay.sources.plugin.PluginCache
import io.github.stivengjekaj.inlay.sources.plugin.PluginInfo
import io.github.stivengjekaj.inlay.sources.plugin.PluginRegistry
import io.github.stivengjekaj.inlay.sources.plugin.PluginSource
import io.github.stivengjekaj.inlay.sources.plugin.RateLimiter
import io.github.stivengjekaj.inlay.widget.WidgetUpdater
import java.util.concurrent.Executors

/**
 * The connections to the plugins. Inlay binds a plugin only when it is on and a widget reads it. The values go to
 * the cache. Each new value asks the rate limiter for a widget update.
 */
object Plugins {
    val cache = PluginCache()
    private val limiter = RateLimiter()
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private val connections = HashMap<String, Connection>()

    /** The namespaces of the plugins that are on the device and turned on. */
    fun available(context: Context): Set<String> {
        val on = PluginStore.of(context).enabled()
        if (on.isEmpty()) return emptySet()
        return PluginRegistry(context).find().map { it.metadata.namespace }.filter { it in on }.toSet()
    }

    fun source(context: Context) = PluginSource({ available(context) }, cache)

    /** Binds the plugins in [wanted] that are on, and unbinds all others. It does the same when called again. */
    @Synchronized
    fun sync(context: Context, wanted: Set<String>) {
        val app = context.applicationContext
        val on = PluginStore.of(app).enabled()
        val found = if ((wanted intersect on).isEmpty()) emptyList() else PluginRegistry(app).find()
        val target = found.filter { it.metadata.namespace in wanted && it.metadata.namespace in on }.associateBy { it.metadata.namespace }
        (connections.keys - target.keys).toList().forEach { ns -> connections.remove(ns)?.close(app) }
        target.forEach { (ns, info) ->
            val existing = connections[ns]
            if (existing != null && existing.info.component == info.component) return@forEach
            existing?.close(app)
            val c = Connection(app, info)
            connections[ns] = c
            if (!c.open()) connections.remove(ns)
        }
    }

    private fun changed(context: Context, namespace: String) {
        when (val d = limiter.offer(namespace)) {
            RateLimiter.Decision.Now -> worker.execute { update(context) }

            is RateLimiter.Decision.Later -> main.postDelayed({
                limiter.done(namespace)
                worker.execute { update(context) }
            }, (d.atMillis - System.currentTimeMillis()).coerceAtLeast(0))

            RateLimiter.Decision.AlreadyWaiting -> Unit
        }
    }

    private fun update(context: Context) = runCatching { WidgetUpdater.updateAll(context) }.onFailure { Log.w("Inlay", "Plugin update failed", it) }

    private class Connection(private val app: Context, val info: PluginInfo) : ServiceConnection {
        private var source: IInlayDataSource? = null
        private val namespace = info.metadata.namespace

        private val callback = object : IInlayCallback.Stub() {
            override fun onValues(values: Bundle) {
                val clean = PluginValues.clean(values, info.metadata)
                if (clean == cache.get(namespace)) return
                cache.put(namespace, clean)
                changed(app, namespace)
            }
        }

        fun open(): Boolean = runCatching {
            app.bindService(Intent(PluginContract.ACTION).setComponent(info.component), this, Context.BIND_AUTO_CREATE)
        }.getOrDefault(false)

        fun close(context: Context) {
            runCatching { source?.unregister(callback) }
            runCatching { context.unbindService(this) }
            source = null
            cache.clear(namespace)
        }

        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            val s = IInlayDataSource.Stub.asInterface(binder)
            source = s
            runCatching {
                if (s.protocolVersion() >= 1) s.register(callback)
            }.onFailure { Log.w("Inlay", "Plugin $namespace failed to register", it) }
        }

        override fun onServiceDisconnected(name: ComponentName) {
            source = null
        }

        override fun onBindingDied(name: ComponentName) {
            close(app)
            synchronized(Plugins) { connections.remove(namespace) }
            worker.execute { update(app) }
        }
    }
}
