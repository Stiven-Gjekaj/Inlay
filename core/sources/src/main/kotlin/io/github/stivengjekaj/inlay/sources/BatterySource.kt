package io.github.stivengjekaj.inlay.sources

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import io.github.stivengjekaj.inlay.expr.Value
import kotlin.math.roundToInt

/** The battery, from the sticky battery broadcast. With no broadcast, it gives no values. */
class BatterySource(private val read: () -> Intent?) : DataSource {
    override val namespace = "battery"

    override fun values(): Map<String, Value> {
        val i = read() ?: return emptyMap()
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val temperature = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val plugged = when (i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
            BatteryManager.BATTERY_PLUGGED_AC -> "ac"
            BatteryManager.BATTERY_PLUGGED_USB -> "usb"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "wireless"
            BatteryManager.BATTERY_PLUGGED_DOCK -> "dock"
            else -> "none"
        }
        return buildMap {
            if (level >= 0 && scale > 0) put("battery.level", Value.Num((level * 100.0 / scale).roundToInt().toDouble()))
            put(
                "battery.charging",
                Value.Bool(status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)
            )
            if (temperature != Int.MIN_VALUE) put("battery.temperature", Value.Num(temperature / 10.0))
            put("battery.plugged", Value.Str(plugged))
        }
    }

    companion object {
        fun of(context: Context) = BatterySource { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
    }
}
