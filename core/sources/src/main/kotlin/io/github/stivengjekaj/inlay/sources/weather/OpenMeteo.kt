package io.github.stivengjekaj.inlay.sources.weather

import java.net.URLEncoder
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject

/** The current weather of one place. Temperatures and wind are in the unit that the request asked for. */
data class Weather(
    val temp: Double,
    val high: Double,
    val low: Double,
    val code: Int,
    val isDay: Boolean,
    val humidity: Double,
    val wind: Double,
    val place: String,
    val updated: Long
)

/** A result of the place search. [label] has the region and the country. */
data class Place(val name: String, val label: String, val latitude: Double, val longitude: Double)

/** The addresses and the answers of Open-Meteo. It needs no key. Only HTTPS. */
object OpenMeteo {
    private const val FORECAST = "https://api.open-meteo.com/v1/forecast"
    private const val SEARCH = "https://geocoding-api.open-meteo.com/v1/search"
    private val json = Json { ignoreUnknownKeys = true }

    fun forecastUrl(latitude: Double, longitude: Double, fahrenheit: Boolean): String = buildString {
        append(FORECAST)
        append("?latitude=").append(coordinate(latitude))
        append("&longitude=").append(coordinate(longitude))
        append("&current=temperature_2m,relative_humidity_2m,weather_code,is_day,wind_speed_10m")
        append("&daily=temperature_2m_max,temperature_2m_min")
        append("&timezone=auto&forecast_days=1")
        if (fahrenheit) append("&temperature_unit=fahrenheit&wind_speed_unit=mph")
    }

    fun searchUrl(name: String): String = "$SEARCH?name=${URLEncoder.encode(name.trim(), "UTF-8")}&count=5&language=en&format=json"

    /**
     * The weather in [text]. A field that the answer does not have keeps its value from [old]. Without the current
     * temperature and no [old], or with an answer that is not JSON, it gives null.
     */
    fun parse(text: String, place: String, now: Long, old: Weather? = null): Weather? {
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return null
        val current = root["current"] as? JsonObject
        val daily = root["daily"] as? JsonObject
        val temp = current.num("temperature_2m") ?: old?.temp ?: return null
        return Weather(
            temp = temp,
            high = daily.first("temperature_2m_max") ?: old?.high ?: temp,
            low = daily.first("temperature_2m_min") ?: old?.low ?: temp,
            code = current.num("weather_code")?.toInt() ?: old?.code ?: -1,
            isDay = current.num("is_day")?.let { it != 0.0 } ?: old?.isDay ?: true,
            humidity = current.num("relative_humidity_2m") ?: old?.humidity ?: 0.0,
            wind = current.num("wind_speed_10m") ?: old?.wind ?: 0.0,
            place = place,
            updated = now
        )
    }

    fun parsePlaces(text: String): List<Place> {
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return emptyList()
        val results = root["results"] as? JsonArray ?: return emptyList()
        return results.mapNotNull { item ->
            val o = item as? JsonObject ?: return@mapNotNull null
            val name = o.text("name") ?: return@mapNotNull null
            val lat = o.num("latitude") ?: return@mapNotNull null
            val lon = o.num("longitude") ?: return@mapNotNull null
            val label = listOfNotNull(o.text("admin1"), o.text("country")).joinToString(", ").ifEmpty { name }
            Place(name, label, lat, lon)
        }
    }

    /** The WMO weather code as a short text. */
    fun codeText(code: Int): String = when (code) {
        0 -> "Clear"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing rain"
        71, 73, 75 -> "Snow"
        77 -> "Snow grains"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm with hail"
        else -> "Unknown"
    }

    private fun coordinate(v: Double): String = String.format(Locale.ROOT, "%.4f", v).trimEnd('0').trimEnd('.')

    private fun JsonObject?.num(key: String): Double? = ((this?.get(key)) as? JsonPrimitive)?.doubleOrNull?.takeIf { it.isFinite() }

    private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonObject?.first(key: String): Double? = ((this?.get(key) as? JsonArray)?.firstOrNull() as? JsonPrimitive)?.doubleOrNull
}
