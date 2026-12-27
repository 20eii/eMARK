package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraTouchArbitratorTest {
    private fun arbiter() = CameraTouchArbitrator(
        touchSlopPx = 12f,
        swipeThresholdPx = 55f,
        longPressTimeoutMs = 500L
    )

    @Test fun quickStationaryTouchBecomesFocusTap() {
        val arena = arbiter()
        arena.down(10f, 10f, 100L)
        assertEquals(CameraTouchArbitrator.Action.FOCUS_TAP, arena.up(220L).action)
    }

    @Test fun stationaryHoldBecomesFocusLock() {
        val arena = arbiter()
        arena.down(10f, 10f, 100L)
        assertEquals(CameraTouchArbitrator.Action.FOCUS_LOCK, arena.longPress(600L).action)
        assertEquals(CameraTouchArbitrator.Action.FINISHED, arena.up(700L).action)
    }

    @Test fun delayedPointerUpAtLongPressDeadlineBecomesFocusLock() {
        val arena = arbiter()
        arena.down(10f, 10f, 100L)

        // The event loop may receive UP after the 500 ms deadline before its timeout resumes.
        assertEquals(CameraTouchArbitrator.Action.FOCUS_LOCK, arena.up(600L).action)
        assertEquals(CameraTouchArbitrator.Owner.IDLE, arena.owner)
    }

    @Test fun pointerUpBeforeLongPressDeadlineRemainsFocusTap() {
        val arena = arbiter()
        arena.down(10f, 10f, 100L)

        assertEquals(CameraTouchArbitrator.Action.FOCUS_TAP, arena.up(599L).action)
    }

    @Test fun secondPointerCanClaimPinchEvenAfterLongDelay() {
        val arena = arbiter()
        arena.down(10f, 10f, 100L)
        assertEquals(CameraTouchArbitrator.Action.NONE, arena.longPress(450L).action)
        arena.move(15f, 12f)
        assertEquals(CameraTouchArbitrator.Action.PINCH_START, arena.pointerDown(2).action)
        assertEquals(CameraTouchArbitrator.Action.PINCH_UPDATE, arena.move(18f, 14f, pointerCount = 2).action)
        assertEquals(CameraTouchArbitrator.Action.FINISHED, arena.up(900L).action)
    }

    @Test fun movementBetweenSlopAndSwipeThresholdCancelsFocusWithoutSwipe() {
        val arena = arbiter()
        arena.down(10f, 10f, 100L)
        assertEquals(CameraTouchArbitrator.Owner.TRACKING, arena.move(35f, 10f).owner)
        assertEquals(CameraTouchArbitrator.Action.NONE, arena.up(220L).action)
    }

    @Test fun swipeClaimsSequenceOnlyAfterThreshold() {
        val arena = arbiter()
        arena.down(10f, 10f, 100L)
        assertEquals(CameraTouchArbitrator.Action.NONE, arena.move(40f, 12f).action)
        val swipe = arena.move(70f, 12f)
        assertEquals(CameraTouchArbitrator.Action.PREVIEW_SWIPE, swipe.action)
        assertEquals(CameraTouchArbitrator.SwipeAxis.HORIZONTAL, swipe.swipeAxis)
    }

    @Test fun exposureSliderOwnsSequenceAndBlocksPinch() {
        val arena = arbiter()
        assertEquals(
            CameraTouchArbitrator.Action.EXPOSURE_START,
            arena.down(10f, 10f, 100L, startedOnExposureSlider = true).action
        )
        assertEquals(CameraTouchArbitrator.Owner.EXPOSURE, arena.pointerDown(2).owner)
        assertEquals(CameraTouchArbitrator.Action.EXPOSURE_DRAG, arena.move(10f, 25f).action)
    }

    @Test fun pinchDoesNotTurnIntoTapAfterOneFingerLifts() {
        val arena = arbiter()
        arena.down(10f, 10f, 100L)
        arena.pointerDown(2)
        arena.pointerUp(1)
        assertEquals(CameraTouchArbitrator.Action.NONE, arena.move(12f, 12f).action)
        assertEquals(CameraTouchArbitrator.Action.FINISHED, arena.up(300L).action)
    }

    @Test fun movementCancelsLongPress() {
        val arena = arbiter()
        arena.down(10f, 10f, 100L)
        arena.move(30f, 10f)
        assertEquals(CameraTouchArbitrator.Action.NONE, arena.longPress(700L).action)
    }

    @Test fun exposurePointOwnsDragAndBlocksPinch() {
        val arbiter = CameraTouchArbitrator(12f, 55f)
        arbiter.down(20f, 20f, 100L, startedOnExposurePoint = true)
        assertEquals(CameraTouchArbitrator.Owner.EXPOSURE_POINT, arbiter.owner)
        assertEquals(CameraTouchArbitrator.Action.NONE, arbiter.pointerDown(2).action)
        assertEquals(CameraTouchArbitrator.Action.NONE, arbiter.move(25f, 25f, pointerCount = 2).action)
        val drag = arbiter.move(35f, 45f, pointerCount = 2)
        assertEquals(CameraTouchArbitrator.Action.EXPOSURE_POINT_DRAG, drag.action)
        // Delta is incremental from the immediately preceding pointer event.
        assertEquals(10f, drag.deltaX)
        assertEquals(20f, drag.deltaY)
        assertEquals(CameraTouchArbitrator.Action.FINISHED, arbiter.up(200L).action)
    }
}