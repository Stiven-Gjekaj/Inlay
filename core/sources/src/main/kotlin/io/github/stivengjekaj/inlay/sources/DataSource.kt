package io.github.stivengjekaj.inlay.sources

import io.github.stivengjekaj.inlay.expr.Value

/** A source of values for widgets. The names in [values] are full names, such as "battery.level". */
interface DataSource {
    val namespace: String

    fun values(): Map<String, Value>
}

/** Reads each source one time, and then answers names from the values that it read. */
class Snapshot(sources: List<DataSource>) {
    private val values: Map<String, Value> = sources.fold(emptyMap()) { acc, s -> acc + s.values() }

    fun scope(): (String) -> Value = { values[it] ?: Value.None }
}
