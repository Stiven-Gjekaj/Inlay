package io.github.stivengjekaj.inlay.sources

import android.app.ActivityManager
import android.content.Context
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import io.github.stivengjekaj.inlay.expr.Value
import kotlin.math.roundToLong

/**
 * The phone itself. [storage] and [memory] give free and total bytes. [network] gives "wifi", "cellular",
 * "ethernet", or "none". [ringer] gives an AudioManager ringer mode. The Wi-Fi name is not here: Android gives it
 * only with the location permission.
 */
class DeviceSource(
    private val storage: () -> Pair<Long, Long>?,
    private val memory: () -> Pair<Long, Long>?,
    private val network: () -> String,
    private val ringer: () -> Int,
    private val model: String
) : DataSource {
    override val namespace = "device"

    override fun values(): Map<String, Value> = buildMap {
        storage()?.let { (free, total) ->
            put("device.storageFree", gb(free))
            put("device.storageTotal", gb(total))
        }
        memory()?.let { (free, total) ->
            put("device.memoryFree", gb(free))
            put("device.memoryTotal", gb(total))
        }
        put("device.network", Value.Str(network()))
        put(
            "device.ringer",
            Value.Str(
                when (ringer()) {
                    RINGER_SILENT -> "silent"
                    RINGER_VIBRATE -> "vibrate"
                    else -> "normal"
                }
            )
        )
        put("device.model", Value.Str(model))
    }

    /** Gigabytes of 1000 x 1000 x 1000 bytes, with one decimal, as the storage settings of Android show them. */
    private fun gb(bytes: Long) = Value.Num((bytes / 100_000_000.0).roundToLong() / 10.0)

    companion object {
        const val RINGER_SILENT = AudioManager.RINGER_MODE_SILENT
        const val RINGER_VIBRATE = AudioManager.RINGER_MODE_VIBRATE
        const val RINGER_NORMAL = AudioManager.RINGER_MODE_NORMAL

        fun of(context: Context): DeviceSource {
            val app = context.applicationContext
            return DeviceSource(
                storage = {
                    runCatching { StatFs(Environment.getDataDirectory().path).let { it.availableBytes to it.totalBytes } }.getOrNull()
                },
                memory = {
                    runCatching {
                        val info = ActivityManager.MemoryInfo()
                        app.getSystemService(ActivityManager::class.java).getMemoryInfo(info)
                        info.availMem to info.totalMem
                    }.getOrNull()
                },
                network = { networkType(app) },
                ringer = {
                    runCatching { app.getSystemService(AudioManager::class.java).ringerMode }
                        .onFailure { android.util.Log.w("Inlay", "The ringer mode is not readable", it) }
                        .getOrDefault(RINGER_NORMAL)
                },
                model = Build.MODEL
            )
        }

        private fun networkType(context: Context): String = runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "none"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
                else -> "none"
            }
        }.getOrDefault("none")
    }
}
