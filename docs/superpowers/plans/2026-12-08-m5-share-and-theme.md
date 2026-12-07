# M5 Share and Theme Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Share a widget as one file or a short text, import one with a preview first, and give all widgets a global palette, wallpaper colors, and a contrast check.

**Architecture:** A new module `:core:share` (Android library) reads and writes the widget file (a zip) and the share text, and checks every limit before anything touches the storage. `:app` imports a package: it copies the pictures and fonts through `MediaStore`, maps their ids in the spec, and gives the widget a new id. Themes are a data source with the namespace `theme`, so the existing bindings use them with no new mechanism.

**Tech Stack:** as M4. `java.util.zip`. `WallpaperManager.getWallpaperColors`. `FileProvider` for the share sheet.

**Spec:** `docs/superpowers/specs/2026-12-07-inlay-design.md` (sections 7.8, 7.9)

## Global Constraints

- All earlier constraints hold.
- A shared file is data only. Limits (design 7.9): at most 20 MB in all after unzip, 64 entries, 8 MB for one picture or font, 200 layers in all, groups at most 8 levels deep. Each expression keeps its parser limits.
- No entry name may leave the package (no `..`, no absolute path). The reader refuses the whole file on the first fault.
- The license in `meta.json` is `CC BY-NC 4.0` by default. The person can change it before a share.
- An import never overwrites a widget of the person: the imported widget gets a new id.

## Review Focus

1. A zip with an entry such as `../../shared_prefs/x.xml`: the reader refuses the file, and writes nothing. Test: Task 1 `zipSlipIsRefused`.
2. A zip bomb (a small file that unzips to more than 20 MB): the reader stops at the limit while it reads. Test: Task 1 `unzippedSizeIsLimited`.
3. A share text with garbage, or one from a newer version: a clear error, no crash. Tests: Task 2 `garbageIsRefused`, `newerSchemaIsRefused`.
4. A theme color that is not a color (a person types "blue"): the theme keeps the old color. Test: Task 5 `badThemeColorIsRefused`.
5. A widget that reads `theme.wallpaper.primary` on a device that gives no wallpaper colors: the value is `none`, and the binding keeps its constant. Test: Task 5 `noWallpaperColorsGiveNone`.

---

### Task 1: The widget file

**Files:** module `:core:share` (namespace `io.github.stivengjekaj.inlay.share`): `Meta.kt` (`@Serializable data class Meta(val name: String, val author: String = "", val license: String = "CC BY-NC 4.0", val created: String = "", val app: String = "Inlay")`), `WidgetPackage.kt`, `ShareException.kt`. Test: `WidgetPackageTest.kt` (Robolectric).

**Interfaces:**
- `data class WidgetPackage(val spec: WidgetSpec, val meta: Meta, val images: Map<String, ByteArray>, val fonts: Map<String, ByteArray>, val preview: ByteArray?)`. Image keys are asset ids. Font keys are user font names (`user:<file>`).
- `object PackageWriter { fun write(pkg: WidgetPackage, out: OutputStream) }`: entries `spec.json`, `meta.json`, `preview.png`, `images/<id>.webp`, `fonts/<file>`.
- `object PackageReader { fun read(input: InputStream, limits: Limits = Limits()): WidgetPackage }`. `data class Limits(val totalBytes: Long = 20 MB, val entries: Int = 64, val fileBytes: Long = 8 MB, val layers: Int = 200, val depth: Int = 8)`. Faults throw `ShareException(message)`.

- [ ] Write the failing tests: `roundTripKeepsEverything`, `zipSlipIsRefused`, `unzippedSizeIsLimited` (one entry of 21 MB of zeros), `tooManyEntriesIsRefused`, `missingSpecIsRefused`, `tooManyLayersIsRefused`, `tooDeepIsRefused`, `newerSchemaIsRefused`, `unknownEntriesAreIgnored`.
- [ ] Run `./gradlew :core:share:testDebugUnitTest`. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: read and write the widget file with limits`.

### Task 2: The share text

**Files:** `core/share/.../ShareText.kt`. Test: `ShareTextTest.kt`.

**Interfaces:** `object ShareText { const val PREFIX = "inlay1:"; fun encode(spec: WidgetSpec): String?; fun decode(text: String): WidgetSpec }`. `encode` gives null when the spec names a picture or an imported font. The text is the prefix plus base64url (no padding) of the deflated spec JSON. `decode` trims white space, accepts the text inside other text (the first `inlay1:` token), and refuses more than 64 KB of text or 1 MB after inflate.

- [ ] Write the failing tests: `roundTrip`, `specWithPictureHasNoText`, `textInsideAMessage`, `garbageIsRefused`, `newerSchemaIsRefused`, `hugeTextIsRefused`.
- [ ] Run. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: share a widget as a short text`.

### Task 3: Import and export in the app

**Files:** `app/.../share/Importer.kt`, `app/.../share/Exporter.kt`, `app/src/main/res/xml/file_paths.xml`, the `FileProvider` in the manifest (authority `${applicationId}.share`), `MediaStore.importImageBytes(bytes)`, `MediaStore.importFontBytes(bytes)`. Tests: `ImporterTest.kt`, `ExporterTest.kt` (Robolectric).

