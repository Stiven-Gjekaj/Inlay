# M4 Full Drawing Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The full drawing vocabulary of design section 7.1: radial and sweep gradients, free paths, shadows, blend modes, color filters, layer blur, backdrop blur, mask groups, pictures, and more fonts, each one editable in the editor.

**Architecture:** Each new kind or effect is an optional field in `:core:spec` (`schemaVersion` stays 1, and M1 to M3 readers ignore unknown fields). `WidgetRenderer` draws them on the software Canvas. Blur uses a pure Kotlin stack blur on an `IntArray`, because `RenderEffect` works on views only. Pictures and imported fonts live in app storage, and the renderer reads them through `ImageProvider` and `FontProvider`.

**Tech Stack:** as M3. `androidx.core.graphics.PathParser` for SVG path data. The photo picker (`PickVisualMedia`) and `OpenDocument` for files.

**Spec:** `docs/superpowers/specs/2026-12-07-inlay-design.md` (sections 7.1, 7.3)

## Global Constraints

- All earlier constraints hold.
- A new field is optional with a default that draws the same as before. A spec that M3 wrote draws the same in M4: the M1 to M3 golden images must still pass.
- Bundled fonts are SIL OFL only, each with its license text in `core/render/src/main/assets/licenses/`.
- The app keeps an imported picture at most 2048 px on its long side. An imported font must open with `Typeface.Builder`, or the app refuses it.
- Blur radius is at most 50 design units. Backdrop blur sees only the layers of the widget below the layer (design 7.3).

## Review Focus

1. A spec that names a picture or a font that is not on the device (from another phone, or deleted): the layer draws without it (an empty frame, or Inter), and nothing fails. Tests: Task 6 `missingImageDrawsNothing`, Task 7 `missingUserFontFallsBackToInter`.
2. Bad SVG path data: the layer draws nothing, and the editor shows the error. Test: Task 2 `badPathDataDrawsNothing`.
3. A very large blur on a large widget: the renderer clamps the blur radius, and the time stays below 200 ms for a 1080x500 px widget on the JVM. Test: Task 4 `blurIsClampedAndFast`.
4. A mask group with one child or no children: it draws nothing, and nothing fails. Test: Task 5 `maskWithoutContentDrawsNothing`.
5. A gradient with one stop or stops out of order: it draws the one color, or sorts the stops. Test: Task 1 `radialWithOneStop`.

---

### Task 1: Radial and sweep gradients

**Files:** `core/spec/.../Fill.kt` (`Fill.Radial(cx: Float = 0.5f, cy: Float = 0.5f, radius: Float = 0.5f, stops)` as `"radial"`, `Fill.Sweep(cx, cy, angle: Float = 0f, stops)` as `"sweep"`; cx, cy, and radius are parts of the frame size, radius of the longer side), `core/render/.../Paints.kt`. Tests: `SpecJsonTest` round trip, `ShapeRenderTest` goldens `radial_fill`, `sweep_fill`, and `radialWithOneStop`.

- [ ] Write the failing tests. Run `./gradlew :core:spec:test :core:render:testDebugUnitTest`. Expected: FAIL.
- [ ] Implement with `RadialGradient` and `SweepGradient` (rotate the sweep with a local matrix). Record and look at the goldens. Run. Expected: PASS.
- [ ] Commit: `feat: add radial and sweep gradients`.

### Task 2: Path layers

**Files:** `core/spec/.../Layer.kt` (`PathLayer` as `"path"`: `data: String` in a view box of `viewWidth` by `viewHeight` (default 100 by 100), `fill`, `stroke`, `bindings`, `resize`), `core/render/.../WidgetRenderer.kt`, `core/render/.../PathCache.kt`, `feature/editor/.../PathPresets.kt` (star, heart, wave, blob, arrow, ring), and the editor `LayerKind.PATH` and `withFrame` helpers for the new kind.

**Interfaces:** `object PathCache { fun parse(data: String): android.graphics.Path? }` (null for bad data; an LRU of 64 entries).

- [ ] Write the failing tests: goldens `path_star_stroke` (the preset star, filled and stroked), `badPathDataDrawsNothing`, `SpecJsonTest` round trip. `PathPresetsTest.everyPresetParses` (Robolectric).
- [ ] Run. Expected: FAIL. Implement: scale the path from the view box to the frame with a `Matrix`. Run. Expected: PASS.
- [ ] Commit: `feat: add path layers and path presets`.

### Task 3: Shadows, blend modes, and color filters

**Files:** `core/spec/.../Effects.kt` (`Shadow(color, dx, dy, blur)`; `enum Blend { NORMAL, MULTIPLY, SCREEN, OVERLAY, DARKEN, LIGHTEN, ADD, DIFFERENCE }`; `Filter(saturation: Float = 1f, brightness: Float = 0f, contrast: Float = 1f)`), and the fields `shadow: Shadow? = null`, `blend: Blend = NORMAL`, `filter: Filter? = null` on rect, ellipse, path, text, image, and group. `core/render/.../Effects.kt`.

- [ ] Write the failing tests: goldens `shadow_card`, `blend_multiply`, `filter_gray` (saturation 0), and `normalBlendIsUnchanged` (a spec with `blend = NORMAL` gives the same pixels as M3).
- [ ] Run. Expected: FAIL. Implement: a shadow draws the shape again with `BlurMaskFilter`, offset, below the layer. A blend or a filter draws the layer into a `saveLayer` whose paint has the `BlendMode` and the `ColorMatrixColorFilter`. Run. Expected: PASS.
- [ ] Commit: `feat: add shadows, blend modes, and color filters`.

