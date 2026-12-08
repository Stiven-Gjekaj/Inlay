package io.github.stivengjekaj.inlay.sources.weather

import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.sources.DataSource

/**
 * The last weather that the app got. It reads no network itself. With weather off, it gives only
 * weather.enabled. Weather older than 3 hours still shows, with weather.stale true.
 */
class WeatherSource(
    private val enabled: () -> Boolean,
    private val weather: () -> Weather?,
    private val now: () -> Long = System::currentTimeMillis
) : DataSource {
    override val namespace = "weather"

    override fun values(): Map<String, Value> = buildMap {
        val on = enabled()
        put("weather.enabled", Value.Bool(on))
        val w = if (on) weather() else null
        if (w == null) return@buildMap
        put("weather.temp", Value.Num(w.temp))
        put("weather.high", Value.Num(w.high))
        put("weather.low", Value.Num(w.low))
        put("weather.code", Value.Num(w.code.toDouble()))
        put("weather.text", Value.Str(OpenMeteo.codeText(w.code)))
        put("weather.isDay", Value.Bool(w.isDay))
        put("weather.humidity", Value.Num(w.humidity))
        put("weather.wind", Value.Num(w.wind))
        put("weather.place", Value.Str(w.place))
        put("weather.updated", Value.Num(w.updated.toDouble()))
        put("weather.stale", Value.Bool(now() - w.updated > STALE_MILLIS))
    }

    companion object {
        const val STALE_MILLIS = 3 * 60 * 60 * 1000L
    }
}
