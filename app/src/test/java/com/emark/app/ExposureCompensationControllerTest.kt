package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExposureCompensationControllerTest {
    @Test fun accumulatesPartialMovementUntilOneStep() {
        val controller = ExposureCompensationController()
        controller.begin(initialIndex = 0, lowerBound = -3, upperBound = 3, stepSizePx = 18f)
        assertNull(controller.drag(8f))
        assertEquals(-1, controller.drag(10f))
    }

    @Test fun downwardMovementLowersEvAndUpwardMovementRaisesIt() {
        val controller = ExposureCompensationController()
        controller.begin(0, -4, 4, 18f)
        assertEquals(-1, controller.drag(18f))
        assertEquals(1, controller.drag(-36f))
    }

    @Test fun clampsToCameraExposureRange() {
        val controller = ExposureCompensationController()
        controller.begin(2, -2, 2, 18f)
        assertEquals(null, controller.drag(-18f))
        assertEquals(-2, controller.drag(72f))
    }

    @Test fun finishAndCancelClearTheActiveSequence() {
        val controller = ExposureCompensationController()
        controller.begin(0, -2, 2, 18f)
        assertTrue(controller.isActive)
        controller.finish()
        assertFalse(controller.isActive)
        assertNull(controller.drag(18f))
        controller.begin(0, -2, 2, 18f)
        controller.cancel()
        assertFalse(controller.isActive)
    }

    @Test fun rejectsInvalidStepSize() {
        val controller = ExposureCompensationController()
        try {
            controller.begin(0, -1, 1, 0f)
            throw AssertionError("Expected invalid step size to be rejected")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }
}
