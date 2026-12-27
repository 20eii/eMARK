package com.emark.app

/**
 * Tracks pinch span and converts it into a bounded CameraX zoom ratio.
 * Gesture ownership remains the responsibility of CameraTouchArbitrator.
 */
internal class PreviewScaleZoomGestureManager {
    private var previousSpan = 0f

    fun begin(span: Float) {
        previousSpan = span.takeIf { it > 0f } ?: 0f
    }

    fun update(
        span: Float,
        currentZoomRatio: Float,
        minZoomRatio: Float,
        maxZoomRatio: Float
    ): Float? {
        if (previousSpan <= 0f || span <= 0f) return null
        val nextZoom = (currentZoomRatio * (span / previousSpan))
            .coerceIn(minZoomRatio, maxZoomRatio)
        previousSpan = span
        // Avoid issuing redundant CameraX zoom requests when the span is unchanged
        // or the zoom has already reached a configured bound.
        if (kotlin.math.abs(nextZoom - currentZoomRatio) < 0.0001f) return null
        return nextZoom
    }

    fun end() {
        previousSpan = 0f
    }
}
