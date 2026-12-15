package com.emark.app

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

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
}
