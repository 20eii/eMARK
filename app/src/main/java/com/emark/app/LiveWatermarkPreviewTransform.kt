package com.emark.app

import android.view.Surface

/**
 * Maps the live watermark bitmap from its unrotated source frame into the same
 * display orientation used by CameraX for the portrait-locked camera preview.
 *
 * The transformed image bounds always match the visible preview frame. Saved
 * photo/video watermark pipelines deliberately do not use this UI-only transform.
 */
internal data class LiveWatermarkPreviewTransform(
    val sourceWidthPx: Int,
    val sourceHeightPx: Int,
    val rotationDegrees: Float
) {
    companion object {
        fun fromPreviewFrame(
            frameWidthPx: Int,
            frameHeightPx: Int,
            physicalOrientationDegrees: Int
        ): LiveWatermarkPreviewTransform {
            require(frameWidthPx > 0 && frameHeightPx > 0) {
                "Preview frame dimensions must be positive"
            }

            val targetRotation = CameraPreviewGeometry.surfaceRotation(physicalOrientationDegrees)
            val rotationDegrees = when (targetRotation) {
                Surface.ROTATION_0 -> 0f
                Surface.ROTATION_90 -> 90f
                Surface.ROTATION_180 -> 180f
                Surface.ROTATION_270 -> 270f
                else -> throw IllegalArgumentException("Unsupported target rotation")
            }
            val swapsAxes = targetRotation == Surface.ROTATION_90 ||
                targetRotation == Surface.ROTATION_270

            return LiveWatermarkPreviewTransform(
                sourceWidthPx = if (swapsAxes) frameHeightPx else frameWidthPx,
                sourceHeightPx = if (swapsAxes) frameWidthPx else frameHeightPx,
                rotationDegrees = rotationDegrees
            )
        }
    }
}
