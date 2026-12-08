package io.github.stivengjekaj.inlay.weather

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.stivengjekaj.inlay.sources.weather.Place
import io.github.stivengjekaj.inlay.sources.weather.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WeatherStoreTest {
    private val store = WeatherStore(ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("weather-test", Context.MODE_PRIVATE))

    @Test
    fun offByDefault() {
        assertFalse(store.enabled)
        assertNull(store.place)
        assertNull(store.last)
        assertFalse(store.fahrenheit)
    }

    @Test
    fun valuesRoundTrip() {
        val place = Place("Tirana", "Tirana, Albania", 41.3275, 19.8187)
        val w = Weather(11.4, 14.2, 6.1, 3, true, 71.0, 8.6, "Tirana", 1_000L)
        store.enabled = true
        store.place = place
        store.fahrenheit = true
        store.last = w
        assertEquals(true, store.enabled)
        assertEquals(place, store.place)
        assertEquals(true, store.fahrenheit)
        assertEquals(w, store.last)
    }

    @Test
    fun newPlaceForgetsTheOldWeather() {
        store.last = Weather(1.0, 2.0, 0.0, 0, true, 50.0, 3.0, "Oslo", 5L)
        store.place = Place("Tirana", "Tirana, Albania", 41.3, 19.8)
        assertNull(store.last)
    }
}
