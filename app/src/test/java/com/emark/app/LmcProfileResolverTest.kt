package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LmcProfileResolverTest {

    private fun parameter(key: String, value: String = "1") =
        LmcXmlParameter(key = key, type = "string", value = value)

    @Test
    fun resolvesExactSuffixForEverySupportedProfile() {
        val keys = setOf(
            "lib_contrast_key",
            "lib_contrast_key_2",
            "lib_contrast_key_3",
            "lib_contrast_key_4",
            "lib_contrast_key_5",
            "lib_contrast_key_front",
            "lib_contrast_key_tele",
            "lib_contrast_key_wide",
            "lib_contrast_key_id4",
            "lib_contrast_key_id5"
        )

        val expected = mapOf(
            LmcCameraProfile.MAIN to "lib_contrast_key",
            LmcCameraProfile.AUX_1 to "lib_contrast_key_2",
            LmcCameraProfile.AUX_2 to "lib_contrast_key_3",
            LmcCameraProfile.AUX_3 to "lib_contrast_key_4",
            LmcCameraProfile.AUX_4 to "lib_contrast_key_5",
            LmcCameraProfile.FRONT to "lib_contrast_key_front",
            LmcCameraProfile.TELE to "lib_contrast_key_tele",
            LmcCameraProfile.WIDE to "lib_contrast_key_wide",
            LmcCameraProfile.ID4 to "lib_contrast_key_id4",
            LmcCameraProfile.ID5 to "lib_contrast_key_id5"
        )

        expected.forEach { (profile, key) ->
            assertEquals(key, LmcProfileResolver.resolveExactKey("lib_contrast_key", profile, keys))
        }
    }

    @Test
    fun missingProfileDoesNotFallBackToMainOrAnotherLens() {
        val keys = setOf("lib_contrast_key", "lib_contrast_key_3")

        assertNull(LmcProfileResolver.resolveExactKey("lib_contrast_key", LmcCameraProfile.AUX_1, keys))
        assertNull(LmcProfileResolver.resolveExactKey("lib_contrast_key", LmcCameraProfile.FRONT, keys))
        assertNull(LmcProfileResolver.resolveExactKey("lib_contrast_key", LmcCameraProfile.TELE, keys))
    }

    @Test
    fun keyLookupIsCaseInsensitiveAndReturnsOriginalImportedKey() {
        val keys = setOf("LIB_CONTRAST_KEY_2")

        assertEquals(
            "LIB_CONTRAST_KEY_2",
            LmcProfileResolver.resolveExactKey("lib_contrast_key", LmcCameraProfile.AUX_1, keys)
        )
    }


    @Test
    fun profileParameterSetsNeverMixValuesAcrossLenses() {
        val imported = listOf(
            parameter("lib_contrast_key", "main-value"),
            parameter("lib_contrast_key_2", "aux1-value"),
            parameter("lib_contrast_key_3", "aux2-value"),
            parameter("lib_contrast_key_4", "aux3-value"),
            parameter("lib_contrast_key_5", "aux4-value"),
            parameter("lib_contrast_key_front", "front-value"),
            parameter("lib_contrast_key_tele", "tele-value"),
            parameter("lib_contrast_key_wide", "wide-value"),
            parameter("lib_contrast_key_id4", "id4-value"),
            parameter("lib_contrast_key_id5", "id5-value")
        )

        val expected = mapOf(
            LmcCameraProfile.MAIN to "main-value",
            LmcCameraProfile.AUX_1 to "aux1-value",
            LmcCameraProfile.AUX_2 to "aux2-value",
            LmcCameraProfile.AUX_3 to "aux3-value",
            LmcCameraProfile.AUX_4 to "aux4-value",
            LmcCameraProfile.FRONT to "front-value",
            LmcCameraProfile.TELE to "tele-value",
            LmcCameraProfile.WIDE to "wide-value",
            LmcCameraProfile.ID4 to "id4-value",
            LmcCameraProfile.ID5 to "id5-value"
        )

        expected.forEach { (profile, expectedValue) ->
            val resolved = LmcProfileResolver.resolveProfileParameters(imported, profile)
            assertEquals(listOf(expectedValue), resolved.map { it.value })
        }
    }

    @Test
    fun profileFilteringRequiresRecognizedKeySuffixBoundary() {
        val imported = listOf(
            parameter("lib_contrast_key", "main"),
            parameter("lib_contrast_key_2", "aux1"),
            parameter("pref_video_mode_2", "ordinary-numbered-setting"),
            parameter("custom_front", "ordinary-front-setting")
        )

        assertEquals(
            listOf("main", "ordinary-numbered-setting", "ordinary-front-setting"),
            LmcProfileResolver.resolveProfileParameters(imported, LmcCameraProfile.MAIN).map { it.value }
        )
        assertEquals(
            listOf("aux1"),
            LmcProfileResolver.resolveProfileParameters(imported, LmcCameraProfile.AUX_1).map { it.value }
        )
        assertEquals(
            emptyList<LmcXmlParameter>(),
            LmcProfileResolver.resolveProfileParameters(imported, LmcCameraProfile.FRONT)
        )
    }

    @Test
    fun profileParameterSetDoesNotBorrowMainOrOtherLensWhenMissing() {
        val imported = listOf(
            parameter("lib_contrast_key", "main-value"),
            parameter("lib_contrast_key_3", "aux2-value")
        )

        assertEquals(
            emptyList<LmcXmlParameter>(),
            LmcProfileResolver.resolveProfileParameters(imported, LmcCameraProfile.AUX_1)
        )
        assertEquals(
            listOf("main-value"),
            LmcProfileResolver.resolveProfileParameters(imported, LmcCameraProfile.MAIN).map { it.value }
        )
    }

    @Test
    fun detectsLmcAgcAndUnknownSchemas() {
        assertEquals(
            LmcXmlSchema.LMC_STYLE,
            LmcProfileResolver.detectSchema(listOf(parameter("lib_saturation_key_2")))
        )
        assertEquals(
            LmcXmlSchema.AGC_PROFILE_STYLE,
            LmcProfileResolver.detectSchema(listOf(parameter("lib_saturation_key_p7_0")))
        )
        assertEquals(
            LmcXmlSchema.UNKNOWN,
            LmcProfileResolver.detectSchema(listOf(parameter("unrelated_setting")))
        )
    }

    @Test
    fun agcSchemaTakesPrecedenceWhenBothPatternsArePresent() {
        assertEquals(
            LmcXmlSchema.AGC_PROFILE_STYLE,
            LmcProfileResolver.detectSchema(
                listOf(
                    parameter("lib_saturation_key_2"),
                    parameter("lib_contrast_black_key_p2_0")
                )
            )
        )
    }
}
