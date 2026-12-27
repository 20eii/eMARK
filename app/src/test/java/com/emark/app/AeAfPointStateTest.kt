package com.emark.app

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AeAfPointStateTest {
    @Test fun firstFocusPointInitializesBothMetersTogether() {
        val state = AeAfPointState()
        val point = Offset(40f, 60f)
        state.setFocusPoint(point)
        assertEquals(AeAfPointState.Snapshot(point, point), state.snapshot())
    }

    @Test fun exposurePointCanMoveWithoutMovingFocusPoint() {
        val state = AeAfPointState()
        val focus = Offset(40f, 60f)
        val exposure = Offset(120f, 180f)
        state.setFocusPoint(focus)
        state.moveExposurePoint(exposure)
        assertEquals(focus, state.snapshot().focusPoint)
        assertEquals(exposure, state.snapshot().exposurePoint)
    }

    @Test fun focusPointCanMoveWithoutMovingExposurePoint() {
        val state = AeAfPointState()
        val focus = Offset(40f, 60f)
        val exposure = Offset(120f, 180f)
        state.setFocusPoint(focus)
        state.moveFocusPoint(exposure)
        assertEquals(exposure, state.snapshot().focusPoint)
        assertEquals(focus, state.snapshot().exposurePoint)
    }

    @Test fun eitherPointCanBeInitializedFirst() {
        val state = AeAfPointState()
        val exposure = Offset(100f, 140f)
        state.setExposurePoint(exposure)
        assertEquals(AeAfPointState.Snapshot(exposure, exposure), state.snapshot())
    }

    @Test fun clearResetsBothPoints() {
        val state = AeAfPointState()
        state.setFocusPoint(Offset(10f, 20f))
        state.clear()
        assertNull(state.snapshot().focusPoint)
        assertNull(state.snapshot().exposurePoint)
    }

    @Test fun freshFocusTapRejoinsTheAfAndAePoints() {
        val state = AeAfPointState()
        val firstFocus = Offset(40f, 60f)
        state.setFocusPoint(firstFocus)
        state.moveExposurePoint(Offset(120f, 180f))
        val nextFocus = Offset(90f, 110f)
        state.setFocusPoint(nextFocus)
        assertEquals(AeAfPointState.Snapshot(nextFocus, nextFocus), state.snapshot())
    }
}