package io.github.stivengjekaj.inlay.gallery

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.stivengjekaj.inlay.widget.WidgetStore
import io.github.stivengjekaj.inlay.widget.WidgetUpdater

/** The launcher calls this receiver after it placed a widget. It binds the new widget to the chosen spec. */
class PinResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val specId = intent.getStringExtra(EXTRA_SPEC_ID) ?: return
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        WidgetStore.of(context).bind(widgetId, specId)
        WidgetUpdater.updateAsync(context, intArrayOf(widgetId), goAsync())
    }

    companion object {
        const val EXTRA_SPEC_ID = "io.github.stivengjekaj.inlay.SPEC_ID"
    }
}
