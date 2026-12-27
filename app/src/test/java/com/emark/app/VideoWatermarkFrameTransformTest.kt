package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoWatermarkFrameTransformTest {

    @Test
    fun keepsLandscapeFrameUnchangedAtZeroDegrees() {
        assertEquals(
            VideoWatermarkFrameTransform(1920, 1080, 1920, 1080, 0),
            VideoWatermarkFrameTransform.fromEncodedFrame(1920, 1080, 0)
        )
    }

    @Test
    fun keepsDisplayOrientedOverlayUnrotatedForClockwisePortraitRotation() {
        assertEquals(
            VideoWatermarkFrameTransform(1920, 1080, 1080, 1920, 0),
            VideoWatermarkFrameTransform.fromEncodedFrame(1920, 1080, 90)
        )
    }

    @Test
    fun keepsDisplayOrientedOverlayUnrotatedForReversePortraitRotation() {
        assertEquals(
            VideoWatermarkFrameTransform(1920, 1080, 1080, 1920, 0),
            VideoWatermarkFrameTransform.fromEncodedFrame(1920, 1080, 270)
        )
    }

    @Test
    fun keepsHalfTurnWatermarkInDisplayOrientationAndAnchor() {
        assertEquals(
            VideoWatermarkFrameTransform(1920, 1080, 1920, 1080, 0),
            VideoWatermarkFrameTransform.fromEncodedFrame(1920, 1080, 180)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedRotationInsteadOfSilentlyMisplacingWatermark() {
        VideoWatermarkFrameTransform.fromEncodedFrame(1920, 1080, 45)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyFrameDimensions() {
        VideoWatermarkFrameTransform.fromEncodedFrame(0, 1080, 0)
    }
}
