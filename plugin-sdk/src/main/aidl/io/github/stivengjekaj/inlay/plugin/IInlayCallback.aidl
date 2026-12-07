// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.plugin;

// Inlay gives this callback to a plugin. The plugin calls it with new values.
// The keys of the bundle are field names. A value is a String, a number, or a boolean.
oneway interface IInlayCallback {
    void onValues(in Bundle values);
}
