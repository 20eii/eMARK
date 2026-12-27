package com.emark.app

import android.util.Log
import androidx.camera.core.Camera
import androidx.compose.ui.geometry.Offset
import java.util.concurrent.Executor

/**
 * Owns the AE/AF interaction boundary for the preview.
 * Focus lifecycle is delegated to CameraFocusController; exposure requests
 * are kept out of the pointer-event loop.
 */
internal class AeAfGestureManager(
    private val focusController: CameraFocusController,
    private val mainExecutor: Executor
) {
    private val meteringPoints = AeAfPointState()

    /** Invalidates pending callbacks and drops both metering points for a closed UI session. */
    fun clearInteraction() {
        focusController.invalidate()
        meteringPoints.clear()
    }

    fun invalidateCamera() = clearInteraction()

    fun setFocusPoint(point: Offset) = meteringPoints.setFocusPoint(point)

    /** Starts a normal AF/AE interaction at one preview point. */
    fun focusAt(
        camera: Camera,
        point: Offset,
        lock: Boolean,
        onResult: (Boolean) -> Unit
    ) {
        meteringPoints.setFocusPoint(point)
        startSeparatedFocus(camera, lock, onResult)
    }

    fun moveExposurePoint(point: Offset) = meteringPoints.moveExposurePoint(point)

    fun moveFocusPoint(point: Offset) = meteringPoints.moveFocusPoint(point)

    fun clearMeteringPoints() = meteringPoints.clear()

    fun startFocus(
        camera: Camera,
        point: Offset,
        lock: Boolean,
        onResult: (Boolean) -> Unit
    ) = focusController.startFocus(camera, point, lock, onResult)

    fun startSeparatedFocus(
        camera: Camera,
        lock: Boolean,
        onResult: (Boolean) -> Unit
    ) {
        val points = meteringPoints.snapshot()
        val focusPoint = points.focusPoint ?: return onResult(false)
        val exposurePoint = points.exposurePoint ?: focusPoint
        focusController.startSeparatedFocus(camera, focusPoint, exposurePoint, lock, onResult)
    }

    fun setExposureCompensation(camera: Camera, value: Int) {
        try {
            val future = camera.cameraControl.setExposureCompensationIndex(value)
            future.addListener({
                try {
                    future.get()
                } catch (error: Exception) {
                    Log.e(TAG, "Failed to apply exposure compensation", error)
                }
            }, mainExecutor)
        } catch (error: Exception) {
            Log.e(TAG, "Unable to set exposure compensation", error)
        }
    }

    private companion object {
        const val TAG = "AeAfGestureManager"
    }
}