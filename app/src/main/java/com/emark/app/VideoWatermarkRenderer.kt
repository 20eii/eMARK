package com.emark.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min

/**
 * Exports a new MP4 with a raster watermark composited into every video frame.
 * The input is never modified. The caller must save only the returned output file.
 */
@OptIn(UnstableApi::class)
internal suspend fun renderVideoWithWatermark(
    context: Context,
    inputFile: File,
    lines: List<String>,
    logo: Bitmap?
): File {
    if (!inputFile.isFile || inputFile.length() <= 0L) {
        throw IOException("Video sumber tidak ditemukan atau kosong")
    }
    if (lines.isEmpty() && (logo == null || logo.isRecycled)) {
        throw IOException("Konten watermark kosong")
    }

    val dimensions = readVideoDimensions(inputFile)
    val overlayBitmap = createWatermarkBitmap(dimensions.first, dimensions.second, lines, logo)
    val outputFile = File(
        inputFile.parentFile ?: context.cacheDir,
        inputFile.nameWithoutExtension + "_watermarked.mp4"
    )
    if (outputFile.exists() && !outputFile.delete()) {
        overlayBitmap.recycle()
        throw IOException("Tidak dapat menyiapkan file hasil watermark")
    }

    try {
        return withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                try {
                    val bitmapOverlay = BitmapOverlay.createStaticBitmapOverlay(overlayBitmap)
                    val overlayEffect = OverlayEffect(listOf(bitmapOverlay))
                    val editedMediaItem = EditedMediaItem.Builder(
                        MediaItem.fromUri(Uri.fromFile(inputFile))
                    ).setEffects(
                        Effects(emptyList(), listOf(overlayEffect))
                    ).build()

                    val transformer = Transformer.Builder(context.applicationContext)
                        .addListener(object : Transformer.Listener {
                            override fun onCompleted(
                                composition: androidx.media3.transformer.Composition,
                                exportResult: ExportResult
                            ) {
                                if (!continuation.isActive) return
                                if (outputFile.isFile && outputFile.length() > 0L) {
                                    continuation.resume(outputFile)
                                } else {
                                    continuation.resumeWithException(
                                        IOException("Media3 selesai tetapi file hasil tidak valid")
                                    )
                                }
                            }

                            override fun onError(
                                composition: androidx.media3.transformer.Composition,
                                exportResult: ExportResult,
                                exportException: ExportException
                            ) {
                                outputFile.delete()
                                if (continuation.isActive) {
                                    continuation.resumeWithException(exportException)
                                }
                            }
                        })
                        .build()

                    continuation.invokeOnCancellation {
                        outputFile.delete()
                        // Transformer is bound to the main application looper.
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            runCatching { transformer.cancel() }
                        }
                    }
                    transformer.start(editedMediaItem, outputFile.absolutePath)
                } catch (exception: Exception) {
                    outputFile.delete()
                    if (continuation.isActive) continuation.resumeWithException(exception)
                }
            }
        }
    } catch (exception: Exception) {
        outputFile.delete()
        throw exception
    } finally {
        if (!overlayBitmap.isRecycled) overlayBitmap.recycle()
    }
}

private fun readVideoDimensions(videoFile: File): Pair<Int, Int> {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(videoFile.absolutePath)
        val rawWidth = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH
        )?.toIntOrNull() ?: 1280
        val rawHeight = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT
        )?.toIntOrNull() ?: 720
        val rotation = retriever.extractMetadata(
            MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION
        )?.toIntOrNull() ?: 0

        val width = max(2, if (rotation == 90 || rotation == 270) rawHeight else rawWidth)
        val height = max(2, if (rotation == 90 || rotation == 270) rawWidth else rawHeight)
        return width to height
    } finally {
        retriever.release()
    }
}

private fun createWatermarkBitmap(
    width: Int,
    height: Int,
    lines: List<String>,
    logo: Bitmap?
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val scale = width / 1280f
    val margin = 34f * scale
    val padding = 24f * scale
    val textSize = 30f * scale
    val lineHeight = textSize * 1.35f
    val visibleLines = lines.filter { it.isNotBlank() }.takeLast(8)
    val validLogo = logo?.takeUnless { it.isRecycled }

    val logoMaxHeight = if (validLogo != null) {
        min(132f * scale, max(lineHeight, visibleLines.size * lineHeight))
    } else 0f
    val logoRatio = validLogo?.let {
        it.width.toFloat() / max(1, it.height).toFloat()
    } ?: 1f
    val logoWidth = if (validLogo != null) min(logoMaxHeight * logoRatio, width * 0.24f) else 0f
    val contentHeight = max(visibleLines.size * lineHeight, logoMaxHeight)
    val panelHeight = contentHeight + padding * 2f
    val panel = RectF(
        margin,
        height - margin - panelHeight,
        width - margin,
        height - margin
    )

    val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(178, 8, 10, 14)
    }
    canvas.drawRoundRect(panel, 20f * scale, 20f * scale, panelPaint)

    var textLeft = panel.left + padding
    if (validLogo != null && logoWidth > 0f && logoMaxHeight > 0f) {
        val logoHeight = min(logoMaxHeight, logoWidth / max(0.01f, logoRatio))
        val logoRect = RectF(
            textLeft,
            panel.centerY() - logoHeight / 2f,
            textLeft + logoWidth,
            panel.centerY() + logoHeight / 2f
        )
        canvas.drawBitmap(validLogo, null, logoRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        textLeft = logoRect.right + padding
    }

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        this.textSize = textSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(2f * scale, 0f, 1f * scale, android.graphics.Color.BLACK)
    }
    val availableTextWidth = max(1f, panel.right - padding - textLeft)
    visibleLines.forEachIndexed { index, originalLine ->
        var line = originalLine
        while (line.isNotEmpty() && textPaint.measureText(line) > availableTextWidth) {
            line = line.dropLast(1)
        }
        if (line.length < originalLine.length && line.length > 1) {
            line = line.dropLast(1) + "…"
        }
        val baseline = panel.top + padding + textSize + index * lineHeight
        canvas.drawText(line, textLeft, baseline, textPaint)
    }
    return bitmap
}
