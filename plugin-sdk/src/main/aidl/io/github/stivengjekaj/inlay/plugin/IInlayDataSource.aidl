// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.plugin;

import io.github.stivengjekaj.inlay.plugin.IInlayCallback;

// The binder that a plugin service returns from onBind.
interface IInlayDataSource {
    // The protocol version of the plugin. This file describes version 1.
    int protocolVersion();

    // Inlay registers a callback. The plugin sends its current values soon after.
    void register(IInlayCallback callback);

    void unregister(IInlayCallback callback);
}
