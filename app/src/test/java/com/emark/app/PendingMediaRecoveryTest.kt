package com.emark.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.Rule

class PendingMediaRecoveryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun onlyReadyNonEmptyMediaIsListedAndMetadataSurvives() {
        val recovery = PendingMediaRecovery(File(temporaryFolder.root, "recovery"))
        val photo = recovery.begin(
            id = "photo_1",
            kind = PendingMediaRecovery.Kind.PHOTO,
            extension = "jpg",
            displayName = "eMARK_photo.jpg",
            createdAtMillis = 100L,
            metadata = mapOf("watermark.enabled" to "true", "photoCode" to "ABC-123")
        )
        assertTrue(recovery.listReady().isEmpty())

        photo.writeBytes(byteArrayOf(1, 2, 3))
        assertTrue(recovery.markReady("photo_1"))

        val record = recovery.listReady().single()
        assertEquals(PendingMediaRecovery.Kind.PHOTO, record.kind)
        assertEquals("eMARK_photo.jpg", record.displayName)
        assertEquals("true", record.metadata["watermark.enabled"])
        assertEquals("ABC-123", record.metadata["photoCode"])
    }

    @Test
    fun emptyOrChangedMediaIsNotOfferedForRecovery() {
        val recovery = PendingMediaRecovery(File(temporaryFolder.root, "recovery"))
        val video = recovery.begin(
            id = "video_1",
            kind = PendingMediaRecovery.Kind.VIDEO,
            extension = "mp4",
            displayName = "eMARK_video.mp4",
            createdAtMillis = 200L
        )
        assertFalse(recovery.markReady("video_1"))
        assertTrue(recovery.listReady().isEmpty())

        video.writeBytes(byteArrayOf(1, 2, 3, 4))
        assertTrue(recovery.markReady("video_1"))
        video.appendBytes(byteArrayOf(5))
        assertTrue(recovery.listReady().isEmpty())
    }

    @Test
    fun completeRemovesBothJournalAndMedia() {
        val recovery = PendingMediaRecovery(File(temporaryFolder.root, "recovery"))
        val media = recovery.begin(
            id = "capture_3",
            kind = PendingMediaRecovery.Kind.VIDEO,
            extension = "mp4",
            displayName = "clip.mp4",
            createdAtMillis = 300L
        )
        media.writeBytes(byteArrayOf(7))
        assertTrue(recovery.markReady("capture_3"))
        assertTrue(recovery.complete("capture_3"))
        assertTrue(recovery.listReady().isEmpty())
        assertFalse(media.exists())
    }

    @Test
    fun completePreservesJournalWhenMediaReferenceIsCorrupt() {
        val root = File(temporaryFolder.root, "recovery").apply { mkdirs() }
        val recovery = PendingMediaRecovery(root)
        val manifest = File(root, "capture_bad.properties")
        val orphanCandidate = File(root, "capture_bad.jpg")
        manifest.writeText("this is not a valid recovery manifest")
        orphanCandidate.writeBytes(byteArrayOf(9, 8, 7))

        assertFalse(recovery.complete("capture_bad"))
        assertTrue(manifest.exists())
        assertTrue(orphanCandidate.exists())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPathTraversalIds() {
        PendingMediaRecovery(File(temporaryFolder.root, "recovery")).begin(
            id = "../outside",
            kind = PendingMediaRecovery.Kind.PHOTO,
            extension = "jpg",
            displayName = "unsafe.jpg",
            createdAtMillis = 1L
        )
    }
}
