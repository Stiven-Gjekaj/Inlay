<div align="center">
  <a href="README.md"><img src="docs/assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Changelog

This file records every release, newest first. A version is
`MAJOR.MINOR.PATCH`. A fix raises the patch number. A new function raises the
minor number. A change that breaks the widget file format raises the major
number.

Each big milestone of the build plan ends with a release. A tag such as
`v0.1.0` builds the signed APKs and attaches them to a release on GitHub.
[docs/releasing.md](docs/releasing.md) has the steps.

## 1.0.1 (2026-12-31)

- The update check works again. Inlay moved to the organization ZeroWarnings on
  GitHub, and the check refused the new address of the APK. It now accepts the
  new address and the old one, and no other address.
- Version 1.0.0 cannot find this release by itself. Download the APK from the
  release page one time and install it over the old version.
- You can now delete a layer that is inside a group. Thanks to Paarth Jawalkar.

## 1.0.0 (2026-12-08)

The first stable release.

- Typing in a field of the editor is one undo step, not one step for each
  key. This includes the number fields, the color fields, and the sliders.
- Edit the row of a list layer by layer: tap **Edit the row** in the
  properties of the list.
- A tap in the editor selects a layer where it shows, also when a binding
  moves it.
- The drag handles of a layer that a binding moves sit where the layer shows.
- A list or a clock keeps its opacity on the home screen.
- A widget with the album art of now playing can go as a short text.
- A shared widget takes the fonts and pictures of its list rows with it.
- The gallery reads the data of its previews in the background.
- Widgets follow a change of the wallpaper colors in a few seconds while Inlay
  runs.
- An About section with the version, the licences, and the privacy facts.
- F-Droid metadata, and an install guide for the F-Droid and GitHub builds.

## 0.6.0 (2026-12-08)

Plugins and sources.

- Plugins: a separate app can give values to widgets. Turn each plugin on in
  **Plugins**. [docs/plugins.md](docs/plugins.md) describes the protocol.
- The plugin SDK (GPL-3.0) and a sample plugin that gives the moon phase.
- List layers: a native list that scrolls, with rows that you design. The
  calendar gives `calendar.events` for a list.
- Now playing: title, artist, album, album art, and play, pause, next, and
  previous taps. It needs notification access.
- The device source: storage, memory, network, ringer, and model.
- Weather from Open-Meteo, off by default. Choose a place in **Weather**.
- New samples: "Agenda list", "Weather card", and "Now playing".
- Fix: a widget that changed its spec kept its old clocks and tap areas on
  some launchers.

## 0.5.0 (2026-12-08)

Share and theme.

- Share a widget as one `.inlay` file with its pictures and fonts, or as a
  short text for a message when it has none.
- Import a file from the share sheet or with **Import a file**, or a text with
  **Paste a text**. A preview shows the widget, its author, its licence, and
  the data that it reads, before you add it.
- An import never replaces one of your widgets.
- Your name and the licence for the widgets that you share. The default
  licence is CC BY-NC 4.0.
- A global theme: six colors and two fonts that widgets use through bindings
  such as `theme.accent`. The accents can follow the wallpaper.
- A contrast check for text in the editor and in the theme.
- A new "Theme card" sample.

## 0.4.0 (2026-12-08)

Full drawing.

- Radial and sweep gradients, next to colors and linear gradients.
- Shapes from SVG path data, with presets: star, heart, wave, blob, arrow,
  ring, and tab.
- Pictures from the photo picker, with cover, contain, or fill, and rounded
  corners. Inlay keeps a copy of at most 2048 px.
- Shadows, blur, and backdrop blur (frosted glass over the layers below).
- Blend modes: multiply, screen, overlay, darken, lighten, add, and
  difference.
- Color filters: saturation, brightness, and contrast.
- Mask groups: the first layer of a group shows the others only where it is
  opaque, for example gradient text.
- Group, move out of a group, and the layers of a group in the layers panel.
- Eight bundled fonts (Inter, Space Grotesk, Nunito, Atkinson Hyperlegible,
  Fraunces, Lora, JetBrains Mono, IBM Plex Mono), and your own .ttf and .otf
  files.
- A new "Showcase" sample.

## 0.3.0 (2026-12-08)

The editor.

- Design your own widgets. Tap **New widget**, or **Edit a copy** on a sample.
- Add rectangles, ellipses, text, clocks, and tap areas. Tap a layer to select
  it. Drag it to move it, or drag a corner to resize it. It snaps to the edges
  and centers of the design and of the other layers.
- The properties panel has the position, size, rotation, opacity, fill (a
  color or a gradient), outline, corner radius, text, size, alignment, clock
  format, and tap action. Tap **Bind** on a field to connect it to live data,
  and **Source** to pick a value.
- The layers panel shows, hides, moves, copies, and deletes layers.
- Undo and redo, up to 100 steps.
- Size presets for 2x1, 2x2, 4x1, 4x2, and 4x4 cells.
- A layer can stretch to fill a widget that is wider or taller than the
  design. A new widget has a card that stretches.
- **My widgets** lists the widgets that you saved. **Save** changes each copy
  on the home screen at once.

## 0.2.0 (2026-12-08)

Live data.

- A small expression language for widgets: numbers, text, colors, `if`,
  `format`, `pad`, `round`, `clamp`, `mix`, and more. It has no loops and no
  side effects. See [docs/expressions.md](docs/expressions.md).
- Text parts such as `{battery.level}%`, and bindings that connect a
  property (size, position, color, visible) to an expression.
- Sources: time, battery, and calendar. Inlay asks for the calendar
  permission only when you place a widget that shows the calendar.
- A widget updates only when a value that it reads changes: at most once each
  minute for the time, when the charger connects or disconnects, and when a
  calendar changes. A 15 minute check is the fallback.
- New samples: the minute bar and the next event. The battery pill now shows
  the real level, and its color changes when it charges or runs low.
- The gallery previews show live values.

## 0.1.0 (2026-12-07)

The first release: the hybrid renderer, from end to end.

- A widget is a JSON spec of layers: rectangles, ellipses, text, groups,
  clocks, and tap areas.
- One Canvas renderer draws the widget. The gallery preview and the home
  screen widget use the same renderer.
- Native clock text and tap areas sit on top of the drawing, at the same
  pixel positions. The clock ticks with no update from the app.
- The widget draws again at each size that the launcher gives it, and keeps
  its bitmaps under the memory limit of Android.
- Three sample widgets: a clock card, a battery pill, and a ring with a
  clock. Tap **Place on home screen** to add one.
- Inlay updates itself from the GitHub releases. The F-Droid build has no
  updater.
- Inter is the bundled font.
