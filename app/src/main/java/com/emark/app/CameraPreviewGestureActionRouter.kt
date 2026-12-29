package com.emark.app

/**
 * Routes already-arbitrated preview gesture decisions to camera/UI side effects.
 *
 * Compose remains responsible for collecting PointerEvents. This class keeps
 * the final decision-to-action mapping out of the composable event loop.
 */
internal class CameraPreviewGestureActionRouter(
    private val dispatcher: CameraTouchEventDispatcher
) {
    fun dispatchFocus(
        decision: CameraTouchArbitrator.Decision,
        onTap: () -> Unit,
        onLock: () -> Unit
    ): Boolean = when (decision.action) {
        CameraTouchArbitrator.Action.FOCUS_TAP -> {
            onTap()
            true
        }
        CameraTouchArbitrator.Action.FOCUS_LOCK -> {
            onLock()
            true
        }
        else -> false
    }

    fun dispatchExposure(deltaY: Float, onIndex: (Int) -> Unit): Boolean =
        dispatcher.dispatchExposure(deltaY, onIndex)

    fun dispatchExposurePoint(
        decision: CameraTouchArbitrator.Decision,
        onDrag: () -> Unit
    ): Boolean {
        if (decision.action != CameraTouchArbitrator.Action.EXPOSURE_POINT_DRAG) return false
        onDrag()
        return true
    }

    fun dispatchPinch(
        span: Float,
        currentZoomRatio: Float,
        minZoomRatio: Float,
        maxZoomRatio: Float,
        onZoomRatio: (Float) -> Unit
    ): Boolean = dispatcher.dispatchPinch(
        span, currentZoomRatio, minZoomRatio, maxZoomRatio, onZoomRatio
    )

    fun dispatchPreviewSwipe(
        decision: CameraTouchArbitrator.Decision,
        onSwipe: (CameraTouchArbitrator.SwipeAxis, Float, Float) -> Unit
    ): Boolean = dispatcher.dispatchPreviewSwipe(decision, onSwipe)
}
