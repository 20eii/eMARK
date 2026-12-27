package com.emark.app

import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.view.PreviewView
import androidx.compose.ui.geometry.Offset
import androidx.core.content.ContextCompat
import java.util.concurrent.TimeUnit

/**
 * Owns CameraX focus requests and prevents stale asynchronous results from
 * overwriting the indicator for a newer request or camera instance.
 */
internal class CameraFocusController(
    private val previewView: PreviewView
) {
    private var requestGeneration = 0L

    fun invalidate() {
        requestGeneration++
    }

    fun startFocus(
        camera: Camera,
        point: Offset,
        lock: Boolean,
        onResult: (Boolean) -> Unit
    ) {
        val generation = ++requestGeneration
        try {
            if (previewView.width <= 0 || previewView.height <= 0 ||
                !point.x.isFinite() || !point.y.isFinite() ||
                point.x < 0f || point.y < 0f ||
                point.x > previewView.width.toFloat() ||
                point.y > previewView.height.toFloat()
            ) {
                onResult(false)
                return
            }
            val meteringPoint = previewView.meteringPointFactory.createPoint(point.x, point.y)
            val builder = FocusMeteringAction.Builder(
                meteringPoint,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
            )
            if (lock) {
                builder.disableAutoCancel()
            } else {
                builder.setAutoCancelDuration(3, TimeUnit.SECONDS)
            }

            val future = camera.cameraControl.startFocusAndMetering(builder.build())
            future.addListener({
                if (generation != requestGeneration) return@addListener
                try {
                    onResult(future.get().isFocusSuccessful)
                } catch (error: Exception) {
                    Log.e("CameraFocusController", "Autofocus request failed", error)
                    onResult(false)
                }
            }, ContextCompat.getMainExecutor(previewView.context))
        } catch (error: Exception) {
            if (generation == requestGeneration) {
                Log.e("CameraFocusController", "Unable to start autofocus", error)
                onResult(false)
            }
        }
    }

    /**
     * Starts independent AF and AE metering regions. Both points are supplied
     * in PreviewView-local pixels; CameraX performs its own crop/sensor mapping.
     */
    fun startSeparatedFocus(
        camera: Camera,
        focusPoint: Offset,
        exposurePoint: Offset,
        lock: Boolean,
        onResult: (Boolean) -> Unit
    ) {
        val generation = ++requestGeneration
        try {
            if (!isValidPoint(focusPoint) || !isValidPoint(exposurePoint)) {
                onResult(false)
                return
            }
            val afPoint = previewView.meteringPointFactory.createPoint(focusPoint.x, focusPoint.y)
            val aePoint = previewView.meteringPointFactory.createPoint(exposurePoint.x, exposurePoint.y)
            val builder = FocusMeteringAction.Builder(afPoint, FocusMeteringAction.FLAG_AF)
                .addPoint(aePoint, FocusMeteringAction.FLAG_AE)
            if (lock) builder.disableAutoCancel()
            else builder.setAutoCancelDuration(3, TimeUnit.SECONDS)

            val future = camera.cameraControl.startFocusAndMetering(builder.build())
            future.addListener({
                if (generation != requestGeneration) return@addListener
                try {
                    onResult(future.get().isFocusSuccessful)
                } catch (error: Exception) {
                    Log.e("CameraFocusController", "Separated AE/AF request failed", error)
                    onResult(false)
                }
            }, ContextCompat.getMainExecutor(previewView.context))
        } catch (error: Exception) {
            if (generation == requestGeneration) {
                Log.e("CameraFocusController", "Unable to start separated AE/AF", error)
                onResult(false)
            }
        }
    }

    private fun isValidPoint(point: Offset): Boolean =
        previewView.width > 0 && previewView.height > 0 &&
            point.x.isFinite() && point.y.isFinite() &&
            point.x >= 0f && point.y >= 0f &&
            point.x <= previewView.width.toFloat() &&
            point.y <= previewView.height.toFloat()
}