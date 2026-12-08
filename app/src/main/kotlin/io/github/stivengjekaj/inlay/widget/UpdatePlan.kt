package io.github.stivengjekaj.inlay.widget

import io.github.stivengjekaj.inlay.spec.Binder
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import io.github.stivengjekaj.inlay.spec.namespaces

/**
 * What must wake the widgets up. Only bindings and text parts count. A native clock ticks by itself.
 * [periodic] is the 15 minute fallback, which runs while any widget reads a value. [plugins] are the plugin
 * namespaces that widgets read.
 */
data class UpdatePlan(
    val minuteTick: Boolean,
    val battery: Boolean,
    val calendar: Boolean,
    val periodic: Boolean,
    val plugins: Set<String> = emptySet(),
    val media: Boolean = false,
    val device: Boolean = false,
    val weather: Boolean = false,
    val theme: Boolean = false
)

fun planFor(specs: List<WidgetSpec>): UpdatePlan {
    val references = specs.flatMap { Binder.references(it) }.toSet()
    val ns = namespaces(references)
    val plugins = references.filter { it.startsWith("plugin.") }.mapNotNull { it.split('.').getOrNull(1)?.takeIf(String::isNotEmpty) }.toSet()
    return UpdatePlan(
        minuteTick = "time" in ns,
        battery = "battery" in ns,
        calendar = "calendar" in ns,
        periodic = references.isNotEmpty(),
        plugins = plugins,
        media = "media" in ns || specs.any { it.readsMediaArt() },
        device = "device" in ns,
        weather = "weather" in ns,
        theme = "theme" in ns
    )
}

/** The start of the next whole minute after [nowMillis]. */
fun nextMinute(nowMillis: Long): Long = (nowMillis / 60_000 + 1) * 60_000

/** A picture layer that shows the album art reads media too. */
private fun WidgetSpec.readsMediaArt(): Boolean {
    fun read(l: io.github.stivengjekaj.inlay.spec.Layer): Boolean = when (l) {
        is io.github.stivengjekaj.inlay.spec.ImageLayer -> l.asset == MEDIA_ART
        is io.github.stivengjekaj.inlay.spec.GroupLayer -> l.children.any(::read)
        else -> false
    }
    return layers.any(::read)
}

/** The image asset of the album art. NowPlaying.ART_ASSET has the same value. */
const val MEDIA_ART = io.github.stivengjekaj.inlay.spec.ImageLayer.MEDIA_ART
