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
    val plugins: Set<String> = emptySet()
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
        plugins = plugins
    )
}

/** The start of the next whole minute after [nowMillis]. */
fun nextMinute(nowMillis: Long): Long = (nowMillis / 60_000 + 1) * 60_000
