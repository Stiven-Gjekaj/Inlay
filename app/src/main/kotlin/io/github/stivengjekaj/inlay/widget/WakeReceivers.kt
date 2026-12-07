package io.github.stivengjekaj.inlay.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** The minute alarm. It draws all widgets again, and the update sets the next alarm. */
class MinuteTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = WidgetUpdater.updateAllAsync(context, goAsync())
}

/** Power connected or disconnected. The scheduler turns this receiver on only while a widget reads the battery. */
class PowerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = WidgetUpdater.updateAllAsync(context, goAsync())
}

/** The 15 minute fallback, and the calendar change trigger. */
class SourceWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        WidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}
