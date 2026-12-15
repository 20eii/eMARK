package com.emark.app

/**
 * Conservative inventory for imported LMC/SharedPreferences parameters.
 *
 * Grouping is descriptive only: it does not imply that eMARK can execute the
 * proprietary LMC processing algorithm represented by a key.
 */
internal enum class LmcParameterGroup(val label: String) {
    COLOR_TONE("Warna & tonal"),
    DETAIL_NOISE("Detail & noise"),
    HDR_MERGE("HDR & multi-frame"),
    RAW_CAPTURE("RAW & format"),
    VIDEO_CAPTURE("Video & stabilisasi"),
    CAMERA_CONTROL("Kontrol kamera"),
    LMC_PROCESSING("Pemrosesan LMC"),
    APP_SETTINGS("Setelan aplikasi"),
    OTHER("Lainnya")
}

internal object LmcParameterMapper {
    private val colorToneTokens = listOf(
        "luma", "contrast", "satur", "hue", "gamma", "curve",
        "white", "black", "red", "green", "blue", "brightness",
        "exposure", "shadow", "highlight", "dehaz", "color",
        "tint", "warm", "light"
    )
    private val detailNoiseTokens = listOf(
        "noise", "sharp", "denoise", "spatial", "temporal",
        "grain", "detail", "smooth"
    )
    private val hdrMergeTokens = listOf(
        "hdr", "merge", "zsl", "bracket"
    )
    private val cameraControlTokens = listOf(
        "awb", "iso", "focus", "zoom", "cameraid", "lens",
        "shutter", "white_level"
    )

    fun classify(parameter: LmcXmlParameter): LmcParameterGroup {
        val key = parameter.key.lowercase(java.util.Locale.ROOT)
        return when {
            key.startsWith("pref_video") || key.contains("fps") ||
                key.contains("stabilization") || key.contains("vffps") ->
                LmcParameterGroup.VIDEO_CAPTURE
            key.contains("raw") || key.contains("jpeg") || key.contains("hevc") ->
                LmcParameterGroup.RAW_CAPTURE
            detailNoiseTokens.any(key::contains) ->
                LmcParameterGroup.DETAIL_NOISE
            hdrMergeTokens.any(key::contains) ->
                LmcParameterGroup.HDR_MERGE
            colorToneTokens.any(key::contains) ->
                LmcParameterGroup.COLOR_TONE
            cameraControlTokens.any(key::contains) ->
                LmcParameterGroup.CAMERA_CONTROL
            key.startsWith("lib_") ->
                LmcParameterGroup.LMC_PROCESSING
            key.startsWith("pref_") ->
                LmcParameterGroup.APP_SETTINGS
            else -> LmcParameterGroup.OTHER
        }
    }

    fun summarize(parameters: List<LmcXmlParameter>): String {
        val counts = parameters.groupingBy(::classify).eachCount()
        return LmcParameterGroup.entries
            .mapNotNull { group -> counts[group]?.let { "${group.label} $it" } }
            .joinToString(" · ")
    }
}
