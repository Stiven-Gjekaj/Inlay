package io.github.stivengjekaj.inlay.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import io.github.stivengjekaj.inlay.nowplaying.NowPlaying
import io.github.stivengjekaj.inlay.plugins.Plugins
import io.github.stivengjekaj.inlay.weather.WeatherSchedule
import java.util.concurrent.TimeUnit

/** Turns an [UpdatePlan] into one alarm, two kinds of work, one receiver, and the plugin connections. Each part that no widget needs stops. */
object UpdateScheduler {
    private const val PERIODIC = "inlay-widgets-periodic"
    private const val CALENDAR = "inlay-widgets-calendar"
    private const val TICK_WINDOW_MS = 10_000L

    fun apply(context: Context, plan: UpdatePlan) {
        val app = context.applicationContext
        val alarms = app.getSystemService(AlarmManager::class.java)
        val tick = PendingIntent.getBroadcast(
            app,
            0,
            Intent(app, MinuteTickReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        if (plan.minuteTick) {
            alarms.setWindow(AlarmManager.RTC, nextMinute(System.currentTimeMillis()), TICK_WINDOW_MS, tick)
        } else {
            alarms.cancel(tick)
        }

        app.packageManager.setComponentEnabledSetting(
            ComponentName(app, PowerReceiver::class.java),
            if (plan.battery) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )

        val work = WorkManager.getInstance(app)
        if (plan.periodic) {
            work.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<SourceWorker>(15, TimeUnit.MINUTES).build())
        } else {
            work.cancelUniqueWork(PERIODIC)
        }
        if (plan.calendar) {
            val trigger = Constraints.Builder().addContentUriTrigger(CalendarContract.CONTENT_URI, true).build()
            work.enqueueUniqueWork(CALENDAR, ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<SourceWorker>().setConstraints(trigger).build())
        } else {
            work.cancelUniqueWork(CALENDAR)
        }

        Plugins.sync(app, plan.plugins)
        NowPlaying.wanted = plan.media
        DeviceWatch.apply(app, plan.device)
        WeatherSchedule.apply(app, plan.weather)
        ThemeWatch.apply(app, plan.theme)
    }
}
