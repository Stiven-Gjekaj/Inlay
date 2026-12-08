package io.github.stivengjekaj.inlay.sources.weather

import io.github.stivengjekaj.inlay.expr.Value
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherSourceTest {
    private val hour = 3_600_000L
    private val w = Weather(11.4, 14.2, 6.1, 3, true, 71.0, 8.6, "Tirana", 10 * hour)

    @Test
    fun valuesFromWeather() {
        val v = WeatherSource({ true }, { w }, { 11 * hour }).values()
        assertEquals(Value.Bool(true), v["weather.enabled"])
        assertEquals(Value.Num(11.4), v["weather.temp"])
        assertEquals(Value.Num(14.2), v["weather.high"])
        assertEquals(Value.Str("Overcast"), v["weather.text"])
        assertEquals(Value.Bool(true), v["weather.isDay"])
        assertEquals(Value.Str("Tirana"), v["weather.place"])
        assertEquals(Value.Bool(false), v["weather.stale"])
    }

    @Test
    fun oldDataIsStale() {
        val v = WeatherSource({ true }, { w }, { 13 * hour + 1 }).values()
        assertEquals(Value.Bool(true), v["weather.stale"])
        assertEquals(Value.Num(11.4), v["weather.temp"])
    }

    @Test
    fun offGivesOnlyEnabled() {
        val v = WeatherSource({ false }, { w }, { 11 * hour }).values()
        assertEquals(Value.Bool(false), v["weather.enabled"])
        assertNull(v["weather.temp"])
    }
}
