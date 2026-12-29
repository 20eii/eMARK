package com.emark.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

/**
 * Snapshot-backed UI lifecycle for one preview AE/AF interaction session.
 *
 * Keeps focus marker state and session transitions out of SafeTapFocus's
 * pointer-event collector while remaining observable by Compose.
 */
internal class AeAfUiSession {
    var showUi by mutableStateOf(false)
        private set
    var tapPos by mutableStateOf(Offset.Zero)
        private set
    var focusSuccess by mutableStateOf<Boolean?>(null)
        private set
    var focusLocked by mutableStateOf(false)
        private set
    var focusUiRequest by mutableStateOf(0)
        private set
    var exposurePointOverlay by mutableStateOf<Offset?>(null)
        private set

    fun beginFocus(position: Offset) {
        tapPos = position
        focusSuccess = null
        focusLocked = false
        focusUiRequest++
        showUi = true
    }

    fun lockFocus() {
        focusLocked = true
        showUi = true
    }

    fun setFocusResult(success: Boolean) {
        focusSuccess = success
    }

    fun setExposurePoint(position: Offset?) {
        exposurePointOverlay = position
    }

    fun hide() {
        showUi = false
        focusSuccess = null
        exposurePointOverlay = null
    }

    fun onCameraChanged() {
        showUi = false
        focusLocked = false
        focusSuccess = null
        exposurePointOverlay = null
    }
}
