// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.sample.moon

import android.os.Handler
import android.os.Looper
import io.github.stivengjekaj.inlay.plugin.Field
import io.github.stivengjekaj.inlay.plugin.FieldType
import io.github.stivengjekaj.inlay.plugin.InlayPluginService
import io.github.stivengjekaj.inlay.plugin.PluginMetadata
import kotlin.math.round

/** Sends the moon phase to Inlay when Inlay connects, and then each hour while Inlay stays connected. */
class MoonService : InlayPluginService() {
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            send()
            handler.postDelayed(this, HOUR)
        }
    }

    override fun metadata() = PluginMetadata(
        "moon",
        "Moon phase",
        listOf(
            Field("phase", FieldType.TEXT, "The name of the phase"),
            Field("illumination", FieldType.NUMBER, "The lit part, 0 to 1"),
            Field("age", FieldType.NUMBER, "Days since the new moon")
        )
    )

    override fun onFirstClient() {
        handler.post(tick)
    }

    override fun onLastClientGone() {
        handler.removeCallbacks(tick)
    }

    private fun send() {
        val m = moonAt(System.currentTimeMillis())
        push(mapOf("phase" to m.phase, "illumination" to round(m.illumination * 100) / 100, "age" to round(m.ageDays * 10) / 10))
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    private companion object {
        const val HOUR = 60 * 60 * 1000L
    }
}
