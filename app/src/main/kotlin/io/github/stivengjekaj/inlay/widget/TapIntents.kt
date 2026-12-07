package io.github.stivengjekaj.inlay.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.github.stivengjekaj.inlay.MainActivity
import io.github.stivengjekaj.inlay.nowplaying.MediaCommandReceiver
import io.github.stivengjekaj.inlay.spec.TapAction

/** The intent for each tap action. An app that is not installed opens Inlay. */
object TapIntents {
    fun forAction(context: Context, action: TapAction): PendingIntent {
        if (action is TapAction.Media) {
            val command = Intent(context, MediaCommandReceiver::class.java).putExtra(MediaCommandReceiver.EXTRA_COMMAND, action.command)
            return PendingIntent.getBroadcast(context, action.hashCode(), command, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val intent = when (action) {
            is TapAction.OpenApp -> context.packageManager.getLaunchIntentForPackage(action.packageName)
            else -> null
        } ?: Intent(context, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(context, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
