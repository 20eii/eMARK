package com.emark.app

import androidx.compose.ui.geometry.Offset

/**
 * Converts Android window-space system gesture insets into the local bounds
 * of the Compose preview overlay.
 */
internal object PreviewGestureInsetsMapper {
    data class Insets(
        val left: Float,
        val right: Float,
        val bottom: Float
    )

    fun map(
        overlayWindowOrigin: Offset,
        overlayWidth: Float,
        overlayHeight: Float,
        windowWidth: Float,
        windowHeight: Float,
        systemLeft: Float,
        systemRight: Float,
        systemBottom: Float
    ): Insets {
        if (!overlayWindowOrigin.x.isFinite() || !overlayWindowOrigin.y.isFinite() ||
            !overlayWidth.isFinite() || !overlayHeight.isFinite() ||
            !windowWidth.isFinite() || !windowHeight.isFinite() ||
            overlayWidth <= 0f || overlayHeight <= 0f ||
            windowWidth <= 0f || windowHeight <= 0f
        ) return Insets(0f, 0f, 0f)

        val leftBoundary = systemLeft.coerceAtLeast(0f)
        val rightBoundary = (windowWidth - systemRight.coerceAtLeast(0f)).coerceAtLeast(0f)
        val bottomBoundary = (windowHeight - systemBottom.coerceAtLeast(0f)).coerceAtLeast(0f)

        return Insets(
            left = (leftBoundary - overlayWindowOrigin.x).coerceIn(0f, overlayWidth),
            right = (overlayWindowOrigin.x + overlayWidth - rightBoundary).coerceIn(0f, overlayWidth),
            bottom = (overlayWindowOrigin.y + overlayHeight - bottomBoundary).coerceIn(0f, overlayHeight)
        )
    }
}
