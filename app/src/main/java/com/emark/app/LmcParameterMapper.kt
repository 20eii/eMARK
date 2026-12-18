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


/**
 * Resolves only the profile suffix convention evidenced by the imported XML.
 *
 * Important: a missing profile-specific key returns null. It never falls back to
 * the main-camera value, because that would silently reuse another lens' tuning.
 */
internal enum class LmcCameraProfile(val suffix: String) {
    MAIN(""),
    AUX_1("_2"),
    AUX_2("_3"),
    AUX_3("_4"),
    AUX_4("_5"),
    FRONT("_front"),
    TELE("_tele"),
    WIDE("_wide"),
    ID4("_id4"),
    ID5("_id5")
}

internal enum class LmcXmlSchema {
    LMC_STYLE,
    AGC_PROFILE_STYLE,
    UNKNOWN
}

internal object LmcProfileResolver {
    private val numberedSuffix = Regex("_key_[2-5]$", RegexOption.IGNORE_CASE)
    private val frontSuffix = Regex("_key_front$", RegexOption.IGNORE_CASE)
    private val namedSuffix = Regex("_key_(?:tele|wide|id4|id5)$", RegexOption.IGNORE_CASE)
    private val agcProfileSuffix = Regex("_p[0-9]+_[0-9]+$", RegexOption.IGNORE_CASE)

    fun detectSchema(parameters: List<LmcXmlParameter>): LmcXmlSchema {
        val keys = parameters.map { it.key }
        // AGC's _pX_Y profile namespace is structurally distinct from LMC lens suffixes.
        if (keys.any(agcProfileSuffix::containsMatchIn)) return LmcXmlSchema.AGC_PROFILE_STYLE
        val hasLmcKeys = keys.any { key ->
            key.startsWith("lib_", ignoreCase = true) &&
                (key.contains("saturation", ignoreCase = true) ||
                    key.contains("lumadenoise", ignoreCase = true) ||
                    key.contains("contrast_black", ignoreCase = true))
        }
        val hasLensSuffixes = keys.any {
            numberedSuffix.containsMatchIn(it) ||
                frontSuffix.containsMatchIn(it) ||
                namedSuffix.containsMatchIn(it)
        }
        return if (hasLmcKeys || hasLensSuffixes) LmcXmlSchema.LMC_STYLE else LmcXmlSchema.UNKNOWN
    }

    /**
     * Returns the exact imported key for this profile, or null when absent.
     * No main/AUX/front cross-profile fallback is allowed.
     */
    fun resolveExactKey(
        baseKey: String,
        profile: LmcCameraProfile,
        availableKeys: Set<String>
    ): String? {
        val candidate = baseKey + profile.suffix
        return availableKeys.firstOrNull { it.equals(candidate, ignoreCase = true) }
    }

    /**
     * Returns only parameters belonging to the requested XML profile namespace.
     * MAIN excludes every recognized lens suffix; secondary profiles require their
     * exact suffix. This is an isolated mapping helper, not a Camera2 ID resolver.
     */
    fun resolveProfileParameters(
        parameters: List<LmcXmlParameter>,
        profile: LmcCameraProfile
    ): List<LmcXmlParameter> {
        fun hasProfileSuffix(key: String, suffix: String): Boolean =
            key.endsWith("_key$suffix", ignoreCase = true)

        val profileSuffixes = LmcCameraProfile.entries
            .filter { it != LmcCameraProfile.MAIN }
            .map { it.suffix }
        return parameters.filter { parameter ->
            val key = parameter.key
            if (profile == LmcCameraProfile.MAIN) {
                profileSuffixes.none { hasProfileSuffix(key, it) }
            } else {
                hasProfileSuffix(key, profile.suffix)
            }
        }
    }

