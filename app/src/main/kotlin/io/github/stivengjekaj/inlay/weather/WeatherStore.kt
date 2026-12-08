package io.github.stivengjekaj.inlay.weather

import android.content.Context
import android.content.SharedPreferences
import io.github.stivengjekaj.inlay.sources.weather.Place
import io.github.stivengjekaj.inlay.sources.weather.Weather

/** The weather settings and the last weather. Weather is off until the person turns it on. */
class WeatherStore(private val prefs: SharedPreferences) {
    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(v) = prefs.edit().putBoolean("enabled", v).apply()

    var fahrenheit: Boolean
        get() = prefs.getBoolean("fahrenheit", false)
        set(v) {
            prefs.edit().putBoolean("fahrenheit", v).apply()
            last = null
        }

    /** A new place forgets the weather of the old place. */
    var place: Place?
        get() {
            val name = prefs.getString("place.name", null) ?: return null
            return Place(name, prefs.getString("place.label", name)!!, prefs.double("place.lat"), prefs.double("place.lon"))
        }
        set(v) {
            prefs.edit().apply {
                if (v == null) {
                    remove("place.name")
                } else {
                    putString("place.name", v.name)
                    putString("place.label", v.label)
                    putLong("place.lat", v.latitude.toRawBits())
                    putLong("place.lon", v.longitude.toRawBits())
                }
            }.apply()
            last = null
        }

    var last: Weather?
        get() {
            if (!prefs.contains("w.updated")) return null
            return Weather(
                temp = prefs.double("w.temp"),
                high = prefs.double("w.high"),
                low = prefs.double("w.low"),
                code = prefs.getInt("w.code", -1),
                isDay = prefs.getBoolean("w.isDay", true),
                humidity = prefs.double("w.humidity"),
                wind = prefs.double("w.wind"),
                place = prefs.getString("w.place", "").orEmpty(),
                updated = prefs.getLong("w.updated", 0L)
            )
        }
        set(w) {
            prefs.edit().apply {
                if (w == null) {
                    listOf("w.temp", "w.high", "w.low", "w.code", "w.isDay", "w.humidity", "w.wind", "w.place", "w.updated").forEach(::remove)
                } else {
                    putLong("w.temp", w.temp.toRawBits())
                    putLong("w.high", w.high.toRawBits())
                    putLong("w.low", w.low.toRawBits())
                    putInt("w.code", w.code)
                    putBoolean("w.isDay", w.isDay)
                    putLong("w.humidity", w.humidity.toRawBits())
                    putLong("w.wind", w.wind.toRawBits())
                    putString("w.place", w.place)
                    putLong("w.updated", w.updated)
                }
            }.apply()
        }

    private fun SharedPreferences.double(key: String): Double = Double.fromBits(getLong(key, 0L))

    companion object {
        fun of(context: Context) = WeatherStore(context.getSharedPreferences("weather", Context.MODE_PRIVATE))
    }
}
