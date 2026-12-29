package com.emark.app

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Small, platform-independent gesture arbiter for the camera preview.
 *
 * It assigns one owner to a pointer sequence so focus, EV, pinch and preview
 * swipes cannot independently act on the same touch stream.
 */
internal class CameraTouchArbitrator(
    private val touchSlopPx: Float,
    private val swipeThresholdPx: Float,
    private val longPressTimeoutMs: Long = 500L
) {
    init {
        require(touchSlopPx > 0f)
        require(swipeThresholdPx >= touchSlopPx)
        require(longPressTimeoutMs > 0L)
    }

    internal enum class Owner {
        IDLE, PENDING, EXPOSURE, EXPOSURE_POINT, TRACKING, PINCH, PINCH_FINISHED, FOCUS_LOCK, PREVIEW_SWIPE
    }

    internal enum class Action {
        NONE,
        EXPOSURE_START,
        EXPOSURE_DRAG,
        EXPOSURE_POINT_DRAG,
        PINCH_START,
        PINCH_UPDATE,
        FOCUS_TAP,
        FOCUS_LOCK,
        PREVIEW_SWIPE,
        FINISHED,
        CANCELLED
    }

    internal enum class SwipeAxis { HORIZONTAL, VERTICAL }

    internal data class Decision(
        val owner: Owner,
        val action: Action,
        val deltaX: Float = 0f,
        val deltaY: Float = 0f,
        val swipeAxis: SwipeAxis? = null
    )

    var owner: Owner = Owner.IDLE
        private set

    private var downX = 0f
    private var downY = 0f
    private var downTimeMs = 0L
    private var lastX = 0f
    private var lastY = 0f
    private var movedBeyondSlop = false

    fun down(
        x: Float,
        y: Float,
        eventTimeMs: Long,
        startedOnExposureSlider: Boolean = false,
        startedOnExposurePoint: Boolean = false
    ): Decision {
        reset()
        downX = x
        downY = y
        lastX = x
        lastY = y
        downTimeMs = eventTimeMs
        owner = when { startedOnExposureSlider -> Owner.EXPOSURE; startedOnExposurePoint -> Owner.EXPOSURE_POINT; else -> Owner.PENDING }
        return Decision(
            owner = owner,
            action = if (owner == Owner.EXPOSURE) Action.EXPOSURE_START else Action.NONE
        )
    }

    /**
     * Called immediately when a second pointer appears. There is deliberately
     * no short "pinch grace window": a late second finger can still claim pinch.
     */
    fun pointerDown(pointerCount: Int): Decision {
        if (pointerCount < 2) return Decision(owner, Action.NONE)
        if (owner == Owner.EXPOSURE || owner == Owner.EXPOSURE_POINT || owner == Owner.FOCUS_LOCK ||
            owner == Owner.PREVIEW_SWIPE || owner == Owner.PINCH_FINISHED || owner == Owner.IDLE
        ) {
            return Decision(owner, Action.NONE)
        }
        if (owner == Owner.PINCH) return Decision(owner, Action.PINCH_UPDATE)
        owner = Owner.PINCH
        return Decision(owner, Action.PINCH_START)
    }

    fun move(
        x: Float,
        y: Float,
        pointerCount: Int = 1
    ): Decision {
        if (pointerCount >= 2 && owner != Owner.EXPOSURE && owner != Owner.EXPOSURE_POINT) {
            return if (owner == Owner.PINCH) Decision(owner, Action.PINCH_UPDATE)
            else pointerDown(pointerCount)
        }

        val deltaX = x - downX
        val deltaY = y - downY
        val stepX = x - lastX
        val stepY = y - lastY
        lastX = x
        lastY = y

        return when (owner) {
            // EV owns the sequence: a secondary pointer must not cancel its drag.
            Owner.EXPOSURE -> Decision(owner, Action.EXPOSURE_DRAG, deltaX = stepX, deltaY = stepY)
            Owner.EXPOSURE_POINT -> {
                if (hypot(deltaX, deltaY) > touchSlopPx) {
                    movedBeyondSlop = true
                }
                if (movedBeyondSlop) {
                    Decision(owner, Action.EXPOSURE_POINT_DRAG, deltaX = stepX, deltaY = stepY)
                } else {
                    Decision(owner, Action.NONE, deltaX = stepX, deltaY = stepY)
                }
            }
            Owner.PINCH -> Decision(owner, Action.PINCH_UPDATE)
            Owner.PINCH_FINISHED -> Decision(owner, Action.NONE)
            Owner.FOCUS_LOCK, Owner.PREVIEW_SWIPE, Owner.IDLE ->
                Decision(owner, Action.NONE)
            Owner.PENDING, Owner.TRACKING -> {
                val distance = hypot(deltaX, deltaY)
                if (distance > touchSlopPx) {
                    movedBeyondSlop = true
                    owner = Owner.TRACKING
                }
                if (owner == Owner.TRACKING && distance >= swipeThresholdPx) {
                    owner = Owner.PREVIEW_SWIPE
                    val axis = if (abs(deltaX) >= abs(deltaY)) {
                        SwipeAxis.HORIZONTAL
                    } else {
                        SwipeAxis.VERTICAL
                    }
                    Decision(
                        owner = owner,
                        action = Action.PREVIEW_SWIPE,
                        deltaX = deltaX,
                        deltaY = deltaY,
                        swipeAxis = axis
                    )
                } else {
                    Decision(owner, Action.NONE, deltaX = deltaX, deltaY = deltaY)
                }
            }
        }
    }

    fun longPress(eventTimeMs: Long): Decision {
        if (owner != Owner.PENDING || movedBeyondSlop ||
            eventTimeMs - downTimeMs < longPressTimeoutMs
        ) {
            return Decision(owner, Action.NONE)
        }
        owner = Owner.FOCUS_LOCK
        return Decision(owner, Action.FOCUS_LOCK)
    }

    fun pointerUp(remainingPointerCount: Int): Decision {
        if (owner == Owner.PINCH && remainingPointerCount < 2) {
            // Stop zoom updates and never reinterpret the remaining finger as a tap.
            owner = Owner.PINCH_FINISHED
        }
        return Decision(owner, Action.NONE)
    }

    fun up(eventTimeMs: Long): Decision {
        val result = when {
            owner == Owner.EXPOSURE || owner == Owner.EXPOSURE_POINT -> Decision(owner, Action.FINISHED)
            owner == Owner.PINCH || owner == Owner.PINCH_FINISHED -> Decision(owner, Action.FINISHED)
            owner == Owner.PENDING && !movedBeyondSlop &&
                eventTimeMs - downTimeMs >= longPressTimeoutMs ->
                // Pointer-up can arrive after the long-press deadline when event delivery is delayed.
                // Resolve the elapsed hold before classifying the sequence as a tap.
                Decision(Owner.FOCUS_LOCK, Action.FOCUS_LOCK)
            owner == Owner.PENDING && !movedBeyondSlop ->
                Decision(owner, Action.FOCUS_TAP)
            owner == Owner.FOCUS_LOCK -> Decision(owner, Action.FINISHED)
            owner == Owner.PREVIEW_SWIPE -> Decision(owner, Action.FINISHED)
            else -> Decision(owner, Action.NONE)
        }
        reset()
        return result
    }

    fun cancel(): Decision {
        val previousOwner = owner
        reset()
        return Decision(previousOwner, Action.CANCELLED)
    }

    private fun reset() {
        owner = Owner.IDLE
        downX = 0f
        downY = 0f
        downTimeMs = 0L
        lastX = 0f
        lastY = 0f
        movedBeyondSlop = false
    }
}
