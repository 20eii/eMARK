package com.emark.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoFilterFastPathTest {
    @Test
    fun defaultOriginalFilterDoesNotRequireBitmapProcessing() {
        assertTrue(CameraFilterConfig().isOriginal)
    }

    @Test
    fun selectedFilterRequiresBitmapProcessing() {
        assertFalse(CameraFilterConfig(preset = "VIVID").isOriginal)
    }

    @Test
    fun zeroIntensityIsTreatedAsOriginal() {
        assertTrue(CameraFilterConfig(preset = "VIVID", intensity = 0f).isOriginal)
    }
}
