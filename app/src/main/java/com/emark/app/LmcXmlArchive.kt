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

    fun import(context: Context, uri: Uri): LmcXmlArchiveResult {
        val directory = File(context.filesDir, "emark_lmc_imports").apply { mkdirs() }
        val suffix = "${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}"
        val sourceFile = File(directory, "lmc_$suffix.xml")
        context.contentResolver.openInputStream(uri)?.use { input ->
            sourceFile.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalArgumentException("File XML tidak dapat dibuka")

        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            sourceFile.delete()
            throw IllegalArgumentException("File XML kosong")
        }
        if (sourceFile.length() > MAX_XML_BYTES) {
            sourceFile.delete()
            throw IllegalArgumentException("Ukuran XML melebihi batas 32 MB")
        }

        val xml = sourceFile.readText(Charsets.UTF_8)
        val parser = Xml.newPullParser()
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

        val archiveName = sourceFile.nameWithoutExtension + ".json"
        val archiveFile = File(directory, archiveName)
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
        archiveFile.writeText(snapshot.toString(), Charsets.UTF_8)

        return LmcXmlArchiveResult(
            parameters = parameters,
            originalFile = sourceFile.name,
            archiveFile = archiveFile.name
        )
    }
}
