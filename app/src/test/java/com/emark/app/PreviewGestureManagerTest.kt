package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewGestureManagerTest {
    private fun swipeDecision() = CameraTouchArbitrator.Decision(
        owner = CameraTouchArbitrator.Owner.PREVIEW_SWIPE,
        action = CameraTouchArbitrator.Action.PREVIEW_SWIPE,
        deltaX = 60f,
        deltaY = 2f,
        swipeAxis = CameraTouchArbitrator.SwipeAxis.HORIZONTAL
    )

    @Test fun swipeIsIgnoredBeforeSequenceBegins() {
        val manager = PreviewGestureManager()
        assertFalse(manager.dispatch(swipeDecision()) { _, _, _ -> })
    }

    @Test fun claimedSwipeIsDispatchedOnlyOnce() {
        val manager = PreviewGestureManager()
        manager.begin(width = 300f, height = 600f)
        var calls = 0
        val first = manager.dispatch(swipeDecision()) { axis, dx, dy ->
            assertEquals(CameraTouchArbitrator.SwipeAxis.HORIZONTAL, axis)
            assertEquals(60f, dx)
            assertEquals(2f, dy)
            calls++
        }
        val second = manager.dispatch(swipeDecision()) { _, _, _ -> calls++ }
        assertTrue(first)
        assertFalse(second)
        assertEquals(1, calls)
    }

    @Test fun nextSequenceCanDispatchAgain() {
        val manager = PreviewGestureManager()
        manager.begin(width = 300f, height = 600f)
        assertTrue(manager.dispatch(swipeDecision()) { _, _, _ -> })
        manager.finish()
        manager.begin(width = 300f, height = 600f)
        assertTrue(manager.dispatch(swipeDecision()) { _, _, _ -> })
    }

    @Test fun cancelResetsTheDispatchGate() {
        val manager = PreviewGestureManager()
        manager.begin(width = 300f, height = 600f)
        assertTrue(manager.dispatch(swipeDecision()) { _, _, _ -> })
        manager.cancel()
        assertFalse(manager.dispatch(swipeDecision()) { _, _, _ -> })
    }

    @Test fun systemEdgeOriginDoesNotClaimPreviewSwipe() {
        val manager = PreviewGestureManager()
        manager.begin(startX = 8f, startY = 200f, width = 300f, height = 600f, systemGestureInsetPx = 24f)
        assertFalse(manager.dispatch(swipeDecision()) { _, _, _ -> })
    }

    @Test fun gesturesInsideSystemInsetsRemainEligible() {
        val manager = PreviewGestureManager()
        manager.begin(startX = 40f, startY = 200f, width = 300f, height = 600f, systemGestureInsetPx = 24f)
        assertTrue(manager.dispatch(swipeDecision()) { _, _, _ -> })
    }
}
