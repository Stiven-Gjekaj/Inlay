// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.plugin

/** The fixed names and limits of the plugin protocol. docs/plugins.md describes them. */
object PluginContract {
    /** The intent action of a plugin service. */
    const val ACTION = "io.github.stivengjekaj.inlay.action.DATA_SOURCE"

    /** The name of the meta-data entry that points to the XML metadata file of the service. */
    const val METADATA = "io.github.stivengjekaj.inlay.plugin"

    /** The service must require this permission. Only Inlay holds it. */
    const val PERMISSION = "io.github.stivengjekaj.inlay.permission.BIND_DATA_SOURCE"

    /** A plugin sends this broadcast to Inlay when it has new values and Inlay is not bound. */
    const val ACTION_CHANGED = "io.github.stivengjekaj.inlay.action.PLUGIN_CHANGED"

    /** The package of Inlay, the target of [ACTION_CHANGED]. */
    const val INLAY_PACKAGE = "io.github.stivengjekaj.inlay"

    const val PROTOCOL = 1
    const val MAX_FIELDS = 32
    const val MAX_TEXT = 500

    /** A namespace or a field name: a lower case letter, then at most 23 lower case letters or digits. */
    val NAME = Regex("[a-z][a-z0-9]{0,23}")
}
