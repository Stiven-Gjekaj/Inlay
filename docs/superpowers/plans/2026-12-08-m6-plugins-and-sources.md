# M6 Plugins and Sources Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Plugin apps send values to widgets through AIDL. A list layer shows rows natively. Three more built-in sources: now playing, device, and weather.

**Architecture:** A new GPL-3.0 library `:plugin-sdk` holds the AIDL files, the protocol names, the value rules, and a base service. The host in `:core:sources` finds plugins, keeps their last values, and limits their updates. `:app` binds the plugins that widgets read and that the person turned on. A plugin value is a name `plugin.<namespace>.<field>`. A new sample app `:sample-plugin` sends the moon phase. The list layer is a native `ListView` with `RemoteCollectionItems`; each row is a small bitmap that `WidgetRenderer` draws from a row template.

**Tech Stack:** as M5. AIDL (`buildFeatures.aidl`). `NotificationListenerService` and `MediaSessionManager`. `HttpURLConnection` and kotlinx.serialization for Open-Meteo.

**Spec:** `docs/superpowers/specs/2026-12-07-inlay-design.md` (sections 7.1, 7.4, 7.5, 7.6)

## Global Constraints

- All earlier constraints hold.
- `:plugin-sdk` and `:sample-plugin` are GPL-3.0. Each source file has the SPDX line `GPL-3.0-or-later`.
- The intent action is `io.github.stivengjekaj.inlay.action.DATA_SOURCE`. The metadata name is `io.github.stivengjekaj.inlay.plugin`. The plugin service must require the permission `io.github.stivengjekaj.inlay.permission.BIND_DATA_SOURCE`, which Inlay declares with `protectionLevel="signature"`.
- A plugin is off until the person turns it on. A plugin that is off is never bound.
- A plugin value is data only: text of at most 500 characters, a finite number, or true or false. At most 32 fields. The host drops all other values.
- One plugin causes at most one widget update each 30 seconds. Later values wait and go out together.
- Weather is off by default. With weather off, the app makes no weather request. The two hosts are `api.open-meteo.com` and `geocoding-api.open-meteo.com`, with HTTPS only.
- Now playing needs notification access. The app asks for it only from a widget that reads `media`.
- A list shows at most 20 rows.

## Review Focus

1. A plugin that sends a 1 MB text, a NaN, a nested bundle, or 1000 fields: the host keeps only the valid fields, and nothing fails. Test: Task 1 `badValuesAreDropped`.
2. A plugin that sends values 100 times in one second: one widget update now, one after 30 seconds. Test: Task 2 `burstGivesTwoUpdates`.
3. A person uninstalls a plugin while a widget reads it: the values become `none`, and the bindings keep their constants. Test: Task 2 `missingPluginGivesNone`.
4. An Open-Meteo answer with missing fields, or no network: the source keeps the last good values and says `weather.stale`. Tests: Task 7 `missingFieldsKeepOldValues`, `oldDataIsStale`.
5. A list source with 500 rows: the list shows 20, and the bitmaps stay inside the budget. Test: Task 4 `listIsCappedAt20`.

---

### Task 1: The plugin SDK

**Files:** module `:plugin-sdk` (Android library, namespace `io.github.stivengjekaj.inlay.plugin`, `aidl = true`): `src/main/aidl/.../IInlayDataSource.aidl`, `IInlayCallback.aidl`, `PluginContract.kt`, `PluginValues.kt`, `PluginMetadata.kt`, `InlayPluginService.kt`, `LICENSE` (a copy of the root GPL-3.0). Tests: `PluginValuesTest.kt`, `PluginMetadataTest.kt` (Robolectric).

**Interfaces:**
- `interface IInlayDataSource { int protocolVersion(); void register(IInlayCallback callback); void unregister(IInlayCallback callback); }`
- `oneway interface IInlayCallback { void onValues(in Bundle values); }`
- `object PluginContract { const val ACTION; const val METADATA; const val PERMISSION; const val PROTOCOL = 1; const val MAX_FIELDS = 32; const val MAX_TEXT = 500 }`
- `enum class FieldType { TEXT, NUMBER, BOOLEAN }`. `data class Field(val name: String, val type: FieldType, val label: String)`. `data class PluginMetadata(val namespace: String, val label: String, val fields: List<Field>)`.
- `object PluginMetadataParser { fun parse(parser: XmlPullParser): PluginMetadata? }`: the XML is `<inlay-plugin namespace="moon" label="Moon"><field name="phase" type="text" label="Phase"/></inlay-plugin>`. A namespace and a field name match `[a-z][a-z0-9]{0,23}`. Null for a bad file.
- `object PluginValues { fun clean(bundle: Bundle, metadata: PluginMetadata): Map<String, Any> }`: keys are field names, values are `String`, `Double`, or `Boolean`, each of the declared type.
- `abstract class InlayPluginService : Service`: `abstract fun metadata(): PluginMetadata`; `fun push(values: Map<String, Any>)` sends to all registered callbacks (a `RemoteCallbackList`); `open fun onFirstClient()`, `open fun onLastClientGone()`.

