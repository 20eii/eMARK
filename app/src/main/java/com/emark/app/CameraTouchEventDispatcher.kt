package com.emark.app

/**
 * Single facade for the complete preview-touch lifecycle. Compose remains the
 * platform event source, while ownership, pinch, preview-swipe, EV and cleanup
 * are coordinated here so individual recognizers cannot outlive the sequence.
 */
internal class CameraTouchEventDispatcher(
    touchSlopPx: Float,
    swipeThresholdPx: Float,
    longPressTimeoutMs: Long = 500L,
    private val onSequenceEnd: () -> Unit = {}
) {
    private val zoom = PreviewScaleZoomGestureManager()
    private val preview = PreviewGestureManager()
    private val exposure = ExposureCompensationController()
    private val events = CameraTouchEventManager(
        touchSlopPx = touchSlopPx,
        swipeThresholdPx = swipeThresholdPx,
        longPressTimeoutMs = longPressTimeoutMs,
        onSequenceEnd = {
            zoom.end()
            preview.cancel()
            exposure.cancel()
            onSequenceEnd()
        }
    )

    val owner: CameraTouchArbitrator.Owner get() = events.owner
    val pointerCount: Int get() = events.pointerCount
    val previewSwipeEligible: Boolean get() = preview.canDispatchSwipe

    fun down(
        pointerId: Long,
        x: Float,
        y: Float,
        eventTimeMs: Long,
        startedOnExposureSlider: Boolean = false,
        startedOnExposurePoint: Boolean = false
    ) = events.down(pointerId, x, y, eventTimeMs, startedOnExposureSlider, startedOnExposurePoint)

    fun updatePointers(pointerIds: List<Long>) = events.updatePointers(pointerIds)

    fun move(pointerId: Long, x: Float, y: Float) = events.move(pointerId, x, y)

    fun longPress(eventTimeMs: Long) = events.longPress(eventTimeMs)

    fun finish(eventTimeMs: Long) = events.finish(eventTimeMs)

    fun cancel() = events.cancel()

    fun beginPinch(span: Float) = zoom.begin(span)

    fun updatePinch(span: Float, currentZoomRatio: Float, minZoomRatio: Float, maxZoomRatio: Float): Float? =
        zoom.update(span, currentZoomRatio, minZoomRatio, maxZoomRatio)

    /** Routes a claimed pinch update and applies the resulting zoom through one callback. */
    fun dispatchPinch(
        span: Float,
        currentZoomRatio: Float,
        minZoomRatio: Float,
        maxZoomRatio: Float,
        onZoomRatio: (Float) -> Unit
    ): Boolean {
        val nextZoomRatio = updatePinch(span, currentZoomRatio, minZoomRatio, maxZoomRatio)
            ?: return false
        onZoomRatio(nextZoomRatio)
        return true
    }

    fun endPinch() = zoom.end()

    fun beginPreviewSwipe(
        startX: Float,
        startY: Float,
        width: Float,
        height: Float,
        leftInset: Float,
        rightInset: Float,
        bottomInset: Float,
        enabled: Boolean = true
    ) = preview.begin(
        startX = startX,
        startY = startY,
        width = width,
        height = height,
        leftSystemGestureInsetPx = leftInset,
        rightSystemGestureInsetPx = rightInset,
        bottomSystemGestureInsetPx = bottomInset,
        enabled = enabled
    )

    fun dispatchPreviewSwipe(
        decision: CameraTouchArbitrator.Decision,
        onSwipe: (CameraTouchArbitrator.SwipeAxis, Float, Float) -> Unit
    ) = preview.dispatch(decision, onSwipe)

    fun beginExposure(initialIndex: Int, lowerBound: Int, upperBound: Int, stepSizePx: Float) =
        exposure.begin(initialIndex, lowerBound, upperBound, stepSizePx)

    fun dragExposure(deltaY: Float): Int? = exposure.drag(deltaY)

    /** Applies an EV drag result through the caller's single side-effect boundary. */
    fun dispatchExposure(deltaY: Float, onExposureIndex: (Int) -> Unit): Boolean {
        val nextIndex = dragExposure(deltaY) ?: return false
        onExposureIndex(nextIndex)
        return true
    }

    fun finishExposure() = exposure.finish()
}
