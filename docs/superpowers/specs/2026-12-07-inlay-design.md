# Inlay: design

Date: 2026-12-07. Status: approved by the owner.
Name: Inlay. Package: `io.github.stivengjekaj.inlay`.

## 1. Intent

Inlay lets a person design Android home screen widgets with control of
each pixel. It is for people who customize their phones to a high degree.

The model is the theme engine of Margin: a live preview, your own fonts,
gradient and picture backgrounds, and designs that you share as a file.
Inlay takes that freedom to the widget itself.

Inlay is open source. People can read, change, and share the code. They
can share their widget designs, and nobody can sell those designs.

## 2. Goals

- G1. Full pixel freedom: free shapes, paths, gradients, blur, masks, any
  font, images, and animated images as still frames.
- G2. What you see in the editor is what you get on the home screen, pixel
  for pixel.
- G3. Live data in a widget through bindings, from built-in sources and
  from plugin apps.
- G4. Share a widget as one file. Import a widget with a preview first.
- G5. Low battery use. A widget must not wake the phone more than its data
  needs.
- G6. Fully open source and fit for F-Droid.

## 3. Non-goals

- N1. Scripting in widgets. Logic comes from a small expression language
  only (section 7). No Lua, no JavaScript.
- N2. Live wallpapers, launchers, and lock screen designs.
- N3. Android versions before 12.
- N4. An online gallery or an account. Sharing is by file or by text.
- N5. iOS or desktop versions.

## 4. Anti-goals

These make the app a failure, even if it operates:

- A1. A widget that drains the battery. Each update path must have a
  reason and a limit.
- A2. A preview that does not agree with the home screen.
- A3. A copy of an existing widget app: its name, its look, or its file
  format.
- A4. A closed dependency, an analytics library, or Google Play Services.
- A5. An editor so complex that a person cannot finish a first widget in
  ten minutes.

## 5. Constraints

- Kotlin. Jetpack Compose for the app screens.
- minSdk 31 (Android 12). Decided by the owner. Exact view positions in a
  widget need `RemoteViews.setViewLayoutMargin`, which Android 12 added.
- License: GPL-3.0 for the code. CC BY-NC 4.0 is the default license of a
  shared widget design. GPL-3.0 for the plugin SDK. Decided by the owner.
- No Google Play Services and no closed library, so F-Droid accepts the
  app.
- No account and no analytics.
- A widget is `RemoteViews`. A bitmap in one widget update has a memory
  limit of about `screenWidth x screenHeight x 4 x 1.5` bytes. The renderer
  must stay under this limit for all widgets of one update.

## 6. Approaches

We compared three approaches. The owner chose A.

**A. Hand-built RemoteViews and one shared Canvas renderer (chosen).**
One renderer draws the widget spec with `android.graphics.Canvas`. The
editor preview uses the same renderer, so the preview and the home screen
agree. Native views sit in a `FrameLayout` above the bitmap, at positions
from the same spec. The cost is minSdk 31.

**B. Glance for the native layer, Canvas for the drawn layer.** Less code
for the widget, and Margin already uses Glance. Glance cannot put a view at
an exact position, so native views do not line up with the drawing. This
breaks G1 and G2.

**C. Render Compose off screen to a bitmap.** One UI toolkit. An off screen
Compose render in a background widget update is heavy and not reliable,
and blur and masks still need Canvas.

## 7. Design

### 7.1 The widget spec

A widget is a document in JSON (`spec.json`) with a `schemaVersion` and
migrations, like the theme spec of Margin.

- A widget has a design size in density independent units and a resize
  rule for each layer: fixed, stretch, or scale.
- A widget holds a tree of layers. Each layer has a position, a size, a
  rotation, an opacity, a blend mode, and a `visible` expression.
- Drawn layer kinds: rectangle, ellipse, path (SVG path data), text, image,
  group, and mask group. Effects: fill (color, linear, radial, or sweep
  gradient, image), stroke, shadow, blur (layer or backdrop of the layers
  below), and color filter.
- Native layer kinds: clock text (`TextClock`), list (collection view), and
  tap area. A native layer has the same position fields as a drawn layer.
- Each property can hold a constant or an expression.

### 7.2 The expression language

- Small and pure. No loops, no I/O, no side effects. Each expression ends.
- Values: number, text, boolean, color, time, list.
- Operators and functions: arithmetic, comparison, `if`, text format, date
  format, color mix and lighten, clamp, and list index.
- References: `{battery.level}`, `{calendar.next.title}`,
  `{plugin.<id>.<field>}`, `{theme.accent}`.
- Pure Kotlin module with unit tests. The parser gives a clear error with a
  position.

### 7.3 The hybrid renderer

- Step 1: evaluate all expressions against the current data.
- Step 2: draw all drawn layers to one bitmap at the exact widget size in
  pixels. Android 12 gives the size for each orientation.
- Step 3: build a `RemoteViews` with a `FrameLayout`: the bitmap first,
  then each native layer at its position with `setViewLayoutMargin`.
- A native layer covers the drawn layers below it only. It cannot sit below
  a drawn layer. The editor shows this rule.
- A list layer draws each row with the same renderer as one small bitmap,
  so rows keep full pixel freedom (my call).
- Backdrop blur sees the layers of the widget only. A widget cannot read
  the wallpaper pixels behind it, so the editor says this (my call).
