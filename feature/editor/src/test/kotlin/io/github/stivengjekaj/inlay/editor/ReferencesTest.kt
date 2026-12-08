package io.github.stivengjekaj.inlay.editor

import android.content.Intent
import android.database.MatrixCursor
import android.os.BatteryManager
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.sources.BatterySource
import io.github.stivengjekaj.inlay.sources.CalendarSource
import io.github.stivengjekaj.inlay.sources.DeviceSource
import io.github.stivengjekaj.inlay.sources.MediaInfo
import io.github.stivengjekaj.inlay.sources.MediaSource
import io.github.stivengjekaj.inlay.sources.Snapshot
import io.github.stivengjekaj.inlay.sources.TimeSource
import io.github.stivengjekaj.inlay.sources.weather.Weather
import io.github.stivengjekaj.inlay.sources.weather.WeatherSource
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReferencesTest {
    @Test
    fun referencesMatchTheSources() {
        val now = 1_800_000_000_000L
        val battery = Intent(Intent.ACTION_BATTERY_CHANGED)
            .putExtra(BatteryManager.EXTRA_LEVEL, 50).putExtra(BatteryManager.EXTRA_SCALE, 100)
            .putExtra(BatteryManager.EXTRA_TEMPERATURE, 300)
        val cursor = MatrixCursor(arrayOf("title", "begin", "end", "allDay")).apply {
            addRow(arrayOf<Any>("A", now + 60_000, now + 120_000, 0))
            addRow(arrayOf<Any>("B", now + 180_000, now + 240_000, 0))
        }
        val scope = Snapshot(
            listOf(
                TimeSource { ZonedDateTime.of(2026, 12, 8, 9, 0, 0, 0, ZoneOffset.UTC) },
                BatterySource { battery },
                CalendarSource({ cursor }, { now }),
                io.github.stivengjekaj.inlay.sources.ThemeSource({ io.github.stivengjekaj.inlay.sources.Theme.DEFAULT }, { listOf(1, 2, 3) }),
                MediaSource({ true }, { MediaInfo("Song", "Artist", "Album", true, "Music") }),
                DeviceSource({ 1L to 2L }, { 3L to 4L }, { "wifi" }, { DeviceSource.RINGER_NORMAL }, "Phone"),
                WeatherSource({ true }, { Weather(1.0, 2.0, 0.0, 3, true, 50.0, 4.0, "Oslo", now) }, { now })
            )
        ).scope()
        assertTrue(References.all.size >= 60)
        References.all.forEach { assertNotEquals(it.name, Value.None, scope(it.name)) }
    }
}
