package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LmcFilterImportMapperTest {
    private fun p(key: String, value: String) =
        LmcXmlParameter(key = key, type = "string", value = value)

    @Test
    fun mapsOnlyExplicitlyRecognizedNumericKeys() {
        val result = LmcFilterImportMapper.map(
            listOf(
                p("lib_contrast", "1.2"),
                p("lib_saturation", "1.4"),
                p("lib_gpu_warmth", "-0.2"),
                p("lib_gpu_tint", "0.15"),
                p("red_key_main", "1.1"),
                p("green_key_main", "0.9"),
                p("blue_key_main", "1.2"),
                p("rr_0_key", "1.3"),
                p("unknown_vendor_key", "99")
            )
        )

        assertEquals(8, result.recognized)
        assertEquals(1, result.skipped)
        assertEquals(1.2f, result.config.contrast, 0.0001f)
        assertEquals(1.4f, result.config.saturation, 0.0001f)
        assertEquals(-0.2f, result.config.warmth, 0.0001f)
        assertEquals(0.15f, result.config.tint, 0.0001f)
        assertEquals(1.1f, result.config.redGain, 0.0001f)
        assertEquals(0.9f, result.config.greenGain, 0.0001f)
        assertEquals(1.2f, result.config.blueGain, 0.0001f)
        assertEquals(1.3f, result.config.colorRr, 0.0001f)
        assertFalse(result.recognizedKeys.contains("unknown_vendor_key"))
    }

    @Test
    fun clampsRecognizedNumericValuesToSafeRanges() {
        val result = LmcFilterImportMapper.map(
            listOf(
                p("lib_contrast", "9"),
                p("lib_saturation", "-2"),
                p("lib_gpu_warmth", "2"),
                p("red_key_main", "0"),
                p("rr_0_key", "99")
            )
        )

        assertEquals(1.4f, result.config.contrast, 0.0001f)
        assertEquals(0f, result.config.saturation, 0.0001f)
        assertEquals(0.3f, result.config.warmth, 0.0001f)
        assertEquals(0.5f, result.config.redGain, 0.0001f)
        assertEquals(4f, result.config.colorRr, 0.0001f)
        assertEquals(5, result.recognized)
    }

    @Test
    fun decodesOnlyVerifiedLittleEndianContrastHexPayload() {
        // 0.1 as IEEE-754 double, little-endian.
        val result = LmcFilterImportMapper.map(
            listOf(
                p("lib_contrast_1_key", "9A9999999999B93F"),
                p("lib_saturation", "3F800000"),
                p("unknown_key", "9A9999999999B93F")
            )
        )

        assertEquals(1.1f, result.config.contrast, 0.0001f)
        assertEquals(1, result.recognized)
        assertEquals(2, result.skipped)
    }

    @Test
    fun rejectsMalformedOutOfRangeAndUnsupportedHexPayloads() {
        val result = LmcFilterImportMapper.map(
            listOf(
                p("lib_contrast_1_key", "not-hex-or-number"),
                p("lib_contrast_1_key", "000000000000F03F"),
                p("lib_saturation", "3F800000"),
                p("lib_warmth", "NaN"),
                p("unknown_key", "1.0")
            )
        )

        assertEquals(0, result.recognized)
        assertEquals(5, result.skipped)
        assertEquals(1f, result.config.contrast, 0.0001f)
        assertEquals(1f, result.config.saturation, 0.0001f)
    }

    @Test
    fun keepsSecondaryLensProfilesOutOfMainCameraMapping() {
        val result = LmcFilterImportMapper.map(
            listOf(
                p("red_key_wide", "1.4"),
                p("green_key_2", "1.3"),
                p("blue_key_tele", "1.2"),
                p("rr_1_key", "2.0")
            )
        )

        assertEquals(0, result.recognized)
        assertEquals(4, result.skipped)
        assertEquals(1f, result.config.redGain, 0.0001f)
        assertEquals(1f, result.config.greenGain, 0.0001f)
        assertEquals(1f, result.config.blueGain, 0.0001f)
        assertEquals(1f, result.config.colorRr, 0.0001f)
    }

    @Test
    fun duplicateRecognizedKeysUseFirstImportedValue() {
        val result = LmcFilterImportMapper.map(
            listOf(p("lib_contrast", "1.1"), p("LIB_CONTRAST", "1.3"))
        )

        assertEquals(1, result.recognized)
        assertEquals(1, result.skipped)
        assertEquals(1.1f, result.config.contrast, 0.0001f)
    }

    @Test
    fun mapsAllNineMainColorMatrixCoefficientsWithoutMixingProfiles() {
        val result = LmcFilterImportMapper.map(
            listOf(
                p("rr_0_key", "1.1"),
                p("rg_0_key", "0.1"),
                p("rb_0_key", "0.2"),
                p("gr_0_key", "0.3"),
                p("gg_0_key", "1.2"),
                p("gb_0_key", "0.4"),
                p("br_0_key", "0.5"),
                p("bg_0_key", "0.6"),
                p("bb_0_key", "1.3"),
                p("rr_1_key", "9.0"),
                p("rg_2_key", "9.0")
            )
        )

        assertEquals(9, result.recognized)
        assertEquals(2, result.skipped)
        assertEquals(1.1f, result.config.colorRr, 0.0001f)
        assertEquals(0.1f, result.config.colorRg, 0.0001f)
        assertEquals(0.2f, result.config.colorRb, 0.0001f)
        assertEquals(0.3f, result.config.colorGr, 0.0001f)
        assertEquals(1.2f, result.config.colorGg, 0.0001f)
        assertEquals(0.4f, result.config.colorGb, 0.0001f)
        assertEquals(0.5f, result.config.colorBr, 0.0001f)
        assertEquals(0.6f, result.config.colorBg, 0.0001f)
        assertEquals(1.3f, result.config.colorBb, 0.0001f)
    }
}
