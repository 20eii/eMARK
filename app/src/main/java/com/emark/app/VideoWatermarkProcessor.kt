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
        // Match the Compose photo stamp's 16dp/18dp inset and typography.
        // A 400dp camera preview is used as the reference width, then scaled to
        // the encoded video frame so portrait and landscape recordings stay proportional.
        val densityScale = width / 400f
        val insetX = 16f * densityScale
        val insetY = 18f * densityScale
        val textScale = config.textSizeScale.coerceIn(0.7f, 1.6f)
        val fontFamily = when (config.textFont) {
            "SERIF" -> Typeface.SERIF
            "MONO" -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }
        val typeStyle = when (config.textWeight) {
            "NORMAL" -> Typeface.NORMAL
            "ITALIC" -> Typeface.ITALIC
            else -> Typeface.BOLD
        }
        val typeface = Typeface.create(fontFamily, typeStyle)
        val textColor = (config.textColorHex and 0xFFFFFFFFL).toInt()
        val brandColor = (config.brandColorHex and 0xFFFFFFFFL).toInt()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.typeface = typeface
            setShadowLayer(6f * densityScale, 0f, 2f * densityScale, android.graphics.Color.argb(166, 0, 0, 0))
        }
        fun caseText(value: String): String = when (config.textCase) {
            "UPPER" -> value.uppercase(Locale.ROOT)
            "LOWER" -> value.lowercase(Locale.ROOT)
            else -> value
        }
        fun drawTextLine(value: String, x: Float, baseline: Float, sizeDp: Float, alpha: Int = 255, maxWidth: Float = width * 0.78f) {
            if (value.isBlank()) return
            textPaint.textSize = sizeDp * densityScale * textScale
            textPaint.alpha = alpha
            var visible = caseText(value)
            while (visible.length > 4 && textPaint.measureText(visible) > maxWidth) visible = visible.dropLast(1)
            if (visible != caseText(value)) visible += "…"
            canvas.drawText(visible, x, baseline, textPaint)
        }

        // Mini map mirrors MiniMapStamp's standard/satellite visual treatment.
        if (config.miniMapEnabled) {
            val mapSize = (width - insetX * 2f) * config.miniMapSize.coerceIn(0.14f, 0.36f)
            val left = width - insetX - mapSize
            val top = insetY
            val right = left + mapSize
            val bottom = top + mapSize
            val satellite = config.miniMapStyle == "SATELLITE"
            val mapPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            mapPaint.color = if (satellite) 0xFF465348.toInt() else 0xFFE4E8DC.toInt()
            canvas.drawRoundRect(left, top, right, bottom, 12f * densityScale, 12f * densityScale, mapPaint)
            mapPaint.color = if (satellite) 0xFF68765A.toInt() else 0xFFB9D1A5.toInt()
            canvas.drawRect(left + mapSize*.05f, top + mapSize*.08f, left + mapSize*.35f, top + mapSize*.30f, mapPaint)
            mapPaint.color = if (satellite) 0xFF354B3A.toInt() else 0xFFC4D7B1.toInt()
            canvas.drawRect(left + mapSize*.66f, top + mapSize*.64f, left + mapSize*.91f, top + mapSize*.89f, mapPaint)
            val road = if (satellite) 0xFFD0C6A8.toInt() else 0xFFFAFAF4.toInt()
            val edge = if (satellite) 0xFF343B35.toInt() else 0xFFB8BEB5.toInt()
            val roadPaths = listOf(
                floatArrayOf(-.1f,.30f,.38f,.44f,.62f,.38f,1.1f,.62f),
                floatArrayOf(.24f,-.1f,.42f,.32f,.52f,.70f,.40f,1.1f),
                floatArrayOf(.78f,-.1f,.68f,.36f,.82f,.68f,1.1f,.86f)
            )
            roadPaths.forEach { points ->
                val path = android.graphics.Path().apply {
                    moveTo(left + points[0]*mapSize, top + points[1]*mapSize)
                    for (p in 2 until points.size step 2) lineTo(left + points[p]*mapSize, top + points[p+1]*mapSize)
                }
                mapPaint.style = Paint.Style.STROKE
                mapPaint.strokeCap = Paint.Cap.ROUND
                mapPaint.strokeJoin = Paint.Join.ROUND
                mapPaint.color = edge
                mapPaint.strokeWidth = mapSize*.105f
                canvas.drawPath(path, mapPaint)
                mapPaint.color = road
                mapPaint.strokeWidth = mapSize*.072f
                canvas.drawPath(path, mapPaint)
            }
            mapPaint.style = Paint.Style.FILL
            val cx = left + mapSize*.52f
            val cy = top + mapSize*.50f
            mapPaint.color = android.graphics.Color.WHITE
            canvas.drawCircle(cx, cy, mapSize*.105f, mapPaint)
            mapPaint.color = 0xFFE53935.toInt()
            canvas.drawCircle(cx, cy, mapSize*.075f, mapPaint)
            if (config.miniMapShowDirection) {
                val arrow = android.graphics.Path().apply {
                    moveTo(cx, cy-mapSize*.31f)
                    lineTo(cx-mapSize*.075f, cy-mapSize*.16f)
                    lineTo(cx+mapSize*.075f, cy-mapSize*.16f)
                    close()
                }
                mapPaint.color = 0xFFFFD54F.toInt()
                canvas.drawPath(arrow, mapPaint)
            }
            mapPaint.style = Paint.Style.STROKE
            mapPaint.color = android.graphics.Color.argb(204, 255, 255, 255)
            mapPaint.strokeWidth = densityScale
            canvas.drawRoundRect(left, top, right, bottom, 12f*densityScale, 12f*densityScale, mapPaint)
            mapPaint.style = Paint.Style.FILL
        }

        // Logo placement and dimensions follow the photo stamp's 92dp x 54dp limits.
        if (config.logoEnabled && logoBitmap != null && !logoBitmap.isRecycled && logoBitmap.width > 0 && logoBitmap.height > 0) {
            val maxW = 92f * densityScale * config.logoScale.coerceIn(0.5f, 1.8f)
            val maxH = 54f * densityScale * config.logoScale.coerceIn(0.5f, 1.8f)
            val factor = min(maxW / logoBitmap.width, maxH / logoBitmap.height)
            val logo = Bitmap.createScaledBitmap(logoBitmap,
                (logoBitmap.width * factor).roundToInt().coerceAtLeast(1),
                (logoBitmap.height * factor).roundToInt().coerceAtLeast(1), true)
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (255f * config.logoAlpha.coerceIn(0.25f, 1f)).roundToInt()
            }
            val x = when (config.logoPosition) {
                "TOP_RIGHT" -> width - insetX - logo.width
                "CENTER" -> (width - logo.width) / 2f
                else -> insetX
            }
            val y = when (config.logoPosition) {
                "FOLLOW" -> height - insetY - logo.height - (if (config.timeEnabled) 58f else 0f) * densityScale
                "CENTER" -> (height - logo.height) / 2f
                else -> insetY
            }
            canvas.drawBitmap(logo, x, y.coerceAtLeast(insetY), logoPaint)
            logo.recycle()
        }

        // Recreate the photo stamp's bottom-left information stack and time/date block.
        val infoLines = mutableListOf<Pair<String, Pair<Float, Int>>>()
        if (config.companyEnabled && config.companyText.isNotBlank()) infoLines += config.companyText to (13f to 255)
        if (config.nameEnabled && config.nameText.isNotBlank()) infoLines += config.nameText to (12f to 242)
        if (config.addressEnabled && config.addressText.isNotBlank()) infoLines += config.addressText to (11f to 255)
        if (config.coordEnabled && config.coordText.isNotBlank()) infoLines += "Koordinat: ${config.coordText}" to (10f to 235)
        if (config.weatherEnabled && config.weatherText.isNotBlank()) infoLines += config.weatherText to (10f to 235)
        if (config.altitudeEnabled && config.altitudeText.isNotBlank()) infoLines += "Alt: ${config.altitudeText}" to (10f to 235)
        val codeLine = config.photoCodeEnabled
        val infoHeight = infoLines.sumOf { (it.second.first * 1.42f * densityScale * textScale).toDouble() }.toFloat()
        val codeHeight = if (codeLine) 19f * densityScale * textScale else 0f
        val timeHeight = if (config.timeEnabled) 42f * densityScale * textScale else 0f
        var baseline = height - insetY - infoHeight - codeHeight - timeHeight
        val left = insetX
        if (config.timeEnabled) {
            val time = caseText(SimpleDateFormat("HH:mm", Locale("id", "ID")).format(captureDate))
            val date = caseText(SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(captureDate))
            val day = caseText(SimpleDateFormat("EEEE", Locale("id", "ID")).format(captureDate))
            textPaint.textSize = 36f * densityScale * textScale
            textPaint.alpha = 255
            canvas.drawText(time, left, baseline + 31f*densityScale*textScale, textPaint)
            val timeWidth = textPaint.measureText(time)
            val dividerX = left + timeWidth + 10f*densityScale
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = brandColor
                strokeWidth = 2.5f*densityScale
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(dividerX, baseline + 2f*densityScale, dividerX, baseline + 36f*densityScale, dividerPaint)
            drawTextLine(date, dividerX + 10f*densityScale, baseline + 15f*densityScale, 13f)
            drawTextLine(day, dividerX + 10f*densityScale, baseline + 32f*densityScale, 13f)
            baseline += 48f*densityScale*textScale
        }
        infoLines.forEach { (value, style) ->
            baseline += style.first * densityScale * textScale * 1.12f
            drawTextLine(value, left, baseline, style.first, style.second,
                if (value == config.addressText) width*.78f else width*.90f)
        }
        if (codeLine) {
            baseline += 5f*densityScale
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(71, 255, 255, 255)
                strokeWidth = densityScale
            }
            canvas.drawLine(left, baseline, left + width*.39f, baseline, rulePaint)
            baseline += 14f*densityScale*textScale
            val shieldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(217, android.graphics.Color.red(textColor), android.graphics.Color.green(textColor), android.graphics.Color.blue(textColor))
                style = Paint.Style.STROKE
                strokeWidth = 1.2f*densityScale
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val shield = android.graphics.Path().apply {
                moveTo(left+5.5f*densityScale, baseline-11f*densityScale)
                lineTo(left+9.9f*densityScale, baseline-9f*densityScale)
                lineTo(left+9.9f*densityScale, baseline-5f*densityScale)
                quadTo(left+9.9f*densityScale, baseline-1.8f*densityScale, left+5.5f*densityScale, baseline)
                quadTo(left+1.1f*densityScale, baseline-1.8f*densityScale, left+1.1f*densityScale, baseline-5f*densityScale)
                lineTo(left+1.1f*densityScale, baseline-9f*densityScale)
                close()
            }
            canvas.drawPath(shield, shieldPaint)
            val check = android.graphics.Path().apply {
                moveTo(left+3.3f*densityScale, baseline-5.4f*densityScale)
                lineTo(left+5f*densityScale, baseline-3.8f*densityScale)
                lineTo(left+7.9f*densityScale, baseline-7f*densityScale)
            }
            canvas.drawPath(check, shieldPaint)
            drawTextLine("Kode Foto: $photoCode", left+16f*densityScale, baseline, 10f, 217, width*.88f)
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
