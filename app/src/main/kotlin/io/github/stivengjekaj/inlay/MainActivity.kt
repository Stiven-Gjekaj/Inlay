package io.github.stivengjekaj.inlay

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import io.github.stivengjekaj.inlay.gallery.GalleryScreen
import io.github.stivengjekaj.inlay.gallery.PinResultReceiver
import io.github.stivengjekaj.inlay.gallery.SampleCatalog
import io.github.stivengjekaj.inlay.render.AssetFontProvider
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.sources.BatterySource
import io.github.stivengjekaj.inlay.sources.CalendarSource
import io.github.stivengjekaj.inlay.sources.Snapshot
import io.github.stivengjekaj.inlay.sources.TimeSource
import io.github.stivengjekaj.inlay.spec.Binder
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import io.github.stivengjekaj.inlay.spec.namespaces
import io.github.stivengjekaj.inlay.ui.InlayTheme
import io.github.stivengjekaj.inlay.widget.InlayWidgetProvider
import io.github.stivengjekaj.inlay.widget.WidgetStore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val renderer = WidgetRenderer(AssetFontProvider(this))
        val samples = SampleCatalog(assets).all()
        val manager = AppWidgetManager.getInstance(this)
        Updates.onCreate(this)
        setContent {
            InlayTheme {
                GalleryScreen(
                    widgets = samples,
                    renderer = renderer,
                    canPin = manager.isRequestPinAppWidgetSupported,
                    readValues = { Snapshot(listOf(TimeSource(), BatterySource.of(this), CalendarSource.of(this))).scope() },
                    onPlace = ::place,
                    footer = { Updates.SettingsSection() },
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                )
            }
        }
    }

    private var pending: WidgetSpec? = null

    private val calendarPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending?.let { pin(it) }
        pending = null
    }

    /** A widget that shows the calendar asks for the calendar permission first. It goes on the home screen in both cases. */
    private fun place(spec: WidgetSpec) {
        val needsCalendar = "calendar" in namespaces(Binder.references(spec))
        if (needsCalendar && checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            pending = spec
            calendarPermission.launch(Manifest.permission.READ_CALENDAR)
        } else {
            pin(spec)
        }
    }

    private fun pin(spec: WidgetSpec) {
        WidgetStore.of(this).save(spec)
        val callback = PendingIntent.getBroadcast(
            this,
            spec.id.hashCode(),
            Intent(this, PinResultReceiver::class.java).putExtra(PinResultReceiver.EXTRA_SPEC_ID, spec.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        AppWidgetManager.getInstance(this).requestPinAppWidget(ComponentName(this, InlayWidgetProvider::class.java), null, callback)
    }
}
