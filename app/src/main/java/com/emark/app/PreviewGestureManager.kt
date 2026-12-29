package com.emark.app

/**
 * Owns preview-swipe eligibility and side effects after the touch arbiter grants
 * ownership. System-navigation edge gestures remain owned by Android.
 */
internal class PreviewGestureManager {
    private var active = false
    private var swipeDispatched = false
    private var swipeEligible = true

    val canDispatchSwipe: Boolean get() = active && swipeEligible

    fun begin(
        startX: Float = 0f,
        startY: Float = 0f,
        width: Float = Float.POSITIVE_INFINITY,
        height: Float = Float.POSITIVE_INFINITY,
        leftSystemGestureInsetPx: Float = 0f,
        rightSystemGestureInsetPx: Float = 0f,
        bottomSystemGestureInsetPx: Float = 0f,
        enabled: Boolean = true
    ) {
        active = true
        swipeDispatched = false
        val left = leftSystemGestureInsetPx.coerceAtLeast(0f)
        val right = rightSystemGestureInsetPx.coerceAtLeast(0f)
        val bottom = bottomSystemGestureInsetPx.coerceAtLeast(0f)
        swipeEligible = enabled && width.isFinite() && height.isFinite() &&
            width > 0f && height > 0f &&
            startX >= left && startX <= width - right &&
            startY >= 0f && startY <= height - bottom
    }

    fun dispatch(
        decision: CameraTouchArbitrator.Decision,
        onSwipe: (CameraTouchArbitrator.SwipeAxis, Float, Float) -> Unit
    ): Boolean {
        if (!active || !swipeEligible || swipeDispatched ||
            decision.action != CameraTouchArbitrator.Action.PREVIEW_SWIPE
        ) return false

        val axis = decision.swipeAxis ?: return false
        swipeDispatched = true
        onSwipe(axis, decision.deltaX, decision.deltaY)
        return true
    }

    fun finish() {
        active = false
        swipeEligible = false
    }

    fun cancel() {
        active = false
        swipeDispatched = false
        swipeEligible = false
    }
}
