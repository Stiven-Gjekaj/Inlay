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

Status: planned.
