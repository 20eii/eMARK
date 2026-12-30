package com.emark.app

import androidx.compose.ui.geometry.Offset

/**
 * Converts an overlay point into CameraX viewfinder surface pixels. The caller
 * supplies Compose's layout transform and CameraX MutableCoordinateTransformer
 * so rotation, scaling, crop, and translation are respected.
 */
internal object PreviewMeteringPointMapper {
    fun mapPoint(
        point: Offset,
        previewWidth: Int,
        previewHeight: Int,
        transformToPreview: (Offset) -> Offset
    ): Offset? {
        if (previewWidth <= 0 || previewHeight <= 0 ||
            !point.x.isFinite() || !point.y.isFinite()
        ) return null

        val mapped = runCatching { transformToPreview(point) }.getOrNull() ?: return null
        if (!mapped.x.isFinite() || !mapped.y.isFinite()) return null
        if (mapped.x < 0f || mapped.y < 0f ||
            mapped.x > previewWidth.toFloat() ||
            mapped.y > previewHeight.toFloat()
        ) return null

        return mapped
    }
}