### Task 4: Layer blur and backdrop blur

**Files:** `core/render/.../StackBlur.kt` (pure: `fun blur(pixels: IntArray, width: Int, height: Int, radius: Int)`), fields `blur: Float = 0f` and `backdropBlur: Float = 0f` on rect, ellipse, path, and image. `WidgetRenderer` draws a blurred layer into an offscreen bitmap and blurs it. For a backdrop blur it copies the pixels of the target bitmap under the frame, blurs them, and draws them clipped to the shape of the layer, before the layer itself.

- [ ] Write the failing tests: `StackBlurTest.flatImageStaysFlat`, `StackBlurTest.pointSpreads`, `blurIsClampedAndFast` (radius 500 on 1080x500 px: under 200 ms, and the result equals radius 50), goldens `layer_blur`, `backdrop_blur` (a frosted card over stripes).
- [ ] Run. Expected: FAIL. Implement. `draw(canvas, spec, placement)` gets an optional `target: Bitmap?`. `render` passes its bitmap. Without a target, a backdrop blur draws the layer only. Run. Expected: PASS.
- [ ] Commit: `feat: add layer blur and backdrop blur`.

### Task 5: Mask groups

**Files:** `GroupLayer.mask: Boolean = false`. With a mask, the first child is the mask: the group draws the other children, then the first child with `PorterDuff.Mode.DST_IN`. Editor: the layers panel shows the children of a group, indented; a person can select a child in the list; "Wrap in group", "Move out of group", and "Use as mask" actions.

- [ ] Write the failing tests: golden `mask_text_gradient` (a gradient rect masked by a text), `maskWithoutContentDrawsNothing`, `EditorModelTest.wrapInGroupKeepsPosition`, `EditorModelTest.moveOutOfGroupKeepsPosition`.
- [ ] Run. Expected: FAIL. Implement. `EditorModel` gets `wrapInGroup(id)`, `moveOutOfGroup(id)`, `setMask(groupId, on)`, and `update` and `select` find children too. Run. Expected: PASS.
- [ ] Commit: `feat: add mask groups and group actions in the editor`.

### Task 6: Pictures

**Files:** `ImageLayer` as `"image"`: `asset: String`, `fit: Fit = COVER` (`COVER`, `CONTAIN`, `FILL`), `cornerRadius`, effects. `core/render/.../ImageProvider.kt` (`fun interface ImageProvider { fun image(asset: String): Bitmap? }`). `WidgetRenderer(fonts, images: ImageProvider = ImageProvider { null })`. `app/.../media/MediaStore.kt` (`importImage(uri): String` copies, scales down to 2048 px, writes `files/images/<sha256 of bytes, 16 hex>.webp`, gives the asset id), and the editor `LayerKind.IMAGE` with the photo picker.

- [ ] Write the failing tests: golden `image_cover_rounded` (a 4x2 test bitmap made in the test), `missingImageDrawsNothing`, `MediaStoreTest.importScalesDownLargeImage` (a 4000x1000 bitmap gives 2048x512), `MediaStoreTest.sameBytesSameId`.
- [ ] Run. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: add picture layers and import pictures`.

### Task 7: Fonts

**Files:** copy the OFL fonts of `../Margin/core/theme/src/main/res/font/` and their license texts into `core/render/src/main/assets/`. `AssetFontProvider` maps `inter`, `fraunces`, `lora`, `nunito`, `space-grotesk`, `atkinson`, `jetbrains-mono`, `plex-mono`, and `user:<file>` to `files/fonts/<file>`. `app/.../media/MediaStore.kt` `importFont(uri): String`. Editor: a font picker in the text properties, with "Import a font".

- [ ] Write the failing tests: `bundledFontsLoad` (each name gives a typeface that differs from Inter, except Inter), `missingUserFontFallsBackToInter`, `MediaStoreTest.badFontIsRefused`.
- [ ] Run. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: bundle more fonts and import your own`.

### Task 8: Editor for the new properties

**Files:** `feature/editor/.../ui/PropertiesPanel.kt` (fill kinds radial and sweep with their fields; path data field with the parse error and the presets; an Effects section with shadow, blur, backdrop blur, blend mode, and filter sliders; image fit; font picker), `EditorScreen.kt` (`+ Path`, `+ Picture` in the add row).

- [ ] Build. Then on the emulator: make a widget with a sweep gradient ring, a star path, a picture with a shadow, a frosted card with a backdrop blur, and a gradient text mask. Save and place it. Compare the home screen with the editor.
- [ ] Commit: `feat: edit gradients, paths, effects, pictures, and fonts`.
- [ ] Record M4 in `PROGRESS.md`. Commit: `docs: record milestone 4 in PROGRESS.md`.

### Task 9: Release 0.4.0

- [ ] `versionCode = 4`, `versionName = "0.4.0"`. Commit: `chore: raise the version for the next release`.
- [ ] Add `## 0.4.0 (<date>)` to `CHANGELOG.md`. Update the README feature list and the TERMS font paragraph. Commit each document on its own.
- [ ] Stop for the push and the tag of the owner.
