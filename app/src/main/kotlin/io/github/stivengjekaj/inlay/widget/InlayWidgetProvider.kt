package io.github.stivengjekaj.inlay.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

/** The home screen widget of Inlay. Each instance shows the spec that the store binds to its id. */
class InlayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateAsync(context, appWidgetIds, goAsync())
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        WidgetUpdater.updateAsync(context, intArrayOf(appWidgetId), goAsync())
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val store = WidgetStore.of(context)
        appWidgetIds.forEach { store.unbind(it) }
        WidgetUpdater.updateAsync(context, IntArray(0), goAsync())
    }
}