    fun diagnostics(parameters: List<LmcXmlParameter>): String {
        val keys = parameters.map { it.key }
        val schema = when (detectSchema(parameters)) {
            LmcXmlSchema.LMC_STYLE -> "LMC-style"
            LmcXmlSchema.AGC_PROFILE_STYLE -> "AGC-style (_pX_Y)"
            LmcXmlSchema.UNKNOWN -> "skema belum dikenali"
        }
        val numbered = keys.count(numberedSuffix::containsMatchIn)
        val front = keys.count(frontSuffix::containsMatchIn)
        val named = keys.count(namedSuffix::containsMatchIn)
        val version = "versi port spesifik tidak dapat dipastikan dari suffix saja"
        return "resolver: $schema; suffix numerik $numbered, front $front, profil bernama $named; $version; tanpa fallback antar-profil"
    }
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

    /**
     * Reports values that can be decoded numerically but are not yet mapped to
     * an equivalent eMARK image operation. This is diagnostic only.
     */
    fun encodingDiagnostics(parameters: List<LmcXmlParameter>): String {
        val saturationPayloads = parameters.filter { parameter ->
            parameter.key.matches(
                Regex("lib_saturation(?:2|3)?_key(?:_front|_[2-5])?", RegexOption.IGNORE_CASE)
            ) && parameter.value.trim().matches(Regex("[0-9A-Fa-f]{8}"))
        }
        val lumaDenoisePayloads = parameters.filter { parameter ->
            parameter.key.matches(
                Regex("lib_lumadenoise_key(?:_front|_[2-5])?", RegexOption.IGNORE_CASE)
            ) && parameter.value.trim().matches(Regex("[0-9A-Fa-f]{8}"))
        }

        // These fields are unpacked as bytes only. No channel order, signedness,
        // fixed-point scale, or proprietary LMC meaning is assumed.
        fun bytePayloadReport(label: String, payloads: List<LmcXmlParameter>): String? {
            if (payloads.isEmpty()) return null
            val decoded = payloads.map { parameter ->
                val bytes = parameter.value.trim().chunked(2).map { it.toInt(16) }
                "${parameter.key}=${bytes.joinToString(" ") { it.toString(16).uppercase(java.util.Locale.ROOT).padStart(2, '0') }} [${bytes.joinToString(",")}]"
            }
            return "$label: ${payloads.size} payload 4-byte; ${decoded.joinToString("; ")} (urutan byte sesuai teks hex, makna internal belum tervalidasi)"
        }

        val curveKeys = listOf("darks", "whites", "pdarks", "pwhites")
        val curveRanges = curveKeys.mapNotNull { field ->
            val values = parameters.mapNotNull { parameter ->
                val matchesKey = parameter.key.matches(
                    Regex("lib_curve_${field}_key(?:_front|_[2-5])?", RegexOption.IGNORE_CASE)
                )
                if (!matchesKey) null else parameter.value.trim().toFloatOrNull()
                    ?.takeIf { it.isFinite() }
            }
            if (values.isEmpty()) null else {
                val min = values.minOrNull()!!
                val max = values.maxOrNull()!!
                "$field ${min}..${max} (${values.size})"
            }
        }

        val highlightShadowActiveValues = parameters.count { parameter ->
            parameter.key.matches(
                Regex("lib_(?:high?light2|shadowtuning|shadow_compensation)_key(?:_front|_[2-5])?", RegexOption.IGNORE_CASE)
            ) && parameter.value.trim().toFloatOrNull()?.let { it.isFinite() && it != 0f } == true
        }

        return buildList {
            bytePayloadReport("Saturasi", saturationPayloads)?.let { add(it) }
            if (curveRanges.isNotEmpty()) {
                add("Tone curve: ${curveRanges.joinToString(", ")}; skala dan interpretasi kurva belum tervalidasi")
            }
            if (highlightShadowActiveValues == 0) {
                add("Highlight/shadow: nilai kontrol utama 0 pada XML ini")
            }
            bytePayloadReport("Luma denoise", lumaDenoisePayloads)?.let { add(it) }
        }.joinToString(" · ")
    }

