package com.emark.app

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.io.File

class LmcXmlArchiveTest {

    @Test
    fun boundedCopyAcceptsInputExactlyAtLimit() {
        val source = byteArrayOf(1, 2, 3, 4)
        val output = ByteArrayOutputStream()

        LmcXmlArchive.copyWithSizeLimit(ByteArrayInputStream(source), output, maxBytes = 4L)

        assertArrayEquals(source, output.toByteArray())
    }

    @Test
    fun boundedCopyRejectsInputLargerThanLimit() {
        val source = byteArrayOf(1, 2, 3, 4, 5)
        val output = ByteArrayOutputStream()

        try {
            LmcXmlArchive.copyWithSizeLimit(ByteArrayInputStream(source), output, maxBytes = 4L)
            fail("Expected oversized XML input to be rejected")
        } catch (error: IllegalArgumentException) {
            assertEquals("Ukuran XML melebihi batas 32 MB", error.message)
        }
    }

    @Test
    fun boundedCopyAcceptsEmptyInputAtZeroLimit() {
        val output = ByteArrayOutputStream()

        LmcXmlArchive.copyWithSizeLimit(ByteArrayInputStream(byteArrayOf()), output, maxBytes = 0L)

        assertEquals(0, output.size())
    }
    @Test
    fun cleanupRemovesTemporaryAndUnpairedArchiveFilesButKeepsCompletePairs() {
        val directory = Files.createTempDirectory("emark-lmc-cleanup").toFile()
        try {
            val validXml = File(directory, "lmc_100_ab12cd34.xml").apply { writeText("<map/>") }
            val validJson = File(directory, "lmc_100_ab12cd34.json").apply { writeText("{}") }
            val orphanXml = File(directory, "lmc_101_ab12cd34.xml").apply { writeText("<map/>") }
            val orphanJson = File(directory, "lmc_102_ab12cd34.json").apply { writeText("{}") }
            val xmlTemp = File(directory, "lmc_103_ab12cd34.xml.tmp").apply { writeText("partial") }
            val jsonTemp = File(directory, "lmc_103_ab12cd34.json.tmp").apply { writeText("partial") }
            val unrelated = File(directory, "notes.txt").apply { writeText("keep") }

            LmcXmlArchive.cleanupIncompleteArchives(directory)

            assertEquals(true, validXml.exists())
            assertEquals(true, validJson.exists())
            assertEquals(false, orphanXml.exists())
            assertEquals(false, orphanJson.exists())
            assertEquals(false, xmlTemp.exists())
            assertEquals(false, jsonTemp.exists())
            assertEquals(true, unrelated.exists())
        } finally {
            directory.deleteRecursively()
        }
    }

}

