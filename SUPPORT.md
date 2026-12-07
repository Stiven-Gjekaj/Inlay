<div align="center">
  <a href="README.md"><img src="docs/assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Getting help

## Read first

- [README.md](README.md) tells what Inlay is and how to install it.
- [docs/INSTALL.md](docs/INSTALL.md) has the install, the update, and the
  release key.
- [docs/decisions.md](docs/decisions.md) and [PROGRESS.md](PROGRESS.md) tell
  why the app works the way it does. Look there before you report that a
  feature is missing.

## The widget on the home screen does not look like the editor

- Some launchers give a widget a different size than the one that they
  report. Open the widget in the editor, and choose the size of your launcher
  cells.
- Backdrop blur sees only the layers of the widget. Android does not let a
  widget read the wallpaper behind it.
- A native layer, such as clock text or a list, always sits above the drawn
  layers.

If it still does not agree, open an issue with the widget file, a screenshot of
each, the launcher, and the phone.

## A widget does not update

- Some phone makers stop apps in the background to save battery. Let Inlay run
  in the background in the battery settings of the phone.
- A widget updates only when a value that it reads changes. A drawn clock hand
  updates at most once each minute.
- A plugin source updates only while you turn it on in Inlay, and while the
  plugin app stays on the phone.

## A source asks for a permission

Inlay asks for a permission only when a widget uses a source that needs it.
"Now playing" needs notification access. "Calendar" needs calendar access.
Inlay only reads them.

## Ask a question or report a fault

- Look through the
  [issues](https://github.com/Stiven-Gjekaj/Inlay/issues) first.
- Open a bug report for a fault, or a feature request for something new.

Say which version you use, on which device, Android version, and launcher,
what you did, and what happened.

Do not use the issue tracker for a security problem. See
[SECURITY.md](SECURITY.md).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).