    /**
     * Read-only inventory of per-profile RGB matrices and rear-camera slots.
     * Matrix suffixes and camera-ID slots are reported separately: the XML alone
     * does not prove that suffix N maps to Camera2 camera ID N.
     */
    fun cameraProfileDiagnostics(parameters: List<LmcXmlParameter>): String {
        val values = linkedMapOf<String, String>()
        parameters.forEach { parameter ->
            values.putIfAbsent(parameter.key.lowercase(java.util.Locale.ROOT), parameter.value.trim())
        }
        val matrixChannels = listOf("rr", "rg", "rb", "gr", "gg", "gb", "br", "bg", "bb")
        val matrixProfiles = (0..5).mapNotNull { profile ->
            val matrix = matrixChannels.mapNotNull { channel ->
                values["${channel}_${profile}_key"]?.toFloatOrNull()
                    ?.takeIf { it.isFinite() }
            }
            if (matrix.isEmpty()) null else profile to matrix
        }
        val matrixReport = matrixProfiles.map { (profile, matrix) ->
            "matriks _${profile} ${matrix.size}/9"
        }
        val completeProfiles = matrixProfiles.filter { it.second.size == matrixChannels.size }
        val identicalProfileGroups = completeProfiles
            .groupBy { (_, matrix) -> matrix.joinToString("|") { java.lang.Float.toString(it) } }
            .values
            .filter { it.size > 1 }

        fun readCameraSlots(direction: String) = (1..8).mapNotNull { slot ->
            val id = values["pref_manual_cameraid_${direction}_${slot}_key"]
                ?.toIntOrNull()?.takeIf { it >= 0 } ?: return@mapNotNull null
            val label = if (direction == "back") {
                values["pref_manual_camera_name_key_${slot}"]
                    ?: if (slot == 1) values["pref_manual_camera_name_key_main"] else null
            } else null
            Triple(slot, id, label)
        }
        val backSlots = readCameraSlots("back")
        val frontSlots = readCameraSlots("front")
        // Numbered parameter suffixes align with named logical rear-camera slots
        // in this XML. They are not Camera2 IDs; the slot may point to a repeated ID.
        val numberedProfiles = linkedMapOf<String, MutableMap<Int, String>>()
        parameters.forEach { parameter ->
            val match = Regex("^(.+)_key_([2-5])$", RegexOption.IGNORE_CASE)
                .matchEntire(parameter.key) ?: return@forEach
            val profileIndex = match.groupValues[2].toInt()
            numberedProfiles.getOrPut(match.groupValues[1].lowercase(java.util.Locale.ROOT)) {
                linkedMapOf()
            }.putIfAbsent(profileIndex, parameter.value.trim())
        }
        val completeNumberedProfiles = numberedProfiles.values.filter { it.size == 4 }
        val distinctNumberedProfiles = completeNumberedProfiles.count { profile ->
            listOf(2, 3, 4, 5).mapNotNull(profile::get).distinct().size > 1
        }
        // Named lens profiles are inventoried independently from numbered camera slots.
        // Similar values are evidence of shared configuration, not proof of slot-to-lens mapping.
        val namedProfileNames = listOf("main", "wide", "tele", "id4", "id5")
        val namedProfiles = namedProfileNames.associateWith { linkedMapOf<String, String>() }
        parameters.forEach { parameter ->
            val match = Regex("^(.+)_key_(main|wide|tele|id4|id5)$", RegexOption.IGNORE_CASE)
                .matchEntire(parameter.key) ?: return@forEach
            namedProfiles[match.groupValues[2].lowercase(java.util.Locale.ROOT)]
                ?.putIfAbsent(match.groupValues[1].lowercase(java.util.Locale.ROOT), parameter.value.trim())
        }
        val namedProfileReport = namedProfileNames.mapNotNull { name ->
            namedProfiles[name]?.size?.takeIf { it > 0 }?.let { "$name $it" }
        }
        fun compareNamedProfiles(first: String, second: String): String? {
            val a = namedProfiles[first].orEmpty()
            val b = namedProfiles[second].orEmpty()
            val commonKeys = a.keys.intersect(b.keys)
            if (commonKeys.isEmpty()) return null
            val equalValues = commonKeys.count { a[it] == b[it] }
            return when {
                a.keys == b.keys && equalValues == commonKeys.size -> "$first/$second identik (${commonKeys.size}/${commonKeys.size})"
                equalValues == commonKeys.size -> "$first/$second sama pada field bersama (${commonKeys.size}/${commonKeys.size})"
                else -> "$first/$second sama ${equalValues}/${commonKeys.size} field bersama"
            }
        }
        val namedProfileComparisons = listOfNotNull(
            compareNamedProfiles("wide", "tele"),
            compareNamedProfiles("id4", "id5"),
            compareNamedProfiles("main", "wide")
        )
        val defaultCameraId = values["pref_manual_cameraid_key"]?.toIntOrNull()
        val backReport = backSlots.map { (slot, id, label) ->
            val name = label?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
            "slot ${slot}${name} → ID ${id}"
        }
        val frontReport = frontSlots.map { (slot, id, _) ->
            "slot ${slot} → ID ${id}"
        }

        val resolverReport = LmcProfileResolver.diagnostics(parameters)

        val parts = buildList {
            if (matrixReport.isNotEmpty()) add(matrixReport.joinToString(", "))
            identicalProfileGroups.forEach { group ->
                val profileNames = group.joinToString("/") { "_${it.first}" }
                add("matriks ${profileNames} identik (9/9)")
            }
            defaultCameraId?.let { add("ID kamera default XML: ${it}") }
            if (backReport.isNotEmpty()) add("slot kamera belakang: ${backReport.joinToString(", ")}")
            if (frontReport.isNotEmpty()) add("slot kamera depan: ${frontReport.joinToString(", ")}")
            if (completeNumberedProfiles.isNotEmpty()) {
                add("profil parameter suffix _2–_5: ${completeNumberedProfiles.size} kelompok lengkap, ${distinctNumberedProfiles} memiliki nilai berbeda")
            }
            if (namedProfileReport.isNotEmpty()) add("profil bernama: ${namedProfileReport.joinToString(", ")}")
            if (namedProfileComparisons.isNotEmpty()) add("kesamaan profil: ${namedProfileComparisons.joinToString("; ")}")
            add("relasi slot kamera belakang ↔ profil bernama belum dinyatakan eksplisit dalam XML")
            add("indikasi: suffix parameter _2–_5 selaras dengan indeks slot kamera belakang, bukan ID Camera2")
            add("suffix matriks RGB _0–_5 belum terbukti terhubung ke slot kamera atau ID Camera2")
            add(resolverReport)
        }
        return parts.joinToString(" · ")
    }

