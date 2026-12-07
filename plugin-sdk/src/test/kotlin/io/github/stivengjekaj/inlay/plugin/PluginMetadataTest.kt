// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.plugin

import android.util.Xml
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PluginMetadataTest {
    private fun parse(xml: String): PluginMetadata? {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        return PluginMetadataParser.parse(parser)
    }

    @Test
    fun parsesFields() {
        val meta = parse(
            """<inlay-plugin namespace="moon" label="Moon">
                 <field name="phase" type="text" label="Phase"/>
                 <field name="illumination" type="number" label="Light"/>
                 <field name="waxing" type="boolean"/>
               </inlay-plugin>"""
        )
        assertEquals(
            PluginMetadata(
                "moon",
                "Moon",
                listOf(
                    Field("phase", FieldType.TEXT, "Phase"),
                    Field("illumination", FieldType.NUMBER, "Light"),
                    Field("waxing", FieldType.BOOLEAN, "waxing")
                )
            ),
            meta
        )
    }

    @Test
    fun badNamespaceIsRefused() {
        assertNull(parse("""<inlay-plugin namespace="Moon!" label="M"><field name="a" type="text"/></inlay-plugin>"""))
        assertNull(parse("""<inlay-plugin label="M"><field name="a" type="text"/></inlay-plugin>"""))
        assertNull(parse("""<inlay-plugin namespace="moon" label="M"><field name="a" type="color"/></inlay-plugin>"""))
        assertNull(parse("""<inlay-plugin namespace="moon" label="M"><field name="a b" type="text"/></inlay-plugin>"""))
        assertNull(parse("""<other namespace="moon"/>"""))
        assertNull(parse("""<inlay-plugin namespace="moon" label="M"></inlay-plugin>"""))
        val many = (1..PluginContract.MAX_FIELDS + 1).joinToString("") { """<field name="f$it" type="text"/>""" }
        assertNull(parse("""<inlay-plugin namespace="moon" label="M">$many</inlay-plugin>"""))
        assertNull(parse("""<inlay-plugin namespace="moon" label="M"><field name="a" type="text"/><field name="a" type="number"/></inlay-plugin>"""))
    }
}