- [ ] Write the failing tests: `parsesFields`, `badNamespaceIsRefused`, `badValuesAreDropped` (a 1 MB text, NaN, a nested bundle, a wrong type, an undeclared field, 1000 fields), `goodValuesPass`.
- [ ] Run `./gradlew :plugin-sdk:testDebugUnitTest`. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: add the plugin SDK with the AIDL protocol`.

### Task 2: The plugin host

**Files:** `core/sources/.../plugin/PluginRegistry.kt`, `PluginCache.kt`, `RateLimiter.kt`, `PluginSource.kt`. `:core:sources` depends on `:plugin-sdk`. Tests: `PluginRegistryTest.kt` (Robolectric `ShadowPackageManager`), `RateLimiterTest.kt`, `PluginSourceTest.kt`.

**Interfaces:**
- `data class PluginInfo(val component: ComponentName, val metadata: PluginMetadata, val appLabel: String)`.
- `class PluginRegistry(context) { fun find(): List<PluginInfo> }`: services for the action that require the permission and have valid metadata. Two plugins with one namespace: the first by package name wins.
- `class PluginCache { fun put(namespace: String, values: Map<String, Any>); fun get(namespace: String): Map<String, Any>; fun clear(namespace: String) }`, thread safe, in memory.
- `class RateLimiter(private val intervalMillis: Long = 30_000, private val now: () -> Long) { fun offer(key: String): Decision }` with `sealed interface Decision { data object Now; data class Later(val atMillis: Long); data object AlreadyWaiting }`.
- `class PluginSource(private val installed: () -> Set<String>, private val cache: PluginCache) : DataSource`: namespace `plugin`; names `plugin.<ns>.<field>` and `plugin.<ns>.available` (true or false).

- [ ] Write the failing tests: `findsDeclaredPlugin`, `pluginWithoutPermissionIsIgnored`, `burstGivesTwoUpdates` (100 offers in one second: one `Now`, one `Later` at +30 s, then `AlreadyWaiting`), `valuesHaveFullNames`, `missingPluginGivesNone`.
- [ ] Run `./gradlew :core:sources:testDebugUnitTest`. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: find plugins and keep their values`.

### Task 3: Plugins in the app

**Files:** `app/.../plugin/PluginStore.kt` (the enabled namespaces in prefs), `app/.../plugin/PluginConnections.kt` (binds each enabled plugin that a widget reads, keeps the callback, writes the cache, asks the rate limiter, and updates all widgets), `app/.../plugin/PluginWakeReceiver.kt` (the exported action `io.github.stivengjekaj.inlay.action.PLUGIN_CHANGED` with the package name: it binds that plugin again if it is on), `app/.../plugin/PluginsScreen.kt` (the plugins on the device, their fields, a switch each), the manifest (`<permission>`, `<queries>`), `UpdatePlan.plugins: Set<String>`, `Sources` (adds `PluginSource`), `UpdateScheduler` (binds at each update while `plugins` is not empty). Tests: `UpdatePlanTest.pluginNamespaces`, `PluginStoreTest.offByDefault`.

- [ ] Write the failing tests. Run `./gradlew :app:testGithubDebugUnitTest`. Expected: FAIL.
- [ ] Implement. Run. Expected: PASS.
- [ ] Commit: `feat: bind enabled plugins and update widgets from them`.

### Task 4: List layers

**Files:** `core/spec/.../Layer.kt` (`ListLayer` as `"list"`: `source: String`, `rowHeight: Float`, `row: List<Layer>`, `divider: ArgbColor? = null`; row layers read `item.*`), `core/sources/.../DataSource.kt` (`fun lists(): Map<String, List<Map<String, Value>>> = emptyMap()` and `Snapshot.list(name)`), `CalendarSource` (`calendar.events`: up to 20 events, each with `title`, `time`, `allDay`, `minutesUntil`, `begin`, `end`), `core/render/.../WidgetRenderer.kt` (`fun renderRow(spec, list, item, widthPx): Bitmap`; in the bitmap of the widget, a list draws nothing, but in the editor it draws the first rows), `core/remote/.../RemoteBuilder.kt` (`inlay_native_list.xml`: a `ListView` at the frame; `setRemoteAdapter` with `RemoteCollectionItems` of `ImageView` rows; a row tap opens Inlay), `BitmapBudget` (the rows count). Tests: `SpecJsonTest` round trip, golden `list_rows`, `listIsCappedAt20`, `CalendarSourceTest.eventsList`, `BinderTest.itemScope`.

