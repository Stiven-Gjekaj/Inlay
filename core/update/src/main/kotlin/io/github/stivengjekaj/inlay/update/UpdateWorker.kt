package io.github.stivengjekaj.inlay.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Once each day: check for a newer release, download it, and tell the person that it is ready. */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settings = UpdateSettings.of(applicationContext)
        val repo = UpdateRepository.get(applicationContext)
        val now = System.currentTimeMillis()
        if (!settings.checkEnabled || repo.isDebugBuild || !UpdateMath.checkIsDue(settings.lastCheck, now)) return Result.success()
        val update = repo.check() ?: return Result.success().also { settings.lastCheck = now }
        settings.lastCheck = now
        repo.download(update) ?: return Result.retry()
        notifyReady(applicationContext, update.version)
        return Result.success()
    }

    companion object {
        private const val WORK = "inlay-update-check"
        private const val CHANNEL = "updates"
        private const val NOTIFICATION_ID = 1001

        /** The activity that a tap on the notification opens. The app gives it, so that this module needs no app class. */
        var openIntent: (Context) -> Intent = { it.packageManager.getLaunchIntentForPackage(it.packageName) ?: Intent() }

        const val EXTRA_INSTALL = "io.github.stivengjekaj.inlay.INSTALL_UPDATE"

        fun schedule(context: Context) {
            val settings = UpdateSettings.of(context)
            val wm = WorkManager.getInstance(context)
            if (!settings.checkEnabled) {
                wm.cancelUniqueWork(WORK)
                return
            }
            val network = if (settings.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
            val request = PeriodicWorkRequestBuilder<UpdateWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
                .build()
            wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        fun notifyReady(context: Context, version: String) {
            if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Updates", NotificationManager.IMPORTANCE_DEFAULT))
            val tap = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                openIntent(context).putExtra(EXTRA_INSTALL, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Inlay $version is ready")
                .setContentText("Tap to install the update.")
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
