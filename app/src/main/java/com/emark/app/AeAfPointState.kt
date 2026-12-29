package com.emark.app

import androidx.compose.ui.geometry.Offset

/**
 * Keeps AF and AE metering locations independent, as required by split AE/AF
 * controls. Coordinates are preview-local and validated by the mapper before use.
 */
internal class AeAfPointState {
    data class Snapshot(
        val focusPoint: Offset?,
        val exposurePoint: Offset?
    )

    private var focusPoint: Offset? = null
    private var exposurePoint: Offset? = null

    fun setFocusPoint(point: Offset) {
        // A fresh tap focus starts both metering regions together; dragging the
        // AE handle afterwards separates them without moving the AF region.
        focusPoint = point
        exposurePoint = point
    }

    fun setExposurePoint(point: Offset) {
        exposurePoint = point
        if (focusPoint == null) focusPoint = point
    }

    fun moveFocusPoint(point: Offset) {
        focusPoint = point
    }

    fun moveExposurePoint(point: Offset) {
        exposurePoint = point
    }

    fun snapshot(): Snapshot = Snapshot(focusPoint, exposurePoint)

    fun clear() {
        focusPoint = null
        exposurePoint = null
    }
}