**Interfaces:**
- `class Exporter(private val media: MediaStore, private val renderer: WidgetRenderer) { fun pack(spec: WidgetSpec, author: String, license: String): WidgetPackage }`: it collects the pictures and fonts that the spec names, and renders a 600 px preview.
- `class Importer(private val media: MediaStore, private val store: WidgetStore) { fun preview(pkg: WidgetPackage): ImportPreview; fun import(pkg: WidgetPackage): WidgetSpec }`. `data class ImportPreview(val name: String, val author: String, val license: String, val sources: Set<String>, val pictures: Int, val fonts: Int)`. `import` stores the assets, maps each old asset id and font name to the new one in all layers (groups too), gives a new id `w<time in base 36>`, and saves.

- [ ] Write the failing tests: `exportCollectsAssets`, `importMapsAssetIds`, `importGivesNewId`, `importKeepsTheOriginal` (a widget with the same id stays as it was), `previewListsSources`.
- [ ] Run. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: export and import widget files in the app`.

### Task 4: Share and import screens

**Files:** `GalleryScreen.kt` ("Share" on each of my widgets: "Share as a file", "Copy as text" when the widget has no assets; "Import" and "Paste" next to "New widget"), `app/.../share/ImportScreen.kt` (the preview render, name, author, license, the sources that it reads, the counts of pictures and fonts, and "Add to my widgets"), `MainActivity.kt` (the intent filters for `ACTION_SEND` with a stream and `ACTION_VIEW` of `.inlay` files, `OpenDocument`, clipboard), settings field "Your name for shared widgets".

- [ ] Build. On the emulator: share the Showcase copy as a file to the app itself through `adb shell am start -a android.intent.action.VIEW`, check the preview, and add it. Copy a widget as text, paste it, and add it.
- [ ] Commit: `feat: add the share and import screens`.

### Task 5: Themes

**Files:** `core/sources/.../ThemeSource.kt`, `app/.../theme/ThemeStore.kt`, `app/.../theme/ThemeScreen.kt`, `References.kt` (theme names), `Binder.kt` (`font` becomes bindable for text layers), `UpdatePlan` (`theme` namespace: update all widgets when the theme changes). Tests: `ThemeSourceTest.kt`, `BinderTest.fontBinding`, `ThemeStoreTest.kt`.

**Interfaces:**
- `data class Theme(val colors: Map<String, ArgbColor>, val headingFont: String = "inter", val bodyFont: String = "inter", val useWallpaper: Boolean = false)`. Color names: `background`, `surface`, `text`, `muted`, `accent`, `accent2`. `Theme.DEFAULT` uses the logo colors.
- `class ThemeSource(private val theme: () -> Theme, private val wallpaper: () -> List<ArgbColor>?)`: `theme.<name>` (a color text), `theme.headingFont`, `theme.bodyFont`, `theme.wallpaper.primary`, `.secondary`, `.tertiary` (none without wallpaper colors). With `useWallpaper`, `theme.accent` and `theme.accent2` take the wallpaper primary and secondary.
- `class ThemeStore(prefs) { fun load(): Theme; fun save(theme: Theme); fun setColor(name: String, text: String): Boolean }`.

- [ ] Write the failing tests: `themeColorsAreText`, `wallpaperReplacesAccents`, `noWallpaperColorsGiveNone`, `fontBinding`, `badThemeColorIsRefused`, `themeRoundTrips`.
- [ ] Run. Expected: FAIL. Implement, with a theme screen (six color fields, two font pickers, the wallpaper switch) reachable from the gallery. A save updates all widgets. Run. Expected: PASS.
- [ ] Commit: `feat: add a global theme with wallpaper colors`.

### Task 6: Contrast check

**Files:** `core/render/.../Contrast.kt` (`fun contrastRatio(a: ArgbColor, b: ArgbColor): Double` with the WCAG 2 formula; `fun minimumRatio(textSize: Float): Double` gives 3.0 at 24 or more, else 4.5), `feature/editor/.../ContrastCheck.kt` (`fun backgroundUnder(spec, textLayer): ArgbColor?`: the top solid fill below the center of the text), and a warning line under the color field of a text layer and in the theme screen. Tests: `ContrastTest` (`blackOnWhiteIs21`, `sameColorIs1`, `amberOnInk`), `ContrastCheckTest.findsCardUnderText`.

- [ ] Write the failing tests. Run. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: warn about low contrast of text`.
- [ ] Record M5 in `PROGRESS.md`. Commit: `docs: record milestone 5 in PROGRESS.md`.

### Task 7: Release 0.5.0

- [ ] `versionCode = 5`, `versionName = "0.5.0"`. Commit: `chore: raise the version for the next release`.
- [ ] Add `## 0.5.0 (<date>)` to `CHANGELOG.md`. Add "Share a widget" and "Themes" to `SUPPORT.md`. Describe the widget file in `docs/widget-file.md`. Commit each document on its own.
- [ ] Stop for the push and the tag of the owner.
