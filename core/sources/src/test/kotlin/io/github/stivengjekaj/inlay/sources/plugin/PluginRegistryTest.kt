package io.github.stivengjekaj.inlay.sources.plugin

import android.content.ComponentName
import android.content.Context
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.ServiceInfo
import android.os.Bundle
import android.util.Xml
import androidx.test.core.app.ApplicationProvider
import io.github.stivengjekaj.inlay.plugin.FieldType
import io.github.stivengjekaj.inlay.plugin.PluginContract
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PluginRegistryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val moonXml = """<inlay-plugin namespace="moon" label="Moon"><field name="phase" type="text"/></inlay-plugin>"""

    private fun addService(pkg: String, permission: String?, xml: String?) {
        val component = ComponentName(pkg, "$pkg.Service")
        val info = ServiceInfo().apply {
            packageName = pkg
            name = component.className
            this.permission = permission
            exported = true
            metaData = Bundle().apply { if (xml != null) putString(PluginContract.METADATA, "xml") }
            applicationInfo = ApplicationInfo().apply { packageName = pkg }
        }
        val pm = shadowOf(context.packageManager)
        pm.addOrUpdateService(info)
        pm.addIntentFilterForService(component, IntentFilter(PluginContract.ACTION))
        if (xml != null) xmls[pkg] = xml
    }

    private val xmls = mutableMapOf<String, String>()
    private fun registry() = PluginRegistry(context) { service: ServiceInfo ->
        xmls[service.packageName]?.let { xml -> Xml.newPullParser().apply { setInput(StringReader(xml)) } }
    }

    @Test
    fun findsDeclaredPlugin() {
        addService("com.example.moon", PluginContract.PERMISSION, moonXml)
        val found = registry().find()
        assertEquals(1, found.size)
        assertEquals("moon", found[0].metadata.namespace)
        assertEquals(FieldType.TEXT, found[0].metadata.fields[0].type)
        assertEquals(ComponentName("com.example.moon", "com.example.moon.Service"), found[0].component)
    }

    @Test
    fun pluginWithoutPermissionIsIgnored() {
        addService("com.example.open", null, moonXml)
        addService("com.example.other", "android.permission.INTERNET", moonXml)
        assertEquals(emptyList<PluginInfo>(), registry().find())
    }

    @Test
    fun pluginWithBadMetadataIsIgnored() {
        addService("com.example.bad", PluginContract.PERMISSION, "<inlay-plugin/>")
        addService("com.example.none", PluginContract.PERMISSION, null)
        assertEquals(emptyList<PluginInfo>(), registry().find())
    }

    @Test
    fun sameNamespaceFirstPackageWins() {
        addService("com.b.moon", PluginContract.PERMISSION, moonXml)
        addService("com.a.moon", PluginContract.PERMISSION, moonXml)
        val found = registry().find()
        assertEquals(listOf("com.a.moon"), found.map { it.component.packageName })
    }
}
