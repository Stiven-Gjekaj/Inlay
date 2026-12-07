# M1 First Pixel Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Put a widget from a JSON spec on the home screen with the hybrid renderer: a Canvas bitmap below, native clock text and tap areas on top, at the same positions as in the in-app preview.

**Architecture:** `:core:spec` (pure Kotlin) decodes a `WidgetSpec`. `:core:render` computes a `Placement` (design dp to widget px) and draws the drawn layers to a `Bitmap`. `:core:remote` turns the bitmap and the native layers into `RemoteViews`, one per reported widget size. `:app` holds the widget provider, the store that maps a widget id to a spec, and a gallery of sample widgets that renders previews with the same renderer.

**Tech Stack:** Kotlin 2.4.21, AGP 9.4.1, Gradle 9.8.1, JDK 25 (bytecode 17), compileSdk 37.2, minSdk 31, Jetpack Compose (BOM 2026.12.00), kotlinx.serialization 1.12.0, JUnit 5 (6.1.3), Robolectric 4.18.1, ktlint 1.8.0. The same versions as Margin (`../Margin/gradle/libs.versions.toml`).

**Spec:** `docs/superpowers/specs/2026-12-07-inlay-design.md`

## Global Constraints

- Package and namespace root: `io.github.stivengjekaj.inlay`.
- minSdk 31, targetSdk 37, compileSdk `release(37) { minorApiLevel = 2 }`.
- No Google Play Services, no closed library, no analytics. Each new dependency has an open source license.
- No Hilt in M1 (D2).
- All text in ASD-STE100 Simplified Technical English. No em-dash. No emoji.
- One change in one commit. Code and its tests in the same commit. Documents in their own commit. No version in a subject line.
- A test builds its own state. It does not read a sample widget from `app/src/main/assets/`.
- Commit identity: `Stiven Gjekaj <stivenagostingjekaj@gmail.com>`, already set in the repository. No `Co-Authored-By` line.
- Do not push. Do not tag. The owner does both.

## Review Focus

1. A spec from a newer Inlay (higher `schemaVersion`, unknown layer `type`): the decode fails with a `SpecException` that names the cause, and the widget shows the fallback "Update Inlay" spec. It must not crash. Tests: Task 2 `rejectsNewerSchemaVersion`, `rejectsUnknownLayerType`. Task 8 `brokenSpecGivesFallback`.
2. A widget resized to an extreme size (1x1 cell, or the full screen of a tablet): the total bitmap bytes of one update stay under the RemoteViews limit, and no `TransactionTooLargeException` occurs. Tests: Task 6 `BitmapBudgetTest`.
3. A widget id with no spec, or with a deleted spec file: the widget shows the default sample. Test: Task 8 `missingSpecGivesDefault`.
4. Fractional pixel sizes (a launcher reports 183.4 dp): the native slots and the drawn layers round in the same way, so they differ by at most 1 px. Tests: Task 3 `roundsLikeTheBitmap`, Task 7 `appliedRemoteViewsMatchesRenderer`.
5. Text longer than its frame: the renderer clips it to the frame. Test: Task 5 `longTextClipsToFrame`.

---

