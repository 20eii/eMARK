package com.emark.app

/**
 * Maps a watermark authored in the video's displayed orientation back into the
 * encoded frame space used by Media3 effects before MP4 rotation metadata is applied.
 *
 * Android video rotation metadata represents the clockwise display rotation.
 * The overlay is counter-rotated in pixel space so the muxer's later clockwise
 * display rotation restores an upright watermark at the intended display-space anchor.
 */
internal data class VideoWatermarkFrameTransform(
    val encodedWidth: Int,
    val encodedHeight: Int,
    val displayWidth: Int,
    val displayHeight: Int,
    val overlayCounterRotationDegrees: Int
) {
    companion object {
        fun fromEncodedFrame(width: Int, height: Int, clockwiseRotationDegrees: Int): VideoWatermarkFrameTransform {
            require(width > 0 && height > 0) { "Encoded frame dimensions must be positive" }
            require(clockwiseRotationDegrees in setOf(0, 90, 180, 270)) {
                "Video rotation must be 0, 90, 180, or 270 degrees"
            }

            val swapsAxes = clockwiseRotationDegrees == 90 || clockwiseRotationDegrees == 270
            return VideoWatermarkFrameTransform(
                encodedWidth = width,
                encodedHeight = height,
                displayWidth = if (swapsAxes) height else width,
                displayHeight = if (swapsAxes) width else height,
                overlayCounterRotationDegrees = -clockwiseRotationDegrees
            )
        }
    }
}
