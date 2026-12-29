package com.emark.app

/**
 * Central lifecycle and pointer-ownership coordinator for one camera-preview
 * touch sequence. Gesture-specific behavior remains in the dedicated managers.
 *
 * This class is UI-framework independent; the Compose event loop forwards
 * pointer IDs and coordinates to it.
 */
internal class CameraTouchEventManager(
    touchSlopPx: Float,
    swipeThresholdPx: Float,
    longPressTimeoutMs: Long = 500L,
    private val onSequenceEnd: () -> Unit = {}
) {
    private val arbitrator = CameraTouchArbitrator(
        touchSlopPx = touchSlopPx,
        swipeThresholdPx = swipeThresholdPx,
        longPressTimeoutMs = longPressTimeoutMs
    )

    private val activePointerIds = linkedSetOf<Long>()
    private var primaryPointerId: Long? = null
    private var sequenceActive = false

    val owner: CameraTouchArbitrator.Owner
        get() = arbitrator.owner

    val pointerCount: Int
        get() = activePointerIds.size

    fun down(
        pointerId: Long,
        x: Float,
        y: Float,
        eventTimeMs: Long,
        startedOnExposureSlider: Boolean = false,
        startedOnExposurePoint: Boolean = false
    ): CameraTouchArbitrator.Decision {
        cancel()
        sequenceActive = true
        primaryPointerId = pointerId
        activePointerIds += pointerId
        return arbitrator.down(x, y, eventTimeMs, startedOnExposureSlider, startedOnExposurePoint)
    }

    /**
     * Reconciles the current Compose pointer set with the sequence.
     * A newly added pointer can claim pinch immediately; dropping below two
     * pointers ends pinch ownership so the remaining finger cannot become tap.
     */
    fun updatePointers(pointerIds: List<Long>): CameraTouchArbitrator.Decision {
        if (!sequenceActive) return CameraTouchArbitrator.Decision(owner, CameraTouchArbitrator.Action.NONE)

        val next = pointerIds.toSet()
        val added = next - activePointerIds
        activePointerIds.retainAll(next)
        activePointerIds.addAll(next)

        if (added.isNotEmpty() && activePointerIds.size >= 2) {
            return arbitrator.pointerDown(activePointerIds.size)
        }
        if (activePointerIds.size < 2 && owner == CameraTouchArbitrator.Owner.PINCH) {
            return arbitrator.pointerUp(activePointerIds.size)
        }
        return CameraTouchArbitrator.Decision(owner, CameraTouchArbitrator.Action.NONE)
    }

    fun move(
        pointerId: Long,
        x: Float,
        y: Float
    ): CameraTouchArbitrator.Decision {
        if (!sequenceActive || pointerId != primaryPointerId ||
            pointerId !in activePointerIds
        ) {
            return CameraTouchArbitrator.Decision(owner, CameraTouchArbitrator.Action.NONE)
        }
        return arbitrator.move(x, y, activePointerIds.size)
    }

    fun longPress(eventTimeMs: Long): CameraTouchArbitrator.Decision {
        if (!sequenceActive) return CameraTouchArbitrator.Decision(owner, CameraTouchArbitrator.Action.NONE)
        return arbitrator.longPress(eventTimeMs)
    }

    fun finish(eventTimeMs: Long): CameraTouchArbitrator.Decision {
        if (!sequenceActive) return CameraTouchArbitrator.Decision(owner, CameraTouchArbitrator.Action.NONE)
        val result = arbitrator.up(eventTimeMs)
        clearSequence()
        return result
    }

    fun cancel(): CameraTouchArbitrator.Decision {
        val result = arbitrator.cancel()
        clearSequence()
        return result
    }

    private fun clearSequence() {
        val wasActive = sequenceActive
        activePointerIds.clear()
        primaryPointerId = null
        sequenceActive = false
        if (wasActive) onSequenceEnd()
    }
}
