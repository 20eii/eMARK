package com.emark.app

import android.view.Surface
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure calculations for sensor orientation and the visible camera preview frame.
 * The Activity remains portrait-locked; these values never rotate a parent layout.
 */
internal object CameraPreviewGeometry {

    internal data class FrameSize(
        val widthDp: Float,
        val heightDp: Float
    )

    internal data class SurfaceSize(
        val widthPx: Int,
        val heightPx: Int
    )

    internal data class AspectRatioSize(
        val width: Int,
        val height: Int
    )

    /**
     * Returns the ViewPort ratio in PreviewView layout coordinates.
     * CameraX receives the physical rotation separately in ViewPort.Builder;
     * the ratio itself must not be swapped again for landscape sensor rotation.
     */
    fun viewPortAspectRatio(
        ratioKey: String,
        previewWidthPx: Int,
        previewHeightPx: Int
    ): AspectRatioSize? {
        if (ratioKey == "FULL") {
            return if (previewWidthPx > 0 && previewHeightPx > 0) {
                AspectRatioSize(previewWidthPx, previewHeightPx)
            } else {
                null
            }
        }

        val parts = ratioKey.split(":")
        if (parts.size != 2) return AspectRatioSize(3, 4)
        val width = parts[0].toIntOrNull() ?: return AspectRatioSize(3, 4)
        val height = parts[1].toIntOrNull() ?: return AspectRatioSize(3, 4)
        return if (width > 0 && height > 0) AspectRatioSize(width, height)
        else AspectRatioSize(3, 4)
    }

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

    /**
     * ViewPort crop rects are calculated at bind time. Only a portrait/landscape axis
     * change requires a new ViewPort; flipping 0°<->180° or 90°<->270° does not.
     */
    fun isLandscapeOrientation(orientationDegrees: Int): Boolean = when (orientationDegrees) {
        0, 180 -> false
        90, 270 -> true
        else -> throw IllegalArgumentException("Orientation must be a normalized quadrant")
    }

    fun orientedAspectRatio(portraitAspectRatio: Float, isLandscape: Boolean): Float {
        val safeRatio = portraitAspectRatio.coerceAtLeast(0.01f)
        return if (isLandscape) 1f / safeRatio else safeRatio
    }

    /**
     * Chooses a landscape camera-stream target from the available preview bounds.
     * CameraX then resolves this target against sizes supported by the active camera.
     */
    fun fitSurfaceSize(boundsWidthPx: Int, boundsHeightPx: Int, aspectRatio: Float): SurfaceSize? {
        require(boundsWidthPx >= 0 && boundsHeightPx >= 0) {
            "Surface bounds cannot be negative"
        }
        require(aspectRatio > 1f && aspectRatio.isFinite()) {
            "Camera surface aspect ratio must be finite and landscape"
        }
        if (boundsWidthPx == 0 || boundsHeightPx == 0) return null

        val longSide = max(boundsWidthPx, boundsHeightPx)
        val shortSide = min(boundsWidthPx, boundsHeightPx)
        val width = min(longSide, (shortSide * aspectRatio).roundToInt()).coerceAtLeast(1)
        val height = (width / aspectRatio).roundToInt().coerceAtLeast(1)
        return SurfaceSize(width, height)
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
