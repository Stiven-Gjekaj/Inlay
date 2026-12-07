package io.github.stivengjekaj.inlay

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import io.github.stivengjekaj.inlay.editor.EditorModel
import io.github.stivengjekaj.inlay.editor.LayerFactory
import io.github.stivengjekaj.inlay.editor.ui.EditorScreen
import io.github.stivengjekaj.inlay.gallery.GalleryActions
import io.github.stivengjekaj.inlay.gallery.GalleryScreen
import io.github.stivengjekaj.inlay.gallery.PinResultReceiver
import io.github.stivengjekaj.inlay.gallery.SampleCatalog
import io.github.stivengjekaj.inlay.media.MediaStore
import io.github.stivengjekaj.inlay.render.AssetFontProvider
import io.github.stivengjekaj.inlay.render.FileImageProvider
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
import io.github.stivengjekaj.inlay.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val renderer = WidgetRenderer(AssetFontProvider(this), FileImageProvider(MediaStore.of(this).imagesDir))
        val samples = SampleCatalog(assets).all()
        val manager = AppWidgetManager.getInstance(this)
        Updates.onCreate(this)
        val store = WidgetStore.of(this)
        val readValues = { Snapshot(listOf(TimeSource(), BatterySource.of(this), CalendarSource.of(this))).scope() }
        setContent {
            InlayTheme {
                var editing by remember { mutableStateOf<EditorModel?>(null) }
                var mine by remember { mutableStateOf(store.all()) }
                val background = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                val model = editing
                if (model == null) {
                    GalleryScreen(
                        myWidgets = mine,
                        samples = samples,
                        renderer = renderer,
                        canPin = manager.isRequestPinAppWidgetSupported,
                        readValues = readValues,
                        actions = GalleryActions(
                            onPlace = ::place,
                            onNew = { editing = EditorModel(LayerFactory.newWidget(newId())) },
                            onEdit = { editing = EditorModel(it) },
                            onEditCopy = { editing = EditorModel(it.copy(id = newId(), name = it.name + " copy")) },
                            onDelete = { spec ->
                                val bound = store.boundIds(spec.id)
                                store.delete(spec.id)
                                mine = store.all()
                                refresh(bound)
                            },
                            isOnHomeScreen = { store.boundIds(it.id).isNotEmpty() }
                        ),
                        modifier = background,
                        footer = { Updates.SettingsSection() }
                    )
                } else {
                    val close = {
                        editing = null
                        mine = store.all()
                    }
                    BackHandler(onBack = close)
                    current = model
                    Surface(background, color = MaterialTheme.colorScheme.background) {
                        EditorScreen(
                            model = model,
                            renderer = renderer,
                            readValues = readValues,
                            onSave = { spec ->
                                save(spec)
                                mine = store.all()
                                Toast.makeText(this@MainActivity, "Saved", Toast.LENGTH_SHORT).show()
                            },
                            onPlace = { spec ->
                                save(spec)
                                place(spec)
                            },
                            onBack = close,
                            onAddPicture = { pickPicture.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            fonts = { AssetFontProvider.BUNDLED + MediaStore.of(this@MainActivity).fonts() },
                            onImportFont = {
                                pickFont.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
                            }
                        )
                    }
                }
            }
        }
    }

    /** Saves the spec, and draws again each home screen widget that shows it. */
    private fun save(spec: WidgetSpec) {
        WidgetStore.of(this).save(spec)
        refresh(WidgetStore.of(this).boundIds(spec.id))
    }

    private fun refresh(ids: List<Int>) {
        if (ids.isEmpty()) return
        val app = applicationContext
        lifecycleScope.launch(Dispatchers.Default) { WidgetUpdater.update(app, ids.toIntArray()) }
    }

    private fun newId(): String = "w" + System.currentTimeMillis().toString(36)

    private var pending: WidgetSpec? = null

    /** The editor that is open, for the result of the photo picker. */
    private var current: EditorModel? = null

    private val pickFont = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val media = MediaStore.of(this)
        lifecycleScope.launch(Dispatchers.IO) {
            val name = media.importFont(uri)
            launch(Dispatchers.Main) {
                val model = current
                val selected = model?.state?.value?.selected
                if (name == null) {
                    Toast.makeText(this@MainActivity, "Inlay cannot open this file as a font.", Toast.LENGTH_SHORT).show()
                } else if (model != null && selected != null) {
                    model.update(selected) { if (it is io.github.stivengjekaj.inlay.spec.TextLayer) it.copy(font = name) else it }
                }
            }
        }
    }

    private val pickPicture = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@registerForActivityResult
        val media = MediaStore.of(this)
        lifecycleScope.launch(Dispatchers.IO) {
            val id = media.importImage(uri)
            val size = id?.let {
                android.graphics.BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }.also { o -> android.graphics.BitmapFactory.decodeFile(media.imageFile(it).path, o) }
            }
            launch(Dispatchers.Main) {
                if (id == null || size == null || size.outHeight <= 0) {
                    Toast.makeText(this@MainActivity, "Inlay cannot read this picture.", Toast.LENGTH_SHORT).show()
                } else {
                    current?.addImage(id, size.outWidth.toFloat() / size.outHeight)
                }
            }
        }
    }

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
