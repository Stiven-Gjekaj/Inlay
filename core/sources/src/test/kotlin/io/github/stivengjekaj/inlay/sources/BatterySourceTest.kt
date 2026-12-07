package io.github.stivengjekaj.inlay.sources

import android.content.Intent
import android.os.BatteryManager
import io.github.stivengjekaj.inlay.expr.Value
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BatterySourceTest {
    private fun intent() = Intent(Intent.ACTION_BATTERY_CHANGED)
        .putExtra(BatteryManager.EXTRA_LEVEL, 36)
        .putExtra(BatteryManager.EXTRA_SCALE, 50)
        .putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
        .putExtra(BatteryManager.EXTRA_TEMPERATURE, 312)
        .putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_USB)

    @Test
    fun readsTheBatteryIntent() {
        val v = BatterySource { intent() }.values()
        assertEquals(Value.Num(72.0), v["battery.level"])
        assertEquals(Value.Bool(true), v["battery.charging"])
        assertEquals(Value.Num(31.2), v["battery.temperature"])
        assertEquals(Value.Str("usb"), v["battery.plugged"])
    }

    @Test
    fun noIntentGivesNone() {
        val v = BatterySource { null }.values()
        assertEquals(Value.None, v["battery.level"] ?: Value.None)
        assertEquals(Value.None, v["battery.charging"] ?: Value.None)
    }

    @Test
    fun snapshotAnswersNames() {
        val scope = Snapshot(listOf(BatterySource { intent() })).scope()
        assertEquals(Value.Num(72.0), scope("battery.level"))
        assertEquals(Value.None, scope("weather.temp"))
    }
}
