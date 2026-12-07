package io.github.stivengjekaj.inlay.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import io.github.stivengjekaj.inlay.media.MediaStore
import io.github.stivengjekaj.inlay.nowplaying.ArtImageProvider
import io.github.stivengjekaj.inlay.remote.RemoteBuilder
import io.github.stivengjekaj.inlay.render.AssetFontProvider
import io.github.stivengjekaj.inlay.render.FileImageProvider
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.spec.Binder
import io.github.stivengjekaj.inlay.spec.ListRows
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Draws widgets again with their specs, the current values, and their current sizes. Then it plans the next update. */
object WidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun allIds(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, InlayWidgetProvider::class.java))

    fun updateAll(context: Context) = update(context, allIds(context))

    /** Runs the update off the main thread, and ends the broadcast when it is done. */
    fun updateAsync(context: Context, ids: IntArray, pending: BroadcastReceiver.PendingResult) {
        val app = context.applicationContext
        scope.launch {
            try {
                update(app, ids)
            } catch (e: Exception) {
                Log.w("Inlay", "The widget update failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    fun updateAllAsync(context: Context, pending: BroadcastReceiver.PendingResult) = updateAsync(context, allIds(context), pending)

    fun update(context: Context, appWidgetIds: IntArray) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val store = WidgetStore.of(app)
        val all = allIds(app).associateWith { store.specFor(it) }
        val plan = planFor(all.values.toList())
        val scope = snapshotFor(app, plan).scope()
        val renderer = WidgetRenderer(AssetFontProvider(app), ArtImageProvider(FileImageProvider(MediaStore.of(app).imagesDir)))
        val builder = RemoteBuilder(app, renderer) { TapIntents.forAction(app, it) }
        appWidgetIds.forEach { id ->
            val spec: WidgetSpec = all[id] ?: store.specFor(id)
            val bound = Binder.bind(spec, scope)
            manager.updateAppWidget(id, builder.build(bound, sizesOf(manager.getAppWidgetOptions(id)), ListRows.all(bound, scope)))
        }
        UpdateScheduler.apply(app, plan)
    }

    /** One read of each source that a widget needs. The calendar is read only when a widget shows it. */
    private fun snapshotFor(context: Context, plan: UpdatePlan) = Sources.snapshot(context, calendar = plan.calendar)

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
