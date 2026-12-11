package com.emark.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.transformer.Effects
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.min
import kotlin.math.roundToInt

@UnstableApi
internal suspend fun renderVideoWithWatermark(
    context: Context,
    source: File,
    lines: List<String>,
    logo: Bitmap?,
    outputDirectory: File = context.cacheDir
): File? = suspendCancellableCoroutine { continuation ->
    if (!outputDirectory.exists() && !outputDirectory.mkdirs()) {
        throw java.io.IOException("Tidak dapat menyiapkan folder ekspor video")
    }
    val output = File.createTempFile("emark_video_wm_", ".mp4", outputDirectory)
    // Transformer membutuhkan path output yang belum memiliki file.
    // createTempFile membuat file kosong, jadi hapus sebelum proses ekspor dimulai.
    if (!output.delete()) {
        throw java.io.IOException("Tidak dapat menyiapkan file sementara untuk ekspor video")
    }
    if (!source.exists() || source.length() <= 0L) {
        throw java.io.IOException("Video sumber untuk watermark kosong atau tidak tersedia")
    }
    val metadata = MediaMetadataRetriever()
    val videoSize = try {
        metadata.setDataSource(source.absolutePath)
        val rawWidth = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1080
        val rawHeight = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1920
        val rotation = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rotation == 90 || rotation == 270) rawHeight to rawWidth else rawWidth to rawHeight
    } catch (_: Exception) {
        1080 to 1920
    } finally {
        metadata.release()
    }
    val overlayBitmap = createOverlayBitmap(videoSize.first, videoSize.second, lines, logo)
    val overlayEffect = OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlayBitmap)))
    val editedItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(source)))
        .setEffects(Effects(emptyList(), listOf(overlayEffect)))
        .build()

    val transformer = Transformer.Builder(context)
        .addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                overlayBitmap.recycle()
                if (continuation.isActive) {
                    if (output.exists() && output.length() > 0L) {
                        continuation.resume(output)
                    } else {
                        output.delete()
                        continuation.resume(null)
                    }
                }
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                overlayBitmap.recycle()
                output.delete()
                if (continuation.isActive) continuation.resume(null)
            }
        })
        .build()

    continuation.invokeOnCancellation {
        transformer.cancel()
        overlayBitmap.recycle()
        output.delete()
    }

    try {
        transformer.start(editedItem, output.absolutePath)
    } catch (_: Exception) {
        overlayBitmap.recycle()
        output.delete()
        if (continuation.isActive) continuation.resume(null)
    }
}

private fun createOverlayBitmap(
    width: Int,
    height: Int,
    lines: List<String>,
    logo: Bitmap?
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val shortSide = min(width, height).toFloat()
    val margin = shortSide * 0.042f
    val textSize = (shortSide * 0.031f).coerceIn(18f, 46f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        this.textSize = textSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(5f, 0f, 2f, Color.BLACK)
    }
    val renderedLines = lines.flatMap { it.split('\n') }
    val lineHeight = textSize * 1.35f
    val blockHeight = renderedLines.size * lineHeight + margin * 1.5f
    val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = android.graphics.LinearGradient(
            0f, (height - blockHeight - margin).coerceAtLeast(0f), 0f, height.toFloat(),
            Color.TRANSPARENT, Color.argb(155, 0, 0, 0),
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, (height - blockHeight - margin).coerceAtLeast(0f),
        width.toFloat(), height.toFloat(), scrim)

    var y = height - margin
    renderedLines.asReversed().forEach { line ->
        var safeLine = line
        while (safeLine.length > 8 && paint.measureText(safeLine) > width - margin * 2f) {
            safeLine = safeLine.dropLast(1)
        }
        if (safeLine != line) safeLine += "…"
        if (safeLine.isNotBlank()) {
            canvas.drawText(safeLine, margin, y - paint.fontMetrics.descent, paint)
        }
        y -= lineHeight
    }

    if (logo != null) {
        val targetWidth = shortSide * 0.20f
        val ratio = targetWidth / logo.width.toFloat()
        val targetHeight = (logo.height * ratio).coerceAtMost(height * 0.20f)
        val scaled = Bitmap.createScaledBitmap(
            logo,
            (logo.width * targetHeight / logo.height).roundToInt().coerceAtLeast(1),
            targetHeight.roundToInt().coerceAtLeast(1),
            true
        )
        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(scaled, margin, margin, logoPaint)
        scaled.recycle()
    }
    return bitmap
}
