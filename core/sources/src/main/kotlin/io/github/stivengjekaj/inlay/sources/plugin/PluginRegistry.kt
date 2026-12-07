package io.github.stivengjekaj.inlay.sources.plugin

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import io.github.stivengjekaj.inlay.plugin.PluginContract
import io.github.stivengjekaj.inlay.plugin.PluginMetadata
import io.github.stivengjekaj.inlay.plugin.PluginMetadataParser
import org.xmlpull.v1.XmlPullParser

data class PluginInfo(val component: ComponentName, val metadata: PluginMetadata, val appLabel: String)

/**
 * Finds the plugin services on the device. A service counts only when it requires [PluginContract.PERMISSION]
 * and has valid metadata. When two plugins use one namespace, the first by package name wins.
 */
class PluginRegistry(
    private val context: Context,
    private val metadataXml: (ServiceInfo) -> XmlPullParser? = { it.loadXmlMetaData(context.packageManager, PluginContract.METADATA) }
) {
    fun find(): List<PluginInfo> {
        val pm = context.packageManager
        val services = pm.queryIntentServices(Intent(PluginContract.ACTION), PackageManager.GET_META_DATA)
            .mapNotNull { it.serviceInfo }
            .filter { it.permission == PluginContract.PERMISSION && it.packageName != context.packageName }
            .sortedWith(compareBy({ it.packageName }, { it.name }))
        val seen = HashSet<String>()
        return services.mapNotNull { info ->
            val metadata = runCatching { metadataXml(info)?.let(PluginMetadataParser::parse) }.getOrNull() ?: return@mapNotNull null
            if (!seen.add(metadata.namespace)) return@mapNotNull null
            val label = runCatching { info.applicationInfo.loadLabel(pm).toString() }.getOrDefault(info.packageName)
            PluginInfo(ComponentName(info.packageName, info.name), metadata, label)
        }
    }
}
