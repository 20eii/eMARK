package com.emark.app

import androidx.camera.core.Camera
import androidx.camera.view.PreviewView
import androidx.compose.ui.geometry.Offset
import androidx.core.content.ContextCompat

/**
 * Owns one preview's AE/AF controller graph and its camera/session lifecycle.
 *
 * SafeTapFocus talks to this boundary instead of constructing or coordinating
 * the metering-state and CameraX focus controllers itself.
 */
internal class AeAfPreviewController(previewView: PreviewView) {
    private val gestureManager = AeAfGestureManager(
        focusController = CameraFocusController(previewView),
        mainExecutor = ContextCompat.getMainExecutor(previewView.context)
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
