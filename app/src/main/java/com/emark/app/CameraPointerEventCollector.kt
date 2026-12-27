package com.emark.app

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * Owns low-level Compose pointer collection for camera gesture handlers.
 *
 * This is intentionally a transparent adapter: it preserves the same gesture
 * boundary, event pass, down semantics and event ordering used by the caller.
 * Gesture arbitration and actions remain in the camera feature layer.
 */
internal class CameraPointerEventCollector(
    private val pointerInputScope: PointerInputScope
) {
    suspend fun collectGestures(block: suspend Gesture.() -> Unit) {
        pointerInputScope.awaitEachGesture {
            Gesture(this).block()
        }
    }

    internal class Gesture(
        private val eventScope: AwaitPointerEventScope
    ) {
        suspend fun awaitDown(
            requireUnconsumed: Boolean = true,
            pass: PointerEventPass = PointerEventPass.Main
        ): PointerInputChange = eventScope.awaitFirstDown(
            requireUnconsumed = requireUnconsumed,
            pass = pass
        )

        suspend fun awaitEvent(
            pass: PointerEventPass = PointerEventPass.Main
        ): PointerEvent = eventScope.awaitPointerEvent(pass)
    }
}
