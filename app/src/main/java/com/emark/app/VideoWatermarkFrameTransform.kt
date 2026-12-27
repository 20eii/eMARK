package com.emark.app

/**
 * Describes the overlay coordinate space used by Media3's video effect pipeline.
 *
 * The source track's rotation metadata is retained by the default muxer. For a
 * half-turn, Media3's decoded/effect frame and the final display transform already
 * account for that metadata; counter-rotating a display-authored overlay here
 * would move it to the opposite corner and turn its text upside down.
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
                // A 180-degree source is already represented in Media3's effect
                // coordinate space. Keep the overlay upright and at its authored
                // anchor; applying -180 here causes the observed top-right inversion.
                overlayCounterRotationDegrees = if (clockwiseRotationDegrees == 180) {
                    0
                } else {
                    -clockwiseRotationDegrees
                }
            )
        }
    }
}
