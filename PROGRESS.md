<div align="center">
  <a href="README.md"><img src="docs/assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Progress

This file records the build of Inlay, milestone by milestone, and each
engineering decision as D1, D2, and so on. The choices of the owner are in
[docs/decisions.md](docs/decisions.md). Add a new entry. Do not remove an old
one. Mark it as replaced.

Each milestone ends with a release. Each milestone has its own plan in
`docs/superpowers/plans/`, written when the milestone starts.

## Milestones

| Milestone | Release | Contents |
|---|---|---|
| M1. First pixel | 0.1.0 | Gradle project and CI, the widget spec, the Canvas renderer, the hybrid RemoteViews builder, sample widgets that you place on the home screen, the auto-updater |
| M2. Live data | 0.2.0 | The expression language, the time, battery, and calendar sources, the update scheduler |
| M3. Editor | 0.3.0 | Canvas, layers panel, properties panel, expressions in properties, undo, size presets, resize rules |
| M4. Full drawing | 0.4.0 | Paths, masks, blur, shadows, radial and sweep gradients, blend modes, pictures, imported fonts |
| M5. Share and theme | 0.5.0 | The widget file, import with a preview, limits, share text, the global palette, wallpaper colors, the contrast check |
| M6. Plugins | 0.6.0 | The plugin SDK, the plugin host, the sample plugin, lists, now playing, device, and weather sources |
| M7. Release | 1.0.0 | Polish, the install guide, F-Droid metadata |

## M1: First pixel

Plan: [docs/superpowers/plans/2026-12-07-m1-first-pixel.md](docs/superpowers/plans/2026-12-07-m1-first-pixel.md).

Decisions:

- D1. Versions match Margin, so that both apps build with the same toolchain.
- D2. No Hilt in M1. The object graph is four classes.
- D3. M1 scales the design by one factor on both axes and centers it. Resize
  rules for each layer come with the editor in M3.
- D4. M1 places native layers at the top level only. A native layer inside a
  group is ignored.
- D5. The auto-updater comes in M1, so that 0.1.0 can update itself.
- D6. The renderer draws in design units under one canvas transform. Native
  views round each edge to whole pixels, so they can differ from the drawing
  by at most 0.5 px.
- D7. Inter is the only bundled font in M1. A native clock uses the system
  font, because RemoteViews has no font setter on Android 12.

Measured on the emulator `inlay_api36` (Pixel 6, Android 16, API 36):

- Unit tests: 12 in `:core:spec`, 16 in `:core:render` (5 golden images),
  9 in `:core:remote`, 6 in `:app`. Instrumented tests: 4 in `:core:remote`.
  0 failures.
- `appliedRemoteViewsMatchesRenderer`: the applied RemoteViews and the renderer
  bitmap agree within the golden tolerance at 600x300 px.
- Each of the three samples went on the home screen with "Place on home
  screen". The screenshots match the gallery previews. The native clock
  changed from 23:19 to 23:20 with no update from the app.
- A resize of the battery pill from 4x2 to 2x1 drew it again at the new size.
  `dumpsys appwidget` gave `views_bitmap_memory` of 4571744 bytes before and
  1026864 bytes after.

Status: done. Release 0.1.0 waits for the push and the tag of the owner.

## M2: Live data

Plan: [docs/superpowers/plans/2026-12-08-m2-live-data.md](docs/superpowers/plans/2026-12-08-m2-live-data.md).

Decisions:

- D8. A layer has a `bindings` map, and a text holds `{expression}` parts.
  The Binder makes a plain spec for each update, so the renderer does not
  change. `schemaVersion` stays 1, because M1 readers ignore the new field.
- D9. A binding that fails keeps the constant value. A widget never fails
  because of a binding.
- D10. A text binding replaces the text parts of its layer.
- D11. One minute alarm for all widgets (`setWindow`, inexact), set again
  after each update. The battery uses the power broadcasts and the 15 minute
  fallback, because Android sends the battery level only to running apps.
  The calendar uses a WorkManager content trigger.
- D12. A widget update runs in `goAsync` on a background thread.

Measured on the emulator `inlay_api36`:

- Unit tests: 30 in `:core:expr`, 25 in `:core:spec`, 10 in
  `:core:sources`, 13 in `:app` (github flavor). 0 failures.
- The minute bar showed 23:40 with the bar at 40 of 59, and the next
  minute alarm in `dumpsys alarm` moved from 23:41:00 to 23:42:00 after the
  tick. Android widened the window to about 40 s for a background app.
- After `dumpsys battery set level 15`, both battery pills showed 15% at the
  next tick. After `dumpsys battery set status 3`, the fill turned red.
- With one test event 45 minutes ahead, "Next event" showed "Design review"
  and "in 44 min". Inlay asked for the calendar permission before it placed
  the widget.

Status: done. Release 0.2.0 waits for the push and the tag of the owner.

## M3: Editor

