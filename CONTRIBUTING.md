<div align="center">
  <a href="README.md"><img src="docs/assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Contributing to Inlay

Thank you for your interest. Inlay is an Android app that lets you design home
screen widgets with control of each pixel. Fault reports, new data sources,
plugins, corrections to the documents, and new code are all welcome.

Read the [rules of the organization](https://github.com/ZeroWarnings/.github/blob/main/CONTRIBUTING.md)
before you open a pull request.

## What this project is, and what it is not

Inlay is open source and local first. A widget is a file on your device. The
app has no account, no analytics, and no server of its own. It uses no Google
Play Services and no closed library, so F-Droid can build it.

The project refuses a pull request that adds an account, analytics,
advertising, a closed library, or a network service. It also refuses a
scripting language inside widgets. The reasons are in
[docs/decisions.md](docs/decisions.md).

## Ways to help

- Report a fault or ask for a feature. Open an issue.
- Report a widget that looks different on the home screen and in the editor.
  Attach the widget file, a screenshot of each, and the name of the launcher.
- Write a plugin that gives widgets new data. See "Write a plugin" below.
- Correct the documents or the readme.

Open an issue before you start a large piece of work. Then we agree on the way
to do it before you write it.

## Development setup

You need JDK 25 and the Android SDK with platform 37.2. On macOS:

    brew install openjdk@25
    brew install --cask android-commandlinetools
    sdkmanager "platforms;android-37.2" "platform-tools" "build-tools;37.0.0"

Then:

    git clone https://github.com/ZeroWarnings/Inlay
    cd Inlay
    ./gradlew testDebugUnitTest assembleDebug

Put the path of the SDK in `local.properties` as `sdk.dir`, or set
`ANDROID_HOME`.

## Run it on an emulator

Inlay needs Android 12 (API 31) or later.

    sdkmanager "system-images;android-36;google_apis;arm64-v8a" "emulator"
    avdmanager create avd -n inlay_api36 -k "system-images;android-36;google_apis;arm64-v8a" -d pixel_6
    emulator -avd inlay_api36
    ./gradlew installDebug

## Where a change lives

| Change | Module |
| ------ | ------ |
| The widget file format and its migrations | `core/spec/` |
| The expression language | `core/expr/` |
| How the renderer draws a layer | `core/render/` |
| How a widget goes to the home screen, and when it updates | `core/remote/` |
| A built-in data source, or the plugin host | `core/sources/` |
| The palette, the fonts, and the contrast check | `core/theme/` |
| The editor | `feature/editor/` |
| Your widgets, import, and export | `feature/gallery/` |
| The library for plugin authors | `plugin-sdk/` |
| The example plugin | `sample-plugin/` |
| Navigation, settings, and the app shell | `app/` |

## Write a plugin

A plugin is a separate Android app. It declares a service that Inlay finds,
and a metadata file that lists its fields. Start from `sample-plugin/`. The
plugin SDK is under the GPL-3.0, so a plugin that uses it is GPL-3.0 too.

## Rules that this project holds to

- **Code and its tests go in one commit. Documents go in their own.**
- **A commit carries no version prefix and changes no version.** The version
  in `app/build.gradle.kts` moves only for a release.
- **The editor and the home screen must agree.** A change to the renderer
  comes with a golden image test.
- **Each owner choice goes into [docs/decisions.md](docs/decisions.md).** Each
  engineering decision goes into [PROGRESS.md](PROGRESS.md). Add a new entry.
  Do not remove an old one. Mark it as replaced.
- **A test builds its own state.** It does not read a file that a person edits.
- **Run it. Do not conclude that it works.** Say so plainly when a measurement
  does not support the conclusion.

## Before you open a pull request

Run the same command as the workflow:

    ./gradlew ktlintCheck check testDebugUnitTest assembleDebug

Add tests for what you change. Ktlint and Android lint must pass. Run
`./gradlew ktlintFormat` to fix the style.

## Style

- Match the code around you. Use small functions and clear names.
- Add a dependency only with a reason. It must have an open source license.
- Write documents and comments in ASD-STE100 Simplified Technical English:
  short sentences, the active voice, the present tense. Use no em-dash and no
  emoji in source, documents, commit messages, or examples.

## Commit messages and pull requests

- Write a present-tense subject that tells what the change does.
- Keep one logical change in one commit. Split a feature into steps.
- In the pull request, say what changed, why, how you tested it, and on which
  device and launcher.

## Licenses of contributions

Code that you contribute carries the GPL-3.0-or-later, the same as the rest of
the project. A widget design that you add to the repository carries
CC BY-NC 4.0, unless you name a different license in its `meta.json`.

## Reporting a security problem

Do not open a public issue. See [SECURITY.md](SECURITY.md).

## Code of conduct

When you take part, you agree to the [Code of Conduct](CODE_OF_CONDUCT.md).
