package com.emark.app

import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Test

class CameraPreviewGeometryTest {

    @Test
    fun mapsSensorAnglesToStableQuadrants() {
        assertEquals(0, CameraPreviewGeometry.orientationBucket(0))
        assertEquals(0, CameraPreviewGeometry.orientationBucket(44))
        assertEquals(90, CameraPreviewGeometry.orientationBucket(45))
        assertEquals(90, CameraPreviewGeometry.orientationBucket(134))
        assertEquals(180, CameraPreviewGeometry.orientationBucket(135))
        assertEquals(180, CameraPreviewGeometry.orientationBucket(224))
        assertEquals(270, CameraPreviewGeometry.orientationBucket(225))
        assertEquals(270, CameraPreviewGeometry.orientationBucket(314))
        assertEquals(0, CameraPreviewGeometry.orientationBucket(315))
        assertEquals(0, CameraPreviewGeometry.orientationBucket(359))
    }

    @Test
    fun mapsPhysicalOrientationToCameraXSurfaceRotation() {
        assertEquals(Surface.ROTATION_0, CameraPreviewGeometry.surfaceRotation(0))
        assertEquals(Surface.ROTATION_270, CameraPreviewGeometry.surfaceRotation(90))
        assertEquals(Surface.ROTATION_180, CameraPreviewGeometry.surfaceRotation(180))
        assertEquals(Surface.ROTATION_90, CameraPreviewGeometry.surfaceRotation(270))
    }

    @Test
    fun rotatesControlsWithoutChangingTheirLayoutBounds() {
        assertEquals(0f, CameraPreviewGeometry.controlRotation(0), 0f)
        assertEquals(270f, CameraPreviewGeometry.controlRotation(90), 0f)
        assertEquals(180f, CameraPreviewGeometry.controlRotation(180), 0f)
        assertEquals(90f, CameraPreviewGeometry.controlRotation(270), 0f)
    }

    @Test
    fun viewportRefreshKeyChangesOnlyWhenOrientationAxisChanges() {
        assertEquals(false, CameraPreviewGeometry.isLandscapeOrientation(0))
        assertEquals(false, CameraPreviewGeometry.isLandscapeOrientation(180))
        assertEquals(true, CameraPreviewGeometry.isLandscapeOrientation(90))
        assertEquals(true, CameraPreviewGeometry.isLandscapeOrientation(270))
    }

    @Test
    fun swapsPortraitRatioForLandscapeAndKeepsSquare() {
        assertEquals(9f / 16f, CameraPreviewGeometry.orientedAspectRatio(9f / 16f, false), 0.0001f)
        assertEquals(16f / 9f, CameraPreviewGeometry.orientedAspectRatio(9f / 16f, true), 0.0001f)
        assertEquals(1f, CameraPreviewGeometry.orientedAspectRatio(1f, true), 0.0001f)
    }

    @Test
    fun viewportRatioStaysInPreviewViewCoordinatesForLandscapeRotation() {
        assertEquals(
            CameraPreviewGeometry.AspectRatioSize(3, 4),
            CameraPreviewGeometry.viewPortAspectRatio("3:4", 1080, 2400)
        )
        assertEquals(
            CameraPreviewGeometry.AspectRatioSize(9, 16),
            CameraPreviewGeometry.viewPortAspectRatio("9:16", 1080, 2400)
        )
        assertEquals(
            CameraPreviewGeometry.AspectRatioSize(1, 1),
            CameraPreviewGeometry.viewPortAspectRatio("1:1", 1080, 2400)
        )
    }

    @Test
    fun fullViewportRatioUsesActualPreviewViewBoundsWithoutRotationSwap() {
        assertEquals(
            CameraPreviewGeometry.AspectRatioSize(1080, 2400),
            CameraPreviewGeometry.viewPortAspectRatio("FULL", 1080, 2400)
        )
        assertEquals(
            null,
            CameraPreviewGeometry.viewPortAspectRatio("FULL", 0, 2400)
        )
    }

    @Test
    fun fitsFrameInsideAvailableBounds() {
        val frame = CameraPreviewGeometry.fitFrame(400f, 800f, 16f / 9f)
        assertEquals(400f, frame.widthDp, 0.001f)
        assertEquals(225f, frame.heightDp, 0.001f)
    }

    @Test
    fun usesHeightAsConstraintWhenFrameIsTooTall() {
        val frame = CameraPreviewGeometry.fitFrame(400f, 500f, 9f / 16f)
        assertEquals(281.25f, frame.widthDp, 0.001f)
        assertEquals(500f, frame.heightDp, 0.001f)
    }

    @Test
    fun selectedPreviewRatioIsPreservedInsideTheFullScreenViewfinder() {
        val ratios = listOf(9f / 16f, 3f / 4f, 1f, 4f / 3f, 16f / 9f)
        ratios.forEach { ratio ->
            val frame = CameraPreviewGeometry.fitFrame(400f, 800f, ratio)
            assertEquals(ratio, frame.widthDp / frame.heightDp, 0.0001f)
            assertEquals(true, frame.widthDp <= 400f)
            assertEquals(true, frame.heightDp <= 800f)
        }
    }

    @Test
    fun derivesLandscapePreviewSurfaceSizeFromPortraitBounds() {
        assertEquals(CameraPreviewGeometry.SurfaceSize(1920, 1080), CameraPreviewGeometry.fitSurfaceSize(1080, 2400, 16f / 9f))
        assertEquals(CameraPreviewGeometry.SurfaceSize(1440, 1080), CameraPreviewGeometry.fitSurfaceSize(1080, 2400, 4f / 3f))
    }

    @Test
    fun landscapePreviewBoundsProduceTheSameLandscapeSurfaceTargets() {
        assertEquals(
            CameraPreviewGeometry.SurfaceSize(1920, 1080),
            CameraPreviewGeometry.fitSurfaceSize(2400, 1080, 16f / 9f)
        )
        assertEquals(
            CameraPreviewGeometry.SurfaceSize(1440, 1080),
            CameraPreviewGeometry.fitSurfaceSize(2400, 1080, 4f / 3f)
        )
    }

    @Test
    fun selectedSurfaceTargetNeverExceedsEitherBoundsDimension() {
        val cases = listOf(
            Triple(1080, 2400, 16f / 9f),
            Triple(2400, 1080, 16f / 9f),
            Triple(720, 1280, 4f / 3f),
            Triple(1280, 720, 4f / 3f),
            Triple(100, 100, 16f / 9f)
        )
        cases.forEach { (width, height, ratio) ->
            val target = CameraPreviewGeometry.fitSurfaceSize(width, height, ratio)
            requireNotNull(target)
            assertEquals(true, target.widthPx <= maxOf(width, height))
            assertEquals(true, target.heightPx <= minOf(width, height))
            assertEquals(ratio, target.widthPx.toFloat() / target.heightPx.toFloat(), 0.01f)
        }
    }

    @Test
    fun unavailablePreviewBoundsDoNotForceASurfaceSize() {
        assertEquals(null, CameraPreviewGeometry.fitSurfaceSize(0, 2400, 16f / 9f))
    }

    @Test
    fun zeroBoundsProduceAnEmptyFrame() {
        val frame = CameraPreviewGeometry.fitFrame(0f, 500f, 1f)
        assertEquals(0f, frame.widthDp, 0f)
        assertEquals(0f, frame.heightDp, 0f)
    }
}
