package com.emark.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreviewScaleZoomGestureManagerTest {
    @Test fun pinchIncreasesZoomWhenSpanExpands() {
        val manager = PreviewScaleZoomGestureManager()
        manager.begin(100f)
        assertEquals(2f, manager.update(200f, 1f, 1f, 8f)!!, 0.001f)
    }

    @Test fun pinchDecreasesZoomWhenSpanContracts() {
        val manager = PreviewScaleZoomGestureManager()
        manager.begin(200f)
        assertEquals(1f, manager.update(100f, 2f, 1f, 8f)!!, 0.001f)
    }

    @Test fun zoomIsClampedToCameraRange() {
        val manager = PreviewScaleZoomGestureManager()
        manager.begin(100f)
        assertEquals(4f, manager.update(800f, 1f, 1f, 4f)!!, 0.001f)
    }

    @Test fun invalidSpanDoesNotProduceZoom() {
        val manager = PreviewScaleZoomGestureManager()
        manager.begin(0f)
        assertNull(manager.update(100f, 1f, 1f, 8f))
    }

    @Test fun endRequiresANewBegin() {
        val manager = PreviewScaleZoomGestureManager()
        manager.begin(100f)
        manager.end()
        assertNull(manager.update(200f, 1f, 1f, 8f))
    }
}
