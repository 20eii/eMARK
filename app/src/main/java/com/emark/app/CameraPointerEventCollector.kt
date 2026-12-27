package com.emark.app

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * Owns the low-level Compose gesture boundary for camera pointer handlers.
 *
 * The original AwaitPointerEventScope is exposed to the handler so Compose's
 * restricted-suspension contract is preserved. Event passes, down semantics,
 * ordering, arbitration and gesture actions remain owned by the caller.
 */
internal class CameraPointerEventCollector(
    private val pointerInputScope: PointerInputScope
) {
    suspend fun collectGestures(
        block: suspend AwaitPointerEventScope.() -> Unit
    ) {
        pointerInputScope.awaitEachGesture {
            block()
        }
    }
}
