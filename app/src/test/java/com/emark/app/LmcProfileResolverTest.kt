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
