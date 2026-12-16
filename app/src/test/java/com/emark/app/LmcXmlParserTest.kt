package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.kxml2.io.KXmlParser
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

class LmcXmlParserTest {

    private class TestPullParser : KXmlParser() {
        override fun setFeature(name: String?, state: Boolean) {
            // KXmlParser in the JVM test dependency does not expose Android's docdecl feature.
            // The production Android parser still explicitly disables document declarations.
            if (name == XmlPullParser.FEATURE_PROCESS_DOCDECL && !state) return
            super.setFeature(name, state)
        }
    }

    @Test
    fun parsesValidPreferencesXmlAndKeepsSetItemsSeparate() {
        val xml = """
            <map>
                <string name="lib_saturation_key">1.25</string>
                <set name="lib_modes_key">
                    <string>night</string>
                    <string>portrait</string>
                </set>
            </map>
        """.trimIndent()

        val parameters = LmcXmlArchive.parseParameters(xml, TestPullParser())

        assertEquals(2, parameters.size)
        assertEquals("1.25", parameters.first { it.key == "lib_saturation_key" }.value)
        assertEquals(
            listOf("night", "portrait"),
            parameters.first { it.key == "lib_modes_key" }.items
        )
    }

    @Test
    fun rejectsMalformedXmlInsteadOfReturningPartialParameters() {
        val malformedXml = """
            <map>
                <string name="lib_saturation_key">1.25</string>
                <string name="lib_contrast_key">0.8</map>
        """.trimIndent()

        try {
            LmcXmlArchive.parseParameters(malformedXml, TestPullParser())
            throw AssertionError("Malformed XML must be rejected")
        } catch (expected: XmlPullParserException) {
            assertTrue(expected.message.orEmpty().isNotBlank())
        }
    }

    @Test
    fun rejectsUnclosedXmlDocument() {
        val malformedXml = "<map><string name=\"lib_saturation_key\">1.25</string>"

        try {
            LmcXmlArchive.parseParameters(malformedXml, TestPullParser())
            throw AssertionError("Unclosed XML document must be rejected")
        } catch (expected: XmlPullParserException) {
            assertTrue(expected.message.orEmpty().isNotBlank())
        }
    }
}
