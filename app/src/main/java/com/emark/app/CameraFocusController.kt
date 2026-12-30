package com.emark.app

import android.content.Context
import android.util.Log
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.compose.ui.geometry.Offset
import androidx.core.content.ContextCompat
import java.util.concurrent.TimeUnit

/**
 * Owns CameraX focus requests and prevents stale asynchronous results from
 * overwriting the indicator for a newer request or camera instance.
 *
 * Points arrive in SurfaceRequest buffer coordinates after being mapped by
 * CameraXViewfinder's MutableCoordinateTransformer.
 */
internal class CameraFocusController(
    private val context: Context,
    private val surfaceResolution: Size
) {
    private var requestGeneration = 0L

    private val meteringPointFactory: SurfaceOrientedMeteringPointFactory? =
        if (surfaceResolution.width > 0 && surfaceResolution.height > 0) {
            SurfaceOrientedMeteringPointFactory(
                surfaceResolution.width.toFloat(),
                surfaceResolution.height.toFloat()
            )
        } else {
            null
        }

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
            val factory = meteringPointFactory
            if (factory == null || !isValidPoint(point)) {
                onResult(false)
                return
            }
            val meteringPoint = factory.createPoint(point.x, point.y)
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
            }, ContextCompat.getMainExecutor(context))
        } catch (error: Exception) {
            if (generation == requestGeneration) {
                Log.e("CameraFocusController", "Unable to start autofocus", error)
                onResult(false)
            }
        }
    }

    /**
     * Starts independent AF and AE metering regions. Both points are supplied
     * in CameraX source-surface pixels, not Compose layout coordinates.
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
            val factory = meteringPointFactory
            if (factory == null || !isValidPoint(focusPoint) || !isValidPoint(exposurePoint)) {
                onResult(false)
                return
            }
            val afPoint = factory.createPoint(focusPoint.x, focusPoint.y)
            val aePoint = factory.createPoint(exposurePoint.x, exposurePoint.y)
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
            }, ContextCompat.getMainExecutor(context))
        } catch (error: Exception) {
            if (generation == requestGeneration) {
                Log.e("CameraFocusController", "Unable to start separated AE/AF", error)
                onResult(false)
            }
        }
    }

    private fun isValidPoint(point: Offset): Boolean =
        point.x.isFinite() && point.y.isFinite() &&
            point.x >= 0f && point.y >= 0f &&
            point.x <= surfaceResolution.width.toFloat() &&
            point.y <= surfaceResolution.height.toFloat()
}
