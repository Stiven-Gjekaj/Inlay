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

## Make your own widget

1. Tap **New widget**. Or tap **Edit a copy** on a sample.
2. Tap a layer on the canvas to select it. Drag it to move it. Drag a corner to
   resize it.
3. Use **+ Rectangle**, **+ Text**, and the other buttons to add layers.
4. Change the selected layer in **Properties**. Tap **Bind** on a field to show
   live data, such as the battery level. [docs/expressions.md](docs/expressions.md)
   lists every value.
5. Tap **Save**, then **Place on home screen**.

A layer set to **Stretch** fills a widget that is wider or taller than the
design. Use it for a background card.

## Share a widget

Tap **Share** on one of your widgets. **Share as a file** sends an `.inlay`
file with the pictures and fonts of the widget. **Copy as text** copies a short
text for a message, when the widget has no pictures and no imported fonts.

To add a widget that another person sent, open the file with Inlay, or use
**Import a file** or **Paste a text**. Inlay shows a preview first.

Set your name and the licence of your shared widgets in **Sharing** at the end
of the main screen. The default licence is CC BY-NC 4.0.

## Themes

Tap **Theme** to set six colors and two fonts for all widgets. A widget
follows the theme where a binding reads it, such as `theme.accent` for a fill
color, or `theme.headingFont` for the font of a text. The "Theme card" sample
shows how.

## Lists

Tap **+ List** in the editor. A list shows one row for each item of its
source, such as `calendar.events`, and scrolls on the home screen. Choose a
ready row in the properties, or tap **Edit the row** to change the row layer by
layer. The row editor shows the first item of the list. Tap **Done** to go back
to the widget. A row holds rectangles, ellipses, and text. A row reads its item
as `item.title`, `item.time`, and so on. The "Agenda list" sample shows how.

## Now playing

The "Now playing" sample shows the song, the artist, the album art, and play,
pause, next, and previous buttons. Give Inlay notification access when it
asks. Inlay reads no notification.

## Weather

Weather is off until you turn it on. Tap **Weather**, turn it on, search for
your town, and choose it. Inlay gets the weather each hour from Open-Meteo,
while a widget reads `weather`. The "Weather card" sample shows how.

## Plugins

A plugin is a separate app that gives values to widgets. Install the plugin,
tap **Plugins**, and turn it on. Then its fields are in the **Source** list of
the editor, as `plugin.<name>.<field>`. To make a plugin, read
[docs/plugins.md](docs/plugins.md).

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
Inlay only reads them. Weather needs no permission, but it uses the network
while you keep it on. [docs/INSTALL.md](docs/INSTALL.md) lists each one.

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
