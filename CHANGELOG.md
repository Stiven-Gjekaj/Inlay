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
