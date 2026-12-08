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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import io.github.stivengjekaj.inlay.editor.EditorModel
import io.github.stivengjekaj.inlay.editor.LayerFactory
import io.github.stivengjekaj.inlay.editor.LocalExtraReferences
import io.github.stivengjekaj.inlay.editor.Reference
import io.github.stivengjekaj.inlay.editor.ui.EditorScreen
import io.github.stivengjekaj.inlay.gallery.AboutSection
import io.github.stivengjekaj.inlay.gallery.GalleryActions
import io.github.stivengjekaj.inlay.gallery.GalleryScreen
import io.github.stivengjekaj.inlay.gallery.PinResultReceiver
import io.github.stivengjekaj.inlay.gallery.SampleCatalog
import io.github.stivengjekaj.inlay.media.MediaStore
import io.github.stivengjekaj.inlay.nowplaying.ArtImageProvider
import io.github.stivengjekaj.inlay.nowplaying.NowPlaying
import io.github.stivengjekaj.inlay.plugins.PluginStore
import io.github.stivengjekaj.inlay.plugins.PluginsScreen
import io.github.stivengjekaj.inlay.render.AssetFontProvider
import io.github.stivengjekaj.inlay.render.FileImageProvider
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.share.Exporter
import io.github.stivengjekaj.inlay.share.ImportScreen
import io.github.stivengjekaj.inlay.share.Importer
import io.github.stivengjekaj.inlay.share.Meta
import io.github.stivengjekaj.inlay.share.PackageReader
import io.github.stivengjekaj.inlay.share.PackageWriter
import io.github.stivengjekaj.inlay.share.ShareException
import io.github.stivengjekaj.inlay.share.ShareSettings
import io.github.stivengjekaj.inlay.share.ShareSettingsSection
import io.github.stivengjekaj.inlay.share.ShareText
import io.github.stivengjekaj.inlay.share.WidgetPackage
import io.github.stivengjekaj.inlay.sources.ThemeSource
import io.github.stivengjekaj.inlay.sources.plugin.PluginRegistry
import io.github.stivengjekaj.inlay.spec.Binder
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import io.github.stivengjekaj.inlay.spec.namespaces
import io.github.stivengjekaj.inlay.theme.ThemeScreen
import io.github.stivengjekaj.inlay.theme.ThemeStore
import io.github.stivengjekaj.inlay.ui.InlayTheme
import io.github.stivengjekaj.inlay.weather.WeatherSchedule
import io.github.stivengjekaj.inlay.weather.WeatherScreen
import io.github.stivengjekaj.inlay.weather.WeatherStore
import io.github.stivengjekaj.inlay.widget.InlayWidgetProvider
import io.github.stivengjekaj.inlay.widget.Sources
import io.github.stivengjekaj.inlay.widget.WidgetStore
import io.github.stivengjekaj.inlay.widget.WidgetUpdater
import io.github.stivengjekaj.inlay.widget.planFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** A shared widget that waits for the person to add it. */
    private var importing by mutableStateOf<WidgetPackage?>(null)

    /** True while the theme screen shows. */
    private var theming by mutableStateOf(false)

    /** True while the plugins screen shows. */
    private var pluginsOpen by mutableStateOf(false)

    /** True while the weather screen shows. */
    private var weatherOpen by mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShared(intent)
    }

    /** A widget file or a share text that another app sent to Inlay. */
    private fun handleShared(intent: Intent?) {
        intent ?: return
        @Suppress("DEPRECATION")
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM)
            else -> null
        }
        val text = if (intent.action == Intent.ACTION_SEND) intent.getStringExtra(Intent.EXTRA_TEXT) else null
        when {
            uri != null -> openPackage(uri)
            text != null -> openText(text)
        }
    }

    private fun openPackage(uri: android.net.Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            val result = runCatching {
                contentResolver.openInputStream(uri)?.use { PackageReader.read(it) }
                    ?: throw ShareException("Inlay cannot open the file.")
            }
            launch(Dispatchers.Main) {
                result.onSuccess {
                    importing = it
                }.onFailure { Toast.makeText(this@MainActivity, it.message ?: "Inlay cannot open the file.", Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun openText(text: String) {
        runCatching { ShareText.decode(text) }
            .onSuccess { importing = WidgetPackage(it, Meta(name = it.name)) }
            .onFailure { Toast.makeText(this, it.message ?: "The text has no Inlay widget.", Toast.LENGTH_LONG).show() }
    }

    private val pickPackage = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { openPackage(it) } }

    private fun shareFile(spec: WidgetSpec, renderer: WidgetRenderer) {
        val settings = ShareSettings(this)
        lifecycleScope.launch(Dispatchers.IO) {
            val scope = Sources.snapshot(this@MainActivity).scope()
            val pkg = Exporter(MediaStore.of(this@MainActivity), renderer).pack(spec, settings.author, settings.license, scope)
            val dir = java.io.File(cacheDir, "share").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val safeName = spec.name.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().ifBlank { "widget" }
            val file = java.io.File(dir, "$safeName.inlay")
            file.outputStream().use { PackageWriter.write(pkg, it) }
            val uri = androidx.core.content.FileProvider.getUriForFile(this@MainActivity, "$packageName.share", file)
            val send = Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            launch(Dispatchers.Main) { startActivity(Intent.createChooser(send, "Share ${spec.name}")) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val renderer = WidgetRenderer(AssetFontProvider(this), ArtImageProvider(FileImageProvider(MediaStore.of(this).imagesDir)))
        val samples = SampleCatalog(assets).all()
        val manager = AppWidgetManager.getInstance(this)
        Updates.onCreate(this)
        val store = WidgetStore.of(this)
        val readValues = { Sources.snapshot(this).scope() }
        if (savedInstanceState == null) handleShared(intent)
        setContent {
            InlayTheme {
                var editing by remember { mutableStateOf<EditorModel?>(null) }
                var mine by remember { mutableStateOf(store.all()) }
                LaunchedEffect(importing) { if (importing == null) mine = store.all() }
                val background = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                val model = editing
                val shared = importing
                if (weatherOpen) {
                    BackHandler { weatherOpen = false }
                    Surface(background, color = MaterialTheme.colorScheme.background) {
                        WeatherScreen(
                            store = remember { WeatherStore.of(this@MainActivity) },
                            onChanged = {
                                val app = applicationContext
                                WeatherSchedule.now(app)
                                lifecycleScope.launch(Dispatchers.Default) { WidgetUpdater.updateAll(app) }
                            },
                            onBack = { weatherOpen = false }
                        )
                    }
                } else if (pluginsOpen) {
                    BackHandler { pluginsOpen = false }
                    Surface(background, color = MaterialTheme.colorScheme.background) {
                        PluginsScreen(
                            plugins = remember { PluginRegistry(this@MainActivity).find() },
                            enabled = remember { PluginStore.of(this@MainActivity).enabled() },
                            onToggle = { ns, on ->
                                PluginStore.of(this@MainActivity).setEnabled(ns, on)
                                val app = applicationContext
                                lifecycleScope.launch(Dispatchers.Default) { WidgetUpdater.updateAll(app) }
                            },
                            onBack = { pluginsOpen = false }
                        )
                    }
                } else if (theming) {
                    BackHandler { theming = false }
                    Surface(background, color = MaterialTheme.colorScheme.background) {
                        ThemeScreen(
                            initial = remember { ThemeStore.of(this@MainActivity).load() },
                            fonts = AssetFontProvider.BUNDLED + MediaStore.of(this@MainActivity).fonts(),
                            wallpaper = remember { ThemeSource.wallpaperColors(this@MainActivity) },
                            warnings = { themeWarnings(it) },
                            onSave = { theme ->
                                ThemeStore.of(this@MainActivity).save(theme)
                                theming = false
                                val app = applicationContext
                                lifecycleScope.launch(Dispatchers.Default) { WidgetUpdater.updateAll(app) }
                                Toast.makeText(this@MainActivity, "The widgets follow the new theme.", Toast.LENGTH_SHORT).show()
                            },
                            onBack = { theming = false }
                        )
                    }
                } else if (shared != null) {
                    val importer = remember(shared) { Importer(MediaStore.of(this@MainActivity), store) }
                    BackHandler { importing = null }
                    Surface(background, color = MaterialTheme.colorScheme.background) {
                        ImportScreen(
                            pkg = shared,
                            preview = remember(shared) { importer.preview(shared) },
                            renderer = renderer,
                            scope = remember(shared) { readValues() },
                            onAdd = {
                                importing = null
                                lifecycleScope.launch(Dispatchers.IO) {
                                    importer.import(shared)
                                    launch(Dispatchers.Main) {
                                        mine = store.all()
                                        Toast.makeText(this@MainActivity, "Added to my widgets", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onCancel = { importing = null }
                        )
                    }
                } else if (model == null) {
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
                            isOnHomeScreen = { store.boundIds(it.id).isNotEmpty() },
                            onShareFile = { shareFile(it, renderer) },
                            shareText = { ShareText.encode(it) },
                            onCopyText = { text ->
                                getSystemService(
                                    android.content.ClipboardManager::class.java
                                ).setPrimaryClip(android.content.ClipData.newPlainText("Inlay widget", text))
                                Toast.makeText(this@MainActivity, "Copied", Toast.LENGTH_SHORT).show()
                            },
                            onImportFile = { pickPackage.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                            onTheme = { theming = true },
                            onPlugins = { pluginsOpen = true },
                            onWeather = { weatherOpen = true },
                            onPaste = {
                                val clip = getSystemService(android.content.ClipboardManager::class.java).primaryClip
                                val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this@MainActivity)?.toString()
                                if (text == null) Toast.makeText(this@MainActivity, "The clipboard is empty.", Toast.LENGTH_SHORT).show() else openText(text)
                            }
                        ),
                        modifier = background,
                        footer = {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                ShareSettingsSection()
                                Updates.SettingsSection()
                                AboutSection()
                            }
                        }
                    )
                } else {
                    val close = {
                        editing = null
                        mine = store.all()
                    }
                    BackHandler(onBack = close)
                    current = model
                    val pluginRefs = remember(model) { pluginReferences() }
                    Surface(background, color = MaterialTheme.colorScheme.background) {
                        CompositionLocalProvider(LocalExtraReferences provides pluginRefs) {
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
    }

    /** The fields of the plugins that the person turned on, for the source picker of the editor. */
    private fun pluginReferences(): List<Reference> {
        val on = PluginStore.of(this).enabled()
        return PluginRegistry(this).find().filter { it.metadata.namespace in on }.flatMap { p ->
            p.metadata.fields.map { f ->
                val example = when (f.type) {
                    io.github.stivengjekaj.inlay.plugin.FieldType.TEXT -> "'text'"
                    io.github.stivengjekaj.inlay.plugin.FieldType.NUMBER -> "1"
                    io.github.stivengjekaj.inlay.plugin.FieldType.BOOLEAN -> "true"
                }
                Reference("plugin.${p.metadata.namespace}.${f.name}", "${p.metadata.label}: ${f.label}", example)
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

    /** The text colors of the theme that are hard to read on its background colors (WCAG AA for normal text). */
    private fun themeWarnings(theme: io.github.stivengjekaj.inlay.sources.Theme): List<String> {
        fun c(name: String) = io.github.stivengjekaj.inlay.spec.ArgbColor(theme.colors.getValue(name))
        return listOf("text" to "background", "text" to "surface", "muted" to "surface", "accent" to "background").mapNotNull { (fg, bg) ->
            val r = io.github.stivengjekaj.inlay.render.contrastRatio(c(fg), c(bg))
            if (r < 4.5) "Low contrast: $fg on $bg is %.1f to 1. Normal text needs 4.5 to 1.".format(r) else null
        }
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
        if (planFor(listOf(spec)).media && !NowPlaying.hasAccess(this)) {
            Toast.makeText(this, "Now playing needs notification access. Inlay reads no notification.", Toast.LENGTH_LONG).show()
            runCatching { startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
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
