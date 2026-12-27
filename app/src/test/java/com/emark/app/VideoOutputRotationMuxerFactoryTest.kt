package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoOutputRotationMuxerFactoryTest {
    @Test
    fun clearsHalfTurnMetadataAfterFrameRotation() {
        assertEquals(0, normalizeProcessedVideoRotationMetadata(180))
        assertEquals(0, normalizeProcessedVideoRotationMetadata(-180))
        assertEquals(0, normalizeProcessedVideoRotationMetadata(540))
    }

    @Test
    fun preservesQuarterTurnAndZeroMetadata() {
        assertEquals(0, normalizeProcessedVideoRotationMetadata(0))
        assertEquals(90, normalizeProcessedVideoRotationMetadata(90))
        assertEquals(-90, normalizeProcessedVideoRotationMetadata(-90))
        assertEquals(270, normalizeProcessedVideoRotationMetadata(270))
    }
}
