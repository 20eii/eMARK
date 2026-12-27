package com.emark.app

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreviewMeteringPointMapperTest {
    @Test fun mapsPortraitTranslationIntoPreviewLocalCoordinates() {
        val mapped = PreviewMeteringPointMapper.mapPoint(
            point = Offset(140f, 220f),
            previewWidth = 1080,
            previewHeight = 1920
        ) { Offset(it.x - 20f, it.y - 40f) }

        assertEquals(Offset(120f, 180f), mapped)
    }

    @Test fun mapsLandscapeQuarterTurnUsingSuppliedViewTransform() {
        val mapped = PreviewMeteringPointMapper.mapPoint(
            point = Offset(1000f, 500f),
            previewWidth = 1920,
            previewHeight = 1080
        ) { point ->
            // Inverse 90-degree transform around a 1920x1080 preview center.
            Offset(960f + (point.y - 540f), 540f - (point.x - 960f))
        }

        assertEquals(Offset(920f, 500f), mapped)
    }

    @Test fun rejectsPointsOutsideVisiblePreviewInsteadOfClamping() {
        val mapped = PreviewMeteringPointMapper.mapPoint(
            point = Offset(5f, 5f),
            previewWidth = 100,
            previewHeight = 100
        ) { Offset(-1f, 5f) }

        assertNull(mapped)
    }

    @Test fun rejectsNonFiniteAndUnmeasuredGeometry() {
        assertNull(
            PreviewMeteringPointMapper.mapPoint(
                Offset(Float.NaN, 10f), 100, 100
            ) { it }
        )
        assertNull(
            PreviewMeteringPointMapper.mapPoint(
                Offset(10f, 10f), 0, 100
            ) { it }
        )
    }

    @Test fun acceptsPointsOnPreviewBoundary() {
        val mapped = PreviewMeteringPointMapper.mapPoint(
            Offset(100f, 50f), 100, 100
        ) { it }

        assertEquals(Offset(100f, 50f), mapped)
    }
}