- [ ] Write the failing tests. Run the module tests. Expected: FAIL.
- [ ] Implement. Run. Expected: PASS.
- [ ] Commit: `feat: add list layers with native rows`.

### Task 5: Now playing

**Files:** `core/sources/.../MediaSource.kt` (`data class MediaInfo(val title: String, val artist: String, val album: String, val playing: Boolean, val app: String)`; names `media.title`, `.artist`, `.album`, `.playing`, `.app`, `.active`, `media.permission`), `app/.../media/MediaListener.kt` (a `NotificationListenerService`: active sessions, the top controller, its callbacks, the album art kept in memory as the image asset `media:art`), `TapAction.Media(command)` with `play_pause`, `next`, `previous` (a receiver sends the command to the top controller), the editor tap action picker. Tests: `MediaSourceTest` (`playingInfo`, `noSessionGivesInactive`, `noAccessGivesNoPermission`), `TapIntentsTest.mediaCommand`, `SpecJsonTest` round trip.

- [ ] Write the failing tests. Run. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: add the now playing source and media taps`.

### Task 6: Device

**Files:** `core/sources/.../DeviceSource.kt`: `device.storageFree`, `device.storageTotal` (GB, one decimal), `device.memoryFree`, `device.memoryTotal` (GB), `device.network` (`'wifi'`, `'cellular'`, `'ethernet'`, `'none'`), `device.ringer` (`'normal'`, `'vibrate'`, `'silent'`), `device.model`. Readers come in as lambdas, so the test builds them. `app/.../widget/WakeReceivers.kt`: a runtime receiver for the ringer, registered while the app process runs. Tests: `DeviceSourceTest` (`bytesBecomeGigabytes`, `ringerNames`, `noNetworkIsNone`).

- [ ] Write the failing tests. Run. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: add the device source`.

### Task 7: Weather

**Files:** `core/sources/.../weather/OpenMeteo.kt` (`fun forecastUrl(lat, lon, fahrenheit): String`, `fun parse(json: String): Weather?`, `fun searchUrl(name): String`, `fun parsePlaces(json): List<Place>`), `WeatherSource.kt` (`weather.temp`, `.high`, `.low`, `.code`, `.text`, `.isDay`, `.humidity`, `.wind`, `.place`, `.updated`, `.stale` after 3 hours), `app/.../weather/WeatherStore.kt` (on or off, place, unit, the last `Weather`), `app/.../weather/WeatherWorker.kt` (each hour on a network; nothing when off), `app/.../weather/WeatherScreen.kt` (switch, place search, unit), `INTERNET` in the main manifest. Tests: `OpenMeteoTest` (`parsesCurrentAndDaily`, `missingFieldsKeepOldValues`, `urlsUseHttps`, `codeText`), `WeatherSourceTest.oldDataIsStale`, `WeatherStoreTest.offByDefault`.

- [ ] Write the failing tests. Run. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: add the weather source from Open-Meteo`.

### Task 8: The sample plugin

**Files:** module `:sample-plugin` (application `io.github.stivengjekaj.inlay.sample.moon`, GPL-3.0): `MoonService : InlayPluginService` (namespace `moon`: `phase` text, `illumination` number, `age` number; it pushes on the first client and each hour while bound), `Moon.kt` (`fun moonAt(millis: Long): MoonState`), `res/xml/inlay_plugin.xml`. Tests: `MoonTest` (`newMoonOn2000Jan6`, `fullMoonHalfCycleLater`).

- [ ] Write the failing tests. Run `./gradlew :sample-plugin:testDebugUnitTest`. Expected: FAIL. Implement. Run. Expected: PASS.
- [ ] Commit: `feat: add the moon phase sample plugin`.

### Task 9: Editor and device check

**Files:** `References.kt` (media, device, weather, plugin names of enabled plugins), `EditorScreen.kt` (`+ List`), `PropertiesPanel.kt` (list source, row height, row layers through the layers panel), gallery menu entries "Plugins" and "Weather", samples `now_playing.json`, `agenda_list.json`, `weather_card.json`.

- [ ] Build. On the emulator: install the sample plugin, turn it on, place a widget that reads `plugin.moon.phase`; place the agenda list and scroll it; play media and check now playing; turn weather on, pick a place, and check the card.
- [ ] Commit: `feat: edit lists and read the new sources in the editor`.
- [ ] Record M6 in `PROGRESS.md`. Commit: `docs: record milestone 6 in PROGRESS.md`.

### Task 10: Release 0.6.0

- [ ] `versionCode = 6`, `versionName = "0.6.0"`. Commit: `chore: raise the version for the next release`.
- [ ] Write `docs/plugins.md` (the AIDL files, the metadata format, the permission, the wake broadcast, the value rules). Add the new sources to `docs/expressions.md`. Add `## 0.6.0 (<date>)` to `CHANGELOG.md`. Commit each document on its own.
- [ ] Stop for the push and the tag of the owner.
