<div align="center">
  <a href="../README.md"><img src="assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Plugins

A plugin is a separate app that gives values to Inlay widgets. A widget reads
a plugin field as `plugin.<namespace>.<field>`, the same as a built-in source.
A plugin gives data only. It does not draw.

You can build a plugin with the library `:plugin-sdk`, or without it from this
description. The library is GPL-3.0, so a plugin that links it is GPL-3.0 too.
The sample plugin in `sample-plugin/` gives the moon phase.

## How Inlay finds a plugin

A plugin declares a service with:

- the intent action `io.github.stivengjekaj.inlay.action.DATA_SOURCE`,
- the permission `io.github.stivengjekaj.inlay.permission.BIND_DATA_SOURCE`,
- a meta-data entry `io.github.stivengjekaj.inlay.plugin` that points to an
  XML file.

```xml
<service
    android:name=".MoonService"
    android:exported="true"
    android:permission="io.github.stivengjekaj.inlay.permission.BIND_DATA_SOURCE">
    <intent-filter>
        <action android:name="io.github.stivengjekaj.inlay.action.DATA_SOURCE" />
    </intent-filter>
    <meta-data
        android:name="io.github.stivengjekaj.inlay.plugin"
        android:resource="@xml/inlay_plugin" />
</service>
```

Inlay declares the permission with the signature level. Only Inlay holds it,
so no other app can bind your service. Inlay ignores a service that does not
require the permission.

## The metadata file

```xml
<inlay-plugin namespace="moon" label="Moon phase">
    <field name="phase" type="text" label="The name of the phase" />
    <field name="illumination" type="number" label="The lit part, 0 to 1" />
    <field name="age" type="number" label="Days since the new moon" />
</inlay-plugin>
```

- `namespace` and each field `name`: a lower case letter, then at most 23
  lower case letters or digits.
- `type`: `text`, `number`, or `boolean`.
- At least 1 field and at most 32 fields. Two fields cannot have one name.
- `label` is optional. Inlay shows it on the Plugins screen and in the source
  picker of the editor.

A file with a fault makes Inlay ignore the plugin. When two plugins use one
namespace, Inlay keeps the plugin whose package name comes first.

## The AIDL interface

The service returns an `IInlayDataSource` binder from `onBind`. The two files
are in `plugin-sdk/src/main/aidl/io/github/stivengjekaj/inlay/plugin/`.

```aidl
interface IInlayDataSource {
    int protocolVersion();
    void register(IInlayCallback callback);
    void unregister(IInlayCallback callback);
}

oneway interface IInlayCallback {
    void onValues(in Bundle values);
}
```

- `protocolVersion` gives `1`.
- After `register`, send the current values soon. Then send new values when
  they change. Keep the callbacks in a `RemoteCallbackList`.
- The keys of the bundle are field names. A value is a `String`, a number
  (`double`, `float`, `int`, or `long`), or a `boolean`.

## The rules for values

Inlay applies these rules to each bundle:

- It keeps only the declared fields.
- A text has at most 500 characters.
- A number must be finite. Inlay drops NaN and infinity.
- Inlay drops a value of the wrong type.
- Each bundle replaces all values of the plugin. Send all fields each time.

## When Inlay binds a plugin

- A plugin is off until the person turns it on in **Plugins**.
- Inlay binds a plugin only when it is on and a widget reads it. It unbinds
  the plugin when no widget reads it.
- One plugin causes at most one widget update each 30 seconds. Values that
  come sooner wait and go out together.
- A process that Android stopped binds the plugins again at its next update,
  at the latest after 15 minutes.

If your values change while Inlay is not bound, send this broadcast. It has no
data. Inlay updates its widgets, and the update binds your plugin again. Inlay
answers it at most once each 30 seconds.

```kotlin
context.sendBroadcast(
    Intent(PluginContract.ACTION_CHANGED).setPackage(PluginContract.INLAY_PACKAGE)
)
```

Add `<queries><package android:name="io.github.stivengjekaj.inlay" /></queries>`
to your manifest, so that your app can see Inlay.

## With the library

```kotlin
class MoonService : InlayPluginService() {
    override fun metadata() = PluginMetadata(
        "moon",
        "Moon phase",
        listOf(Field("phase", FieldType.TEXT, "The name of the phase"))
    )

    override fun onFirstClient() {
        push(mapOf("phase" to "Full moon"))
    }
}
```

`InlayPluginService` keeps the callbacks, sends the last values to a new
client, and checks the permission of the caller. `onFirstClient` and
`onLastClientGone` tell you when to start and stop your own work.