### Task 1: Gradle project and CI

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/*`, `gradlew`, `gradlew.bat`
- Create: `core/spec/build.gradle.kts`, `core/render/build.gradle.kts`, `core/remote/build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/io/github/stivengjekaj/inlay/MainActivity.kt`
- Create: `.github/workflows/ci.yml`

**Interfaces:**
- Produces: modules `:core:spec` (kotlin-jvm and serialization), `:core:render` (android-library, namespace `io.github.stivengjekaj.inlay.render`), `:core:remote` (android-library, namespace `io.github.stivengjekaj.inlay.remote`), `:app` (android-application, Compose).

- [ ] **Step 1:** Copy `gradle/wrapper/` and `gradlew*` from `../Margin`. Write `libs.versions.toml` with only the entries that M1 uses, at Margin's versions. Write the root `build.gradle.kts` with the ktlint `subprojects` block and the Java 17 target from Margin. Leave out `checkThemeTokens`. `rootProject.name = "Inlay"`.
- [ ] **Step 2:** `:app` has `minSdk = 31`, `versionCode = 1`, `versionName = "0.1.0"`, and a `MainActivity` that shows an empty Compose `Text("Inlay")`.
- [ ] **Step 3:** Run `./gradlew ktlintCheck assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4:** Commit: `build: set up the Gradle project and the module layout`.
- [ ] **Step 5:** Write `ci.yml` with only the `build` job from `../Margin/.github/workflows/ci.yml`. The run line is `./gradlew ktlintCheck check testDebugUnitTest :core:spec:test assembleDebug`. After Task 10, `assembleDebug` builds both flavors. Commit: `ci: add the build workflow`.

### Task 2: Widget spec and JSON

**Files:**
- Create: `core/spec/src/main/kotlin/io/github/stivengjekaj/inlay/spec/WidgetSpec.kt`, `Layer.kt`, `Fill.kt`, `ArgbColor.kt`, `SpecJson.kt`, `SpecException.kt`
- Test: `core/spec/src/test/kotlin/io/github/stivengjekaj/inlay/spec/SpecJsonTest.kt`, `ArgbColorTest.kt`

**Interfaces:**
- Produces:
  - `data class WidgetSpec(val schemaVersion: Int = 1, val id: String, val name: String, val designWidth: Float, val designHeight: Float, val layers: List<Layer>)`. Sizes are in dp.
  - `data class Frame(val x: Float, val y: Float, val width: Float, val height: Float, val rotation: Float = 0f)`
  - `sealed interface Layer { val id: String; val frame: Frame; val opacity: Float; val visible: Boolean }`. Kinds, with `@SerialName`: `RectLayer` (`"rect"`, `fill: Fill?`, `stroke: Stroke?`, `cornerRadius: Float = 0f`), `EllipseLayer` (`"ellipse"`, `fill`, `stroke`), `TextLayer` (`"text"`, `text: String`, `size: Float`, `color: ArgbColor`, `align: TextAlign = START`, `font: String = "inter"`), `GroupLayer` (`"group"`, `children: List<Layer>`), `ClockLayer` (`"clock"`, `format: String`, `size: Float`, `color: ArgbColor`), `TapLayer` (`"tap"`, `action: TapAction`).
  - `val Layer.isNative: Boolean`: true for `ClockLayer` and `TapLayer`.
  - `sealed interface Fill`: `Solid(color: ArgbColor)` (`"solid"`), `Linear(angle: Float, stops: List<Stop>)` (`"linear"`). `data class Stop(val offset: Float, val color: ArgbColor)`. `data class Stroke(val width: Float, val color: ArgbColor)`.
  - `sealed interface TapAction`: `OpenInlay` (`"open_inlay"`), `OpenApp(packageName: String)` (`"open_app"`).
  - `@JvmInline value class ArgbColor(val argb: Int)`, serialized as `"#AARRGGBB"` or `"#RRGGBB"` (opaque).
  - `object SpecJson { fun decode(text: String): WidgetSpec; fun encode(spec: WidgetSpec): String }`. `const val CURRENT_SCHEMA = 1`.
  - `class SpecException(message: String, cause: Throwable? = null) : Exception`

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun parsesArgb() = assertEquals(0xFF3A5BA0.toInt(), ArgbColor.parse("#FF3A5BA0").argb)
@Test fun sixDigitsIsOpaque() = assertEquals(0xFF3A5BA0.toInt(), ArgbColor.parse("#3A5BA0").argb)
@Test fun rejectsBadColor() { assertThrows<SpecException> { ArgbColor.parse("#XYZ") } }

@Test fun roundTripKeepsAllLayerKinds() // a spec with one layer of each of the six kinds and both fills: encode(decode(encode(s))) == encode(s), and decode(encode(s)) == s
@Test fun rejectsNewerSchemaVersion() // schemaVersion = 2: SpecException, message contains "schemaVersion 2"
@Test fun rejectsUnknownLayerType() // a layer with "type": "hologram": SpecException, message contains "hologram"
@Test fun rejectsMalformedJson() // "{": SpecException, not SerializationException
```

- [ ] **Step 2:** Run `./gradlew :core:spec:test`. Expected: FAIL, the types do not exist.
- [ ] **Step 3:** Implement the types and `SpecJson` with one `Json { classDiscriminator = "type"; ignoreUnknownKeys = true; encodeDefaults = false }`. `decode` reads `schemaVersion` from the `JsonObject` first and throws before it decodes when the version is higher than `CURRENT_SCHEMA`. It wraps each `SerializationException` and `IllegalArgumentException` in a `SpecException`.
- [ ] **Step 4:** Run `./gradlew :core:spec:test`. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: add the widget spec and its JSON format`.

### Task 3: Placement

**Files:**
- Create: `core/render/src/main/kotlin/io/github/stivengjekaj/inlay/render/Placement.kt`
- Test: `core/render/src/test/kotlin/io/github/stivengjekaj/inlay/render/PlacementTest.kt`

**Interfaces:**
- Consumes: `WidgetSpec`, `Frame` (Task 2).
- Produces: `data class Placement(val widthPx: Int, val heightPx: Int, val scale: Float, val offsetX: Float, val offsetY: Float) { fun toPx(frame: Frame): PxRect }`. `data class PxRect(val left: Int, val top: Int, val width: Int, val height: Int)`. `fun placementFor(spec: WidgetSpec, widthPx: Int, heightPx: Int): Placement`.

M1 scales the design uniformly to fit the widget and centers it (D3). `scale` is px per design dp. `toPx` rounds the left and top edges with `roundToInt()`, and the width and height as `round(right) - round(left)`, so that two layers that touch in dp also touch in px.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun scalesUniformlyAndCenters() // design 200x100 into 1000x400 px: scale 4.0, offsetX 100.0, offsetY 0.0
@Test fun frameToPx() // that placement, Frame(10, 10, 50, 25): PxRect(140, 40, 200, 100)
@Test fun roundsLikeTheBitmap() // scale 2.5, Frame(0.3, 0, 10.1, 1) and Frame(10.4, 0, 5, 1): the right edge of the first equals the left edge of the second
@Test fun tinyWidgetHasPositiveScale() // design 200x100 into 1x1 px: scale > 0, and no PxRect width is negative
```

- [ ] **Step 2:** Run `./gradlew :core:render:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement `placementFor` and `toPx`.
- [ ] **Step 4:** Run the same command. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: map design units to widget pixels`.

### Task 4: Canvas renderer for shapes

**Files:**
- Create: `core/render/src/main/kotlin/io/github/stivengjekaj/inlay/render/WidgetRenderer.kt`, `Paints.kt`
- Create: `core/render/src/test/kotlin/io/github/stivengjekaj/inlay/render/Golden.kt`
- Test: `core/render/src/test/kotlin/io/github/stivengjekaj/inlay/render/ShapeRenderTest.kt`, goldens in `core/render/src/test/resources/golden/`

**Interfaces:**
- Consumes: `Placement`, `placementFor` (Task 3). The spec types (Task 2).
- Produces: `class WidgetRenderer(private val fonts: FontProvider)`, with `fun render(spec: WidgetSpec, widthPx: Int, heightPx: Int): Bitmap` and `fun draw(canvas: Canvas, spec: WidgetSpec, placement: Placement)`. `fun interface FontProvider { fun typeface(name: String): Typeface }`. Task 5 supplies the real provider. Here tests pass `{ Typeface.DEFAULT }`.

`draw` walks the layers in order and skips layers where `isNative` or `!visible` is true. Each layer runs in `canvas.withSave`: translate to the frame, rotate about its center, and use `saveLayerAlpha` when `opacity < 1`. A group applies its frame and draws its children with frames relative to the group. `Linear` maps `angle` (degrees, 0 is left to right, clockwise) to a `LinearGradient` across the frame bounds. `render` makes an `ARGB_8888` bitmap. When the width or height is 0 or less, `render` makes a 1x1 bitmap.

`Golden.assertMatches(bitmap: Bitmap, name: String)` compares with `golden/<name>.png`. It passes when at most 0.5 percent of the pixels differ by more than 2 in any channel. When the file is missing and the system property `inlay.recordGoldens` is `true`, it writes the file to `core/render/src/test/resources/golden/` and fails with "recorded <name>". When the file is missing without the property, it fails. Tests use `@RunWith(RobolectricTestRunner::class)` and `@GraphicsMode(GraphicsMode.Mode.NATIVE)`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun roundedRectWithStroke()      // 100x100 dp design at 200x200 px: golden "rounded_rect_stroke"
@Test fun ellipseWithLinearGradient()  // angle 45, two stops: golden "ellipse_linear_45"
@Test fun rotatedGroupWithOpacity()    // group rotated 30 deg, opacity 0.5, two child rects: golden "group_rotated_half"
@Test fun nativeLayersDrawNothing()    // a spec with only a ClockLayer and a TapLayer: every pixel is 0x00000000
@Test fun hiddenLayerDrawsNothing()    // visible = false: every pixel is 0x00000000
@Test fun zeroSizeGivesOnePixel()      // render(spec, 0, 0): a 1x1 bitmap, no exception
```

- [ ] **Step 2:** Run `./gradlew :core:render:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement the renderer and `Golden`.
- [ ] **Step 4:** Run `./gradlew :core:render:testDebugUnitTest -Dinlay.recordGoldens=true`, then open each new PNG and check by eye that it shows what the test describes. Then run again without the property. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: draw shapes, gradients, and groups with the Canvas renderer`.

### Task 5: Text and the bundled font

**Files:**
- Create: `core/render/src/main/assets/fonts/Inter.ttf`, `core/render/src/main/assets/licenses/Inter-OFL.txt`
- Create: `core/render/src/main/kotlin/io/github/stivengjekaj/inlay/render/AssetFontProvider.kt`
- Modify: `WidgetRenderer.kt` (the text branch)
- Test: `core/render/src/test/kotlin/io/github/stivengjekaj/inlay/render/TextRenderTest.kt`

**Interfaces:**
- Produces: `class AssetFontProvider(context: Context) : FontProvider`. It maps `"inter"` to `fonts/Inter.ttf`, caches each `Typeface`, and returns the Inter typeface for an unknown name.

Get Inter from its official release (SIL OFL 1.1). Check the license text in the download before you commit it. A text layer draws with a `StaticLayout` at the frame width, with `size` in dp times `placement.scale`, and clips to the frame.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun textStartAligned()     // "Inlay 12:30", size 24: golden "text_start"
@Test fun textCenterAligned()    // the same text, align CENTER: golden "text_center"
@Test fun longTextClipsToFrame() // 400 characters in a 100x20 dp frame: no pixel outside the frame rect is non-transparent
```

- [ ] **Step 2:** Run. Expected: FAIL.
- [ ] **Step 3:** Implement. The tests use `AssetFontProvider(ApplicationProvider.getApplicationContext())`.
- [ ] **Step 4:** Record the goldens, check them by eye, and run again. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: draw text layers with the bundled Inter font`.

### Task 6: Native slots and the bitmap budget

**Files:**
- Create: `core/remote/src/main/kotlin/io/github/stivengjekaj/inlay/remote/NativeSlots.kt`, `BitmapBudget.kt`
- Test: `core/remote/src/test/kotlin/io/github/stivengjekaj/inlay/remote/NativeSlotsTest.kt`, `BitmapBudgetTest.kt`

**Interfaces:**
- Consumes: `Placement.toPx` (Task 3). `Layer.isNative` (Task 2).
- Produces:
  - `data class NativeSlot(val layer: Layer, val rect: PxRect)`. `fun nativeSlots(spec: WidgetSpec, placement: Placement): List<NativeSlot>`. It keeps the layer order. M1 accepts native layers at the top level only, and ignores a native layer inside a group (D4).
  - `data class BitmapSize(val widthPx: Int, val heightPx: Int)`. `object BitmapBudget { fun limitBytes(screenWidthPx: Int, screenHeightPx: Int): Long; fun fit(sizes: List<BitmapSize>, limitBytes: Long): List<BitmapSize> }`.

`limitBytes` is `screenWidthPx * screenHeightPx * 4 * 1.5`, the RemoteViews limit (design section 5). `fit` keeps sizes from largest to smallest while the sum of `w * h * 4` stays at or under the limit. When the largest size alone is over the limit, `fit` returns that one size scaled down by the same factor on both axes, until it fits.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun slotsUsePlacementPixels() // a TapLayer at Frame(10,10,50,25) with the placement of Task 3: rect PxRect(140, 40, 200, 100)
@Test fun drawnLayersHaveNoSlot()
@Test fun twoSizesThatFitAreKept()  // limit for 1080x2400: fit keeps both 1000x400 and 400x1000
@Test fun overflowDropsSmallest()   // three sizes whose sum is over the limit: fit keeps the two largest
@Test fun giantSizeIsScaledDown()   // one size of 4000x4000 at a 1080x2400 limit: one size, w*h*4 <= limit, aspect ratio within 1 percent
```

- [ ] **Step 2:** Run `./gradlew :core:remote:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: place native layers and keep widget bitmaps under the limit`.

### Task 7: RemoteViews builder

**Files:**
- Create: `core/remote/src/main/res/layout/inlay_widget_root.xml` (a `FrameLayout` `@id/inlay_root` with an `ImageView` `@id/inlay_canvas`, `scaleType="fitXY"`, match parent), `inlay_native_clock.xml` (a `TextClock` `@id/inlay_clock`), `inlay_native_tap.xml` (a `FrameLayout` `@id/inlay_tap`)
- Create: `core/remote/src/main/kotlin/io/github/stivengjekaj/inlay/remote/RemoteBuilder.kt`
- Test: `core/remote/src/androidTest/kotlin/io/github/stivengjekaj/inlay/remote/RemoteBuilderTest.kt`

**Interfaces:**
- Consumes: `WidgetRenderer` (Tasks 4 and 5), `nativeSlots`, `BitmapBudget` (Task 6).
- Produces: `class RemoteBuilder(private val context: Context, private val renderer: WidgetRenderer, private val tapIntent: (TapAction) -> PendingIntent)`, with `fun build(spec: WidgetSpec, sizesDp: List<SizeF>): RemoteViews` and `fun buildOne(spec: WidgetSpec, size: BitmapSize): RemoteViews`.

`build` turns each `SizeF` into px with the display density and rounds it with `roundToInt()`. It passes the sizes through `BitmapBudget.fit`, and returns `RemoteViews(Map<SizeF, RemoteViews>)` for two or more sizes, or the single `RemoteViews` for one. `buildOne` sets the bitmap on `inlay_canvas`. Then, for each slot, it inflates the native layout as a child `RemoteViews`. It sets `setViewLayoutWidth`, `setViewLayoutHeight`, and `setViewLayoutMargin` (left and top, `TypedValue.COMPLEX_UNIT_PX`) from the slot rect, and calls `addView(R.id.inlay_root, child)`. A clock sets `setCharSequence(id, "setFormat12Hour", format)` and `"setFormat24Hour"`, `setTextViewTextSize` in px (size times scale), and `setTextColor`. A tap sets `setOnClickPendingIntent` from `tapIntent`.

- [ ] **Step 1: Write the failing instrumented tests**

```kotlin
@Test fun appliedRemoteViewsMatchesRenderer() // spec: a rect, a text, and a TapLayer. buildOne at 600x300 px, apply into a 600x300 FrameLayout, draw the view to a bitmap: matches renderer.render(spec, 600, 300) within the Golden tolerance
@Test fun clockSitsAtItsSlot()               // a ClockLayer at Frame(10,10,50,25), 1000x400 px: the TextClock has left 140, top 40, width 200, height 100
@Test fun tapHasClickIntent()               // the tap child view hasOnClickListeners()
```

- [ ] **Step 2:** Run `./gradlew :core:remote:connectedDebugAndroidTest` on an API 31+ emulator. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run the same command. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: build widget RemoteViews from the bitmap and the native layers`.

### Task 8: Widget provider and store

**Files:**
- Create: `app/src/main/kotlin/io/github/stivengjekaj/inlay/widget/InlayWidgetProvider.kt`, `WidgetStore.kt`, `WidgetUpdater.kt`, `FallbackSpecs.kt`, `TapIntents.kt`
- Create: `app/src/main/res/xml/inlay_widget_info.xml` (`minWidth` 110dp, `minHeight` 40dp, `resizeMode` horizontal and vertical, `targetCellWidth` 4, `targetCellHeight` 2, `widgetFeatures="configuration_optional"`)
- Modify: `app/src/main/AndroidManifest.xml` (the receiver)
- Test: `app/src/test/kotlin/io/github/stivengjekaj/inlay/widget/WidgetStoreTest.kt`

**Interfaces:**
- Consumes: `SpecJson` (Task 2), `RemoteBuilder` (Task 7).
- Produces:
  - `class WidgetStore(private val dir: File, private val prefs: SharedPreferences)`, with `fun save(spec: WidgetSpec)`, `fun bind(appWidgetId: Int, specId: String)`, `fun unbind(appWidgetId: Int)`, and `fun specFor(appWidgetId: Int): WidgetSpec`. It stores specs as `<dir>/<id>.json`.
  - `object FallbackSpecs { val default: WidgetSpec; val update: WidgetSpec }`. Kotlin code builds these. They do not come from assets. `default` shows "Inlay" and a tap that opens Inlay. `update` shows "Update Inlay to show this widget".
  - `object WidgetUpdater { fun update(context: Context, appWidgetIds: IntArray) }`. It reads `OPTION_APPWIDGET_SIZES` from `getAppWidgetOptions`, and falls back to the min and max width and height options when the list is empty.

`specFor` returns `FallbackSpecs.default` when no binding exists or the file is missing. It returns `FallbackSpecs.update` when the file throws `SpecException`. The provider calls `WidgetUpdater` from `onUpdate` and `onAppWidgetOptionsChanged`, and calls `unbind` from `onDeleted`.

- [ ] **Step 1: Write the failing tests** (Robolectric, with a temporary folder and in-memory prefs)

```kotlin
@Test fun boundSpecIsReturned()
@Test fun missingSpecGivesDefault()   // bind to "gone" with no file: FallbackSpecs.default
@Test fun brokenSpecGivesFallback()   // the file holds schemaVersion 99: FallbackSpecs.update
@Test fun unbindForgetsTheWidget()
```

- [ ] **Step 2:** Run `./gradlew :app:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: add the widget provider and the store of widget specs`.

### Task 9: Sample gallery and pinning

**Files:**
- Create: `app/src/main/assets/samples/clock_card.json`, `gradient_battery_pill.json`, `ring_and_label.json`
- Create: `app/src/main/kotlin/io/github/stivengjekaj/inlay/gallery/GalleryScreen.kt`, `SampleCatalog.kt`, `PinResultReceiver.kt`
- Modify: `MainActivity.kt`, `AndroidManifest.xml`

**Interfaces:**
- Consumes: `WidgetRenderer`, `AssetFontProvider` (Tasks 4 and 5). `WidgetStore`, `WidgetUpdater` (Task 8).
- Produces: `class SampleCatalog(assets: AssetManager) { fun all(): List<WidgetSpec> }`.

The gallery lists each sample with a preview: `renderer.render(spec, w, h).asImageBitmap()` at the size of the card. "Place on home screen" saves the spec to the store and calls `AppWidgetManager.requestPinAppWidget` with a broadcast `PendingIntent` to `PinResultReceiver`, and the extra `specId`. The receiver reads `EXTRA_APPWIDGET_ID`, calls `bind`, and calls `WidgetUpdater.update`. Each sample uses at least one native layer. The battery pill shows a fixed level in M1, because sources come in M2.

- [ ] **Step 1:** Write a Robolectric test `sampleCatalogDecodesEverySample` in `app/src/test/.../gallery/SampleCatalogTest.kt`. It decodes each file in `samples/` without an exception and checks that each sample has a unique `id`. This test checks the code path and not a chosen value, so it may read the assets.
- [ ] **Step 2:** Run. Expected: FAIL. Then implement, and run again. Expected: PASS.
- [ ] **Step 3:** On an API 36 emulator, run `./gradlew :app:installDebug`. Open Inlay, place each sample, and take a screenshot of the home screen with `adb exec-out screencap -p`. Compare each widget with its gallery preview by eye. Resize one widget to 2x1 and to 5x4, and check that it redraws.
- [ ] **Step 4:** Commit: `feat: add the sample gallery and place a widget on the home screen`.
- [ ] **Step 5:** Record what you measured on the emulator in `PROGRESS.md` under M1, with D1 to D4. Commit: `docs: record milestone 1 in PROGRESS.md`.

### Task 10: Auto-updater

**Files:**
- Create: module `:core:update` (android-library, namespace `io.github.stivengjekaj.inlay.update`), with `UpdateMath.kt`, `UpdateRepository.kt`, `UpdateWorker.kt`, `ApkInstaller.kt`, `UpdateSettings.kt`, and `src/main/AndroidManifest.xml` (`INTERNET`, `REQUEST_INSTALL_PACKAGES`, `POST_NOTIFICATIONS`, a `FileProvider` with authority `${applicationId}.updates`, and the install result receiver)
- Create: `app/src/main/kotlin/io/github/stivengjekaj/inlay/settings/UpdateSection.kt`, `app/src/github/kotlin/.../UpdateEntry.kt`, `app/src/fdroid/kotlin/.../UpdateEntry.kt`
- Modify: `app/build.gradle.kts` (the flavor dimension `store` with flavors `github` and `fdroid`. Only `githubImplementation(project(":core:update"))`)
- Test: `core/update/src/test/kotlin/io/github/stivengjekaj/inlay/update/UpdateMathTest.kt`

**Interfaces:**
- Produces:
  - `const val UPDATE_REPOSITORY = "Stiven-Gjekaj/Inlay"`. `const val UPDATE_DOWNLOAD_PREFIX = "https://github.com/$UPDATE_REPOSITORY/releases/download/"`.
  - `object UpdateMath` with the same functions and rules as `../Margin/core/data/src/main/kotlin/io/github/stivengjekaj/margin/core/data/update/UpdateMath.kt`: `parseRelease`, `parseVersion`, `isNewer`, `pickAsset`, `availableUpdate`, and `checkIsDue`. Also the types `Release`, `ReleaseAsset`, and `AvailableUpdate`.
  - `class UpdateRepository(context: Context, settings: UpdateSettings)` with `state: StateFlow<UpdateState>`, `suspend fun check(): AvailableUpdate?`, and `suspend fun download(update: AvailableUpdate): File?`. These follow Margin's `UpdateRepository` without Hilt. `download` also compares the signing certificates of the APK (`getPackageArchiveInfo` with `GET_SIGNING_CERTIFICATES`) with those of the installed app, and deletes the file and fails with `Reason.SIGNATURE` when they differ.
  - `class UpdateWorker : CoroutineWorker`. It runs once each day with a network constraint, and is unmetered when "Download on Wi-Fi only" is on. It checks, downloads, and posts the notification "Inlay <version> is ready".
  - `object ApkInstaller { fun install(context: Context, apk: File) }`. It uses a `PackageInstaller` session with `setRequireUserAction(SessionParams.USER_ACTION_NOT_REQUIRED)`. When the status is `STATUS_PENDING_USER_ACTION`, the receiver starts the confirmation intent.
  - `interface UpdateEntry { fun schedule(context: Context); val hasUpdater: Boolean }`. The `github` source set implements it with the worker. The `fdroid` source set does nothing and sets `hasUpdater = false`.
  - `class UpdateSettings(prefs: SharedPreferences)` with `checkEnabled` (default true), `wifiOnly` (default true), and `lastCheck`.

- [ ] **Step 1: Write the failing tests.** Port each test of `../Margin/core/data/src/test/kotlin/io/github/stivengjekaj/margin/core/data/update/UpdateMathTest.kt` with the Inlay repository, and add:

```kotlin
@Test fun refusesAssetFromOtherRepository() // an asset URL under https://github.com/someone/Inlay/releases/download/: pickAsset returns null
@Test fun refusesAssetWithLookalikePrefix() // "https://github.com/Stiven-Gjekaj/Inlay/releases/download.evil.com/x.apk": null
@Test fun clockBackwardsMakesCheckDue()     // checkIsDue(lastCheck = 2000, now = 1000) == true
```

- [ ] **Step 2:** Run `./gradlew :core:update:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement `UpdateMath`. Run again. Expected: PASS. Commit: `feat: add the rules of the update check`.
- [ ] **Step 4:** Implement `UpdateRepository`, `ApkInstaller`, and `UpdateWorker`. Run `./gradlew :core:update:assembleDebug`. Expected: BUILD SUCCESSFUL. Commit: `feat: download an update, check its signature, and install it`.
- [ ] **Step 5:** Add the flavors, `UpdateEntry`, and the settings section (switches, "Check now", the notes of the release). Run `./gradlew assembleGithubDebug assembleFdroidDebug`, then check that the fdroid APK has no `REQUEST_INSTALL_PACKAGES`: `aapt2 dump permissions app/build/outputs/apk/fdroid/debug/*.apk`. Expected: the permission is absent from the fdroid APK and present in the github APK. Commit: `feat: add the github and fdroid flavors and the update settings`.

### Task 11: Release 0.1.0

**Files:**
- Modify: `app/build.gradle.kts` (signing from `keystore.properties` or the `INLAY_*` environment variables, R8, ABI splits), `.github/workflows/ci.yml` (the `release` job), `CHANGELOG.md`
- Create: `docs/INSTALL.md`

- [ ] **Step 1:** Copy the signing block, the release build type, and the ABI splits from `../Margin/app/build.gradle.kts`, with `MARGIN_` changed to `INLAY_`. Run `./gradlew :app:assembleRelease`. Expected: the debug key signs the APKs when no release key exists. Commit: `build: sign release builds and split the APKs by processor`.
- [ ] **Step 2:** Copy the `release` job from `../Margin/.github/workflows/ci.yml`, with the `INLAY_*` secrets. Commit: `ci: build signed APKs and make a release for each tag`.
- [ ] **Step 3:** Write `docs/INSTALL.md` from `../Margin/docs/INSTALL.md`, for Inlay and Android 12+. Commit: `docs: add the install guide`.
- [ ] **Step 4:** Add `## 0.1.0 (<date>)` to `CHANGELOG.md` with the M1 contents. Commit: `docs: add the changelog section for the next release`.
- [ ] **Step 5:** Stop. Tell the owner that a release key must exist as the four `INLAY_*` secrets, and that the owner pushes and tags `v0.1.0` (see `docs/releasing.md`).

## Decisions made in this plan

- D1. Versions match Margin, so both apps build with the same toolchain.
- D2. No Hilt in M1. The graph is four classes. Add it when M2 brings sources and workers.
- D3. M1 scales the design uniformly and centers it. Per-layer resize rules (fixed, stretch, scale) come with the editor in M3.
- D5. The auto-updater comes in M1, so that the 0.1.0 release can update itself to 0.2.0.
- D4. M1 accepts native layers at the top level only. The design rule "a native layer sits above all drawn layers" holds then with no extra check.
