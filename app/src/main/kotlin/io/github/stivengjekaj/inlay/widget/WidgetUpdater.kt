package io.github.stivengjekaj.inlay.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import android.util.SizeF
import io.github.stivengjekaj.inlay.remote.RemoteBuilder
import io.github.stivengjekaj.inlay.render.AssetFontProvider
import io.github.stivengjekaj.inlay.render.WidgetRenderer

/** Draws each widget again with its spec and its current sizes. */
object WidgetUpdater {
    fun update(context: Context, appWidgetIds: IntArray) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val store = WidgetStore.of(app)
        val builder = RemoteBuilder(app, WidgetRenderer(AssetFontProvider(app))) { TapIntents.forAction(app, it) }
        appWidgetIds.forEach { id ->
            val views = builder.build(store.specFor(id), sizesOf(manager.getAppWidgetOptions(id)))
            manager.updateAppWidget(id, views)
        }
    }

    /** The sizes in dp that the launcher reports. Older launchers give only the smallest and largest size. */
    fun sizesOf(options: Bundle): List<SizeF> {
        @Suppress("DEPRECATION")
        val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        if (!sizes.isNullOrEmpty()) return sizes
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        return listOf(SizeF(minW.toFloat(), maxH.toFloat()), SizeF(maxW.toFloat(), minH.toFloat())).filter { it.width > 0 && it.height > 0 }
    }
}
