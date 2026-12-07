package io.github.stivengjekaj.inlay.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.github.stivengjekaj.inlay.MainActivity
import io.github.stivengjekaj.inlay.spec.TapAction

/** The intent for each tap action. An app that is not installed opens Inlay. */
object TapIntents {
    fun forAction(context: Context, action: TapAction): PendingIntent {
        val intent = when (action) {
            TapAction.OpenInlay -> null
            is TapAction.OpenApp -> context.packageManager.getLaunchIntentForPackage(action.packageName)
        } ?: Intent(context, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(context, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
