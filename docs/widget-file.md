<div align="center">
  <a href="../README.md"><img src="assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# The widget file

A shared Inlay widget is one file with the extension `.inlay`. It is a zip
file. Other tools can read and write it.

## Entries

| Entry | Contents |
|---|---|
| `spec.json` | The widget spec. It is required. |
| `meta.json` | The name, the author, the licence, the date, and the app. |
| `preview.png` | A picture of the widget, 600 px wide. |
| `images/<id>.webp` | Each picture that a picture layer names as `asset: "<id>"`. An id is 16 hex characters. |
| `fonts/<file>` | Each imported font that a text layer names as `font: "user:<file>"`. A file name is 16 hex characters and `.ttf` or `.otf`. |

Inlay ignores other entries.

## meta.json

```json
{
  "name": "Battery pill",
  "author": "",
  "license": "CC BY-NC 4.0",
  "created": "2026-12-08",
  "app": "Inlay"
}
```

The default licence is CC BY-NC 4.0. The author can choose another licence
before a share.

## spec.json

The spec is the JSON form of a widget: `schemaVersion`, `id`, `name`,
`designWidth`, `designHeight`, and `layers`. Each layer has a `type`:
`rect`, `ellipse`, `path`, `text`, `image`, `group`, `clock`, or `tap`. The
fields of each type are in `core/spec/src/main/kotlin/io/github/stivengjekaj/inlay/spec/Layer.kt`.
[expressions.md](expressions.md) describes the bindings and the text parts.

A reader refuses a spec with a `schemaVersion` that is higher than the one it
knows.

## Limits

Inlay refuses the whole file when one of these is not true:

- At most 64 entries.
- At most 8 MB for one entry, and 20 MB for all entries after unzip.
- No entry name with `..`, `\\`, `:`, or a leading `/`.
- At most 200 layers in all, and groups at most 8 levels deep.
- Each expression has at most 2000 characters and 64 levels of nesting.

## The share text

A widget with no pictures and no imported fonts can also go as a text:
`inlay1:` and the spec JSON, deflated, in base64url with no padding. The text
can stand inside other words. Inlay refuses a text over 64 KB, or over 1 MB
after inflate.
