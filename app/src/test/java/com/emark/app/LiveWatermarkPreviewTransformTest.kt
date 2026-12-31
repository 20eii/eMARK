package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Test

class LiveWatermarkPreviewTransformTest {

    @Test
    fun keepsPortraitWatermarkInPortraitCoordinates() {
        assertEquals(
            LiveWatermarkPreviewTransform(720, 1280, 0f),
            LiveWatermarkPreviewTransform.fromPreviewFrame(720, 1280, 0)
        )
    }

    @Test
    fun rotatesWatermarkWithRightTurnedLandscapePreview() {
        assertEquals(
            LiveWatermarkPreviewTransform(540, 960, 270f),
            LiveWatermarkPreviewTransform.fromPreviewFrame(960, 540, 90)
        )
    }

    @Test
    fun rotatesWatermarkWithLeftTurnedLandscapePreview() {
        assertEquals(
            LiveWatermarkPreviewTransform(540, 960, 90f),
            LiveWatermarkPreviewTransform.fromPreviewFrame(960, 540, 270)
        )
    }

    @Test
    fun followsUpsideDownPortraitPreview() {
        assertEquals(
            LiveWatermarkPreviewTransform(720, 1280, 180f),
            LiveWatermarkPreviewTransform.fromPreviewFrame(720, 1280, 180)
        )
    }

    @Test
    fun squarePreviewKeepsItsBoundsWhenWatermarkRotates() {
        assertEquals(
            LiveWatermarkPreviewTransform(720, 720, 270f),
            LiveWatermarkPreviewTransform.fromPreviewFrame(720, 720, 90)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyPreviewFrames() {
        LiveWatermarkPreviewTransform.fromPreviewFrame(0, 720, 90)
    }
}