Plan: [docs/superpowers/plans/2026-12-08-m3-editor.md](docs/superpowers/plans/2026-12-08-m3-editor.md).

Decisions:

- D13. A top-level layer has a resize rule: `scale` (the default) or
  `stretch`. A stretched layer fills the extra space of a widget whose aspect
  differs from the design. Its stroke and text keep their size.
- D14. The editor lives in `:feature:editor`. Its model is pure Kotlin with an
  undo stack of 100 steps. A drag is one undo step.
- D15. The panels are two tabs under the canvas, not a bottom sheet, because a
  phone screen is narrow.
- D16. A resize handle changes the frame without its rotation. Rotation is a
  field in the properties panel.

Measured on the emulator `inlay_api36`:

- Unit tests: 25 in `:feature:editor` (geometry, snapping, the model, the
  references), 4 new in `:core:render` (stretch), 10 in `WidgetStoreTest`.
  0 failures.
- New widget, add an ellipse, drag it: it snapped to the right edge of the
  design. Undo put it back in the center, and redo moved it again.
- A width binding of `battery.level * 2` drew the ellipse 200 units wide at
  a battery level of 100.
- "Place on home screen" added the widget (7 widgets in `dumpsys appwidget`,
  6 before). A change of the fill color to red and Save changed the home
  screen widget at once.

Status: done. Release 0.3.0 waits for the push and the tag of the owner.

## M4: Full drawing

Plan: [docs/superpowers/plans/2026-12-08-m4-full-drawing.md](docs/superpowers/plans/2026-12-08-m4-full-drawing.md).

Decisions:

- D17. New kinds (path, image) and effects (shadow, blend, filter, blur,
  backdrop blur, mask) are optional fields. `schemaVersion` stays 1, and the
  M1 to M3 golden images still pass.
- D18. Blur is a pure Kotlin box blur (three passes, fixed point channels),
  because `RenderEffect` works on views only. Only top-level layers blur.
- D19. A shadow uses `Paint.setShadowLayer` on the software Canvas. A picture
  gets its shadow from an opaque shape under it.
- D20. A mask group uses its first child as the mask (`DST_IN`).
- D21. Imported pictures are WebP files named by the SHA-256 of the source
  bytes, at most 2048 px on the long side. Imported fonts are named the same
  way, and the app checks them with `Typeface.Builder` and the file magic.
- D22. Inlay bundles eight SIL OFL fonts, the same as Margin.

Measured on the emulator `inlay_api36`:

- Unit tests: `:core:render` 41 (with 16 golden images), `:feature:editor`
  30, `MediaStoreTest` 5. 0 failures.
- The "Showcase" sample drew the radial background, the sweep ring, the star
  with its shadow, the frosted card over three stripes, and the gradient text
  in Fraunces. The home screen widget matched the gallery preview.
- "+ Picture" opened the photo picker. The chosen picture became
  `files/images/445c57a8bb6669a4.webp`, and the editor showed it with rounded
  corners.

Status: done. Release 0.4.0 waits for the push and the tag of the owner.

## M5: Share and theme

Plan: [docs/superpowers/plans/2026-12-08-m5-share-and-theme.md](docs/superpowers/plans/2026-12-08-m5-share-and-theme.md).

Decisions:

- D23. The widget file is a zip: `spec.json`, `meta.json`, `preview.png`,
  `images/<id>.webp`, `fonts/<file>`. The reader checks each limit while it
  reads, and refuses the whole file on the first fault.
- D24. A share text is `inlay1:` and the deflated spec JSON in base64url. Only
  a widget with no pictures and no imported fonts has one.
- D25. An import never replaces a widget: it gets a new id, and its pictures
  and fonts get new ids in the media store.
- D26. A theme is a data source with the namespace `theme`. Bindings such as
  `theme.accent` use it, and a theme save updates all widgets. A text font is
  bindable, so `theme.headingFont` works too.
- D27. The contrast check uses the WCAG 2 formula: 4.5 to 1 for normal text, 3
  to 1 for text of 24 units or more.

Measured on the emulator `inlay_api36`:

- Unit tests: 19 in `:core:share`, 4 in `ShareFlowTest`, 3 in
  `ThemeSourceTest`, 3 in `ThemeStoreTest`, 10 for contrast. 0 failures.
- "Copy as text", then "Paste a text", opened the import preview with the
  live value (100%), and "Add to my widgets" added a copy.
- "Share as a file" sent `Battery pill.inlay` through the share sheet to
  Inlay, which opened the preview and added the widget.
- The Theme card followed a theme change at once: the heading became Fraunces,
  and the accents took the wallpaper colors.

Status: done. Release 0.5.0 waits for the push and the tag of the owner.

## M6: Plugins and sources

Plan: [docs/superpowers/plans/2026-12-08-m6-plugins-and-sources.md](docs/superpowers/plans/2026-12-08-m6-plugins-and-sources.md).

Decisions:

