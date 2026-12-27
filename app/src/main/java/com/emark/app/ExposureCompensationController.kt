package com.emark.app

/**
 * Owns the drag lifecycle and step accumulation for the preview EV slider.
 * The controller is UI- and CameraX-independent; callers apply returned indices.
 */
internal class ExposureCompensationController {
    private var active = false
    private var minIndex = 0
    private var maxIndex = 0
    private var currentIndex = 0
    private var accumulatedPixels = 0f
    private var pixelsPerStep = 1f

    val isActive: Boolean get() = active

    fun begin(
        initialIndex: Int,
        lowerBound: Int,
        upperBound: Int,
        stepSizePx: Float
    ) {
        require(lowerBound <= upperBound)
        require(stepSizePx.isFinite() && stepSizePx > 0f)
        minIndex = lowerBound
        maxIndex = upperBound
        currentIndex = initialIndex.coerceIn(lowerBound, upperBound)
        pixelsPerStep = stepSizePx
        accumulatedPixels = 0f
        active = true
    }

    /** Positive downward movement lowers EV, matching the existing camera UI. */
    fun drag(deltaY: Float): Int? {
        if (!active || !deltaY.isFinite()) return null
        accumulatedPixels += deltaY
        val steps = (accumulatedPixels / pixelsPerStep).toInt()
        if (steps == 0) return null

        accumulatedPixels -= steps * pixelsPerStep
        val next = (currentIndex - steps).coerceIn(minIndex, maxIndex)
        if (next == currentIndex) return null
        currentIndex = next
        return currentIndex
    }

    fun finish() {
        reset()
    }

    fun cancel() {
        reset()
    }

    private fun reset() {
        active = false
        accumulatedPixels = 0f
        pixelsPerStep = 1f
    }
}
