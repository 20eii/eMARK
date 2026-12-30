package com.emark.app

import android.content.Context
import android.util.Size
import androidx.camera.core.Camera
import androidx.compose.ui.geometry.Offset
import androidx.core.content.ContextCompat

/**
 * Owns one preview's AE/AF controller graph and its camera/session lifecycle.
 *
 * Focus coordinates are already transformed into the CameraX surface coordinate
 * system by the active CameraXViewfinder.
 */
internal class AeAfPreviewController(
    context: Context,
    surfaceResolution: Size
) {
    private val gestureManager = AeAfGestureManager(
        focusController = CameraFocusController(context, surfaceResolution),
        mainExecutor = ContextCompat.getMainExecutor(context)
    )

    fun onCameraChanged() = gestureManager.invalidateCamera()

    fun clearInteraction() = gestureManager.clearInteraction()

    fun focusAt(
        camera: Camera,
        point: Offset,
        lock: Boolean,
        onResult: (Boolean) -> Unit
    ) = gestureManager.focusAt(camera, point, lock, onResult)

    fun moveExposurePoint(point: Offset) = gestureManager.moveExposurePoint(point)

    fun startSeparatedFocus(
        camera: Camera,
        lock: Boolean,
        onResult: (Boolean) -> Unit
    ) = gestureManager.startSeparatedFocus(camera, lock, onResult)

    fun setExposureCompensation(camera: Camera, value: Int) =
        gestureManager.setExposureCompensation(camera, value)
}
