<div align="center">

<img src="docs/assets/banner.svg" alt="Inlay" width="100%">

### Home screen widgets, drawn to the pixel

_Design a widget layer by layer. Inlay puts it on your home screen exactly as you drew it._

![Android 12+](https://img.shields.io/badge/android_12+-3a5ba0?style=for-the-badge&logo=android&logoColor=f4efe4)
![Kotlin](https://img.shields.io/badge/kotlin-3a5ba0?style=for-the-badge&logo=kotlin&logoColor=f4efe4)
![Jetpack Compose](https://img.shields.io/badge/jetpack_compose-3a5ba0?style=for-the-badge&logo=jetpackcompose&logoColor=f4efe4)
[![GPL-3.0](https://img.shields.io/badge/gpl--3.0-1a1b1d?style=for-the-badge&logoColor=f4efe4)](LICENSE)

<p align="center">
  <a href="#overview"><b>Overview</b></a> |
  <a href="#status"><b>Status</b></a> |
  <a href="#features"><b>Features</b></a> |
  <a href="#install"><b>Install</b></a> |
  <a href="#build"><b>Build</b></a> |
  <a href="docs/decisions.md"><b>Decisions</b></a>
</p>

</div>

---

## Overview

Inlay is an open source Android app that lets you design home screen widgets
with control of each pixel.

You draw a widget from layers: shapes, paths, gradients, blur, masks, text in
any font, and pictures. You connect any property to live data, such as the
battery, the next calendar event, or the song that plays. Inlay draws the
widget with the same renderer in the editor and on the home screen, so the two
agree.

There is no account, no analytics, and no Google Play Services.

## Status

Inlay is in early development. The design is in
[docs/superpowers/specs/2026-12-07-inlay-design.md](docs/superpowers/specs/2026-12-07-inlay-design.md).
Each big milestone ends with a release. See [CHANGELOG.md](CHANGELOG.md).

## Features

These are the goals of the design. The changelog tells which ones work now.

**Draw**
- Rectangles, ellipses, free paths from SVG data, text, pictures, groups, and
  masks
- Fills of a color, or a linear, radial, or sweep gradient
- Strokes, shadows, blur, backdrop blur, blend modes, and color filters
- Eight bundled fonts, and your own `.ttf` and `.otf` fonts

**Live data**
- Built-in sources: time, battery, calendar, now playing, device, and optional
  weather
- Plugin apps that add new sources. See [docs/plugins.md](docs/plugins.md)
- A small expression language, for example "red when the battery is under
  20 percent". See [docs/expressions.md](docs/expressions.md)

**Hybrid renderer**
- The drawn layers become one bitmap at the exact size of the widget
- Native clock text ticks with no wake up, native lists scroll, and tap areas
  sit exactly on top of the drawing

**Share**
- A widget is one file, with its fonts and pictures
- Import shows a preview and the sources that the widget reads
- Shared designs carry CC BY-NC 4.0 by default

## Install

Download the APK from the
[newest release](https://github.com/Stiven-Gjekaj/Inlay/releases/latest). Use
`app-arm64-v8a-release.apk` on most phones. Inlay needs Android 12 or later.
[docs/INSTALL.md](docs/INSTALL.md) has each step, the update, and the release
key.

## Build

You need JDK 25 and the Android SDK with platform 37.2.

```bash
./gradlew assembleDebug
```

## Licence

The code is under the [GNU General Public License, version 3 or later](LICENSE).
The default licence of a shared widget design is
[CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md), [SUPPORT.md](SUPPORT.md), and the
[Code of Conduct](CODE_OF_CONDUCT.md).
