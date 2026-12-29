package com.emark.app

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewGestureInsetsMapperTest {
    @Test fun mapsWindowInsetsToOverlayWhenOverlayTouchesWindowEdges() {
        val result = PreviewGestureInsetsMapper.map(
            overlayWindowOrigin = Offset(0f, 0f),
            overlayWidth = 400f,
            overlayHeight = 800f,
            windowWidth = 400f,
            windowHeight = 800f,
            systemLeft = 24f,
            systemRight = 24f,
            systemBottom = 32f
        )
        assertEquals(24f, result.left)
        assertEquals(24f, result.right)
        assertEquals(32f, result.bottom)
    }

    @Test fun mapsInsetsWhenOverlayIsInsetInsideWindow() {
        val result = PreviewGestureInsetsMapper.map(
            overlayWindowOrigin = Offset(20f, 40f),
            overlayWidth = 360f,
            overlayHeight = 700f,
            windowWidth = 400f,
            windowHeight = 800f,
            systemLeft = 24f,
            systemRight = 24f,
            systemBottom = 32f
        )
        assertEquals(4f, result.left)
        assertEquals(4f, result.right)
        assertEquals(0f, result.bottom)
    }

    @Test fun returnsZeroForInvalidGeometry() {
        val result = PreviewGestureInsetsMapper.map(
            overlayWindowOrigin = Offset(Float.NaN, 0f),
            overlayWidth = 300f,
            overlayHeight = 500f,
            windowWidth = 400f,
            windowHeight = 800f,
            systemLeft = 24f,
            systemRight = 24f,
            systemBottom = 24f
        )
        assertEquals(0f, result.left)
        assertEquals(0f, result.right)
        assertEquals(0f, result.bottom)
    }
}