- D28. A plugin is a service with the action
  `io.github.stivengjekaj.inlay.action.DATA_SOURCE`. The service requires the
  permission `io.github.stivengjekaj.inlay.permission.BIND_DATA_SOURCE`,
  which Inlay declares with the signature level, so only Inlay can bind it.
- D29. A plugin value is text of at most 500 characters, a finite number, or
  true or false, for at most 32 declared fields. The host drops all else.
- D30. Inlay binds a plugin only when the person turned it on and a widget
  reads it. One plugin causes at most one update each 30 seconds. The cache
  of values lives in memory only.
- D31. A source gives a list as flat names: `<source>.count` and
  `<source>.<index>.<key>`. A list layer reads its item as `item.<key>`.
- D32. The root layout holds two `ListView`s. Android refuses a collection
  adapter on a view that `addView` adds, so a widget shows its first two
  lists.
- D33. Clocks and tap areas go into one container that each update empties
  first. A launcher can reapply an update to the old views, and `addView`
  then kept the old native views. This fault existed since M1.
- D34. The device source has no Wi-Fi name, and the weather place comes from
  a search, because both would need the location permission.
- D35. Weather asks Open-Meteo each hour, and only while weather is on, a
  place is set, and a widget reads weather.

Measured on the emulator `inlay_api36`:

- New unit tests: 6 in `:plugin-sdk`, 12 for the plugin host, 2 in
  `PluginStoreTest`, 4 in `MoonTest`, 5 in `ListRowsTest`, 3 in
  `MediaSourceTest`, 2 in `TapIntentsTest`, 4 in `DeviceSourceTest`, 2 in
  `RemoteBuilderTest`, 9 for weather, 3 in `WeatherStoreTest`. 0 failures.
- `NowPlayingDeviceTest` (instrumented, 2 tests): a media session inside
  Inlay reached `media.title`, and a play or pause tap paused it.
- The moon plugin showed on the Plugins screen. After the switch, a widget
  showed "New moon, 2% lit, day 28.1" from `plugin.moon.*`.
- The agenda list showed 9 calendar events with lines between rows, and
  scrolled on the home screen.
- A ringer change showed on the device card within 5 seconds.
- The weather screen found Berlin, and the weather card showed the forecast.

Status: done. Release 0.6.0 waits for the push and the tag of the owner.

## M7: Release

Plan: [docs/superpowers/plans/2026-12-08-m7-release.md](docs/superpowers/plans/2026-12-08-m7-release.md).

Decisions:

- D36. Changes in one field of the editor, one after the other, are one undo
  step. A selection, an undo, a redo, or another field ends the run.
- D37. The editor hit test uses the bound spec, the same spec that the canvas
  shows.
- D38. The plugin list lives 60 seconds in memory. A package change clears it.
- D39. The wallpaper colors update the widgets through a listener while the
  app process runs. Android has no broadcast for it.
- D40. F-Droid reads the texts and the pictures from `fastlane/metadata`. The
  Gradle property `inlay.unsigned` builds the unsigned APK that F-Droid signs.
  `docs/fdroid/` has a draft recipe for the fdroiddata repository.

Measured on the emulator `inlay_api36`:

- Unit tests: 20 in `EditorModelTest`, 9 in `GeometryTest`, 2 in `MemoTest`,
  10 in `UpdatePlanTest`. 0 failures. `./gradlew ktlintCheck check
  assembleDebug` passes.
- The gallery opened with live values after the background read.
- The About section shows the version, the licences, and the privacy line.
- `assembleFdroidRelease -Pinlay.unsigned` gave
  `app-fdroid-universal-release-unsigned.apk`. `apksigner` says that it is not
  signed. It has no `REQUEST_INSTALL_PACKAGES`.
- The F-Droid texts: title 5, short description 71 of 80, full description
  1598 of 4000, changelog 268 of 500 characters.
- Not measured: the wallpaper listener. The emulator has no command to change
  the wallpaper.

Fixes before the release, from the deferred list of M6 and M7:

- D41. The row of a list opens in its own editor model. Each change goes back
  into the list, and one row session is one undo step of the widget. A row
  holds only rectangles, ellipses, and text, because it is one bitmap.
- D42. Each typed field and each slider of the properties panel has a merge
  key, so typing a number is one undo step.
- D43. The drag handles use the bound spec, as the hit test does (D37).
- D44. A list and a clock set their opacity on the native view with
  `setAlpha`. A host reapplies an update, so each update sets it again.
- D45. A widget whose only picture is the album art of now playing has a
  share text. Export, import, and the share text look inside list rows.

Measured after the fixes:

- `./gradlew ktlintCheck check assembleDebug` passes. The unit test results of
  all variants hold 357 test cases and 0 failures.
- On the emulator: the row editor opened on a copy of "Agenda list" and showed
  the first calendar item. Typing 14 into Y was one undo step. After Done, all
  rows of the widget showed the change. On the home screen the list showed at
  50% opacity.

Status: done. Release 1.0.0 waits for the push and the tag of the owner.
