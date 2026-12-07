package io.github.stivengjekaj.inlay.editor

import android.content.Intent
import android.database.MatrixCursor
import android.os.BatteryManager
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.sources.BatterySource
import io.github.stivengjekaj.inlay.sources.CalendarSource
import io.github.stivengjekaj.inlay.sources.Snapshot
import io.github.stivengjekaj.inlay.sources.TimeSource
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
                io.github.stivengjekaj.inlay.sources.ThemeSource({ io.github.stivengjekaj.inlay.sources.Theme.DEFAULT }, { listOf(1, 2, 3) })
            )
        ).scope()
        assertTrue(References.all.size >= 30)
        References.all.forEach { assertNotEquals(it.name, Value.None, scope(it.name)) }
    }
}
