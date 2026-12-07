<div align="center">
  <a href="../README.md"><img src="assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Decisions

This file records each choice that the owner makes for Inlay.
Add a new choice at the end. Do not remove an old choice. Mark it as replaced.
The engineering decisions of each build phase are in
[PROGRESS.md](../PROGRESS.md), as D1, D2, and so on.
The full design is in
[superpowers/specs/2026-12-07-inlay-design.md](superpowers/specs/2026-12-07-inlay-design.md).

## 2026-12-07: Purpose

- Inlay is a widget creator for Android home screens, for people who
  customize their phones to a high degree.
- The model is the freedom of the theme engine of Margin.
- Goal: full pixel freedom in a widget.

## 2026-12-07: Renderer

- Inlay uses a hybrid renderer. One Canvas renderer draws the widget to a
  bitmap. Native views (clock text, lists, tap areas) sit on top at positions
  from the same spec.
- The widget is hand-built `RemoteViews`, not Glance.
- Reason: Glance cannot put a view at an exact position, so native views do
  not line up with the drawing.

## 2026-12-07: Android versions

- minSdk is 31 (Android 12).
- Reason: `RemoteViews.setViewLayoutMargin` puts a native view at an exact
  position, and Android 12 added it.

## 2026-12-07: Licenses

- The code is under the GNU General Public License, version 3 or later.
- A shared widget design has CC BY-NC 4.0 as its default license. The author
  can change it.
- The plugin SDK is also GPL-3.0. A plugin that links the SDK is open source
  too.
- Reason: forks stay open, and nobody can sell the designs of other people.

## 2026-12-07: Openness

- No Google Play Services and no closed library, so F-Droid accepts the app.
- No account and no analytics.
- Data comes from built-in sources and from plugin apps. Inlay has no
  scripting language.

## 2026-12-07: Name

- The name is Inlay. The package is `io.github.stivengjekaj.inlay`.

## 2026-12-07: Auto-updater

- Inlay updates itself from the GitHub releases of the project.
- Once each day, it checks the newest release. On Wi-Fi, it downloads the APK
  for the processor of the device, and then tells the person that an update is
  ready.
- Android asks the person to confirm the first install. After Inlay installed
  an update one time, Android can install the later updates with no question.
- A setting turns the check off.
- The `fdroid` build has no updater. F-Droid updates that build.
- This replaces "the only network use is weather": the update check is the
  second network use.
