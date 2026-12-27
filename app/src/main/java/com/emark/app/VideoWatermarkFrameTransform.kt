package com.emark.app

/**
 * Describes the display-oriented overlay bitmap used by Media3's video effect pipeline.
 *
 * The bitmap is authored in display dimensions. Media3's effect pipeline and the
 * retained track rotation metadata handle mapping that display-oriented overlay
 * to the encoded frame. Pre-rotating it here applies a second rotation: on portrait
 * recordings this made the watermark vertical and moved it to a side edge.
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
                // Keep the display-authored bitmap unrotated. Media3 handles the
                // source-frame orientation when rendering the overlay.
                overlayCounterRotationDegrees = 0
            )
        }
    }
}
