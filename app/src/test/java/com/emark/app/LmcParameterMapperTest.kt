package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LmcParameterMapperTest {

    private fun parameter(key: String, value: String = "1") =
        LmcXmlParameter(key = key, type = "string", value = value)

    @Test
    fun classifiesVideoAndFormatParametersBeforeGenericTokens() {
        assertEquals(
            LmcParameterGroup.VIDEO_CAPTURE,
            LmcParameterMapper.classify(parameter("pref_video_fps_key"))
        )
        assertEquals(
            LmcParameterGroup.RAW_CAPTURE,
            LmcParameterMapper.classify(parameter("pref_raw_format_key"))
        )
    }

    @Test
    fun classifiesDetailHdrAndColorControls() {
        assertEquals(
            LmcParameterGroup.DETAIL_NOISE,
            LmcParameterMapper.classify(parameter("lib_spatial_denoise_key"))
        )
        assertEquals(
            LmcParameterGroup.HDR_MERGE,
            LmcParameterMapper.classify(parameter("pref_hdr_merge_key"))
        )
        assertEquals(
            LmcParameterGroup.COLOR_TONE,
            LmcParameterMapper.classify(parameter("lib_contrast_key"))
        )
    }

    @Test
    fun classifiesCameraControlsAndUnknownLibrarySettings() {
        assertEquals(
            LmcParameterGroup.CAMERA_CONTROL,
            LmcParameterMapper.classify(parameter("pref_manual_iso_key"))
        )
        assertEquals(
            LmcParameterGroup.LMC_PROCESSING,
            LmcParameterMapper.classify(parameter("lib_vendor_specific_key"))
        )
    }

    @Test
    fun classifiesApplicationPreferencesAndOtherKeys() {
        assertEquals(
            LmcParameterGroup.APP_SETTINGS,
            LmcParameterMapper.classify(parameter("pref_vendor_option"))
        )
        assertEquals(
            LmcParameterGroup.OTHER,
            LmcParameterMapper.classify(parameter("unrecognized_option"))
        )
    }

    @Test
    fun classificationIsIndependentOfDeviceLocale() {
        assertEquals(
            LmcParameterGroup.VIDEO_CAPTURE,
            LmcParameterMapper.classify(parameter("PREF_VIDEO_FPS_KEY"))
        )
    }

    @Test
    fun encodingDiagnosticsOnlyReportsRecognizedFourByteHexPayloads() {
        val report = LmcParameterMapper.encodingDiagnostics(
            listOf(
                parameter("lib_saturation_key_2", "0102a0FF"),
                parameter("lib_saturation_key_3", "not-hex"),
                parameter("lib_lumadenoise_key", "00000010")
            )
        )

        assertTrue(report.contains("Saturasi: 1 payload 4-byte"))
        assertTrue(report.contains("01 02 A0 FF"))
        assertTrue(report.contains("Luma denoise: 1 payload 4-byte"))
        assertTrue(report.contains("00 00 00 10"))
    }
}
