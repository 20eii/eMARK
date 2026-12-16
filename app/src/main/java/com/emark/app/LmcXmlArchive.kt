package com.emark.app

import android.content.Context
import android.net.Uri
import android.util.Xml
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.StringReader
import java.util.Locale

/**
 * Reads LMC/SharedPreferences-style XML without assuming that every key is understood by eMARK.
 * The untouched source and a typed, lossless parameter snapshot are both kept in app-private storage.
 */
internal data class LmcXmlParameter(
    val key: String,
    val type: String,
    val value: String,
    val items: List<String> = emptyList()
)

internal data class LmcXmlArchiveResult(
    val parameters: List<LmcXmlParameter>,
    val originalFile: String,
    val archiveFile: String
)

internal object LmcXmlArchive {
    private const val MAX_XML_BYTES = 32L * 1024L * 1024L
    private const val MAX_PARAMETERS = 100_000

    private data class ElementFrame(
        val key: String?,
        val type: String,
        val text: StringBuilder = StringBuilder(),
        val attributeValue: String? = null,
        val children: MutableList<String> = mutableListOf()
    )

    internal fun copyWithSizeLimit(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        maxBytes: Long = MAX_XML_BYTES
    ) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var totalBytes = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (totalBytes + count > maxBytes) {
                throw IllegalArgumentException("Ukuran XML melebihi batas 32 MB")
            }
            output.write(buffer, 0, count)
            totalBytes += count
        }
    }

    internal fun parseParameters(xml: String, parser: XmlPullParser): List<LmcXmlParameter> {
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
        parser.setInput(StringReader(xml))

        val parameters = mutableListOf<LmcXmlParameter>()
        val stack = mutableListOf<ElementFrame>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.orEmpty()
                    val normalizedTag = tag.lowercase(Locale.ROOT)
                    val key = (
                        parser.getAttributeValue(null, "name")
                            ?: parser.getAttributeValue(null, "key")
                            ?: parser.getAttributeValue(null, "id")
                            ?: normalizedTag.takeIf {
                                it.startsWith("lib_") || it.startsWith("pref_") ||
                                    it.startsWith("cw_") || it.endsWith("_key")
                            }
                    )?.trim()?.takeIf { it.isNotEmpty() }
                    val valueAttribute = parser.getAttributeValue(null, "value")
                        ?: parser.getAttributeValue(null, "val")
                    stack.add(ElementFrame(key, tag, attributeValue = valueAttribute))
                    if (key != null && valueAttribute != null) {
                        parameters.add(LmcXmlParameter(key, tag, valueAttribute))
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT, XmlPullParser.ENTITY_REF -> {
                    stack.lastOrNull()?.text?.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    if (stack.isNotEmpty()) {
                        val frame = stack.removeAt(stack.lastIndex)
                        val textValue = frame.text.toString()
                        if (frame.key != null) {
                            if (frame.attributeValue == null) {
                                parameters.add(LmcXmlParameter(frame.key, frame.type, textValue, frame.children.toList()))
                            }
                        } else if (textValue.isNotEmpty()) {
                            // Android SharedPreferences <set> values are separate strings, not one concatenated value.
                            val parent = stack.lastOrNull()
                            if (parent?.type.equals("set", ignoreCase = true)) {
                                parent?.children?.add(textValue)
                            } else {
                                // Supports nested forms such as <entry key="x"><value>...</value></entry>.
                                parent?.text?.append(textValue)
                            }
                        }
                        if (parameters.size > MAX_PARAMETERS) {
                            throw IllegalArgumentException("Jumlah parameter XML melebihi batas")
                        }
                    }
                }
            }
            event = parser.next()
        }

        if (stack.isNotEmpty()) {
            throw org.xmlpull.v1.XmlPullParserException(
                "Dokumen XML tidak lengkap: masih ada elemen yang belum ditutup",
                parser,
                null
            )
        }

        return parameters
    }

    /**
     * Removes only artifacts that cannot represent a committed archive.
     * A valid archive is the matching XML + JSON pair; unrelated files are left untouched.
     */
    @Synchronized
    internal fun cleanupIncompleteArchives(directory: File) {
        val files = directory.listFiles() ?: return
        val archiveName = Regex("""lmc_[0-9]+_[a-fA-F0-9]+\.(xml|json)(\.tmp)?""")

        files.forEach { file ->
            if (!file.isFile || !archiveName.matches(file.name)) return@forEach

            when {
                file.name.endsWith(".tmp") -> file.delete()
                file.name.endsWith(".xml") -> {
                    val snapshot = File(directory, file.name.removeSuffix(".xml") + ".json")
                    if (!snapshot.isFile) file.delete()
                }
                file.name.endsWith(".json") -> {
                    val original = File(directory, file.name.removeSuffix(".json") + ".xml")
                    if (!original.isFile) file.delete()
                }
            }
        }
    }

    @Synchronized
    fun import(context: Context, uri: Uri): LmcXmlArchiveResult {
        val directory = File(context.filesDir, "emark_lmc_imports").apply { mkdirs() }
        cleanupIncompleteArchives(directory)
        val suffix = "${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}"
        val sourceFile = File(directory, "lmc_$suffix.xml")
        val sourceTemp = File(directory, "lmc_$suffix.xml.tmp")
        val archiveFile = File(directory, "lmc_$suffix.json")
        val archiveTemp = File(directory, "lmc_$suffix.json.tmp")
        var committed = false

        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("File XML tidak dapat dibuka")
            input.use { stream ->
                sourceTemp.outputStream().use { output ->
                    copyWithSizeLimit(stream, output)
                }
            }

            if (!sourceTemp.exists() || sourceTemp.length() == 0L) {
                throw IllegalArgumentException("File XML kosong")
            }
            if (!sourceTemp.renameTo(sourceFile)) {
                throw IllegalStateException("Arsip XML asli gagal disimpan")
            }

            val xml = sourceFile.readText(Charsets.UTF_8)
            val parameters = parseParameters(xml, Xml.newPullParser())

            val jsonParameters = JSONArray()
            parameters.forEach { parameter ->
                jsonParameters.put(
                    JSONObject()
                        .put("key", parameter.key)
                        .put("type", parameter.type)
                        .put("value", parameter.value)
                        .put("items", JSONArray(parameter.items))
                )
            }
            val snapshot = JSONObject()
                .put("format", "eMARK-LMC-XML-ARCHIVE")
                .put("version", 1)
                .put("source", sourceFile.name)
                .put("parameterCount", parameters.size)
                .put("parameters", jsonParameters)
            archiveTemp.writeText(snapshot.toString(), Charsets.UTF_8)
            if (!archiveTemp.renameTo(archiveFile)) {
                throw IllegalStateException("Snapshot parameter XML gagal disimpan")
            }

            committed = true
            return LmcXmlArchiveResult(
                parameters = parameters,
                originalFile = sourceFile.name,
                archiveFile = archiveFile.name
            )
        } finally {
            sourceTemp.delete()
            archiveTemp.delete()
            if (!committed) {
                sourceFile.delete()
                archiveFile.delete()
            }
        }
    }
}
