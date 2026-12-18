package com.emark.app

import android.graphics.Bitmap
import android.graphics.Canvas as SoftwareCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.HardwareRenderer
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RenderNode
import android.os.Build

/**
 * Renders Studio Filter previews with Android's hardware renderer (GPU).
 * Falls back to a software render if hardware bitmap creation is unavailable.
 */
internal object GpuFilterRenderer {
    fun render(
        source: Bitmap,
        width: Int,
        height: Int,
        colorMatrix: ColorMatrix
    ): Bitmap {
        require(!source.isRecycled) { "Source preview bitmap is recycled" }
        require(width > 0 && height > 0) { "Preview dimensions must be positive" }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                renderHardware(source, width, height, colorMatrix)
            }.getOrNull()?.let { return it }
        }

        return renderSoftware(source, width, height, colorMatrix)
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun renderHardware(
        source: Bitmap,
        width: Int,
        height: Int,
        colorMatrix: ColorMatrix
    ): Bitmap {
        val node = RenderNode("eMARK-GPU-filter-preview")
        check(node.setPosition(0, 0, width, height)) { "Unable to size GPU preview node" }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        val canvas = node.beginRecording(width, height)
        try {
            canvas.drawBitmap(source, null, Rect(0, 0, width, height), paint)
        } finally {
            node.endRecording()
        }

        return HardwareRenderer.createHardwareBitmap(node, width, height)
            ?: throw IllegalStateException("GPU preview bitmap was not created")
    }

    private fun renderSoftware(
        source: Bitmap,
        width: Int,
        height: Int,
        colorMatrix: ColorMatrix
    ): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = SoftwareCanvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(colorMatrix)
            }
            canvas.drawBitmap(source, null, Rect(0, 0, width, height), paint)
            return output
        } catch (error: Throwable) {
            if (!output.isRecycled) output.recycle()
            throw error
        }
    }
}
