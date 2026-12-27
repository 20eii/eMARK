package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraTouchEventManagerTest {
    private fun manager() = CameraTouchEventManager(
        touchSlopPx = 12f,
        swipeThresholdPx = 55f,
        longPressTimeoutMs = 500L
    )

    @Test fun tracksPointerIdsAndClaimsPinchWhenSecondPointerArrives() {
        val manager = manager()
        manager.down(10L, 10f, 10f, 100L)
        val decision = manager.updatePointers(listOf(10L, 20L))
        assertEquals(CameraTouchArbitrator.Action.PINCH_START, decision.action)
        assertEquals(2, manager.pointerCount)
        assertEquals(CameraTouchArbitrator.Owner.PINCH, manager.owner)
    }

    @Test fun pinchReleaseDoesNotReinterpretRemainingPointerAsTap() {
        val manager = manager()
        manager.down(10L, 10f, 10f, 100L)
        manager.updatePointers(listOf(10L, 20L))
        val release = manager.updatePointers(listOf(20L))
        assertEquals(CameraTouchArbitrator.Owner.PINCH_FINISHED, release.owner)
        assertEquals(CameraTouchArbitrator.Action.NONE, manager.move(20L, 15f, 15f).action)
        assertEquals(CameraTouchArbitrator.Action.FINISHED, manager.finish(300L).action)
        assertEquals(0, manager.pointerCount)
    }

    @Test fun secondaryPointerCanClaimPinchAfterInitialDrag() {
        val manager = manager()
        manager.down(1L, 0f, 0f, 100L)
        manager.move(1L, 20f, 2f)
        assertEquals(CameraTouchArbitrator.Owner.TRACKING, manager.owner)
        assertEquals(
            CameraTouchArbitrator.Action.PINCH_START,
            manager.updatePointers(listOf(1L, 2L)).action
        )
    }

    @Test fun exposureOwnershipBlocksSecondaryPointerPinch() {
        val manager = manager()
        manager.down(1L, 0f, 0f, 100L, startedOnExposureSlider = true)
        val decision = manager.updatePointers(listOf(1L, 2L))
        assertEquals(CameraTouchArbitrator.Owner.EXPOSURE, decision.owner)
        assertEquals(CameraTouchArbitrator.Action.EXPOSURE_DRAG, manager.move(1L, 0f, 20f).action)
    }

    @Test fun cancelClearsPointerIdsAndOwner() {
        val manager = manager()
        manager.down(1L, 0f, 0f, 100L)
        manager.updatePointers(listOf(1L, 2L))
        assertEquals(CameraTouchArbitrator.Action.CANCELLED, manager.cancel().action)
        assertEquals(0, manager.pointerCount)
        assertEquals(CameraTouchArbitrator.Owner.IDLE, manager.owner)
        assertFalse(manager.finish(500L).action == CameraTouchArbitrator.Action.FOCUS_TAP)
    }

    @Test fun onlyPrimaryPointerCanDriveSinglePointerMovement() {
        val manager = manager()
        manager.down(1L, 0f, 0f, 100L)
        val ignored = manager.move(2L, 100f, 0f)
        assertEquals(CameraTouchArbitrator.Action.NONE, ignored.action)
        assertTrue(manager.owner == CameraTouchArbitrator.Owner.PENDING)
    }

    @Test fun completedSequenceCanStartAgain() {
        val manager = manager()
        manager.down(1L, 0f, 0f, 100L)
        assertEquals(CameraTouchArbitrator.Action.FOCUS_TAP, manager.finish(200L).action)
        manager.down(2L, 5f, 5f, 300L)
        assertEquals(CameraTouchArbitrator.Action.FOCUS_TAP, manager.finish(400L).action)
    }
    @Test fun sequenceEndCallbackRunsOnFinishAndCancel() {
        var cleanups = 0
        val manager = CameraTouchEventManager(
            touchSlopPx = 12f,
            swipeThresholdPx = 55f,
            onSequenceEnd = { cleanups++ }
        )
        manager.down(1L, 0f, 0f, 100L)
        assertEquals(0, cleanups)
        manager.finish(200L)
        assertEquals(1, cleanups)
        manager.down(2L, 0f, 0f, 300L)
        manager.cancel()
        assertEquals(2, cleanups)
    }

    @Test fun repeatedCancelDoesNotDispatchDuplicateCleanup() {
        var cleanups = 0
        val manager = CameraTouchEventManager(
            touchSlopPx = 12f,
            swipeThresholdPx = 55f,
            onSequenceEnd = { cleanups++ }
        )
        manager.down(1L, 0f, 0f, 100L)
        manager.cancel()
        manager.cancel()
        assertEquals(1, cleanups)
    }


    @Test fun exposurePointOwnershipBlocksSecondaryPointerAndTracksPrimaryDrag() {
        val manager = manager()
        manager.down(1L, 10f, 10f, 100L, startedOnExposurePoint = true)
        assertEquals(CameraTouchArbitrator.Owner.EXPOSURE_POINT, manager.owner)
        assertEquals(CameraTouchArbitrator.Action.NONE, manager.updatePointers(listOf(1L, 2L)).action)
        assertEquals(CameraTouchArbitrator.Action.EXPOSURE_POINT_DRAG, manager.move(1L, 30f, 40f).action)
        assertEquals(CameraTouchArbitrator.Action.FINISHED, manager.finish(300L).action)
    }
}