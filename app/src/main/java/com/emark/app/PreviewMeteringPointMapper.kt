package com.emark.app

import androidx.compose.ui.geometry.Offset

/**
 * Converts a point from the overlay's local coordinate space into PreviewView
 * local pixels. The caller supplies Compose's coordinate transform so layout,
 * graphicsLayer rotation, translation, and center pivot are all respected.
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
