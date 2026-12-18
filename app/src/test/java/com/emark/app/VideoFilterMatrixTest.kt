package com.emark.app

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class VideoFilterMatrixTest {

    @Test
    fun convertsRowsAndTranslationIntoOpenGlColumnMajorOrder() {
        val androidMatrix = floatArrayOf(
            1f, 2f, 3f, 4f, 5f,
            6f, 7f, 8f, 9f, 10f,
            11f, 12f, 13f, 14f, 15f,
            16f, 17f, 18f, 19f, 20f
        )

        assertArrayEquals(
            floatArrayOf(
                1f, 6f, 11f, 16f,
                2f, 7f, 12f, 17f,
                3f, 8f, 13f, 18f,
                5f, 10f, 15f, 20f
            ),
            colorMatrix4x5ToOpenGl4x4(androidMatrix),
            0f
        )
    }

    @Test
    fun rejectsMatricesWithWrongSize() {
        assertThrows(IllegalArgumentException::class.java) {
            colorMatrix4x5ToOpenGl4x4(FloatArray(19))
        }
    }
}
