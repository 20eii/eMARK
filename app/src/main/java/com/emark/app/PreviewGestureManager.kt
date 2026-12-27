package com.emark.app

/**
 * Owns preview-swipe side effects after CameraTouchArbitrator has granted
 * ownership. A claimed swipe is delivered once, never once per move event.
 */
internal class PreviewGestureManager {
    private var active = false
    private var swipeDispatched = false

    fun begin() {
        active = true
        swipeDispatched = false
    }

    fun dispatch(
        decision: CameraTouchArbitrator.Decision,
        onSwipe: (CameraTouchArbitrator.SwipeAxis, Float, Float) -> Unit
    ): Boolean {
        if (!active || swipeDispatched ||
            decision.action != CameraTouchArbitrator.Action.PREVIEW_SWIPE
        ) return false

        val axis = decision.swipeAxis ?: return false
        swipeDispatched = true
        onSwipe(axis, decision.deltaX, decision.deltaY)
        return true
    }

    fun finish() {
        active = false
    }

    fun cancel() {
        active = false
        swipeDispatched = false
    }
}
