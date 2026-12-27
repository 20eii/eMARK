package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraPreviewGestureActionRouterTest {
    private fun setup(): Pair<CameraTouchEventDispatcher, CameraPreviewGestureActionRouter> {
        val dispatcher = CameraTouchEventDispatcher(12f, 55f)
        return dispatcher to CameraPreviewGestureActionRouter(dispatcher)
    }

    @Test fun focusTapAndLockAreRoutedToSeparateCallbacks() {
        val (_, router) = setup()
        var taps = 0
        var locks = 0
        val tap = CameraTouchArbitrator.Decision(
            CameraTouchArbitrator.Owner.PENDING,
            CameraTouchArbitrator.Action.FOCUS_TAP
        )
        val lock = CameraTouchArbitrator.Decision(
            CameraTouchArbitrator.Owner.FOCUS_LOCK,
            CameraTouchArbitrator.Action.FOCUS_LOCK
        )
        assertTrue(router.dispatchFocus(tap, onTap = { taps++ }, onLock = { locks++ }))
        assertTrue(router.dispatchFocus(tap.copy(action = CameraTouchArbitrator.Action.FOCUS_LOCK),
            onTap = { taps++ }, onLock = { locks++ }))
        assertEquals(1, taps)
        assertEquals(1, locks)
    }

    @Test fun nonFocusDecisionDoesNotInvokeFocusCallbacks() {
        val (_, router) = setup()
        var calls = 0
        val decision = CameraTouchArbitrator.Decision(
            CameraTouchArbitrator.Owner.TRACKING,
            CameraTouchArbitrator.Action.NONE
        )
        assertFalse(router.dispatchFocus(decision, onTap = { calls++ }, onLock = { calls++ }))
        assertEquals(0, calls)
    }

    @Test fun aePointCallbackRunsOnlyAfterDragOwnershipIsGranted() {
        val (_, router) = setup()
        var drags = 0
        val pending = CameraTouchArbitrator.Decision(
            CameraTouchArbitrator.Owner.EXPOSURE_POINT,
            CameraTouchArbitrator.Action.NONE
        )
        val drag = pending.copy(action = CameraTouchArbitrator.Action.EXPOSURE_POINT_DRAG)
        assertFalse(router.dispatchExposurePoint(pending) { drags++ })
        assertTrue(router.dispatchExposurePoint(drag) { drags++ })
        assertEquals(1, drags)
    }

    @Test fun exposureAndPinchSideEffectsUseDispatcherBoundaries() {
        val (dispatcher, router) = setup()
        dispatcher.beginExposure(0, -2, 2, 18f)
        val ev = mutableListOf<Int>()
        assertTrue(router.dispatchExposure(18f) { ev += it })
        assertEquals(listOf(-1), ev)

        dispatcher.beginPinch(20f)
        var zoom: Float? = null
        assertTrue(router.dispatchPinch(40f, 1f, 1f, 5f) { zoom = it })
        assertEquals(2f, zoom!!, 0.0001f)
    }

    @Test fun previewSwipeIsRoutedOnlyWhenDispatcherAllowsIt() {
        val (dispatcher, router) = setup()
        dispatcher.down(1L, 100f, 200f, 100L)
        dispatcher.beginPreviewSwipe(100f, 200f, 300f, 600f, 24f, 24f, 24f)
        val swipe = CameraTouchArbitrator.Decision(
            CameraTouchArbitrator.Owner.PREVIEW_SWIPE,
            CameraTouchArbitrator.Action.PREVIEW_SWIPE,
            deltaX = 60f,
            swipeAxis = CameraTouchArbitrator.SwipeAxis.HORIZONTAL
        )
        var calls = 0
        assertTrue(router.dispatchPreviewSwipe(swipe) { _, _, _ -> calls++ })
        assertFalse(router.dispatchPreviewSwipe(swipe) { _, _, _ -> calls++ })
        assertEquals(1, calls)
        dispatcher.finish(200L)
    }
}