    fun summarize(parameters: List<LmcXmlParameter>): String {
        val counts = parameters.groupingBy(::classify).eachCount()
        return LmcParameterGroup.entries
            .mapNotNull { group -> counts[group]?.let { "${group.label} $it" } }
            .joinToString(" · ")
    }
}


/**
 * Converts only explicitly verified XML keys into eMARK filter controls.
 * Unknown keys and unsupported encodings remain in the lossless XML archive.
 */
internal data class LmcFilterImportMapping(
    val config: CameraFilterConfig,
    val recognized: Int,
    val skipped: Int,
    val recognizedKeys: Set<String>
)

internal object LmcFilterImportMapper {
    private fun parseFilterValue(key: String, rawValue: String): Float? {
        rawValue.trim().toFloatOrNull()?.let { return it.takeIf(Float::isFinite) }
        // Only this exact key has a verified IEEE-754 little-endian double encoding.
        if (!key.equals("lib_contrast_1_key", ignoreCase = true) ||
            !rawValue.trim().matches(Regex("[0-9A-Fa-f]{16}"))
        ) return null
        return runCatching {
            val bytes = rawValue.trim().chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            java.nio.ByteBuffer.wrap(bytes)
                .order(java.nio.ByteOrder.LITTLE_ENDIAN)
                .double.toFloat()
        }.getOrNull()?.takeIf { it.isFinite() && it in -0.3f..0.4f }
    }

