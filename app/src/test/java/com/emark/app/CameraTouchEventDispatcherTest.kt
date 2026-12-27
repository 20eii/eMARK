package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraTouchEventDispatcherTest {
    private fun dispatcher(cleanups: () -> Unit = {}) = CameraTouchEventDispatcher(
        touchSlopPx = 12f,
        swipeThresholdPx = 55f,
        onSequenceEnd = cleanups
    )

    @Test fun oneFacadeOwnsPointerAndPinchLifecycle() {
        val d = dispatcher()
        d.down(1L, 10f, 10f, 100L)
        assertEquals(CameraTouchArbitrator.Action.PINCH_START, d.updatePointers(listOf(1L, 2L)).action)
        assertNull(d.updatePinch(20f, 1f, 1f, 5f))
        d.beginPinch(20f)
        assertTrue(d.updatePinch(40f, 1f, 1f, 5f) != null)
        d.updatePointers(listOf(1L))
        assertEquals(CameraTouchArbitrator.Owner.PINCH_FINISHED, d.owner)
        d.finish(200L)
        assertEquals(CameraTouchArbitrator.Owner.IDLE, d.owner)
    }

    @Test fun pinchZoomSideEffectIsRoutedThroughDispatcher() {
        val d = dispatcher()
        d.beginPinch(20f)
        var applied: Float? = null
        assertTrue(d.dispatchPinch(40f, 1f, 1f, 5f) { applied = it })
        assertTrue(applied != null && applied!! > 1f)
        assertFalse(d.dispatchPinch(40f, 1f, 1f, 5f) { applied = it })
    }

    @Test fun exposureResultIsAppliedOnlyWhenTheIndexChanges() {
        val d = dispatcher()
        d.beginExposure(0, -2, 2, 18f)
        val applied = mutableListOf<Int>()
        assertFalse(d.dispatchExposure(5f) { applied += it })
        assertTrue(d.dispatchExposure(18f) { applied += it })
        assertEquals(listOf(-1), applied)
        assertFalse(d.dispatchExposure(18f) { applied += it })
    }

    @Test fun sequenceEndCleansEveryGestureManagerOnce() {
        var calls = 0
        val d = dispatcher { calls++ }
        d.down(1L, 10f, 10f, 100L, startedOnExposureSlider = true)
        d.beginExposure(0, -2, 2, 18f)
        assertEquals(-1, d.dragExposure(18f))
        d.cancel()
        d.cancel()
        assertEquals(1, calls)
        assertNull(d.dragExposure(18f))
    }

    @Test fun edgeSwipeIsFilteredByTheDispatcher() {
        val d = dispatcher()
        d.down(1L, 5f, 200f, 100L)
        d.beginPreviewSwipe(5f, 200f, 300f, 600f, 24f, 24f, 24f)
        val decision = CameraTouchArbitrator.Decision(
            CameraTouchArbitrator.Owner.PREVIEW_SWIPE,
            CameraTouchArbitrator.Action.PREVIEW_SWIPE,
            deltaX = 60f,
            swipeAxis = CameraTouchArbitrator.SwipeAxis.HORIZONTAL
        )
        assertFalse(d.dispatchPreviewSwipe(decision) { _, _, _ -> })
        d.cancel()
    }

    @Test fun interiorSwipeIsDispatchedThroughTheDispatcher() {
        val d = dispatcher()
        d.down(1L, 100f, 200f, 100L)
        d.beginPreviewSwipe(100f, 200f, 300f, 600f, 24f, 24f, 24f)
        val decision = CameraTouchArbitrator.Decision(
            CameraTouchArbitrator.Owner.PREVIEW_SWIPE,
            CameraTouchArbitrator.Action.PREVIEW_SWIPE,
            deltaX = 60f,
            swipeAxis = CameraTouchArbitrator.SwipeAxis.HORIZONTAL
        )
        var dispatched = false
        assertTrue(d.dispatchPreviewSwipe(decision) { _, _, _ -> dispatched = true })
        assertTrue(dispatched)
        d.finish(200L)
    }

    @Test fun splitAeHandleDragIsOwnedUntilSequenceEnds() {
        val d = dispatcher()
        d.down(1L, 10f, 10f, 100L, startedOnExposurePoint = true)
        assertEquals(CameraTouchArbitrator.Owner.EXPOSURE_POINT, d.owner)
        assertEquals(CameraTouchArbitrator.Action.NONE, d.updatePointers(listOf(1L, 2L)).action)
        assertEquals(CameraTouchArbitrator.Action.EXPOSURE_POINT_DRAG, d.move(1L, 30f, 35f).action)
        d.finish(200L)
        assertEquals(CameraTouchArbitrator.Owner.IDLE, d.owner)
    }
}