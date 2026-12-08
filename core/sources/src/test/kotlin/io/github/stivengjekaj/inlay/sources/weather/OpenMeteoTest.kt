package io.github.stivengjekaj.inlay.sources.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoTest {
    private val full = """
        {"latitude":41.33,"longitude":19.82,"timezone":"Europe/Tirane",
         "current":{"time":"2026-12-08T10:00","interval":900,"temperature_2m":11.4,"relative_humidity_2m":71,
                    "weather_code":3,"is_day":1,"wind_speed_10m":8.6},
         "daily":{"time":["2026-12-08"],"temperature_2m_max":[14.2],"temperature_2m_min":[6.1]}}
    """

    @Test
    fun parsesCurrentAndDaily() {
        val w = OpenMeteo.parse(full, place = "Tirana", now = 1_000L)!!
        assertEquals(Weather(11.4, 14.2, 6.1, 3, true, 71.0, 8.6, "Tirana", 1_000L), w)
    }

    @Test
    fun missingFieldsKeepOldValues() {
        val old = Weather(5.0, 9.0, 1.0, 61, false, 90.0, 20.0, "Tirana", 10L)
        val partial = """{"current":{"temperature_2m":7.5,"weather_code":2},"daily":{}}"""
        val w = OpenMeteo.parse(partial, place = "Tirana", now = 2_000L, old = old)!!
        assertEquals(Weather(7.5, 9.0, 1.0, 2, false, 90.0, 20.0, "Tirana", 2_000L), w)
    }

    @Test
    fun garbageGivesNull() {
        assertNull(OpenMeteo.parse("<html>busy</html>", "x", 1L))
        assertNull(OpenMeteo.parse("""{"error":true,"reason":"Latitude must be in range"}""", "x", 1L))
        assertNull(OpenMeteo.parse("""{"current":{}}""", "x", 1L))
    }

    @Test
    fun urlsUseHttps() {
        val f = OpenMeteo.forecastUrl(41.3275, 19.8187, fahrenheit = false)
        assertTrue(f.startsWith("https://api.open-meteo.com/v1/forecast?latitude=41.3275&longitude=19.8187&"))
        assertTrue("current=temperature_2m,relative_humidity_2m,weather_code,is_day,wind_speed_10m" in f)
        assertTrue("daily=temperature_2m_max,temperature_2m_min" in f)
        assertTrue("temperature_unit" !in f)
        val us = OpenMeteo.forecastUrl(40.71, -74.01, fahrenheit = true)
        assertTrue("longitude=-74.01" in us && "temperature_unit=fahrenheit" in us && "wind_speed_unit=mph" in us)
        assertEquals(
            "https://geocoding-api.open-meteo.com/v1/search?name=San+Jos%C3%A9&count=5&language=en&format=json",
            OpenMeteo.searchUrl("San José")
        )
    }

    @Test
    fun parsesPlaces() {
        val json = """{"results":[{"name":"Tirana","latitude":41.3275,"longitude":19.8187,"country":"Albania","admin1":"Tirana"},
                                  {"name":"Bad"}]}"""
        assertEquals(listOf(Place("Tirana", "Tirana, Albania", 41.3275, 19.8187)), OpenMeteo.parsePlaces(json))
        assertEquals(emptyList<Place>(), OpenMeteo.parsePlaces("""{"generationtime_ms":0.1}"""))
        assertEquals(emptyList<Place>(), OpenMeteo.parsePlaces("nope"))
    }

    @Test
    fun codeText() {
        assertEquals("Clear", OpenMeteo.codeText(0))
        assertEquals("Overcast", OpenMeteo.codeText(3))
        assertEquals("Rain", OpenMeteo.codeText(63))
        assertEquals("Thunderstorm", OpenMeteo.codeText(95))
        assertEquals("Unknown", OpenMeteo.codeText(42))
    }
}
