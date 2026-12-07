// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.plugin

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.RemoteCallbackList

/**
 * The base of a plugin service. A subclass gives its [metadata] and calls [push] when its values change.
 * Declare the service with the action [PluginContract.ACTION], the permission [PluginContract.PERMISSION], and the
 * meta-data [PluginContract.METADATA].
 */
abstract class InlayPluginService : Service() {
    private val callbacks = object : RemoteCallbackList<IInlayCallback>() {
        override fun onCallbackDied(callback: IInlayCallback) = clientGone()
    }

    @Volatile
    private var last: Map<String, Any> = emptyMap()

    abstract fun metadata(): PluginMetadata

    /** The first client registered. Start to watch the data here. */
    open fun onFirstClient() {}

    /** No client is left. Stop to watch the data here. */
    open fun onLastClientGone() {}

    /** Sends [values] to all clients. A new client gets the last values when it registers. */
    fun push(values: Map<String, Any>) {
        last = values
        val bundle = PluginValues.toBundle(values)
        synchronized(callbacks) {
            val n = callbacks.beginBroadcast()
            try {
                for (i in 0 until n) runCatching { callbacks.getBroadcastItem(i).onValues(bundle) }
            } finally {
                callbacks.finishBroadcast()
            }
        }
    }

    private fun clientGone() {
        if (callbacks.registeredCallbackCount == 0) onLastClientGone()
    }

    private val binder = object : IInlayDataSource.Stub() {
        override fun protocolVersion(): Int = PluginContract.PROTOCOL

        override fun register(callback: IInlayCallback) {
            checkCaller()
            val first = callbacks.registeredCallbackCount == 0
            callbacks.register(callback)
            if (last.isNotEmpty()) runCatching { callback.onValues(PluginValues.toBundle(last)) }
            if (first) onFirstClient()
        }

        override fun unregister(callback: IInlayCallback) {
            checkCaller()
            callbacks.unregister(callback)
            clientGone()
        }
    }

    /** The manifest permission guards the bind. This check guards a binder that leaked to another app. */
    private fun checkCaller() {
        if (Binder.getCallingPid() != android.os.Process.myPid()) {
            enforceCallingPermission(PluginContract.PERMISSION, "Only Inlay can register")
        }
    }

    override fun onBind(intent: Intent): IBinder = binder
}