    fun map(parameters: List<LmcXmlParameter>): LmcFilterImportMapping {
        val values = linkedMapOf<String, String>()
        parameters.forEach { parameter ->
            if (!values.containsKey(parameter.key.lowercase(java.util.Locale.ROOT))) {
                values[parameter.key.lowercase(java.util.Locale.ROOT)] = parameter.value
            }
        }

        var config = CameraFilterConfig()
        val recognizedKeys = mutableSetOf<String>()
        fun apply(keys: Array<out String>, transform: (Float) -> CameraFilterConfig) {
            val pair = values.entries.firstOrNull { entry ->
                keys.any { alias -> entry.key.equals(alias, ignoreCase = true) }
            }?.let { entry ->
                parseFilterValue(entry.key, entry.value)?.let { entry.key to it }
            }
            if (pair != null) {
                config = transform(pair.second)
                recognizedKeys += pair.first
            }
        }

        // Direct aliases map to eMARK values; the validated LMC contrast payload is an adjustment.
        apply(arrayOf("lib_contrast_1", "lib_contrast")) {
            config.copy(contrast = it.coerceIn(0.7f, 1.4f))
        }
        apply(arrayOf("lib_contrast_1_key")) {
            config.copy(contrast = (1f + it).coerceIn(0.7f, 1.4f))
        }
        apply(arrayOf("lib_saturation_1", "lib_saturation")) {
            config.copy(saturation = it.coerceIn(0f, 1.8f))
        }
        apply(arrayOf("lib_gpu_warmth", "lib_warmth")) {
            config.copy(warmth = it.coerceIn(-0.3f, 0.3f))
        }
        apply(arrayOf("lib_gpu_tint", "lib_tint")) {
            config.copy(tint = it.coerceIn(-0.3f, 0.3f))
        }
        // Only exact MAIN-profile gains and the controlled _0 color matrix are applied.
        apply(arrayOf("red_key_main")) { config.copy(redGain = it.coerceIn(0.5f, 1.5f)) }
        apply(arrayOf("green_key_main")) { config.copy(greenGain = it.coerceIn(0.5f, 1.5f)) }
        apply(arrayOf("blue_key_main")) { config.copy(blueGain = it.coerceIn(0.5f, 1.5f)) }
        apply(arrayOf("rr_0_key")) { config.copy(colorRr = it.coerceIn(-4f, 4f)) }
        apply(arrayOf("rg_0_key")) { config.copy(colorRg = it.coerceIn(-4f, 4f)) }
        apply(arrayOf("rb_0_key")) { config.copy(colorRb = it.coerceIn(-4f, 4f)) }
        apply(arrayOf("gr_0_key")) { config.copy(colorGr = it.coerceIn(-4f, 4f)) }
        apply(arrayOf("gg_0_key")) { config.copy(colorGg = it.coerceIn(-4f, 4f)) }
        apply(arrayOf("gb_0_key")) { config.copy(colorGb = it.coerceIn(-4f, 4f)) }
        apply(arrayOf("br_0_key")) { config.copy(colorBr = it.coerceIn(-4f, 4f)) }
        apply(arrayOf("bg_0_key")) { config.copy(colorBg = it.coerceIn(-4f, 4f)) }
        apply(arrayOf("bb_0_key")) { config.copy(colorBb = it.coerceIn(-4f, 4f)) }

        return LmcFilterImportMapping(
            config = config.copy(preset = "ORIGINAL"),
            recognized = recognizedKeys.size,
            skipped = (parameters.size - recognizedKeys.size).coerceAtLeast(0),
            recognizedKeys = recognizedKeys
        )
    }
}
