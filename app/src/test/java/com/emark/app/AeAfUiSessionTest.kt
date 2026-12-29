package com.emark.app

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AeAfUiSessionTest {
    @Test
    fun beginFocusStartsVisibleUnlockedSessionAndAdvancesRequest() {
        val session = AeAfUiSession()
        val point = Offset(42f, 84f)

        session.beginFocus(point)

        assertTrue(session.showUi)
        assertEquals(point, session.tapPos)
        assertNull(session.focusSuccess)
        assertFalse(session.focusLocked)
        assertEquals(1, session.focusUiRequest)
    }

    @Test
    fun lockFocusKeepsOverlayVisibleAndLocksSession() {
        val session = AeAfUiSession()
        session.beginFocus(Offset(42f, 84f))

        session.lockFocus()

        assertTrue(session.showUi)
        assertTrue(session.focusLocked)
    }

    @Test
    fun hideClearsTransientFocusAndExposureUiState() {
        val session = AeAfUiSession()
        session.beginFocus(Offset(42f, 84f))
        session.lockFocus()
        session.setFocusResult(true)
        session.setExposurePoint(Offset(100f, 120f))

        session.hide()

        assertFalse(session.showUi)
        assertNull(session.focusSuccess)
        assertNull(session.exposurePointOverlay)
        assertTrue(session.focusLocked)
    }

    @Test
    fun cameraChangeResetsLockAndOverlayWithoutReusingOldMarker() {
        val session = AeAfUiSession()
        session.beginFocus(Offset(42f, 84f))
        session.lockFocus()
        session.setFocusResult(true)
        session.setExposurePoint(Offset(100f, 120f))

        session.onCameraChanged()

        assertFalse(session.showUi)
        assertFalse(session.focusLocked)
        assertNull(session.focusSuccess)
        assertNull(session.exposurePointOverlay)
    }

    @Test
    fun nextFocusRequestStartsFreshAndMovesTapPosition() {
        val session = AeAfUiSession()
        session.beginFocus(Offset(1f, 2f))
        session.setFocusResult(false)
        val nextPoint = Offset(80f, 90f)

        session.beginFocus(nextPoint)

        assertEquals(nextPoint, session.tapPos)
        assertNull(session.focusSuccess)
        assertFalse(session.focusLocked)
        assertEquals(2, session.focusUiRequest)
    }
}
