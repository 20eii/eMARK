package com.emark.app

import android.graphics.Bitmap
import android.graphics.Canvas as SoftwareCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ColorSpace
import android.graphics.HardwareBufferRenderer
import android.graphics.HardwareBuffer
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RenderNode
import android.os.Build
import androidx.annotation.RequiresApi
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/**
 * Renders Studio Filter previews through Android's public hardware-buffer renderer.
 * API 34+ uses the GPU; API 29-33 retain a pixel-identical software fallback.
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

        if (Build.VERSION.SDK_INT >= 34) {
            runCatching {
                renderHardware(source, width, height, colorMatrix)
            }.getOrNull()?.let { return it }
        }

        return renderSoftware(source, width, height, colorMatrix)
    }

    @RequiresApi(34)
    private fun renderHardware(
        source: Bitmap,
        width: Int,
        height: Int,
        colorMatrix: ColorMatrix
    ): Bitmap {
        val buffer = HardwareBuffer.create(
            width,
            height,
            HardwareBuffer.RGBA_8888,
            1,
            HardwareBuffer.USAGE_GPU_COLOR_OUTPUT or HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE
        )
        var renderer: HardwareBufferRenderer? = null
        var hardwareBitmap: Bitmap? = null
        try {
            val node = RenderNode("eMARK-GPU-filter-preview")
            check(node.setPosition(0, 0, width, height)) {
                "Unable to size GPU preview node"
            }

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(colorMatrix)
            }
            val canvas = node.beginRecording(width, height)
            try {
                canvas.drawBitmap(source, null, Rect(0, 0, width, height), paint)
            } finally {
                node.endRecording()
            }

            renderer = HardwareBufferRenderer(buffer)
            renderer.setContentRoot(node)

            val completed = CountDownLatch(1)
            var renderSucceeded = false
            renderer.obtainRenderRequest().draw(Executor { command -> command.run() }) { result ->
                try {
                    val fence = result.fence
                    try {
                        if (fence.isValid) fence.awaitForever()
                    } finally {
                        fence.close()
                    }
                    renderSucceeded = result.status == HardwareBufferRenderer.RenderResult.SUCCESS
                } finally {
                    completed.countDown()
                }
            }

            check(completed.await(5, TimeUnit.SECONDS)) {
                "GPU preview rendering timed out"
            }
            check(renderSucceeded) { "GPU preview rendering failed" }

            hardwareBitmap = Bitmap.wrapHardwareBuffer(
                buffer,
                ColorSpace.get(ColorSpace.Named.SRGB)
            ) ?: throw IllegalStateException("Unable to wrap GPU preview buffer")

            return hardwareBitmap.copy(Bitmap.Config.ARGB_8888, false)
                ?: throw IllegalStateException("Unable to copy GPU preview bitmap")
        } finally {
            hardwareBitmap?.recycle()
            renderer?.close()
            buffer.close()
        }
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