- The editor preview runs steps 1 and 2 with the same code, and draws the
  native layers as Compose stand-ins at the same positions.

### 7.4 Updates and battery

- A widget updates only when a value that it reads changes. The renderer
  records which sources each widget reads.
- Clock text uses `TextClock`, so a minute clock needs no app wake up.
- A drawn value that depends on time (for example a drawn clock hand)
  updates at most once each minute with an inexact alarm. The editor shows
  a battery note on such a layer.
- Event sources: battery broadcasts, a calendar content observer, media
  sessions, and plugin pushes.
- A periodic WorkManager job (15 minutes) is the fallback.

### 7.5 Built-in data sources

- Time and date (my call: format with the device locale).
- Battery: level, charging state, temperature.
- Calendar: next events, read only.
- Now playing: title, artist, album art, state. This needs notification
  access. The app asks for it only when a widget uses the source.
- Device: storage free, memory, Wi-Fi name, ringer mode.
- Weather (my call): Open-Meteo, which needs no key. It is off by default.
  With the update check (section 7.12), it is one of the two network uses of
  the app.

### 7.6 Plugins

- A plugin is a separate APK. It declares a service with the intent action
  `<appId>.action.DATA_SOURCE` and a metadata file that lists its fields and
  their types.
- The app finds plugins with the package manager. The person turns each
  plugin on in the app before a widget can read it.
- The plugin sends new values through a bound AIDL callback. The app limits
  how often one plugin can cause an update.
- The plugin SDK library is GPL-3.0. Decided by the owner. A plugin that
  links the SDK is GPL-3.0 too, so each plugin built with the SDK is open
  source.
- A small plugin SDK library and one sample plugin ship in the repository.
- The AIDL interface and the metadata format have a written description in
  the repository, so a person can build a plugin without the SDK.

### 7.7 The editor

- Canvas with zoom, pan, snap to grid and to other layers, and guides.
- Layers panel with drag to reorder, group, lock, and hide.
- Properties panel. Each property has a button to change it from a constant
  to an expression, with a picker for data references.
- Live data in the preview, and a "fake data" switch to test states such as
  a low battery.
- Size presets for launcher cells (2x2, 4x2, 4x4, and custom).
- Undo and redo.
- "Place on home screen" with `requestPinAppWidget`.

### 7.8 Themes

- A global palette and a set of fonts. A widget can refer to them as
  `{theme.*}`, so a change of the theme changes all widgets.
- Optional wallpaper colors from Android 12.
- A contrast check of text on its background, like the WCAG check of
  Margin.

### 7.9 Sharing

- One file: a zip with `spec.json`, the images and fonts that it uses, and
  `meta.json` (name, author, license, preview image).
- The license in `meta.json` is CC BY-NC 4.0 by default. The author can
  change it.
- A widget with no images or fonts can also go out as a short text.
- Import shows a preview and the list of data sources and plugins that the
  widget needs.
- A shared file is data only. Limits: file size, image size in pixels,
  number of layers, and depth of the expression tree.

### 7.10 Modules

| Module | Contents |
|---|---|
| `:app` | Activity, navigation, widget provider, settings |
| `:core:update` | The update check, download, and install (only in the `github` flavor) |
| `:core:spec` | Spec data classes, JSON, migrations. Pure Kotlin |
| `:core:expr` | Expression parser and evaluator. Pure Kotlin |
| `:core:render` | Canvas renderer |
| `:core:remote` | RemoteViews builder, update scheduler |
| `:core:sources` | Built-in data sources and the plugin host |
| `:core:theme` | Palette, fonts, contrast math |
| `:feature:editor` | The editor |
| `:feature:gallery` | Your widgets, import, export |
| `:plugin-sdk` | Library for plugin authors |
| `:sample-plugin` | Example plugin |

### 7.11 Tests

- Unit tests for `:core:spec` (round trip, migrations) and `:core:expr`.
- Golden image tests for `:core:render`: one spec gives one known bitmap.
- A device test that places a widget and compares a screenshot of the home
  screen with the editor render.

### 7.12 Auto-updater

Decided by the owner. This section follows Margin's updater.

- Once each day, a WorkManager job asks
  `https://api.github.com/repos/Stiven-Gjekaj/Inlay/releases/latest` for the
  newest release. It skips drafts, pre-releases, and versions that are not
  newer than the installed version.
- It picks the APK for the first processor type of the device, or the
  universal APK. It refuses an address outside
  `https://github.com/Stiven-Gjekaj/Inlay/releases/download/`.
- On an unmetered network it downloads the APK to the cache, checks the size,
  and checks that the signing certificate is the same as the certificate of
  the installed app. Then it shows a notification: "Inlay <version> is
  ready".
- A tap installs the APK with a `PackageInstaller` session and
  `setRequireUserAction(USER_ACTION_NOT_REQUIRED)`. Android asks the person to
  confirm until Inlay is the installer of record.
- Settings: "Check for updates" (on by default), "Download on Wi-Fi only" (on
  by default), and a "Check now" button with the release notes.
- A debug build never checks.
- Build flavors: `github` has the updater. `fdroid` has no updater code, no
  network permission for it, and no `REQUEST_INSTALL_PACKAGES`.

## 8. Left to the builder

- The exact JSON field names.
- The look of the editor, inside the rules of section 7.7.
- The choice of image decoder for animated images.
- The order of the built-in sources after time, battery, and calendar.
