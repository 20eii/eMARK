package com.emark.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Re-encodes the completed camera recording with a raster watermark overlay.
 * The source file is replaced only after Transformer has produced a valid MP4,
 * so a failed export leaves the original recording available for recovery.
 */
@UnstableApi
internal suspend fun burnWatermarkIntoVideo(
    context: Context,
    sourceFile: File,
    config: WatermarkConfig,
    logoBitmap: Bitmap?,
    captureDate: Date,
    photoCode: String
) {
    require(sourceFile.isFile && sourceFile.length() > 0L) { "Video sumber kosong" }
    val metadata = MediaMetadataRetriever()
    val overlayBitmap = try {
        metadata.setDataSource(sourceFile.absolutePath)
        var width = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
        var height = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
        val rotation = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rotation == 90 || rotation == 270) {
            val previousWidth = width
            width = height
            height = previousWidth
        }
        width = width.coerceIn(320, 3840)
        height = height.coerceIn(320, 3840)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val scale = width / 1080f
        val marginX = width * 0.045f
        val marginY = height * 0.045f
        val fontFamily = when (config.textFont) {
            "SERIF" -> "serif"
            "MONO" -> "monospace"
            else -> "sans-serif"
        }
        val typeface = Typeface.create(fontFamily, if (config.textWeight == "NORMAL") Typeface.NORMAL else Typeface.BOLD)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (config.textColorHex and 0xFFFFFFFFL).toInt()
            textSize = 27f * scale * config.textSizeScale.coerceIn(0.7f, 1.6f)
            this.typeface = typeface
            setShadowLayer(4f * scale, 0f, 2f * scale, android.graphics.Color.BLACK)
        }
        val lines = mutableListOf<String>()
        if (config.companyEnabled && config.companyText.isNotBlank()) lines += config.companyText
        if (config.nameEnabled && config.nameText.isNotBlank()) lines += config.nameText
        if (config.timeEnabled) {
            lines += SimpleDateFormat("HH:mm  •  dd MMMM yyyy", Locale("id", "ID")).format(captureDate)
        }
        if (config.addressEnabled && config.addressText.isNotBlank()) lines += config.addressText
        if (config.coordEnabled && config.coordText.isNotBlank()) lines += "Koordinat: " + config.coordText
        if (config.weatherEnabled && config.weatherText.isNotBlank()) lines += config.weatherText
        if (config.altitudeEnabled && config.altitudeText.isNotBlank()) lines += "Alt: " + config.altitudeText
        if (config.photoCodeEnabled) lines += "Kode Foto: " + photoCode
        val displayLines = lines.map { line ->
            when (config.textCase) {
                "UPPER" -> line.uppercase(Locale.ROOT)
                "LOWER" -> line.lowercase(Locale.ROOT)
                else -> line
            }
        }
        val lineHeight = paint.textSize * 1.34f
        var y = height - marginY - (displayLines.size.coerceAtLeast(1) - 1) * lineHeight
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (config.brandColorHex and 0xFFFFFFFFL).toInt()
            strokeWidth = 5f * scale
            strokeCap = Paint.Cap.ROUND
        }
        if (displayLines.isNotEmpty()) {
            canvas.drawLine(marginX, y - lineHeight * 0.85f, marginX, height - marginY, accent)
            displayLines.forEach { line ->
                var clipped = line
                val maxWidth = width * 0.72f
                while (clipped.length > 4 && paint.measureText(clipped) > maxWidth) clipped = clipped.dropLast(1)
                if (clipped != line) clipped += "…"
                canvas.drawText(clipped, marginX + 14f * scale, y, paint)
                y += lineHeight
            }
        }
        if (config.logoEnabled && logoBitmap != null && !logoBitmap.isRecycled) {
            val maxW = width * 0.16f * config.logoScale.coerceIn(0.5f, 1.8f)
            val maxH = height * 0.12f * config.logoScale.coerceIn(0.5f, 1.8f)
            val factor = min(maxW / logoBitmap.width, maxH / logoBitmap.height)
            val logo = Bitmap.createScaledBitmap(
                logoBitmap,
                (logoBitmap.width * factor).roundToInt().coerceAtLeast(1),
                (logoBitmap.height * factor).roundToInt().coerceAtLeast(1),
                true
            )
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (255f * config.logoAlpha.coerceIn(0.25f, 1f)).roundToInt()
            }
            val logoX = when (config.logoPosition) {
                "TOP_RIGHT" -> width - marginX - logo.width
                "CENTER" -> (width - logo.width) / 2f
                else -> marginX
            }
            val logoY = if (config.logoPosition == "FOLLOW") {
                (y - lineHeight * displayLines.size - logo.height - 8f * scale).coerceAtLeast(marginY)
            } else marginY
            canvas.drawBitmap(logo, logoX, logoY, logoPaint)
            if (!logo.isRecycled) logo.recycle()
        }
        output
    } finally {
        runCatching { metadata.release() }
    }

    val tempOutput = File(sourceFile.parentFile, sourceFile.nameWithoutExtension + "_watermarked.mp4")
    try {
        tempOutput.delete()
        val overlay = BitmapOverlay.createStaticBitmapOverlay(overlayBitmap)
        val effects = Effects(emptyList(), listOf(OverlayEffect(listOf(overlay))))
        val editedItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(sourceFile)))
            .setEffects(effects)
            .build()
        // Transformer must be created and controlled on a Looper-backed thread.
        // Its encoding/export work remains asynchronous inside Media3.
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine<Unit> { continuation ->
                val transformer = Transformer.Builder(context)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (continuation.isActive) continuation.resume(Unit)
                        }
                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (continuation.isActive) continuation.resumeWithException(exportException)
                        }
                    })
                    .build()
                continuation.invokeOnCancellation { runCatching { transformer.cancel() } }
                transformer.start(editedItem, tempOutput.absolutePath)
            }
        }
        check(tempOutput.isFile && tempOutput.length() > 0L) { "Hasil video watermark kosong" }
        // Keep the original recoverable until the completed export has taken its place.
        // Both files live in the same directory, so rename is the preferred atomic swap.
        val backupFile = File(sourceFile.parentFile, sourceFile.name + ".original-${System.currentTimeMillis()}")
        check(sourceFile.renameTo(backupFile)) { "Video asli gagal diamankan sebelum penggantian" }
        if (!tempOutput.renameTo(sourceFile)) {
            val restored = backupFile.renameTo(sourceFile)
            if (!restored) {
                throw java.io.IOException(
                    "Video watermark gagal dipasang; video asli masih tersedia di ${backupFile.absolutePath}"
                )
            }
            throw java.io.IOException("Hasil video watermark gagal dipasang; video asli dipulihkan")
        }
        backupFile.delete()
    } catch (error: Exception) {
        tempOutput.delete()
        throw error
    } finally {
        if (!overlayBitmap.isRecycled) overlayBitmap.recycle()
    }
}
