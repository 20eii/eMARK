package com.emark.app

import android.view.Surface
import kotlin.math.min

/**
 * Pure calculations for sensor orientation and the visible camera preview frame.
 * The Activity remains portrait-locked; these values never rotate a parent layout.
 */
internal object CameraPreviewGeometry {

    internal data class FrameSize(
        val widthDp: Float,
        val heightDp: Float
    )

    fun orientationBucket(sensorDegrees: Int): Int {
        require(sensorDegrees in 0..359) { "Sensor orientation must be in 0..359" }
        return when (sensorDegrees) {
            in 315..359, in 0..44 -> 0
            in 45..134 -> 90
            in 135..224 -> 180
            else -> 270
        }
    }

    fun surfaceRotation(orientationDegrees: Int): Int = when (orientationDegrees) {
        90 -> Surface.ROTATION_270
        180 -> Surface.ROTATION_180
        270 -> Surface.ROTATION_90
        else -> Surface.ROTATION_0
    }

    fun controlRotation(orientationDegrees: Int): Float = when (orientationDegrees) {
        90 -> 270f
        180 -> 180f
        270 -> 90f
        else -> 0f
    }

    fun orientedAspectRatio(portraitAspectRatio: Float, isLandscape: Boolean): Float {
        val safeRatio = portraitAspectRatio.coerceAtLeast(0.01f)
        return if (isLandscape) 1f / safeRatio else safeRatio
    }

    /** Fits a requested width/height ratio inside the available portrait UI bounds. */
    fun fitFrame(boundsWidth: Float, boundsHeight: Float, aspectRatio: Float): FrameSize {
        require(boundsWidth >= 0f && boundsHeight >= 0f) { "Frame bounds cannot be negative" }
        require(aspectRatio > 0f && aspectRatio.isFinite()) {
            "Aspect ratio must be finite and positive"
        }
        if (boundsWidth == 0f || boundsHeight == 0f) return FrameSize(0f, 0f)

        val width = min(boundsWidth, boundsHeight * aspectRatio)
        return FrameSize(width, width / aspectRatio)
    }
}
