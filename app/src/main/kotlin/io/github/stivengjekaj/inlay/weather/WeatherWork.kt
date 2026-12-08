package io.github.stivengjekaj.inlay.weather

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.stivengjekaj.inlay.sources.weather.OpenMeteo
import io.github.stivengjekaj.inlay.sources.weather.Place
import io.github.stivengjekaj.inlay.widget.WidgetUpdater
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The two requests to Open-Meteo. Each one is HTTPS to one of the two hosts, and reads at most 256 KB. */
object WeatherClient {
    private val HOSTS = setOf("api.open-meteo.com", "geocoding-api.open-meteo.com")
    private const val MAX_BYTES = 256 * 1024

    fun get(url: String): String {
        val u = URL(url)
        if (u.protocol != "https" || u.host !in HOSTS) throw IOException("Inlay asks only Open-Meteo over HTTPS")
        val conn = (u.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "Inlay")
        }
        try {
            if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
            val bytes = conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > MAX_BYTES) throw IOException("The answer is too large")
                }
                out.toByteArray()
            }
            return String(bytes, Charsets.UTF_8)
        } finally {
            conn.disconnect()
        }
    }

    suspend fun search(name: String): List<Place> = withContext(Dispatchers.IO) { OpenMeteo.parsePlaces(get(OpenMeteo.searchUrl(name))) }
}

/** Gets the weather of the chosen place, keeps it, and draws the widgets again. It does nothing while weather is off. */
class WeatherWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val store = WeatherStore.of(applicationContext)
        val place = store.place
        if (!store.enabled || place == null) return Result.success()
        return try {
            val text = withContext(Dispatchers.IO) { WeatherClient.get(OpenMeteo.forecastUrl(place.latitude, place.longitude, store.fahrenheit)) }
            val next = OpenMeteo.parse(text, place.name, System.currentTimeMillis(), store.last) ?: return Result.retry()
            store.last = next
            WidgetUpdater.updateAll(applicationContext)
            Result.success()
        } catch (e: IOException) {
            Log.w("Inlay", "The weather request failed", e)
            Result.retry()
        }
    }
}

object WeatherSchedule {
    private const val PERIODIC = "inlay-weather"
    private const val NOW = "inlay-weather-now"

    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Gets the weather each hour while weather is on, a place is set, and a widget reads weather. Else it stops. */
    fun apply(context: Context, wanted: Boolean) {
        val store = WeatherStore.of(context)
        val work = WorkManager.getInstance(context)
        if (wanted && store.enabled && store.place != null) {
            work.enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<WeatherWorker>(1, TimeUnit.HOURS).setConstraints(network).build()
            )
        } else {
            work.cancelUniqueWork(PERIODIC)
        }
    }

    /** One request now, for example after the person picks a place. */
    fun now(context: Context) {
        WorkManager.getInstance(context)
            .enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<WeatherWorker>().setConstraints(network).build())
    }
}
