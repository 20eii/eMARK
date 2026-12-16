package com.emark.app

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Properties

/**
 * Durable journal for media that is being captured or is waiting to be finalized.
 * Only READY records are exposed for recovery; an interrupted/partial capture is
 * never silently published as a valid media item.
 */
internal class PendingMediaRecovery(private val root: File) {
    enum class Kind { PHOTO, VIDEO }

    data class Record(
        val id: String,
        val kind: Kind,
        val mediaFile: File,
        val displayName: String,
        val createdAtMillis: Long,
        val metadata: Map<String, String>
    )

    fun begin(
        id: String,
        kind: Kind,
        extension: String,
        displayName: String,
        createdAtMillis: Long,
        metadata: Map<String, String> = emptyMap()
    ): File {
        require(ID_PATTERN.matches(id)) { "Invalid recovery id" }
        require(EXTENSION_PATTERN.matches(extension)) { "Invalid media extension" }
        require(displayName.isNotBlank()) { "Display name is required" }
        require(metadata.keys.none { it.isBlank() || it.startsWith(RESERVED_PREFIX) }) {
            "Metadata key is invalid or reserved"
        }
        if (!root.exists() && !root.mkdirs()) {
            throw IllegalStateException("Unable to create recovery directory")
        }

        val mediaFile = File(root, "$id.$extension")
        val manifestFile = manifestFor(id)
        check(!mediaFile.exists() && !manifestFile.exists()) { "Recovery id already exists" }

        val properties = Properties().apply {
            setProperty(KEY_ID, id)
            setProperty(KEY_KIND, kind.name)
            setProperty(KEY_MEDIA_FILE, mediaFile.name)
            setProperty(KEY_DISPLAY_NAME, displayName)
            setProperty(KEY_CREATED_AT, createdAtMillis.toString())
            setProperty(KEY_STATUS, STATUS_CAPTURING)
            metadata.forEach { (key, value) -> setProperty("$METADATA_PREFIX$key", value) }
        }
        writeAtomically(manifestFile, properties)
        return mediaFile
    }

    /** Marks a completed capture as recoverable only after its bytes are durable. */
    fun markReady(id: String): Boolean {
        require(ID_PATTERN.matches(id)) { "Invalid recovery id" }
        val manifest = manifestFor(id)
        if (!manifest.isFile) return false
        val properties = readProperties(manifest) ?: return false
        val mediaFile = resolveMediaFile(properties) ?: return false
        if (!mediaFile.isFile || mediaFile.length() <= 0L) return false

        properties.setProperty(KEY_STATUS, STATUS_READY)
        properties.setProperty(KEY_MEDIA_SIZE, mediaFile.length().toString())
        writeAtomically(manifest, properties)
        return true
    }

    fun listReady(): List<Record> {
        if (!root.isDirectory) return emptyList()
        return root.listFiles { file -> file.isFile && file.name.endsWith(MANIFEST_SUFFIX) }
            .orEmpty()
            .mapNotNull { manifest ->
                val properties = readProperties(manifest) ?: return@mapNotNull null
                if (properties.getProperty(KEY_STATUS) != STATUS_READY) return@mapNotNull null
                val id = properties.getProperty(KEY_ID) ?: return@mapNotNull null
                if (!ID_PATTERN.matches(id) || manifest.name != "$id$MANIFEST_SUFFIX") return@mapNotNull null
                val kind = runCatching { Kind.valueOf(properties.getProperty(KEY_KIND) ?: "") }.getOrNull()
                    ?: return@mapNotNull null
                val mediaFile = resolveMediaFile(properties) ?: return@mapNotNull null
                if (!mediaFile.isFile || mediaFile.length() <= 0L) return@mapNotNull null
                val expectedSize = properties.getProperty(KEY_MEDIA_SIZE)?.toLongOrNull()
                if (expectedSize != null && expectedSize != mediaFile.length()) return@mapNotNull null
                val createdAt = properties.getProperty(KEY_CREATED_AT)?.toLongOrNull()
                    ?: return@mapNotNull null
                val displayName = properties.getProperty(KEY_DISPLAY_NAME)?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val metadata = properties.stringPropertyNames()
                    .filter { it.startsWith(METADATA_PREFIX) }
                    .associate { it.removePrefix(METADATA_PREFIX) to properties.getProperty(it) }
                Record(id, kind, mediaFile, displayName, createdAt, metadata)
            }
            .sortedByDescending { it.createdAtMillis }
    }

    /** Removes journal and media only after successful restore or explicit discard. */
    fun complete(id: String): Boolean {
        require(ID_PATTERN.matches(id)) { "Invalid recovery id" }
        val manifest = manifestFor(id)
        if (!manifest.exists()) return true

        // Never discard the only journal reference when its contents are corrupt
        // or point outside the recovery directory; otherwise media can become orphaned.
        val properties = readProperties(manifest) ?: return false
        val mediaFile = resolveMediaFile(properties) ?: return false
        if (mediaFile.exists() && !mediaFile.delete()) return false

        return !manifest.exists() || manifest.delete()
    }

    private fun resolveMediaFile(properties: Properties): File? {
        val name = properties.getProperty(KEY_MEDIA_FILE) ?: return null
        if (name != File(name).name || !MEDIA_FILE_PATTERN.matches(name)) return null
        val candidate = File(root, name)
        return runCatching {
            if (candidate.canonicalFile.parentFile != root.canonicalFile) null else candidate
        }.getOrNull()
    }

    private fun manifestFor(id: String) = File(root, "$id$MANIFEST_SUFFIX")

    private fun readProperties(file: File): Properties? = runCatching {
        Properties().also { properties -> FileInputStream(file).use(properties::load) }
    }.getOrNull()

    private fun writeAtomically(target: File, properties: Properties) {
        val temp = File(root, target.name + ".tmp")
        FileOutputStream(temp).use { output ->
            properties.store(output, "eMARK pending media recovery")
            output.fd.sync()
        }
        if (target.exists() && !target.delete()) {
            temp.delete()
            throw IllegalStateException("Unable to replace recovery journal")
        }
        if (!temp.renameTo(target)) {
            temp.delete()
            throw IllegalStateException("Unable to commit recovery journal")
        }
    }

    companion object {
        private const val MANIFEST_SUFFIX = ".properties"
        private const val METADATA_PREFIX = "meta."
        private const val RESERVED_PREFIX = "meta."
        private const val KEY_ID = "id"
        private const val KEY_KIND = "kind"
        private const val KEY_MEDIA_FILE = "mediaFile"
        private const val KEY_DISPLAY_NAME = "displayName"
        private const val KEY_CREATED_AT = "createdAtMillis"
        private const val KEY_STATUS = "status"
        private const val KEY_MEDIA_SIZE = "mediaSize"
        private const val STATUS_CAPTURING = "CAPTURING"
        private const val STATUS_READY = "READY"
        private val ID_PATTERN = Regex("[A-Za-z0-9_-]{1,80}")
        private val EXTENSION_PATTERN = Regex("[A-Za-z0-9]{1,8}")
        private val MEDIA_FILE_PATTERN = Regex("[A-Za-z0-9_-]{1,80}\\.[A-Za-z0-9]{1,8}")
    }
}
