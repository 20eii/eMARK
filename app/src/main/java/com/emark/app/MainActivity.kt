package com.emark.app


import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*

// FIXED BUILD — see LAPORAN_AUDIT_eMARK.md for full changelog.
// P0 fixes: EXIF transpose, rotation, permission OR-bug,
// double-bind night extension, recording-stop race, OOM sampled decode, unique photo code.

import android.Manifest
import androidx.annotation.OptIn
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.media.MediaActionSound
import android.media.MediaRecorder
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Rational
import android.view.Surface
import android.view.TextureView
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.OrientationEventListener
import androidx.annotation.IntDef
import android.widget.Toast
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import android.hardware.camera2.CaptureRequest
import android.util.Range
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.FallbackStrategy
import androidx.camera.core.DynamicRange
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.RgbMatrix
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.Composition
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.Transformer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.channels.Channel
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.File
import java.io.FileOutputStream
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.UUID
import java.io.IOException
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// FIX V5: SEMUA deklarasi const dipindah ke SINI — setelah package + semua import.
// Sebelumnya ada 3 const sebelum import (baris 6-8) -> Kotlin error: import harus sebelum deklarasi.
// FIX V5: CUSTOM_WATERMARK_FILENAME ganda dihapus. Kanonis = "custom_watermark_logo.png"
// (file logo custom upload user). Nilai lama "watermark_logo.png" dihapus, bukan dipakai bergantian,
// supaya save (3779) & load (3786) tidak baca file yang beda.
private const val CUSTOM_WATERMARK_FILENAME = "custom_watermark_logo.png"
private const val MAX_PHOTO_DECODE_SIDE = 4032
private const val MAX_LOCATION_AGE_MS = 120_000L

private val ScreenBlack = Color(0xFF08090B)
private val HeaderGlassTop = Color(0x5A24272D)
private val HeaderGlassBottom = Color(0x36181A1F)
private val BottomPanelTop = Color(0x3D1E2127)
private val BottomPanelBottom = Color(0x6615171B)
private val GlassBorderTop = Color.White.copy(alpha = 0.28f)
private val GlassBorderBottom = Color.White.copy(alpha = 0.08f)
private val CardDark = Color(0xFF15171B)
private val AccentYellow = Color(0xFFF3DE45)
private val BrandYellow = Color(0xFFF7B500)
private val BrandRed = Color(0xFFF42A41)
private val BrandBlue = Color(0xFF0088FF)
// Token sengaja dikosongkan; nilainya akan diatur pada tahap akhir.
private const val PHOTO_CODE_DISABLE_TOKEN = ""

// FIX V3 — GLASS MORPHISM (blur beneran, bukan sekadar gradient).
// Cara kerja: layer kaca pakai RenderEffect blur + translucent + border highlight.
// RenderEffect di graphicsLayer mem-blur ISI layer itu sendiri; agar efeknya terlihat seperti
// kaca di atas preview, layer ini digambar SETELAH preview (z-order di atas) dengan alpha
// rendah + blur, sehingga cahaya preview di belakangnya ikut teredam/terbias.
// Di API <31, RenderEffect tidak tersedia -> fallback ke gradient translucent (tidak crash).
private fun Modifier.glassMorphSurface(
    shape: Shape,
    blurRadius: Float = 28f,
    tint: Color = Color.White.copy(alpha = 0.10f)
): Modifier = this
    .clip(shape)
    .background(tint)
    .graphicsLayer {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            renderEffect = android.graphics.RenderEffect.createBlurEffect(blurRadius, blurRadius, android.graphics.Shader.TileMode.CLAMP).asComposeRenderEffect()
        }
        compositingStrategy = CompositingStrategy.Offscreen
    }
    .border(width = 1.dp, brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f))), shape = shape)

private fun Modifier.liquidGlassSurface(
    shape: Shape,
    topColor: Color = HeaderGlassTop,
    bottomColor: Color = HeaderGlassBottom
): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(listOf(GlassBorderTop, GlassBorderBottom)),
        shape = shape
    )

// FIX V3: jembatan sinkron pinch->zoomRatio (SafeTapFocus tidak punya akses langsung ke state parent).
// Diisi dari pinch, dibaca LaunchedEffect di CameraFoundationScreen untuk update zoomRatio.
private val zoomRatioStateHolder = androidx.compose.runtime.mutableFloatStateOf(1f)
private val cameraMinZoomStateHolder = androidx.compose.runtime.mutableFloatStateOf(1f)
private val cameraMaxZoomStateHolder = androidx.compose.runtime.mutableFloatStateOf(1f)

private fun fpsRangeForTarget(ranges: List<Range<Int>>, fps: Int): Range<Int>? {
    return ranges
        .filter { fps in it.lower..it.upper }
        .minWithOrNull(compareBy<Range<Int>>({ it.upper - it.lower }, { kotlin.math.abs(it.upper - fps) }))
}
// Diagnostik Camera2 runtime: diperbarui hanya setelah CameraX berhasil bind.
private val camera2DiagnosticState = androidx.compose.runtime.mutableStateOf("Kamera belum terhubung")
private val miniMapTileBitmapState = androidx.compose.runtime.mutableStateOf<Bitmap?>(null)
private val miniMapTileKeyState = androidx.compose.runtime.mutableStateOf("")

internal data class CameraFilterConfig(
    val preset:String="ORIGINAL",
    val intensity:Float=1f,
    val warmth:Float=0f,
    val tint:Float=0f,
    val contrast:Float=1f,
    val saturation:Float=1f,
    val redGain:Float=1f,
    val greenGain:Float=1f,
    val blueGain:Float=1f,
    val colorRr:Float=1f,
    val colorRg:Float=0f,
    val colorRb:Float=0f,
    val colorGr:Float=0f,
    val colorGg:Float=1f,
    val colorGb:Float=0f,
    val colorBr:Float=0f,
    val colorBg:Float=0f,
    val colorBb:Float=1f
) {
    // Intensity scales every filter adjustment; at zero the preview and saved photo are unfiltered.
    val isOriginal:Boolean get()=intensity<=0.0001f ||
        (preset=="ORIGINAL" && warmth==0f && tint==0f && contrast==1f && saturation==1f &&
            redGain==1f && greenGain==1f && blueGain==1f &&
            colorRr==1f && colorRg==0f && colorRb==0f &&
            colorGr==0f && colorGg==1f && colorGb==0f &&
            colorBr==0f && colorBg==0f && colorBb==1f)
}
private fun cameraFilterMatrix(c:CameraFilterConfig):android.graphics.ColorMatrix {
    val p=when(c.preset){"VIVID"->floatArrayOf(0.02f,1.12f,1.28f);"WARM"->floatArrayOf(0.16f,1.02f,1.08f);"COOL"->floatArrayOf(-0.12f,1.02f,1.06f);"MONO"->floatArrayOf(0f,1f,0f);"FILM"->floatArrayOf(0.04f,0.94f,0.88f);else->floatArrayOf(0f,1f,1f)}
    val strength=c.intensity.coerceIn(0f,1f)
    val warmth=(p[0]+c.warmth).coerceIn(-0.35f,0.35f)*strength
    val targetContrast=(p[1]*c.contrast).coerceIn(0.5f,1.8f)
    val contrast=1f+(targetContrast-1f)*strength
    val targetSaturation=(p[2]*c.saturation).coerceIn(0f,2f)
    val saturation=1f+(targetSaturation-1f)*strength
    val m=android.graphics.ColorMatrix().apply{setSaturation(saturation)}
    m.postConcat(android.graphics.ColorMatrix(floatArrayOf(1f+warmth,0f,0f,0f,0f,0f,1f,0f,0f,0f,0f,0f,1f-warmth,0f,0f,0f,0f,0f,1f,0f)))
    m.postConcat(android.graphics.ColorMatrix(floatArrayOf(contrast,0f,0f,0f,128f*(1f-contrast),0f,contrast,0f,0f,128f*(1f-contrast),0f,0f,contrast,0f,128f*(1f-contrast),0f,0f,0f,1f,0f)))
    val tint=c.tint.coerceIn(-0.3f,0.3f)*strength
    m.postConcat(android.graphics.ColorMatrix(floatArrayOf(1f+tint,0f,0f,0f,0f,0f,1f-tint*0.35f,0f,0f,0f,0f,0f,1f-tint,0f,0f,0f,0f,0f,1f,0f)))
    val redGain=1f+(c.redGain.coerceIn(0.5f,1.5f)-1f)*strength
    val greenGain=1f+(c.greenGain.coerceIn(0.5f,1.5f)-1f)*strength
    val blueGain=1f+(c.blueGain.coerceIn(0.5f,1.5f)-1f)*strength
    m.postConcat(android.graphics.ColorMatrix(floatArrayOf(
        redGain,0f,0f,0f,0f,
        0f,greenGain,0f,0f,0f,
        0f,0f,blueGain,0f,0f,
        0f,0f,0f,1f,0f
    )))
    // Blend the custom transform with identity so intensity zero is always neutral.
    val rr=1f+(c.colorRr-1f)*strength
    val rg=c.colorRg*strength
    val rb=c.colorRb*strength
    val gr=c.colorGr*strength
    val gg=1f+(c.colorGg-1f)*strength
    val gb=c.colorGb*strength
    val br=c.colorBr*strength
    val bg=c.colorBg*strength
    val bb=1f+(c.colorBb-1f)*strength
    m.postConcat(android.graphics.ColorMatrix(floatArrayOf(
        rr,rg,rb,0f,0f,
        gr,gg,gb,0f,0f,
        br,bg,bb,0f,0f,
        0f,0f,0f,1f,0f
    )))
    return m
}
private fun applyCameraFilterBitmap(src:Bitmap,c:CameraFilterConfig):Bitmap {
    if(c.isOriginal)return src
    val out=Bitmap.createBitmap(src.width,src.height,Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(out).drawBitmap(src,0f,0f,Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply{colorFilter=android.graphics.ColorMatrixColorFilter(cameraFilterMatrix(c))})
    return out
}



private fun savePhotoWithFilter(
    context: Context,
    file: File,
    name: String,
    filter: CameraFilterConfig,
    mirrorHorizontally: Boolean = false
): Uri? {
    val decodedSource = decodeRotatedBitmap(file) ?: return null
    val decoded = if (mirrorHorizontally) {
        android.graphics.Bitmap.createBitmap(
            decodedSource, 0, 0, decodedSource.width, decodedSource.height,
            android.graphics.Matrix().apply {
                setScale(-1f, 1f)
                postTranslate(decodedSource.width.toFloat(), 0f)
            }, true
        ).also { decodedSource.recycle() }
    } else decodedSource
    var filtered: Bitmap? = null
    var uri: Uri? = null
    try {
        filtered = applyCameraFilterBitmap(decoded, filter)
        if (filtered !== decoded) decoded.recycle()

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/eMARK")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val outputBitmap = filtered ?: return null
        val resolver = context.contentResolver
        val destinationUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null
        uri = destinationUri

        val compressed = resolver.openOutputStream(destinationUri, "w")?.use { output ->
            outputBitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)
        } ?: throw java.io.IOException("Tidak dapat membuka lokasi penyimpanan foto")
        if (!compressed) throw java.io.IOException("Gagal mengompres foto")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val ready = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            if (resolver.update(destinationUri, ready, null, null) <= 0) {
                throw java.io.IOException("Foto tersimpan sementara tetapi gagal difinalisasi")
            }
        }
        return destinationUri
    } catch (_: Exception) {
        uri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
        return null
    } finally {
        if (filtered !== decoded && !decoded.isRecycled) decoded.recycle()
        filtered?.let { if (!it.isRecycled) it.recycle() }
        if (filtered == null && !decoded.isRecycled) decoded.recycle()
    }
}
private data class TextTickerConfig(
    val enabled: Boolean = false,
    val text: String = "eMARK • Capture every moment • Your identity, your watermark",
    val colorHex: Long = 0xFFFFFFFFL,
    val bold: Boolean = true,
    val speed: Int = 5,
    val size: Int = 13
)

private data class WatermarkConfig(
    val enabled: Boolean = true,
    val logoEnabled: Boolean = true,
    val logoPosition: String = "FOLLOW", // FOLLOW, TOP_LEFT, TOP_RIGHT, CENTER
    val logoScale: Float = 1.0f,
    val logoAlpha: Float = 1.0f,
    val logoOutline: Boolean = true,
    val logoRounded: Boolean = false,
    val logoRemoveBg: Boolean = false,
    val brandColorHex: Long = 0xFFF42A41L,
    val companyEnabled: Boolean = false,
    val companyText: String = "",
    val nameEnabled: Boolean = false,
    val nameText: String = "",
    val timeEnabled: Boolean = true,
    val addressEnabled: Boolean = false,
    val addressText: String = "",
    val coordEnabled: Boolean = false,
    val coordText: String = "",
    val weatherEnabled: Boolean = false,
    val weatherText: String = "",
    val altitudeEnabled: Boolean = false,
    val altitudeText: String = "",
    val photoCodeEnabled: Boolean = true,
    val textSizeScale: Float = 1.0f,
    val textFont: String = "SANS",
    val textCase: String = "NORMAL",
    val textWeight: String = "BOLD",
    val textColorHex: Long = 0xFFFFFFFFL,
    val miniMapEnabled: Boolean = false,
    val miniMapStyle: String = "STANDARD",
    val miniMapShowDirection: Boolean = false,
    val miniMapSize: Float = 0.22f,
    val miniMapOffsetX: Float = 0f,
    val miniMapOffsetY: Float = 0f,
    val globalOffsetX: Float = 0f,
    val globalOffsetY: Float = 0f,
)

@IntDef(Surface.ROTATION_0, Surface.ROTATION_90, Surface.ROTATION_180, Surface.ROTATION_270)
@Retention(AnnotationRetention.SOURCE)
private annotation class CameraSurfaceRotation

@ExperimentalCamera2Interop
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
                    CameraFoundationScreen()
                }
            }
        }
    }
}

@ExperimentalCamera2Interop
@OptIn(markerClass = [UnstableApi::class])
@UnstableApi
@Composable
private fun CameraFoundationScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    // Activity tetap portrait; sensor hanya mengatur orientasi konten kamera dan kontrol.
    var deviceOrientationDegrees by remember { mutableIntStateOf(0) }
    val latestSensorOrientation = remember { java.util.concurrent.atomic.AtomicInteger(OrientationEventListener.ORIENTATION_UNKNOWN) }
    val previousTracedSensorOrientation = remember { java.util.concurrent.atomic.AtomicInteger(OrientationEventListener.ORIENTATION_UNKNOWN) }
    val sensorOrientationSamples = remember { java.util.Collections.synchronizedList(mutableListOf<Int>()) }
    DisposableEffect(context, lifecycleOwner) {
        val orientationListener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                latestSensorOrientation.set(orientation)
                val previousSample = previousTracedSensorOrientation.getAndSet(orientation)
                val angularDelta = if (previousSample == OrientationEventListener.ORIENTATION_UNKNOWN) {
                    360
                } else {
                    minOf(kotlin.math.abs(orientation - previousSample), 360 - kotlin.math.abs(orientation - previousSample))
                }
                if (angularDelta >= 12) synchronized(sensorOrientationSamples) {
                    if (sensorOrientationSamples.size >= 48) sensorOrientationSamples.removeAt(0)
                    sensorOrientationSamples.add(orientation)
                }
                val next = CameraPreviewGeometry.orientationBucket(orientation)
                if (deviceOrientationDegrees != next) deviceOrientationDegrees = next
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (orientationListener.canDetectOrientation()) orientationListener.enable()
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                Lifecycle.Event.ON_DESTROY -> orientationListener.disable()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            orientationListener.canDetectOrientation()
        ) {
            orientationListener.enable()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            orientationListener.disable()
        }
    }
    @CameraSurfaceRotation
    fun targetRotationForDevice(): Int =
        CameraPreviewGeometry.surfaceRotation(deviceOrientationDegrees)
    // Simulasikan rotasi isi kontrol seperti UI kamera yang mengikuti rotasi display.
    val controlRotationDegrees = CameraPreviewGeometry.controlRotation(deviceOrientationDegrees)
    // Samsung's simple ObjectAnimator overload uses 250 ms and does not set
    // a custom interpolator; match Android's default AccelerateDecelerate curve.
    val cameraRotationEasing = remember {
        val interpolator = AccelerateDecelerateInterpolator()
        Easing { fraction -> interpolator.getInterpolation(fraction) }
    }
    val animatedControlRotationDegrees by animateFloatAsState(
        targetValue = controlRotationDegrees,
        animationSpec = tween(durationMillis = 250, easing = cameraRotationEasing),
        label = "camera_control_orientation"
    )
    var islandNotice by remember { mutableStateOf<String?>(null) }
    var islandNoticeKind by remember { mutableStateOf("INFO") }
    fun showIslandNotice(message: String) {
        islandNoticeKind = when {
            message.contains("gagal", ignoreCase = true) ||
                message.contains("tidak dapat", ignoreCase = true) ||
                message.contains("izin", ignoreCase = true) ||
                message.contains("belum tersedia", ignoreCase = true) -> "ERROR"
            message.contains("tidak didukung", ignoreCase = true) ||
                message.contains("tanpa suara", ignoreCase = true) ||
                message.contains("dimatikan", ignoreCase = true) -> "WARNING"
            message.contains("tersimpan", ignoreCase = true) ||
                message.contains("diperbarui", ignoreCase = true) -> "SUCCESS"
            else -> "INFO"
        }
        islandNotice = if (message.length > 42) message.take(39).trimEnd() + "…" else message
    }
    LaunchedEffect(islandNotice) {
        if (islandNotice != null) {
            delay(2600L)
            islandNotice = null
        }
    }

    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var audioGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }
    var locationResumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // Refresh runtime permissions after returning from Android Settings.
                // This prevents stale Compose permission state from leaving CameraX
                // bound (or the camera UI visible) after the permission changed.
                granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                audioGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                locationResumeTick++

            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var selectedMode by remember { mutableStateOf("PHOTO") }
    var flashMode by remember { mutableStateOf("OFF") }
    var showVideoResolutionPopup by remember { mutableStateOf(false) }
    var draftVideoResolution by remember { mutableStateOf("FHD") }
    var draftVideoFps by remember { mutableIntStateOf(30) }
    var videoPopupInteractionTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(showVideoResolutionPopup, videoPopupInteractionTick) {
        if (showVideoResolutionPopup) { delay(6_000L); showVideoResolutionPopup = false }
    }
    var cameraControlsExpanded by remember { mutableStateOf(true) }
    var capsuleMotionPhase by remember { mutableStateOf("OPEN") }
    var capsuleMotionInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(cameraControlsExpanded) {
        if (!capsuleMotionInitialized) {
            capsuleMotionInitialized = true
            capsuleMotionPhase = if (cameraControlsExpanded) "OPEN" else "CLOSED_BRAND"
            return@LaunchedEffect
        }
        if (cameraControlsExpanded) {
            capsuleMotionPhase = "OPENING_BRAND"
            delay(170L)
            capsuleMotionPhase = "OPENING_CONTROLS"
            delay(240L)
            capsuleMotionPhase = "OPEN"
        } else {
            capsuleMotionPhase = "CLOSING_CONTROLS"
            delay(230L)
            capsuleMotionPhase = "CLOSING_BRAND"
            delay(250L)
            capsuleMotionPhase = "CLOSED_BRAND"
        }
    }
    var showSettings by remember { mutableStateOf(false) }
    var showRatioPopup by remember { mutableStateOf(false) }
    var showFlashPopup by remember { mutableStateOf(false) }
    var showTimerPopup by remember { mutableStateOf(false) }
    var showFilterPanel by remember { mutableStateOf(false) }
    var filterAdjustmentExpanded by remember { mutableStateOf(false) }
    var selectedFilterAdjustment by remember { mutableStateOf("Intensitas") }
    var isComparingOriginal by remember { mutableStateOf(false) }
    var showTemplateEditor by remember { mutableStateOf(false) }
    var showAddLogoScreen by remember { mutableStateOf(false) }
    var showLogoStudio by remember { mutableStateOf(false) }
    var nightModeEnabled by remember { mutableStateOf(false) }
    var nightExtensionAvailable by remember { mutableStateOf<Boolean?>(null) }
    var portraitBokehAvailable by remember { mutableStateOf<Boolean?>(null) }
    var portraitBokehActive by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var isCameraFlipAnimating by remember { mutableStateOf(false) }
    val cameraFlipRotation = remember { androidx.compose.animation.core.Animatable(0f) }
    val cameraFlipScale = remember { androidx.compose.animation.core.Animatable(1f) }
    val cameraFlipBlur = remember { androidx.compose.animation.core.Animatable(0f) }
    val ratioTransitionBlur = remember { androidx.compose.animation.core.Animatable(0f) }
    var ratioTransitionInitialized by remember { mutableStateOf(false) }

    val cameraPreferences = remember(context) { context.getSharedPreferences("camera_preferences", Context.MODE_PRIVATE) }
    var videoResolution by remember { mutableStateOf(cameraPreferences.getString("video_resolution", "FHD") ?: "FHD") }
    var videoAspectRatio by remember { mutableStateOf(cameraPreferences.getString("video_aspect_ratio", "9:16")?.takeIf { it in listOf("3:4", "9:16", "1:1") } ?: "9:16") }
    var videoFps by remember { mutableIntStateOf(cameraPreferences.getInt("video_fps", 30).coerceIn(1, 240)) }
    var superSteadyEnabled by remember { mutableStateOf(cameraPreferences.getBoolean("video_super_steady", false)) }
    var videoStabilizationSupported by remember { mutableStateOf(false) }
    var cameraFilter by remember { mutableStateOf(CameraFilterConfig(
        preset=cameraPreferences.getString("camera_filter_preset","ORIGINAL")?:"ORIGINAL",
        intensity=cameraPreferences.getFloat("camera_filter_intensity",1f).coerceIn(0f,1f),
        warmth=cameraPreferences.getFloat("camera_filter_warmth",0f).coerceIn(-0.3f,0.3f),
        contrast=cameraPreferences.getFloat("camera_filter_contrast",1f).coerceIn(0.7f,1.4f),
        tint=cameraPreferences.getFloat("camera_filter_tint",0f).coerceIn(-0.3f,0.3f),
        saturation=cameraPreferences.getFloat("camera_filter_saturation",1f).coerceIn(0f,1.8f),
        redGain=cameraPreferences.getFloat("camera_filter_red_gain",1f).coerceIn(0.5f,1.5f),
        greenGain=cameraPreferences.getFloat("camera_filter_green_gain",1f).coerceIn(0.5f,1.5f),
        blueGain=cameraPreferences.getFloat("camera_filter_blue_gain",1f).coerceIn(0.5f,1.5f),
        colorRr=cameraPreferences.getFloat("camera_filter_color_rr",1f).coerceIn(-4f,4f),
        colorRg=cameraPreferences.getFloat("camera_filter_color_rg",0f).coerceIn(-4f,4f),
        colorRb=cameraPreferences.getFloat("camera_filter_color_rb",0f).coerceIn(-4f,4f),
        colorGr=cameraPreferences.getFloat("camera_filter_color_gr",0f).coerceIn(-4f,4f),
        colorGg=cameraPreferences.getFloat("camera_filter_color_gg",1f).coerceIn(-4f,4f),
        colorGb=cameraPreferences.getFloat("camera_filter_color_gb",0f).coerceIn(-4f,4f),
        colorBr=cameraPreferences.getFloat("camera_filter_color_br",0f).coerceIn(-4f,4f),
        colorBg=cameraPreferences.getFloat("camera_filter_color_bg",0f).coerceIn(-4f,4f),
        colorBb=cameraPreferences.getFloat("camera_filter_color_bb",1f).coerceIn(-4f,4f)
    )) }
    fun updateCameraFilter(v:CameraFilterConfig){cameraFilter=v;cameraPreferences.edit().putString("camera_filter_preset",v.preset).putFloat("camera_filter_intensity",v.intensity).putFloat("camera_filter_warmth",v.warmth).putFloat("camera_filter_tint",v.tint).putFloat("camera_filter_contrast",v.contrast).putFloat("camera_filter_saturation",v.saturation).putFloat("camera_filter_red_gain",v.redGain).putFloat("camera_filter_green_gain",v.greenGain).putFloat("camera_filter_blue_gain",v.blueGain).putFloat("camera_filter_color_rr",v.colorRr).putFloat("camera_filter_color_rg",v.colorRg).putFloat("camera_filter_color_rb",v.colorRb).putFloat("camera_filter_color_gr",v.colorGr).putFloat("camera_filter_color_gg",v.colorGg).putFloat("camera_filter_color_gb",v.colorGb).putFloat("camera_filter_color_br",v.colorBr).putFloat("camera_filter_color_bg",v.colorBg).putFloat("camera_filter_color_bb",v.colorBb).apply()}
    var gridEnabled by remember {
        mutableStateOf(cameraPreferences.getBoolean("grid_enabled", false))
    }
    var timerSeconds by remember {
        mutableIntStateOf(cameraPreferences.getInt("timer_seconds", 0).takeIf { it in listOf(0, 3, 5, 10) } ?: 0)
    }
    var shutterSoundEnabled by remember {
        mutableStateOf(cameraPreferences.getBoolean("shutter_sound_enabled", false))
    }
    var mirrorSelfieEnabled by remember {
        mutableStateOf(cameraPreferences.getBoolean("mirror_selfie_enabled", false))
    }
    var textTickerConfig by remember {
        mutableStateOf(
            TextTickerConfig(
                enabled = cameraPreferences.getBoolean("ticker_enabled", false),
                text = cameraPreferences.getString("ticker_text", "eMARK • Capture every moment • Your identity, your watermark")
                    ?.take(120) ?: "eMARK • Capture every moment • Your identity, your watermark",
                colorHex = cameraPreferences.getLong("ticker_color", 0xFFFFFFFFL),
                bold = cameraPreferences.getBoolean("ticker_bold", true),
                speed = cameraPreferences.getInt("ticker_speed", 5).coerceIn(1, 10),
                size = cameraPreferences.getInt("ticker_size", 13).coerceIn(10, 22)
            )
        )
    }
    fun updateTextTicker(transform: (TextTickerConfig) -> TextTickerConfig) {
        val updated = transform(textTickerConfig)
        textTickerConfig = updated
        cameraPreferences.edit()
            .putBoolean("ticker_enabled", updated.enabled)
            .putString("ticker_text", updated.text)
            .putLong("ticker_color", updated.colorHex)
            .putBoolean("ticker_bold", updated.bold)
            .putInt("ticker_speed", updated.speed)
            .putInt("ticker_size", updated.size)
            .apply()
    }
    var photo48MpSize by remember { mutableStateOf<Size?>(null) }
    var availableJpegSizes by remember { mutableStateOf<List<Size>>(emptyList()) }
    var availablePhotoResolutions by remember { mutableStateOf(emptyList<String>()) }
    var availableVideoResolutions by remember { mutableStateOf(emptyList<String>()) }
    var availableVideoAspectRatios by remember { mutableStateOf(emptyList<String>()) }
    var availableVideoFpsByResolution by remember { mutableStateOf(emptyMap<String, List<Int>>()) }
    var availableVideoFpsChoices by remember { mutableStateOf(listOf(30, 60)) }
    var availableCameraFpsRanges by remember { mutableStateOf<List<Range<Int>>>(emptyList()) }
    var photoResolution by remember {
        mutableStateOf(
            cameraPreferences.getString("photo_resolution", "8MP")
                ?.let { if (it == "4K") "8MP" else it }
                ?.takeIf { it.contains("×") && it.contains("MP") } ?: "12MP"
        )
    }
    val mediaActionSound = remember { MediaActionSound() }
    DisposableEffect(Unit) {
        onDispose { mediaActionSound.release() }
    }
    var photoAspectRatio by remember {
        mutableStateOf(
            cameraPreferences.getString("photo_aspect_ratio", "3:4")
                ?.let { if (it == "4:3") "3:4" else if (it == "16:9") "9:16" else it } // FIX V3: migrasi rasio lama
                ?.takeIf { it in listOf("3:4", "9:16", "1:1", "FULL") } ?: "3:4"
        )
    }
    LaunchedEffect(photoAspectRatio) {
        if (!ratioTransitionInitialized) {
            ratioTransitionInitialized = true
        } else {
            ratioTransitionBlur.snapTo(0f)
            ratioTransitionBlur.animateTo(2.6f, animationSpec = tween(90, easing = FastOutSlowInEasing))
            ratioTransitionBlur.animateTo(0f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        }
    }

    var wmConfig by remember {
        mutableStateOf(loadWatermarkConfig(cameraPreferences))
    }
    fun updateWatermark(transform: (WatermarkConfig) -> WatermarkConfig) {
        val updated = transform(wmConfig)
        wmConfig = updated
        saveWatermarkConfig(cameraPreferences, updated)
    }

    var rawLogoBitmap by remember {
        mutableStateOf(loadSavedWatermarkLogo(context) ?: generateDefaultTextLogoBitmap())
    }
    val processedLogoBitmap = remember(
        rawLogoBitmap,
        wmConfig.logoRemoveBg,
        wmConfig.logoOutline,
        wmConfig.logoRounded
    ) {
        rawLogoBitmap?.let {
            processLogoBitmap(
                source = it,
                removeBg = wmConfig.logoRemoveBg,
                addOutline = wmConfig.logoOutline,
                roundedCorners = wmConfig.logoRounded
            )
        }
    }

    // Kode watermark default eMARK
    var previewPhotoCode by remember { mutableStateOf(generatePhotoCode()) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    BackHandler(enabled = showLogoStudio) {
        showLogoStudio = false
    }
    BackHandler(enabled = showAddLogoScreen && !showLogoStudio) {
        showAddLogoScreen = false
    }
    fun closeTemplateEditor() {
        showTemplateEditor = false
    }

    BackHandler(enabled = showTemplateEditor && !showAddLogoScreen && !showLogoStudio) {
        closeTemplateEditor()
    }
    BackHandler(enabled = showSettings && !showTemplateEditor && !showAddLogoScreen && !showLogoStudio) {
        showSettings = false
    }
    BackHandler(enabled = (showRatioPopup || showFlashPopup || showTimerPopup) && !showSettings && !showTemplateEditor) {
        showRatioPopup = false
        showFlashPopup = false
        showTimerPopup = false
    }

    // Kapsul rasio otomatis ikut tertutup saat kapsul eMARK ditutup.
    LaunchedEffect(cameraControlsExpanded) {
        if (!cameraControlsExpanded) { showRatioPopup = false; showFlashPopup = false; showTimerPopup = false }
    }

    var cameraInstance by remember { mutableStateOf<Camera?>(null) }
    var boundPreviewUseCase by remember { mutableStateOf<Preview?>(null) }
    var cameraBindVersion by remember { mutableIntStateOf(0) }
    var previousCameraBindKeySnapshot by remember { mutableStateOf<Map<String, String>?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isRecordingPaused by remember { mutableStateOf(false) }
    var recordingElapsedSeconds by remember { mutableIntStateOf(0) }
    var recordingDotVisible by remember { mutableStateOf(true) }
    var isPreparingVideo by remember { mutableStateOf(false) }
    var isCapturingPhoto by remember { mutableStateOf(false) }
    val isCameraReconfigurationBlocked = isRecording || isPreparingVideo || isCapturingPhoto

    LaunchedEffect(isCameraReconfigurationBlocked) {
        if (isCameraReconfigurationBlocked) {
            cameraControlsExpanded = false
            showRatioPopup = false
            showFlashPopup = false
            showTimerPopup = false
            showFilterPanel = false
        }
    }
    var shutterFlashAlpha by remember { mutableFloatStateOf(0f) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var countdownIsActive by remember { mutableStateOf(false) }

    LaunchedEffect(deviceOrientationDegrees) {
        val targetRotation = targetRotationForDevice()
        boundPreviewUseCase?.targetRotation = targetRotation
        imageCapture?.targetRotation = targetRotation
        videoCapture?.targetRotation = targetRotation
    }

    var latestMediaUri by remember { mutableStateOf<Uri?>(null) }
    var latestThumbBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var minZoom by remember { mutableFloatStateOf(1.0f) }
    var maxZoom by remember { mutableFloatStateOf(1.0f) }
    var showZoomDial by remember { mutableStateOf(false) }
    var zoomPresetsExpanded by remember { mutableStateOf(false) }

    fun flipCameraTo(targetFront: Boolean) {
        if (isCameraReconfigurationBlocked || isCameraFlipAnimating || targetFront == useFrontCamera) return
        coroutineScope.launch {
            isCameraFlipAnimating = true
            try {
                cameraFlipRotation.snapTo(0f)
                cameraFlipScale.snapTo(1f)
                cameraFlipBlur.snapTo(0f)
                // Keep the blur animation structured and join it before cleanup.
                kotlinx.coroutines.coroutineScope {
                    val blurAnimation = launch {
                        cameraFlipBlur.animateTo(6f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                        cameraFlipBlur.animateTo(0f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                    }
                    cameraFlipScale.animateTo(0.88f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                    cameraFlipRotation.animateTo(90f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                    blurAnimation.join()
                }
                if (targetFront && nightModeEnabled) nightModeEnabled = false
                useFrontCamera = targetFront
                val neutralZoom = 1.0f
                zoomRatio = neutralZoom
                zoomRatioStateHolder.floatValue = neutralZoom
                showZoomDial = false
                zoomPresetsExpanded = false
                // Sisi kamera baru muncul dari balik sumbu flip.
                cameraFlipRotation.snapTo(-90f)
                cameraFlipScale.animateTo(1f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                cameraFlipRotation.animateTo(0f, animationSpec = tween(180, easing = FastOutSlowInEasing))
            } finally {
                cameraFlipRotation.snapTo(0f)
                cameraFlipScale.snapTo(1f)
                cameraFlipBlur.snapTo(0f)
                isCameraFlipAnimating = false
            }
        }
    }


    LaunchedEffect(isRecording, isRecordingPaused) {
        if (isRecording && !isRecordingPaused) {
            while (isRecording && !isRecordingPaused) {
                delay(1_000L)
                if (isRecording && !isRecordingPaused) recordingElapsedSeconds += 1
            }
        } else if (!isRecording) {
            recordingElapsedSeconds = 0
            recordingDotVisible = true
        }
    }

    LaunchedEffect(isRecording, isRecordingPaused) {
        if (isRecording && !isRecordingPaused) {
            while (isRecording && !isRecordingPaused) {
                recordingDotVisible = !recordingDotVisible
                delay(480L)
            }
        } else {
            recordingDotVisible = true
        }
    }

    val previewDiagnosticsEnabled = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
    }
    // Camera2 owns standard PHOTO and VIDEO; CameraX remains for Portrait, Night and Super Steady.
    val camera2TextureView = remember { TextureView(context).apply { isOpaque = false } }
    var camera2Engine by remember { mutableStateOf<Camera2Engine?>(null) }
    var camera2PreviewActive by remember { mutableStateOf(false) }
    var camera2PreviewReady by remember { mutableStateOf(false) }
    var camera2ExposureRange by remember { mutableStateOf<android.util.Range<Int>?>(null) }
    var camera2ForceCameraX by remember { mutableStateOf(false) }
    var camera2VideoFinalize by remember { mutableStateOf<((File?, String?) -> Unit)?>(null) }
    var camera2VideoStopPending by remember { mutableStateOf(false) }
    var camera2VideoPausePending by remember { mutableStateOf(false) }
    LaunchedEffect(selectedMode, useFrontCamera, photoResolution, photoAspectRatio, videoResolution, videoAspectRatio, videoFps, superSteadyEnabled) {
        camera2ForceCameraX = false
    }
    var pendingCamera2PhotoHandler by remember { mutableStateOf<((ByteArray) -> Unit)?>(null) }
    var pendingCamera2PhotoCancel by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun cancelPendingCamera2Photo() {
        pendingCamera2PhotoCancel?.invoke()
        pendingCamera2PhotoCancel = null
        pendingCamera2PhotoHandler = null
    }
    val previewLifecycleTrace = remember { java.util.concurrent.CopyOnWriteArrayList<String>() }
    fun recordPreviewLifecycleEvent(message: String) {
        if (!previewDiagnosticsEnabled) return
        val entry = android.os.SystemClock.elapsedRealtime().toString() + "ms " + message
        synchronized(previewLifecycleTrace) {
            if (previewLifecycleTrace.size >= 48) previewLifecycleTrace.removeAt(0)
            previewLifecycleTrace.add(entry)
        }
    }
    var camera2LifecycleTick by remember { mutableIntStateOf(0) }
    // Keep one lifecycle observer for the owner. Keying this effect to camera2Engine
    // re-adds the observer on every engine replacement; Lifecycle immediately replays
    // ON_RESUME to a newly added observer while already resumed, incrementing the tick
    // and causing the Camera2 binding effect to replace the engine again indefinitely.
    val latestCamera2Engine by rememberUpdatedState(camera2Engine)
    val latestSelectedMode by rememberUpdatedState(selectedMode)
    val latestIsRecording by rememberUpdatedState(isRecording)
    val latestIsPreparingVideo by rememberUpdatedState(isPreparingVideo)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            recordPreviewLifecycleEvent(
                "camera2_lifecycle_event=$event state=${lifecycleOwner.lifecycle.currentState} tick=$camera2LifecycleTick"
            )
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    cancelPendingCamera2Photo()
                    if (latestSelectedMode == "VIDEO" && (latestIsRecording || latestIsPreparingVideo)) {
                        // Backgrounding interrupts Camera2 MediaRecorder; discard the
                        // incomplete clip and reset the recording UI before engine teardown.
                        camera2VideoFinalize = null
                        camera2VideoStopPending = false
                        camera2VideoPausePending = false
                        isRecording = false
                        isRecordingPaused = false
                        isPreparingVideo = false
                    }
                    val activeEngine = latestCamera2Engine
                    activeEngine?.close {
                        if (latestCamera2Engine === activeEngine) {
                            camera2Engine = null
                            camera2PreviewActive = false
                            camera2PreviewReady = false
                        }
                    }
                }
                Lifecycle.Event.ON_RESUME -> camera2LifecycleTick++
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        recordPreviewLifecycleEvent("camera2_lifecycle_observer_attached state=${lifecycleOwner.lifecycle.currentState}")
        onDispose {
            recordPreviewLifecycleEvent("camera2_lifecycle_observer_detached state=${lifecycleOwner.lifecycle.currentState}")
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }


    LaunchedEffect(camera2Engine, deviceOrientationDegrees) {
        camera2Engine?.setPhysicalOrientation(deviceOrientationDegrees)
    }

    // Debug-only trace for CameraX and Camera2 preview lifecycle events.
    var previousLoggedOrientationBucket by remember { mutableIntStateOf(deviceOrientationDegrees) }
    LaunchedEffect(deviceOrientationDegrees) {
        val previous = previousLoggedOrientationBucket
        if (previous != deviceOrientationDegrees) {
            recordPreviewLifecycleEvent(
                "orientation_bucket_change from=$previous to=$deviceOrientationDegrees " +
                    "sensor_degrees=${latestSensorOrientation.get()}"
            )
            previousLoggedOrientationBucket = deviceOrientationDegrees
        }
    }
    DisposableEffect(previewView, lifecycleOwner, previewDiagnosticsEnabled) {
        val layoutListener = android.view.View.OnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                recordPreviewLifecycleEvent("layout=${right - left}x${bottom - top} old=${oldRight - oldLeft}x${oldBottom - oldTop}")
            }
        }
        val streamObserver = androidx.lifecycle.Observer<PreviewView.StreamState> { state ->
            recordPreviewLifecycleEvent("stream_state=${state ?: "null"}")
        }
        previewView.addOnLayoutChangeListener(layoutListener)
        previewView.previewStreamState.observe(lifecycleOwner, streamObserver)
        recordPreviewLifecycleEvent("observer_attached")
        onDispose {
            previewView.removeOnLayoutChangeListener(layoutListener)
            previewView.previewStreamState.removeObserver(streamObserver)
            recordPreviewLifecycleEvent("observer_detached")
        }
    }
    // Diagnostic-only: capture CameraX applied PreviewView transforms after orientation updates.
    // This does not alter camera, viewport, or recording behavior.
    LaunchedEffect(deviceOrientationDegrees, previewView, boundPreviewUseCase, previewDiagnosticsEnabled) {
        fun snapshotPreviewTransform(phase: String) {
            if (!previewDiagnosticsEnabled) return
            val active = boundPreviewUseCase
            val child = if (previewView.childCount > 0) previewView.getChildAt(0) else null
            fun matrixSummary(matrix: android.graphics.Matrix?): String {
                if (matrix == null) return "null"
                val values = FloatArray(9)
                matrix.getValues(values)
                return values.joinToString(prefix = "[", postfix = "]") {
                    "%.4f".format(java.util.Locale.US, it)
                }
            }
            val textureMatrix = (child as? android.view.TextureView)?.let { texture ->
                runCatching { android.graphics.Matrix().also { texture.getTransform(it) } }.getOrNull()
            }
            val sensorMatrix = runCatching { previewView.sensorToViewTransform }.getOrNull()
            val info = runCatching { active?.resolutionInfo }.getOrNull()
            recordPreviewLifecycleEvent(
                "transform_snapshot phase=$phase bucket=$deviceOrientationDegrees " +
                    "target=${active?.targetRotation} resolution=${info?.resolution} " +
                    "rotationDegrees=${info?.rotationDegrees} crop=${info?.cropRect} " +
                    "view=${previewView.width}x${previewView.height} child=${child?.javaClass?.simpleName} " +
                    "textureMatrix=${matrixSummary(textureMatrix)} " +
                    "sensorToView=${matrixSummary(sensorMatrix)}"
            )
        }
        snapshotPreviewTransform("immediate")
        androidx.compose.runtime.withFrameNanos { }
        snapshotPreviewTransform("next_frame")
        delay(120L)
        snapshotPreviewTransform("settled_120ms")
    }
    var previewLayoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var showPreviewDiagnostics by remember { mutableStateOf(false) }
    var previewDiagnosticPosition by remember { mutableStateOf("0° • Tegak") }
    // Diagnostic-only: save the final rendered PreviewView crop so orientation can be
    // judged from pixels, not only from luma statistics or transform matrices.
    suspend fun savePreviewDiagnosticScreenshot(): Boolean {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return false
        val activity = context as? android.app.Activity ?: return false
        val layout = previewLayoutCoordinates?.takeIf { it.isAttached } ?: return false
        val origin = layout.localToWindow(Offset.Zero)
        val rect = android.graphics.Rect(
            origin.x.roundToInt(),
            origin.y.roundToInt(),
            origin.x.roundToInt() + layout.size.width,
            origin.y.roundToInt() + layout.size.height
        )
        val windowBounds = android.graphics.Rect(
            0, 0,
            activity.window.decorView.width,
            activity.window.decorView.height
        )
        if (!rect.intersect(windowBounds) || rect.width() <= 0 || rect.height() <= 0) return false

        val bitmap = Bitmap.createBitmap(rect.width(), rect.height(), Bitmap.Config.ARGB_8888)
        val handlerThread = android.os.HandlerThread("eMARK-Preview-Screenshot").apply { start() }
        val latch = java.util.concurrent.CountDownLatch(1)
        var copyResult = -1
        try {
            android.view.PixelCopy.request(
                activity.window,
                rect,
                bitmap,
                { result ->
                    copyResult = result
                    latch.countDown()
                },
                android.os.Handler(handlerThread.looper)
            )
            val completed = withContext(Dispatchers.IO) {
                latch.await(2_000L, TimeUnit.MILLISECONDS)
            }
            if (!completed || copyResult != android.view.PixelCopy.SUCCESS) return false

            val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss_SSS", java.util.Locale.US)
                .format(java.util.Date())
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "eMARK_PREVIEW_$timestamp.png")
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(
                    android.provider.MediaStore.MediaColumns.RELATIVE_PATH,
                    android.os.Environment.DIRECTORY_PICTURES + "/eMARK Diagnostics"
                )
                put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            return try {
                val output = resolver.openOutputStream(uri) ?: throw IllegalStateException("Output stream unavailable")
                output.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IllegalStateException("PNG compression failed")
                    }
                }
                val completedValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(uri, completedValues, null, null)
                true
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
                false
            }
        } catch (_: Exception) {
            return false
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
            handlerThread.quitSafely()
        }
    }
    fun buildPreviewDiagnosticReport(): String {
        val activePreview = boundPreviewUseCase
        val resolutionInfo = runCatching { activePreview?.resolutionInfo }.getOrNull()
        fun matrixValues(matrix: android.graphics.Matrix?): String {
            if (matrix == null) return "null"
            val values = FloatArray(9)
            matrix.getValues(values)
            return values.joinToString(prefix = "[", postfix = "]") { "%.4f".format(java.util.Locale.US, it) }
        }
        fun point(value: Offset): String = "(%.1f, %.1f)".format(java.util.Locale.US, value.x, value.y)
        val coordinates = previewLayoutCoordinates
        val corners = if (coordinates != null && coordinates.isAttached) {
            val width = coordinates.size.width.toFloat()
            val height = coordinates.size.height.toFloat()
            listOf(
                "TL" to Offset.Zero,
                "TR" to Offset(width, 0f),
                "BR" to Offset(width, height),
                "BL" to Offset(0f, height)
            ).joinToString("; ") { item -> item.first + "=" + point(coordinates.localToRoot(item.second)) }
        } else "unavailable"
        // Capture the pixels PreviewView itself reports as displayed. This distinguishes
        // a CameraX/TextureView-side blank frame from a later Compose AndroidView/layer issue.
        // getBitmap() is a public PreviewView API and this runs only from the debug DIAG action.
        val previewBitmapSummary = runCatching {
            val bitmap = previewView.bitmap
            if (bitmap == null) {
                "null"
            } else {
                try {
                    val width = bitmap.width
                    val height = bitmap.height
                    if (width <= 0 || height <= 0) {
                        "empty ${width}x${height}"
                    } else {
                        val stepX = maxOf(1, width / 64)
                        val stepY = maxOf(1, height / 64)
                        var sampleCount = 0
                        var lumaSum = 0.0
                        var lumaSquaredSum = 0.0
                        var nonDarkCount = 0
                        val sampledColors = HashSet<Int>()
                        var y = 0
                        while (y < height) {
                            var x = 0
                            while (x < width) {
                                val color = bitmap.getPixel(x, y)
                                val red = android.graphics.Color.red(color)
                                val green = android.graphics.Color.green(color)
                                val blue = android.graphics.Color.blue(color)
                                val luma = 0.2126 * red + 0.7152 * green + 0.0722 * blue
                                lumaSum += luma
                                lumaSquaredSum += luma * luma
                                if (luma > 24.0) nonDarkCount++
                                sampledColors.add(
                                    ((red shr 4) shl 8) or ((green shr 4) shl 4) or (blue shr 4)
                                )
                                sampleCount++
                                x += stepX
                            }
                            y += stepY
                        }
                        val mean = lumaSum / sampleCount
                        val variance = maxOf(0.0, lumaSquaredSum / sampleCount - mean * mean)
                        "ok ${width}x${height} samples=${sampleCount}" +
                            " luma_mean=${"%.1f".format(java.util.Locale.US, mean)}" +
                            " luma_std=${"%.1f".format(java.util.Locale.US, kotlin.math.sqrt(variance))}" +
                            " non_dark_pct=${"%.1f".format(java.util.Locale.US, 100.0 * nonDarkCount / sampleCount)}" +
                            " color_bins=${sampledColors.size}"
                    }
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }
        }.getOrElse { "error:${it.javaClass.simpleName}" }
        // PixelCopy captures the final Activity window after the diagnostic dialog is dismissed.
        // Compare it with PreviewView.getBitmap(): a dark window crop with a healthy PreviewView
        // bitmap isolates the fault to Compose/AndroidView composition rather than camera frames.
        val windowPreviewPixelSummary = runCatching {
            val activity = context as? android.app.Activity
                ?: return@runCatching "activity_unavailable"
            val layout = coordinates?.takeIf { it.isAttached }
                ?: return@runCatching "coordinates_unavailable"
            val origin = layout.localToWindow(Offset.Zero)
            val rect = android.graphics.Rect(
                origin.x.roundToInt(),
                origin.y.roundToInt(),
                origin.x.roundToInt() + layout.size.width,
                origin.y.roundToInt() + layout.size.height
            )
            val windowBounds = android.graphics.Rect(
                0, 0,
                activity.window.decorView.width,
                activity.window.decorView.height
            )
            if (!rect.intersect(windowBounds) || rect.width() <= 0 || rect.height() <= 0) {
                return@runCatching "preview_outside_window"
            }
            val bitmap = Bitmap.createBitmap(rect.width(), rect.height(), Bitmap.Config.ARGB_8888)
            val handlerThread = android.os.HandlerThread("eMARK-PixelCopy-Diagnostic").apply { start() }
            val latch = java.util.concurrent.CountDownLatch(1)
            val timedOut = java.util.concurrent.atomic.AtomicBoolean(false)
            var copyResult = -1
            try {
                android.view.PixelCopy.request(
                    activity.window,
                    rect,
                    bitmap,
                    { result ->
                        copyResult = result
                        latch.countDown()
                        if (timedOut.get()) {
                            if (!bitmap.isRecycled) bitmap.recycle()
                            handlerThread.quitSafely()
                        }
                    },
                    android.os.Handler(handlerThread.looper)
                )
                val completed = latch.await(1500L, TimeUnit.MILLISECONDS)
                if (!completed) {
                    timedOut.set(true)
                    if (latch.count == 0L) {
                        if (!bitmap.isRecycled) bitmap.recycle()
                        handlerThread.quitSafely()
                    }
                    "timeout"
                } else if (copyResult != android.view.PixelCopy.SUCCESS) {
                    "copy_error=$copyResult"
                } else {
                    val stepX = maxOf(1, bitmap.width / 64)
                    val stepY = maxOf(1, bitmap.height / 64)
                    var samples = 0
                    var lumaSum = 0.0
                    var lumaSquaredSum = 0.0
                    var nonDark = 0
                    var y = 0
                    while (y < bitmap.height) {
                        var x = 0
                        while (x < bitmap.width) {
                            val color = bitmap.getPixel(x, y)
                            val luma = 0.2126 * android.graphics.Color.red(color) +
                                0.7152 * android.graphics.Color.green(color) +
                                0.0722 * android.graphics.Color.blue(color)
                            lumaSum += luma
                            lumaSquaredSum += luma * luma
                            if (luma > 24.0) nonDark++
                            samples++
                            x += stepX
                        }
                        y += stepY
                    }
                    val mean = lumaSum / samples
                    val variance = maxOf(0.0, lumaSquaredSum / samples - mean * mean)
                    "ok ${bitmap.width}x${bitmap.height} samples=$samples" +
                        " luma_mean=${"%.1f".format(java.util.Locale.US, mean)}" +
                        " luma_std=${"%.1f".format(java.util.Locale.US, kotlin.math.sqrt(variance))}" +
                        " non_dark_pct=${"%.1f".format(java.util.Locale.US, 100.0 * nonDark / samples)}"
                }
            } finally {
                if (!timedOut.get()) {
                    handlerThread.quitSafely()
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }
        }.getOrElse { "error:${it.javaClass.simpleName}" }
        val sensorTransform = runCatching { previewView.sensorToViewTransform }.getOrNull()
        val viewMatrix = runCatching { previewView.matrix }.getOrNull()
        val previewChild = if (previewView.childCount > 0) previewView.getChildAt(0) else null
        val childType = previewChild?.javaClass?.name ?: "none"
        val textureTransform = (previewChild as? android.view.TextureView)?.let { texture ->
            runCatching { android.graphics.Matrix().also { texture.getTransform(it) } }.getOrNull()
        }
        val surfaceTextureTransform = (previewChild as? android.view.TextureView)?.surfaceTexture?.let { surfaceTexture ->
            runCatching { FloatArray(16).also { surfaceTexture.getTransformMatrix(it) } }.getOrNull()
        }
        val childViewMatrix = runCatching { previewChild?.matrix }.getOrNull()
        val childState = if (previewChild != null) {
            previewChild.javaClass.simpleName + "#" + System.identityHashCode(previewChild) +
                " " + previewChild.width + "x" + previewChild.height +
                " attached=${previewChild.isAttachedToWindow}" +
                " visibility=${previewChild.visibility} alpha=${previewChild.alpha}" +
                " pivot=${previewChild.pivotX},${previewChild.pivotY}" +
                " scale=${previewChild.scaleX},${previewChild.scaleY}" +
                " rotation=${previewChild.rotation}" +
                " translation=${previewChild.translationX},${previewChild.translationY}" +
                (if (previewChild is android.view.TextureView) " available=${previewChild.isAvailable} surface=${previewChild.surfaceTexture != null} hardware=${previewChild.isHardwareAccelerated}" else "")
        } else "none"
        return buildString {
            appendLine("eMARK PREVIEW DIAGNOSTIC")
            appendLine("timestamp=" + java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", java.util.Locale.US).format(java.util.Date()))
            appendLine("physical_label=" + previewDiagnosticPosition + " (manual)")
            appendLine("device_orientation_bucket=" + deviceOrientationDegrees)
            appendLine("sensor_orientation_latest=" + latestSensorOrientation.get())
            appendLine("sensor_orientation_samples=" + synchronized(sensorOrientationSamples) { sensorOrientationSamples.joinToString(",") })
            appendLine("target_rotation=" + (activePreview?.targetRotation?.toString() ?: "null"))
            val previewDisplayRotation = previewView.display?.rotation ?: Surface.ROTATION_0
            val activeCameraInfo = cameraInstance?.cameraInfo
            appendLine("preview_display_rotation=" + previewDisplayRotation)
            appendLine("camera_sensor_rotation_degrees=" + (runCatching { activeCameraInfo?.sensorRotationDegrees }.getOrNull()?.toString() ?: "null"))
            appendLine("camera_sensor_rotation_relative_to_display=" + (runCatching { activeCameraInfo?.getSensorRotationDegrees(previewDisplayRotation) }.getOrNull()?.toString() ?: "null"))
            appendLine("camera_sensor_rotation_relative_to_target=" + (runCatching { activeCameraInfo?.getSensorRotationDegrees(activePreview?.targetRotation ?: Surface.ROTATION_0) }.getOrNull()?.toString() ?: "null"))
            appendLine("camera=" + if (useFrontCamera) "FRONT" else "REAR")
            appendLine("mode=" + selectedMode + " ratio=" + if (selectedMode == "VIDEO") videoAspectRatio else photoAspectRatio)
            appendLine("preview_resolution=" + (resolutionInfo?.resolution?.let { it.width.toString() + "x" + it.height } ?: "null"))
            appendLine("crop_rect=" + (resolutionInfo?.cropRect?.toString() ?: "null"))
            appendLine("resolution_rotation_degrees=" + (resolutionInfo?.rotationDegrees?.toString() ?: "null"))
            appendLine("preview_view_size=" + previewView.width + "x" + previewView.height)
            appendLine("camera2_preview_active=" + camera2PreviewActive)
            appendLine("camera2_preview_ready=" + camera2PreviewReady)
            appendLine("camera2_engine_present=" + (camera2Engine != null))
            appendLine("camera2_texture_size=" + camera2TextureView.width + "x" + camera2TextureView.height)
            appendLine("camera2_texture_available=" + camera2TextureView.isAvailable)
            appendLine("camera2_texture_surface_present=" + (camera2TextureView.surfaceTexture != null))
            appendLine("camera2_texture_attached=" + camera2TextureView.isAttachedToWindow)
            appendLine("camera2_texture_visibility=" + camera2TextureView.visibility)
            appendLine("camera2_texture_alpha=" + camera2TextureView.alpha)
            appendLine("camera2_texture_parent=" + (camera2TextureView.parent?.javaClass?.simpleName ?: "null"))
            appendLine("camera2_texture_transform=" + matrixValues(android.graphics.Matrix().also { camera2TextureView.getTransform(it) }))
            appendLine("camera2_engine_frame_diagnostics=" + (camera2Engine?.previewDiagnosticSnapshot() ?: "null"))
            appendLine("preview_scale_type=" + previewView.scaleType)
            appendLine("preview_implementation_mode=" + previewView.implementationMode)
            appendLine("preview_child=" + childType)
            appendLine("preview_child_state=" + childState)
            appendLine("preview_stream_state=" + (previewView.previewStreamState.value?.toString() ?: "null"))
            appendLine("preview_lifecycle_trace_begin")
            synchronized(previewLifecycleTrace) { previewLifecycleTrace.forEach { appendLine(it) } }
            appendLine("preview_lifecycle_trace_end")
            appendLine("preview_view_matrix=" + matrixValues(viewMatrix))
            appendLine("preview_child_view_matrix=" + matrixValues(childViewMatrix))
            appendLine("texture_view_transform_matrix=" + matrixValues(textureTransform))
            appendLine("surface_texture_transform_matrix=" + (surfaceTextureTransform?.joinToString(prefix = "[", postfix = "]") { "%.6f".format(java.util.Locale.US, it) } ?: "unavailable"))
            appendLine("output_transform_matrix=unavailable_public_api_restricted")
            appendLine("preview_bitmap_content=" + previewBitmapSummary)
            appendLine("window_preview_pixel_copy=" + windowPreviewPixelSummary)
            appendLine("sensor_to_view_matrix=" + matrixValues(sensorTransform))
            appendLine("compose_preview_size=" + (coordinates?.size?.toString() ?: "null"))
            appendLine("compose_preview_corners_root=" + corners)
            appendLine("compose_control_rotation_degrees=" + animatedControlRotationDegrees)
            appendLine("recording=" + isRecording + " preparing_video=" + isPreparingVideo)
        }
    }
    var filterPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(showFilterPanel, previewView) {
        if (showFilterPanel) {
            // Capture one representative frame for the filter-card thumbnails.
            // Repeated PreviewView.bitmap calls force GPU readback and can stall
            // the live CameraX texture even though the camera color matrix is GPU-side.
            delay(120L)
            val source = runCatching { previewView.bitmap }.getOrNull()
            if (source != null && !source.isRecycled) {
                val thumbnail = try {
                    withContext(Dispatchers.Default) {
                        Bitmap.createScaledBitmap(source, 108, 144, true)
                    }
                } catch (_: Exception) {
                    null
                } finally {
                    if (!source.isRecycled) source.recycle()
                }
                if (thumbnail != null) {
                    val previous = filterPreviewBitmap
                    filterPreviewBitmap = thumbnail
                    androidx.compose.runtime.withFrameNanos { }
                    if (previous != null && previous !== thumbnail && !previous.isRecycled) {
                        previous.recycle()
                    }
                }
            }
        } else {
            val previous = filterPreviewBitmap
            filterPreviewBitmap = null
            androidx.compose.runtime.withFrameNanos { }
            previous?.let { if (!it.isRecycled) it.recycle() }
        }
    }
    LaunchedEffect(cameraFilter, isComparingOriginal) {
        if(isComparingOriginal || cameraFilter.isOriginal) previewView.setLayerType(android.view.View.LAYER_TYPE_NONE,null)
        else previewView.setLayerType(android.view.View.LAYER_TYPE_HARDWARE,Paint(Paint.ANTI_ALIAS_FLAG).apply{colorFilter=android.graphics.ColorMatrixColorFilter(cameraFilterMatrix(cameraFilter))})
    }
    // FULL mengikuti rasio aktual area preview, bukan rasio 3:4 yang dipakai sebagai fallback.
    var fullPreviewSize by remember { mutableStateOf(Size(0, 0)) }
    val fullPreviewAspectRatio = if (fullPreviewSize.width > 0 && fullPreviewSize.height > 0) {
        fullPreviewSize.width.toFloat() / fullPreviewSize.height.toFloat()
    } else {
        3f / 4f
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        // FIX P0: previously `isGranted || granted` kept a stale true forever,
        // so a denied permission still showed the camera UI. Now state = actual result.
        granted = isGranted
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        audioGranted = isGranted
        if (!isGranted) showIslandNotice("Izin mikrofon ditolak. Video tetap bisa direkam tanpa suara.")
    }

    fun requestFirstInstallMicrophone() {
        if (cameraPreferences.getBoolean("microphone_permission_first_install_requested", false)) return
        cameraPreferences.edit().putBoolean("microphone_permission_first_install_requested", true).apply()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            audioGranted = true
        }
    }

    var isFetchingLocation by remember { mutableStateOf(false) }

    fun loadAndApplyLocation() {
        if (isFetchingLocation) return
        isFetchingLocation = true
        coroutineScope.launch {
            try {
                val locationData = withContext(Dispatchers.IO) { fetchWatermarkLocation(context) }
                if (locationData != null) {
                    updateWatermark {
                        it.copy(
                            enabled = true,
                            addressEnabled = locationData.address.isNotBlank() || it.addressEnabled,
                            addressText = locationData.address,
                            coordEnabled = locationData.coordinates.isNotBlank() || it.coordEnabled,
                            coordText = locationData.coordinates,
                            weatherEnabled = locationData.weather.isNotBlank() || it.weatherEnabled,
                            weatherText = locationData.weather,
                            altitudeEnabled = locationData.altitude.isNotBlank() || it.altitudeEnabled,
                            altitudeText = locationData.altitude
                        )
                    }
                    showIslandNotice("Data GPS dan watermark diperbarui")
                } else {
                    updateWatermark {
                        it.copy(addressText = "", coordText = "", weatherText = "", altitudeText = "")
                    }
                    showIslandNotice("Lokasi tidak ditemukan. Data lokasi watermark dikosongkan.")
                }
            } finally {
                isFetchingLocation = false
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) {
            loadAndApplyLocation()
        } else {
            updateWatermark { it.copy(addressText = "", coordText = "", weatherText = "", altitudeText = "") }
            showIslandNotice("Izin lokasi belum diberikan. Anda tetap bisa memakai kamera.")
        }
        requestFirstInstallMicrophone()
    }

    fun refreshWatermarkLocation() {
        if (isFetchingLocation) return
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            loadAndApplyLocation()
        } else {
            // Izin lokasi hanya diminta satu kali pada pemasangan pertama.
            // Jika ditolak, jangan munculkan dialog berulang dari tombol refresh.
            showIslandNotice("Izin lokasi belum aktif. Aktifkan melalui Pengaturan aplikasi jika diperlukan.")
        }
    }

    LaunchedEffect(granted) {
        if (!granted) return@LaunchedEffect

        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val firstRequestDone = cameraPreferences.getBoolean(
            "location_permission_first_install_requested", false
        )

        if (!firstRequestDone) {
            // Simpan flag sebelum membuka dialog agar penolakan tidak memicu prompt lagi.
            cameraPreferences.edit().putBoolean("location_permission_first_install_requested", true).apply()
            if (fineGranted || coarseGranted) {
                loadAndApplyLocation()
                requestFirstInstallMicrophone()
            } else {
                locationPermissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        } else {
            requestFirstInstallMicrophone()
        }
    }

    LaunchedEffect(locationResumeTick, granted) {
        if (locationResumeTick > 0 && granted) {
            val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (fineGranted || coarseGranted) loadAndApplyLocation()
            else updateWatermark { it.copy(addressText = "", coordText = "", weatherText = "", altitudeText = "") }
        }
    }

    LaunchedEffect(Unit) {
        if (!granted && !permissionRequested) {
            permissionRequested = true
            permissionsLauncher.launch(Manifest.permission.CAMERA)
        } else if (granted) {
            val latest = withContext(Dispatchers.IO) { loadLatestMedia(context) }
            latestMediaUri = latest?.first
            latestThumbBitmap = latest?.second
        }
    }

    LaunchedEffect(granted) {
        if (granted && latestThumbBitmap == null) {
            val latest = withContext(Dispatchers.IO) { loadLatestMedia(context) }
            latestMediaUri = latest?.first
            latestThumbBitmap = latest?.second
        }
    }

    LaunchedEffect(granted, useFrontCamera, selectedMode, nightModeEnabled, photoAspectRatio, videoAspectRatio, photoResolution, if (camera2ForceCameraX || selectedMode == "PORTRAIT" || nightModeEnabled || superSteadyEnabled) fullPreviewSize else Size(0, 0), CameraPreviewGeometry.isLandscapeOrientation(deviceOrientationDegrees), isRecording, isPreparingVideo, videoResolution, videoFps, superSteadyEnabled, camera2LifecycleTick, camera2ForceCameraX) {
        // ViewPort menghitung crop rect saat binding. Refresh hanya saat sumbu orientasi
        // portrait/landscape berubah agar crop sensor mengikuti framing baru; rotasi 180°
        // tidak memerlukan rebind. Guard di bawah menunda refresh sampai recording selesai.
        // Jangan rebind atau menghentikan Recording saat proses start belum mengirim
        // VideoRecordEvent.Start maupun saat rekaman sedang berjalan. Perubahan state
        // isPreparingVideo akan memicu binding ulang setelah persiapan gagal/selesai.
        if (!granted) {
            cancelPendingCamera2Photo()
            val activeEngine = camera2Engine
            activeEngine?.close {
                if (camera2Engine === activeEngine) {
                    camera2Engine = null
                    camera2PreviewActive = false
                    camera2PreviewReady = false
                }
            }
            return@LaunchedEffect
        }
        if (isRecording || isPreparingVideo) return@LaunchedEffect
        // A physical rotation can change the binding keys while a Camera2 JPEG is in
        // flight. Camera2 updates its own transform; do not tear down its ImageReader
        // before the timestamp-matched JPEG reaches the photo pipeline.
        if (isCapturingPhoto && camera2Engine != null) return@LaunchedEffect

        val currentCameraBindKeySnapshot = listOf(
            "granted" to granted.toString(),
            "useFrontCamera" to useFrontCamera.toString(),
            "selectedMode" to selectedMode,
            "nightModeEnabled" to nightModeEnabled.toString(),
            "photoAspectRatio" to photoAspectRatio,
            "videoAspectRatio" to videoAspectRatio,
            "photoResolution" to photoResolution,
            "effectivePreviewSize" to (if (camera2ForceCameraX || selectedMode == "PORTRAIT" || nightModeEnabled || superSteadyEnabled) "${fullPreviewSize.width}x${fullPreviewSize.height}" else "0x0"),
            "landscape" to CameraPreviewGeometry.isLandscapeOrientation(deviceOrientationDegrees).toString(),
            "isRecording" to isRecording.toString(),
            "isPreparingVideo" to isPreparingVideo.toString(),
            "videoResolution" to videoResolution,
            "videoFps" to videoFps.toString(),
            "superSteadyEnabled" to superSteadyEnabled.toString(),
            "camera2LifecycleTick" to camera2LifecycleTick.toString(),
            "camera2ForceCameraX" to camera2ForceCameraX.toString()
        ).toMap()
        val previousCameraBindKeys = previousCameraBindKeySnapshot
        val changedCameraBindKeys = if (previousCameraBindKeys == null) {
            "initial"
        } else {
            currentCameraBindKeySnapshot.filter { (key, value) -> previousCameraBindKeys[key] != value }
                .entries.joinToString(",") { (key, value) -> "$key:${previousCameraBindKeys[key]}->$value" }
                .ifBlank { "none" }
        }
        previousCameraBindKeySnapshot = currentCameraBindKeySnapshot
        val bindVersion = ++cameraBindVersion
        recordPreviewLifecycleEvent("camera_bind_key_change version=$bindVersion changed=$changedCameraBindKeys")
        recordPreviewLifecycleEvent(
            "camera_bind_effect_start version=$bindVersion orientation=$deviceOrientationDegrees " +
                "landscape=${CameraPreviewGeometry.isLandscapeOrientation(deviceOrientationDegrees)} " +
                "mode=$selectedMode ratio=${if (selectedMode == "VIDEO") videoAspectRatio else photoAspectRatio} " +
                "full_size=${fullPreviewSize.width}x${fullPreviewSize.height} " +
                "jpeg_sizes=${availableJpegSizes.size} fps_ranges=${availableCameraFpsRanges.size} " +
                "video_qualities=${availableVideoResolutions.size} fps_map=${availableVideoFpsByResolution.size} " +
                "48mp=${photo48MpSize != null}"
        )
        videoCapture = null
        imageCapture = null
        activeRecording?.stop()
        activeRecording = null
        isRecording = false

        val mainExecutor = ContextCompat.getMainExecutor(context)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        if (((selectedMode == "PHOTO" && !nightModeEnabled) || (selectedMode == "VIDEO" && !superSteadyEnabled)) && !camera2ForceCameraX) {
            cameraProviderFuture.addListener(camera2ProviderListener@{
                if (bindVersion != cameraBindVersion) return@camera2ProviderListener
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    cameraProvider.unbindAll()
                    boundPreviewUseCase = null
                    cameraInstance = null
                    nightExtensionAvailable = null
                    if (selectedMode == "PHOTO") {
                        val extensionSelector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                            else CameraSelector.DEFAULT_BACK_CAMERA
                        val nightExtensionsFuture = ExtensionsManager.getInstanceAsync(context, cameraProvider)
                        nightExtensionsFuture.addListener({
                            if (bindVersion == cameraBindVersion) {
                                nightExtensionAvailable = runCatching {
                                    nightExtensionsFuture.get().isExtensionAvailable(extensionSelector, ExtensionMode.NIGHT)
                                }.getOrDefault(false)
                            }
                        }, mainExecutor)
                    }
                    val attachCamera2 = {
                        // CameraX provider callbacks may complete after ON_PAUSE. Do not
                        // create or attach a Camera2 engine while this screen is backgrounded;
                        // the ON_RESUME lifecycle tick will restart the binding when active.
                        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            recordPreviewLifecycleEvent("camera2_attach_deferred version=$bindVersion lifecycle=${lifecycleOwner.lifecycle.currentState}")
                        } else if (bindVersion == cameraBindVersion) {
                            val engine = Camera2Engine(
                                context = context,
                                textureView = camera2TextureView,
                                initialFront = useFrontCamera,
                                initialPhysicalOrientation = deviceOrientationDegrees,
                                requestedPhotoResolution = photoResolution,
                                enableStillCapture = selectedMode == "PHOTO",
                                onStateChanged = { state, message ->
                                    if (bindVersion == cameraBindVersion) {
                                        camera2PreviewReady = state == Camera2Engine.State.PREVIEW
                                        recordPreviewLifecycleEvent(
                                            "camera2_state version=$bindVersion state=$state message=${message ?: "none"} " +
                                                "textureAvailable=${camera2TextureView.isAvailable} " +
                                                "textureSize=${camera2TextureView.width}x${camera2TextureView.height}"
                                        )
                                        if (state == Camera2Engine.State.ERROR) {
                                            if (!message.isNullOrBlank()) showIslandNotice(message)
                                            if (selectedMode == "VIDEO" && (isRecording || isPreparingVideo)) {
                                                camera2VideoFinalize = null
                                                camera2VideoStopPending = false
                                                isRecording = false
                                                isRecordingPaused = false
                                                isPreparingVideo = false
                                            }
                                            // Camera2 open/session failures fall back to CameraX instead of
                                            // leaving PHOTO/VIDEO on a permanently blank preview.
                                            camera2ForceCameraX = true
                                            val failedEngine = camera2Engine
                                            failedEngine?.close {
                                                if (camera2Engine === failedEngine) {
                                                    camera2Engine = null
                                                    camera2PreviewActive = false
                                                    camera2PreviewReady = false
                                                }
                                            }
                                        }
                                    }
                                },
                                onJpegCaptured = { bytes -> pendingCamera2PhotoHandler?.invoke(bytes) },
                                onCameraInfo = { jpegSizes, min, max, exposureRange, recorderSizes, recorderFrameDurations, fpsRanges, stabilizationSupported ->
                                    if (bindVersion == cameraBindVersion) {
                                        recordPreviewLifecycleEvent("camera2_info_callback version=$bindVersion mode=$selectedMode photoResolution=$photoResolution videoResolution=$videoResolution videoRatio=$videoAspectRatio videoFps=$videoFps")
                                        camera2ExposureRange = exposureRange
                                        availableCameraFpsRanges = fpsRanges
                                        availableVideoResolutions = listOf(
                                            "UHD" to (3840 to 2160),
                                            "FHD" to (1920 to 1080),
                                            "HD" to (1280 to 720),
                                            "SD" to (640 to 480)
                                        ).mapNotNull { (quality, target) ->
                                            val targetRatio = target.first.toDouble() / target.second
                                            val targetArea = target.first.toLong() * target.second
                                            val bestSize = recorderSizes.filter { size ->
                                                size.width <= target.first && size.height <= target.second &&
                                                    kotlin.math.abs(size.width.toDouble() / size.height - targetRatio) < 0.08
                                            }.maxByOrNull { it.width.toLong() * it.height }
                                            bestSize?.takeIf {
                                                it.width.toLong() * it.height >= (targetArea * 0.85).toLong()
                                            }?.let { quality }
                                        }
                                        availableVideoAspectRatios = buildList {
                                            if (recorderSizes.any { kotlin.math.abs(it.width.toDouble() / it.height - 4.0 / 3.0) < 0.06 }) add("3:4")
                                            if (recorderSizes.any { kotlin.math.abs(it.width.toDouble() / it.height - 16.0 / 9.0) < 0.06 }) add("9:16")
                                            if (recorderSizes.any { kotlin.math.abs(it.width.toDouble() / it.height - 1.0) < 0.04 }) add("1:1")
                                        }
                                        val fpsCandidates = listOf(30, 60, 90, 120, 144, 180, 240, 300, 480)
                                        availableVideoFpsByResolution = availableVideoResolutions.associateWith { quality ->
                                            val target = when (quality) {
                                                "UHD" -> 3840 to 2160
                                                "FHD" -> 1920 to 1080
                                                "HD" -> 1280 to 720
                                                else -> 640 to 480
                                            }
                                            val targetRatio = target.first.toDouble() / target.second
                                            val bestSize = recorderSizes.filter { size ->
                                                size.width <= target.first && size.height <= target.second &&
                                                    kotlin.math.abs(size.width.toDouble() / size.height - targetRatio) < 0.08
                                            }.maxByOrNull { it.width.toLong() * it.height }
                                            val frameDurationNs = bestSize?.let { recorderFrameDurations[it] }?.takeIf { it > 0L }
                                            // Some Camera2 HALs report an unknown (zero) minimum
                                            // duration for MediaRecorder streams. In that case allow
                                            // only the conservative 30 FPS baseline when the AE range
                                            // confirms it; never advertise a guessed high-frame-rate mode.
                                            val frameLimit = frameDurationNs?.takeIf { it > 0L }
                                                ?.let { (1_000_000_000L / it).toInt() } ?: 30
                                            fpsCandidates.filter { fps ->
                                                fps <= frameLimit && fpsRanges.any { fps in it.lower..it.upper }
                                            }
                                        }
                                        val camera2FpsOptions = availableVideoFpsByResolution.values.flatten().distinct().sorted()
                                        availableVideoFpsChoices = camera2FpsOptions.ifEmpty {
                                            if (fpsRanges.any { 30 in it.lower..it.upper }) listOf(30) else emptyList()
                                        }
                                        if (availableVideoResolutions.isNotEmpty() && videoResolution !in availableVideoResolutions) {
                                            videoResolution = availableVideoResolutions.firstOrNull { it == "FHD" } ?: availableVideoResolutions.first()
                                            cameraPreferences.edit().putString("video_resolution", videoResolution).apply()
                                        }
                                        if (availableVideoAspectRatios.isNotEmpty() && videoAspectRatio !in availableVideoAspectRatios) {
                                            videoAspectRatio = availableVideoAspectRatios.first()
                                            cameraPreferences.edit().putString("video_aspect_ratio", videoAspectRatio).apply()
                                        }
                                        val supportedFps = availableVideoFpsByResolution[videoResolution].orEmpty()
                                        if (supportedFps.isNotEmpty() && videoFps !in supportedFps) {
                                            videoFps = if (30 in supportedFps) 30 else supportedFps.maxOrNull() ?: 30
                                            cameraPreferences.edit().putInt("video_fps", videoFps).apply()
                                        }
                                        videoStabilizationSupported = stabilizationSupported
                                        if (superSteadyEnabled && !stabilizationSupported) {
                                            superSteadyEnabled = false
                                            cameraPreferences.edit().putBoolean("video_super_steady", false).apply()
                                            showIslandNotice("Stabilisasi video tidak didukung kamera ini")
                                        }
                                        if (selectedMode == "PHOTO") {
                                            availableJpegSizes = jpegSizes.distinct().sortedBy { it.width.toLong() * it.height }
                                            val photoOptions = jpegSizes.distinct().map { size ->
                                                val mp = (size.width.toLong() * size.height.toLong() / 1_000_000.0).roundToInt()
                                                val longSide = maxOf(size.width, size.height).toDouble()
                                                val shortSide = minOf(size.width, size.height).toDouble()
                                                val ratio = when {
                                                    kotlin.math.abs(longSide / shortSide - 4.0 / 3.0) < 0.035 -> "4:3"
                                                    kotlin.math.abs(longSide / shortSide - 16.0 / 9.0) < 0.035 -> "16:9"
                                                    kotlin.math.abs(longSide / shortSide - 2.0) < 0.035 -> "2:1"
                                                    kotlin.math.abs(longSide / shortSide - 1.0) < 0.035 -> "1:1"
                                                    else -> String.format(Locale.US, "%.2f:1", longSide / shortSide)
                                                }
                                                "$mp" + "MP ($ratio) · ${size.width}×${size.height}"
                                            }.sortedByDescending { it.substringBefore("MP").toIntOrNull() ?: 0 }.take(4)
                                            availablePhotoResolutions = photoOptions
                                            if (photoOptions.isNotEmpty() && photoResolution !in photoOptions) {
                                                photoResolution = photoOptions.firstOrNull { it.startsWith("8MP (4:3)") } ?: photoOptions.first()
                                                cameraPreferences.edit().putString("photo_resolution", photoResolution).apply()
                                            }
                                            photo48MpSize = jpegSizes.filter {
                                                it.width.toLong() * it.height.toLong() >= 40_000_000L
                                            }.maxByOrNull { it.width.toLong() * it.height.toLong() }
                                        }
                                        minZoom = min
                                        maxZoom = max
                                        cameraMinZoomStateHolder.floatValue = min
                                        cameraMaxZoomStateHolder.floatValue = max
                                        zoomRatio = zoomRatio.coerceIn(min, max)
                                    }
                                }
                            )
                            camera2Engine = engine
                            camera2PreviewActive = true
                            camera2PreviewReady = false
                            // attach() creates the Camera2 worker. Queue all controls only
                            // after it so the initial flash, zoom and video options are not lost.
                            engine.attach()
                            engine.setPhysicalOrientation(deviceOrientationDegrees)
                            engine.setFlashMode(flashMode)
                            engine.setZoomRatio(zoomRatio)
                            if (selectedMode == "VIDEO") {
                                engine.setVideoOptions(videoFps, superSteadyEnabled)
                            }
                            recordPreviewLifecycleEvent("camera2_${selectedMode.lowercase()}_backend_attached version=$bindVersion")
                        }
                    }
                    val previousEngine = camera2Engine
                    if (previousEngine != null) {
                        cancelPendingCamera2Photo()
                        previousEngine.close {
                            if (camera2Engine === previousEngine) camera2Engine = null
                            attachCamera2()
                        }
                    } else attachCamera2()
                } catch (exception: Exception) {
                    camera2ForceCameraX = true
                    val failedEngine = camera2Engine
                    failedEngine?.close {
                        if (camera2Engine === failedEngine) camera2Engine = null
                        camera2PreviewActive = false
                        camera2PreviewReady = false
                    } ?: run {
                        camera2PreviewActive = false
                        camera2PreviewReady = false
                    }
                    showIslandNotice("Camera2 gagal diaktifkan: ${exception.localizedMessage}")
                }
            }, mainExecutor)
            return@LaunchedEffect
        }

        val bindCameraXProvider = {
            cameraProviderFuture.addListener(providerListener@{
            if (bindVersion != cameraBindVersion) {
                recordPreviewLifecycleEvent("camera_bind_stale_listener version=$bindVersion current=$cameraBindVersion")
                return@providerListener
            }
            recordPreviewLifecycleEvent("camera_provider_ready version=$bindVersion")

            try {
                val cameraProvider = cameraProviderFuture.get()
                val logicalBackSelector = if (!useFrontCamera) cameraProvider.availableCameraInfos.firstNotNullOfOrNull { info ->
                    runCatching {
                        val camera2 = Camera2CameraInfo.from(info)
                        val facing = camera2.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)
                        val capabilities = camera2.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                        if (facing == CameraCharacteristics.LENS_FACING_BACK &&
                            capabilities?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA) == true
                        ) CameraSelector.Builder()
                            .addCameraFilter { cameraInfos ->
                                cameraInfos.filter { candidate ->
                                    runCatching { Camera2CameraInfo.from(candidate).cameraId == camera2.cameraId }.getOrDefault(false)
                                }
                            }.build() else null
                    }.getOrNull()
                } else null
                val baseSelector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                    else logicalBackSelector ?: CameraSelector.DEFAULT_BACK_CAMERA

                @Suppress("DEPRECATION")
                fun bindCamera(selector: CameraSelector): Boolean {
                    try {
                        // Video selalu 16:9; foto mengikuti rasio yang dipilih pengguna.
                        val ratioKey = if (selectedMode == "VIDEO") videoAspectRatio else photoAspectRatio
                        // Rasio stream kamera dipilih terpisah dari rasio bingkai UI.
                        // 1:1 dan FULL memakai stream native 4:3 lalu ViewPort menyamakan framing.
                        val cameraStreamAspectRatio = when (ratioKey) {
                            "9:16" -> AspectRatio.RATIO_16_9
                            else -> AspectRatio.RATIO_4_3
                        }
                        val streamAspectRatioValue =
                            if (cameraStreamAspectRatio == AspectRatio.RATIO_16_9) 16f / 9f else 4f / 3f
                        val previewTargetResolution = CameraPreviewGeometry.fitSurfaceSize(
                            fullPreviewSize.width,
                            fullPreviewSize.height,
                            streamAspectRatioValue
                        )
                        val previewAspectRatioStrategy =
                            if (cameraStreamAspectRatio == AspectRatio.RATIO_16_9) {
                                AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                            } else {
                                AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                            }
                        val previewResolutionSelector = ResolutionSelector.Builder()
                            .setAspectRatioStrategy(previewAspectRatioStrategy)
                            .apply {
                                previewTargetResolution?.let { targetSize ->
                                    setResolutionStrategy(
                                        ResolutionStrategy(
                                            Size(targetSize.widthPx, targetSize.heightPx),
                                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                        )
                                    )
                                }
                            }
                            .build()
                        val targetRotation = targetRotationForDevice()
                        // ViewPort memakai rasio sesuai orientasi tampilan. Pada portrait,
                        // 16:9 menjadi 9:16 agar crop tidak memaksa preview terlihat zoom.
                        // FIX P0: 4:3 was always landscape Rational(4,3) even in portrait, so
                        // preview/capture crop mismatched. All ratios are now orientation-aware.
                        val isPortrait = targetRotation == Surface.ROTATION_0 || targetRotation == Surface.ROTATION_180
                        // FULL mengikuti rasio area preview yang benar-benar terukur.
                        // ViewPort yang sama diterapkan ke Preview dan ImageCapture agar framing hasil foto cocok.
                        val cropRatio: Rational? = when (ratioKey) {
                            "9:16" -> if (isPortrait) Rational(9, 16) else Rational(16, 9)
                            "1:1" -> Rational(1, 1)
                            "FULL" -> if (fullPreviewSize.width > 0 && fullPreviewSize.height > 0) {
                                if (isPortrait) Rational(fullPreviewSize.width, fullPreviewSize.height)
                                else Rational(fullPreviewSize.height, fullPreviewSize.width)
                            } else null
                            else -> if (isPortrait) Rational(3, 4) else Rational(4, 3) // 3:4
                        }

                        // Preview dan hasil capture memakai viewport crop yang sama.
                        // FULL mengikuti rasio area preview yang terukur; stream native tetap dipilih
                        // terpisah, lalu ViewPort menerapkan framing yang sama pada preview dan foto.
                        val viewPort = cropRatio?.let {
                            ViewPort.Builder(it, targetRotation).setScaleType(ViewPort.FILL_CENTER).build()
                        }

                        fun createPreviewUseCase(): Preview {
                            val builder = Preview.Builder()
                                .setResolutionSelector(previewResolutionSelector)
                                .setTargetRotation(targetRotation)
                            if (selectedMode == "VIDEO") runCatching {
                                fpsRangeForTarget(availableCameraFpsRanges, videoFps)?.let { range ->
                                    Camera2Interop.Extender(builder).setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, range)
                                }
                                Camera2Interop.Extender(builder).setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                                    if (superSteadyEnabled) CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON else CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
                            }
                            return builder.build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                                boundPreviewUseCase = it
                            }
                        }

                        fun createUseCaseGroup(previewUseCase: Preview, captureUseCase: UseCase): UseCaseGroup {
                            return UseCaseGroup.Builder()
                                .addUseCase(previewUseCase)
                                .addUseCase(captureUseCase)
                                .apply { viewPort?.let { setViewPort(it) } }
                                .build()
                        }

                        // Coba resolusi pilihan pengguna terlebih dahulu. Jika HAL perangkat menolak
                        // ukuran tersebut saat binding, CameraX diulang dengan resolusi kompatibel.
                        // FIX P0: "4K" (3840x2160, 16:9) was forced even when user picked 4:3/1:1,
                        // so CameraX silently stretched/cropped. Size now follows the chosen ratio.
                        // FIX V3: ukuran mengikuti rasio + orientasi portrait (width < height untuk 9:16/3:4).
                        // Sebelumnya 9:16 pakai Size landscape 4032x2268 -> hasil keputar/stretch.
                        val native48MpSize = photo48MpSize
                        // Resolusi tersimpan memuat dimensi sensor agar ukuran dengan MP
                        // sama tidak tertukar. Format lama "12MP" tetap dimigrasikan di bawah.
                        val selectedDimensions = photoResolution.substringAfter("·", "")
                            .trim()
                            .replace("×", "x")
                            .takeIf { it.contains("x") }
                        val selectedWidth = selectedDimensions?.substringBefore("x")?.trim()?.toIntOrNull()
                        val selectedHeight = selectedDimensions?.substringAfter("x")?.trim()?.toIntOrNull()
                        val selectedJpegSize = if (selectedWidth != null && selectedHeight != null) {
                            availableJpegSizes.firstOrNull { size ->
                                (size.width == selectedWidth && size.height == selectedHeight) ||
                                    (size.width == selectedHeight && size.height == selectedWidth)
                            }
                        } else {
                            val requestedMp = photoResolution.substringBefore("MP").toDoubleOrNull() ?: 12.0
                            availableJpegSizes.minByOrNull { size: android.util.Size ->
                                val mp = size.width.toDouble() * size.height.toDouble() / 1_000_000.0
                                val aspect = size.width.toDouble() / size.height.toDouble()
                                val orientationPenalty: Double = when (photoAspectRatio) {
                                    "9:16", "3:4" -> if (size.width > size.height) 0.35 else 0.0
                                    "1:1" -> kotlin.math.abs(aspect - 1.0)
                                    else -> 0.0
                                }
                                kotlin.math.abs(mp - requestedMp) + orientationPenalty * 8.0
                            }
                        }
                        val targetPhotoSize = selectedJpegSize?.let { size ->
                            when (photoAspectRatio) {
                                "9:16", "3:4" -> Size(minOf(size.width, size.height), maxOf(size.width, size.height))
                                else -> Size(size.width, size.height)
                            }
                        } ?: if (photoResolution.startsWith("48") && native48MpSize != null) {
                            if (photoAspectRatio == "FULL") native48MpSize
                            else Size(minOf(native48MpSize.width, native48MpSize.height), maxOf(native48MpSize.width, native48MpSize.height))
                        } else when (photoAspectRatio) {
                            "9:16" -> if (photoResolution.startsWith("12")) Size(2268, 4032) else Size(2160, 3840)
                            "1:1" -> if (photoResolution.startsWith("12")) Size(3024, 3024) else Size(2160, 2160)
                            "FULL" -> if (photoResolution.startsWith("12")) Size(4032, 3024) else Size(4000, 3000)
                            else -> if (photoResolution.startsWith("12")) Size(3024, 4032) else Size(2448, 3264)
                        }
                        val preferredImageCapture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .setTargetRotation(targetRotation)
                            .apply {
                                // Jangan memaksa ukuran statis jika HAL tidak melaporkan daftar JPEG.
                                if (selectedJpegSize != null || (photoResolution.startsWith("48") && native48MpSize != null)) {
                                    setTargetResolution(targetPhotoSize)
                                }
                            }
                            .setFlashMode(
                                when (flashMode) {
                                    "ON" -> ImageCapture.FLASH_MODE_ON
                                    "OFF" -> ImageCapture.FLASH_MODE_OFF
                                    else -> ImageCapture.FLASH_MODE_AUTO
                                }
                            )
                            .build()
                            .apply {
                                if (viewPort == null && cropRatio != null) setCropAspectRatio(cropRatio)
                            }

                        val requestedQuality = when (videoResolution) {
                            "UHD" -> Quality.UHD
                            "HD" -> Quality.HD
                            "SD" -> Quality.SD
                            else -> Quality.FHD
                        }
                        val recorder = Recorder.Builder()
                            .setQualitySelector(QualitySelector.from(requestedQuality, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)))
                            .build()
                        val videoBuilder = VideoCapture.Builder(recorder)
                        runCatching {
                            fpsRangeForTarget(availableCameraFpsRanges, videoFps)?.let { range ->
                                Camera2Interop.Extender(videoBuilder).setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, range)
                            }
                            Camera2Interop.Extender(videoBuilder).setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                                if (superSteadyEnabled) CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON else CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF)
                        }
                        val builtVideoCapture = videoBuilder.build().also {
                            it.targetRotation = targetRotation
                        }

                        recordPreviewLifecycleEvent("camera_unbind_all version=$bindVersion")
                        cameraProvider.unbindAll()
                        boundPreviewUseCase = null
                        val binding = if (selectedMode == "VIDEO") {
                            val videoGroup = createUseCaseGroup(createPreviewUseCase(), builtVideoCapture)
                            Pair(
                                cameraProvider.bindToLifecycle(lifecycleOwner, selector, videoGroup),
                                null
                            )
                        } else {
                            try {
                                val photoGroup = createUseCaseGroup(createPreviewUseCase(), preferredImageCapture)
                                Pair(
                                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, photoGroup),
                                    preferredImageCapture
                                )
                            } catch (_: Exception) {
                                cameraProvider.unbindAll()
                                val fallbackImageCapture = ImageCapture.Builder()
                                    .setTargetRotation(targetRotation)
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                    .setTargetAspectRatio(cameraStreamAspectRatio)
                                    .setFlashMode(
                                        when (flashMode) {
                                            "ON" -> ImageCapture.FLASH_MODE_ON
                                            "OFF" -> ImageCapture.FLASH_MODE_OFF
                                            else -> ImageCapture.FLASH_MODE_AUTO
                                        }
                                    )
                                    .build()
                                    .apply {
                                        if (viewPort == null && cropRatio != null) setCropAspectRatio(cropRatio)
                                    }
                                val fallbackGroup = createUseCaseGroup(createPreviewUseCase(), fallbackImageCapture)
                                Pair(
                                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, fallbackGroup),
                                    fallbackImageCapture
                                )
                            }
                        }
                        val boundCamera = binding.first
                        recordPreviewLifecycleEvent(
                            "camera_bind_success version=$bindVersion mode=$selectedMode " +
                                "camera=${runCatching { Camera2CameraInfo.from(boundCamera.cameraInfo).cameraId }.getOrDefault("unknown")}"
                        )
                        cameraInstance = boundCamera
                        val stabilizationSupported = runCatching {
                            val modes = Camera2CameraInfo.from(boundCamera.cameraInfo)
                                .getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
                            modes?.contains(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON) == true
                        }.getOrDefault(false)
                        videoStabilizationSupported = stabilizationSupported
                        if (superSteadyEnabled && !stabilizationSupported) {
                            superSteadyEnabled = false
                            cameraPreferences.edit().putBoolean("video_super_steady", false).apply()
                            showIslandNotice("Stabilisasi video tidak didukung kamera ini")
                        }
                        camera2DiagnosticState.value = runCatching {
                            val activeInfo = Camera2CameraInfo.from(boundCamera.cameraInfo)
                            val activeId = activeInfo.cameraId
                            val activeFacing = when (activeInfo.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)) {
                                CameraCharacteristics.LENS_FACING_BACK -> "belakang"
                                CameraCharacteristics.LENS_FACING_FRONT -> "depan"
                                else -> "tidak diketahui"
                            }
                            val slots = cameraProvider.availableCameraInfos.mapNotNull { info ->
                                runCatching {
                                    val camera2 = Camera2CameraInfo.from(info)
                                    val id = camera2.cameraId
                                    val facing = when (camera2.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)) {
                                        CameraCharacteristics.LENS_FACING_BACK -> "belakang"
                                        CameraCharacteristics.LENS_FACING_FRONT -> "depan"
                                        else -> "lain"
                                    }
                                    val focal = camera2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                                        ?.joinToString("/") { "%.1f".format(Locale.US, it) }?.let { " • ${it}mm" }.orEmpty()
                                    "ID $id $facing$focal"
                                }.getOrNull()
                            }.distinct()
                            "Aktif: ID $activeId ($activeFacing) • Terdeteksi: ${slots.joinToString(", ").ifBlank { "tidak tersedia" }}"
                        }.getOrElse { "ID kamera aktif gagal dibaca: ${it.javaClass.simpleName}" }
                        val activeCamera2 = Camera2CameraInfo.from(boundCamera.cameraInfo)
                        val streamMap = runCatching {
                            activeCamera2.getCameraCharacteristic(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                        }.getOrNull()
                        val jpegSizes = runCatching { streamMap?.getOutputSizes(ImageFormat.JPEG)?.toList().orEmpty() }
                            .getOrDefault(emptyList())
                        availableJpegSizes = jpegSizes.distinct().sortedBy { it.width.toLong() * it.height }
                        // MP bulat + rasio + dimensi asli; rasio membedakan MP yang sama.
                        val photoOptions = jpegSizes.distinct().map { size ->
                            val mp = (size.width.toLong() * size.height.toLong() / 1_000_000.0).roundToInt()
                            val longSide = maxOf(size.width, size.height).toDouble()
                            val shortSide = minOf(size.width, size.height).toDouble()
                            val ratio = when {
                                kotlin.math.abs(longSide / shortSide - 4.0 / 3.0) < 0.035 -> "4:3"
                                kotlin.math.abs(longSide / shortSide - 16.0 / 9.0) < 0.035 -> "16:9"
                                kotlin.math.abs(longSide / shortSide - 2.0) < 0.035 -> "2:1"
                                kotlin.math.abs(longSide / shortSide - 1.0) < 0.035 -> "1:1"
                                else -> String.format(Locale.US, "%.2f:1", longSide / shortSide)
                            }
                            "$mp" + "MP ($ratio) · ${size.width}×${size.height}"
                        }.sortedByDescending { it.substringBefore("MP").toIntOrNull() ?: 0 }
                            .take(4) // Empat resolusi JPEG terbesar perangkat.
                        availablePhotoResolutions = photoOptions
                        if (photoOptions.isNotEmpty() && photoResolution !in photoOptions) {
                            photoResolution = photoOptions.firstOrNull { it.startsWith("8MP (4:3)") } ?: photoOptions.first()
                            cameraPreferences.edit().putString("photo_resolution", photoResolution).apply()
                        }
                        photo48MpSize = jpegSizes
                            .filter { it.width.toLong() * it.height.toLong() >= 40_000_000L }
                            .maxByOrNull { it.width.toLong() * it.height.toLong() }

                        val supportedQualities = runCatching {
                            Recorder.getVideoCapabilities(boundCamera.cameraInfo).getSupportedQualities(DynamicRange.SDR)
                        }.getOrDefault(emptyList())
                        val qualityOptions = supportedQualities.mapNotNull { quality ->
                            when (quality) {
                                Quality.UHD -> "UHD"
                                Quality.FHD -> "FHD"
                                Quality.HD -> "HD"
                                Quality.SD -> "SD"
                                else -> null
                            }
                        }.distinct()
                        availableVideoResolutions = qualityOptions
                        if (qualityOptions.isNotEmpty() && videoResolution !in qualityOptions) {
                            videoResolution = qualityOptions.firstOrNull { it == "FHD" } ?: qualityOptions.first()
                            cameraPreferences.edit().putString("video_resolution", videoResolution).apply()
                        }
                        availableCameraFpsRanges = runCatching {
                            activeCamera2.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)?.toList().orEmpty()
                        }.getOrDefault(emptyList())
                        val mediaRecorderSizes = runCatching { streamMap?.getOutputSizes(MediaRecorder::class.java)?.toList().orEmpty() }
                            .getOrDefault(emptyList())
                        val videoRatios = buildList {
                            if (mediaRecorderSizes.any { size -> kotlin.math.abs(size.width.toFloat() / size.height.toFloat() - 4f / 3f) < 0.06f }) add("3:4")
                            if (mediaRecorderSizes.any { size -> kotlin.math.abs(size.width.toFloat() / size.height.toFloat() - 16f / 9f) < 0.06f }) add("9:16")
                            if (mediaRecorderSizes.any { size -> kotlin.math.abs(size.width.toFloat() / size.height.toFloat() - 1f) < 0.04f }) add("1:1")
                        }
                        availableVideoAspectRatios = videoRatios
                        if (videoRatios.isNotEmpty() && videoAspectRatio !in videoRatios) {
                            videoAspectRatio = videoRatios.first()
                            cameraPreferences.edit().putString("video_aspect_ratio", videoAspectRatio).apply()
                        }
                        val fpsMap = qualityOptions.associateWith { quality ->
                            val target = when (quality) {
                                "UHD" -> 3840 to 2160
                                    "FHD" -> 1920 to 1080
                                "HD" -> 1280 to 720
                                else -> 640 to 480
                            }
                            val matchingSizes = mediaRecorderSizes.filter { size ->
                                val ratio = size.width.toFloat() / size.height.toFloat()
                                kotlin.math.abs(ratio - target.first.toFloat() / target.second) < 0.08f &&
                                    size.width <= target.first && size.height <= target.second
                            }
                            // Gunakan ukuran MediaRecorder terbesar yang masih berada dalam
                            // kelas kualitas ini, lalu baca batas frame dari ukuran tersebut.
                            // Jika HAL tidak memberi durasi frame, jangan menebak FPS.
                            val bestRecorderSize = matchingSizes.maxByOrNull {
                                it.width.toLong() * it.height.toLong()
                            }
                            val frameDurationNs = bestRecorderSize?.let { size ->
                                runCatching {
                                    streamMap?.getOutputMinFrameDuration(MediaRecorder::class.java, size)
                                }.getOrNull()?.takeIf { it > 0L }
                            }
                            val frameLimit = frameDurationNs?.let { (1_000_000_000L / it).toInt() }
                            // Kandidat FPS tinggi hanya lolos jika durasi output dan rentang AE kamera mendukungnya.
                            val fpsCandidates = listOf(30, 60, 90, 120, 144, 180, 240, 300, 480)
                            if (frameLimit == null) emptyList() else fpsCandidates.filter { fps ->
                                fps <= frameLimit &&
                                    availableCameraFpsRanges.any { fps in it.lower..it.upper }
                            }
                        }
                        availableVideoFpsByResolution = fpsMap
                        val cameraXFpsOptions = fpsMap.values.flatten().distinct().sorted()
                        availableVideoFpsChoices = cameraXFpsOptions.ifEmpty {
                            if (availableCameraFpsRanges.any { 30 in it.lower..it.upper }) listOf(30) else emptyList()
                        }
                        val validFps = fpsMap[videoResolution].orEmpty()
                        if (validFps.isNotEmpty() && videoFps !in validFps) {
                            videoFps = if (30 in validFps) 30 else validFps.maxOrNull() ?: 30
                            cameraPreferences.edit().putInt("video_fps", videoFps).apply()
                        }
                        imageCapture = binding.second
                        videoCapture = if (selectedMode == "VIDEO") builtVideoCapture else null

                        val zoomState = boundCamera.cameraInfo.zoomState.value
                        val camera2ZoomRange = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            runCatching { activeCamera2.getCameraCharacteristic(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE) }.getOrNull()
                        } else null
                        // CameraControl.setZoomRatio hanya menjamin rentang yang diumumkan CameraX.
                        // Jangan memperluas rentang dari Camera2: angka itu belum tentu dapat
                        // dikendalikan oleh CameraX pada logical camera yang sedang terikat.
                        val newMin = (zoomState?.minZoomRatio ?: 1.0f).coerceAtLeast(0.1f)
                        val newMax = (zoomState?.maxZoomRatio ?: newMin).coerceAtLeast(newMin)
                        minZoom = newMin
                        maxZoom = newMax
                        cameraMinZoomStateHolder.floatValue = newMin
                        cameraMaxZoomStateHolder.floatValue = newMax
                        zoomRatio = zoomRatio.coerceIn(newMin, newMax)
                        try {
                            boundCamera.cameraControl.setZoomRatio(zoomRatio)
                        } catch (_: Exception) {
                        }

                        val hasFlash = try {
                            boundCamera.cameraInfo.hasFlashUnit()
                        } catch (_: Exception) {
                            false
                        }
                        try {
                            boundCamera.cameraControl.enableTorch(
                                hasFlash && selectedMode == "VIDEO" && flashMode == "ON" &&
                                    !useFrontCamera && !nightModeEnabled
                            )
                        } catch (_: Exception) {
                        }
                        return true
                    } catch (exception: Exception) {
                        cameraInstance = null
                        videoStabilizationSupported = false
                        camera2DiagnosticState.value = "Kamera gagal di-bind"
                        showIslandNotice("Kamera gagal diaktifkan: ${exception.localizedMessage}")
                        return false
                    }
                }

                // Pada beberapa perangkat, selector logical multi-camera dapat
                // terdeteksi tetapi gagal saat use case di-bind. Coba kamera belakang
                // default sebagai fallback agar izin kamera yang sudah diberikan tidak
                // berakhir pada preview kosong.
                fun bindBaseCameraWithFallback(): Boolean {
                    if (bindCamera(baseSelector)) return true
                    if (!useFrontCamera && logicalBackSelector != null) {
                        showIslandNotice("Menggunakan kamera belakang kompatibel")
                        return bindCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                    }
                    return false
                }

                if (selectedMode == "PORTRAIT") {
                    // Bokeh hanya dipakai bila CameraX Extensions menyatakan dukungan
                    // untuk kamera aktif. Jika tidak tersedia/gagal bind, gunakan kamera biasa.
                    nightModeEnabled = false
                    nightExtensionAvailable = false
                    portraitBokehAvailable = null
                    portraitBokehActive = false
                    val extensionsFuture = ExtensionsManager.getInstanceAsync(context, cameraProvider)
                    extensionsFuture.addListener(portraitExtensionsListener@{
                        if (bindVersion != cameraBindVersion) return@portraitExtensionsListener
                        try {
                            val extensionsManager = extensionsFuture.get()
                            val available = extensionsManager.isExtensionAvailable(baseSelector, ExtensionMode.BOKEH)
                            portraitBokehAvailable = available
                            if (available) {
                                val bokehSelector = extensionsManager.getExtensionEnabledCameraSelector(baseSelector, ExtensionMode.BOKEH)
                                portraitBokehActive = bindCamera(bokehSelector)
                            }
                            if (!portraitBokehActive) {
                                bindBaseCameraWithFallback()
                                showIslandNotice("Bokeh tidak didukung kamera ini. Portrait memakai kamera standar.")
                            }
                        } catch (_: Exception) {
                            portraitBokehAvailable = false
                            portraitBokehActive = false
                            bindBaseCameraWithFallback()
                            showIslandNotice("Efek bokeh tidak tersedia. Portrait memakai kamera standar.")
                        }
                    }, mainExecutor)
                } else if (selectedMode == "PHOTO" && !useFrontCamera) {
                    portraitBokehAvailable = null
                    portraitBokehActive = false
                    nightExtensionAvailable = null
                    val extensionsFuture = ExtensionsManager.getInstanceAsync(context, cameraProvider)
                    extensionsFuture.addListener(extensionsListener@{
                        if (bindVersion != cameraBindVersion) return@extensionsListener
                        try {
                            val extensionsManager = extensionsFuture.get()
                            val available = extensionsManager.isExtensionAvailable(baseSelector, ExtensionMode.NIGHT)
                            nightExtensionAvailable = available
                            if (nightModeEnabled && available) {
                                val nightSelector = extensionsManager.getExtensionEnabledCameraSelector(
                                    baseSelector,
                                    ExtensionMode.NIGHT
                                )
                                if (!bindCamera(nightSelector)) {
                                    // Extension dapat terdeteksi tersedia tetapi gagal
                                    // di-bind pada kombinasi use case perangkat tertentu.
                                    nightModeEnabled = false
                                    showIslandNotice("Mode malam gagal diaktifkan. Kamera standar digunakan.")
                                    bindBaseCameraWithFallback()
                                }
                            } else {
                                if (nightModeEnabled && !available) {
                                    nightModeEnabled = false
                                    showIslandNotice("Mode malam tidak didukung kamera ini")
                                }
                                bindBaseCameraWithFallback()
                            }
                        } catch (exception: Exception) {
                            nightExtensionAvailable = false
                            if (nightModeEnabled) {
                                nightModeEnabled = false
                                showIslandNotice("Mode malam tidak tersedia: ${exception.localizedMessage}")
                            }
                            bindBaseCameraWithFallback()
                        }
                    }, mainExecutor)
                } else {
                    nightExtensionAvailable = false
                    portraitBokehAvailable = null
                    portraitBokehActive = false
                    bindBaseCameraWithFallback()
                }
            } catch (exception: Exception) {
                cameraInstance = null
                showIslandNotice("Kamera gagal diinisialisasi: ${exception.localizedMessage}")
            }
        }, mainExecutor)
        }
        val previousEngine = camera2Engine
        if (previousEngine != null) {
            cancelPendingCamera2Photo()
            previousEngine.close {
                if (bindVersion == cameraBindVersion) {
                    if (camera2Engine === previousEngine) camera2Engine = null
                    camera2PreviewActive = false
                    camera2PreviewReady = false
                    bindCameraXProvider()
                }
            }
        } else bindCameraXProvider()
    }

    // FIX V3: pinch di preview sekarang update zoomRatio state (dulu badge/dial ketinggalan).
    LaunchedEffect(zoomRatioStateHolder.floatValue) {
        val v = zoomRatioStateHolder.floatValue
        if (v != zoomRatio && v in minZoom..maxZoom) zoomRatio = v
    }
    LaunchedEffect(zoomRatio, cameraInstance, camera2Engine) {
        cameraInstance?.let { cam ->
            try {
                cam.cameraControl.setZoomRatio(zoomRatio)
            } catch (_: Exception) {
            }
        }
        camera2Engine?.setZoomRatio(zoomRatio)
    }

    LaunchedEffect(flashMode, imageCapture, cameraInstance, camera2Engine, useFrontCamera, nightModeEnabled, selectedMode) {
        camera2Engine?.setFlashMode(flashMode)
        val captureFlashMode = when (flashMode) {
            "ON" -> ImageCapture.FLASH_MODE_ON
            "OFF" -> ImageCapture.FLASH_MODE_OFF
            else -> ImageCapture.FLASH_MODE_AUTO
        }
        try {
            imageCapture?.flashMode = captureFlashMode
        } catch (_: Exception) {
        }

        cameraInstance?.let { cam ->
            val hasFlash = try {
                cam.cameraInfo.hasFlashUnit()
            } catch (_: Exception) {
                false
            }
            val torchEnabled = hasFlash && selectedMode == "VIDEO" && flashMode == "ON" &&
                !useFrontCamera && !nightModeEnabled
            try {
                cam.cameraControl.enableTorch(torchEnabled)
            } catch (_: Exception) {
            }
        }
    }

    val animatedFlashAlpha by animateFloatAsState(
        targetValue = shutterFlashAlpha,
        label = "shutter_flash_alpha"
    )

    LaunchedEffect(shutterFlashAlpha) {
        if (shutterFlashAlpha > 0f) {
            delay(90L)
            shutterFlashAlpha = 0f
        }
    }

    fun takePhoto() {
        if (isCapturingPhoto) return
        val camera2CaptureEngine = camera2Engine
        val capture = imageCapture
        if (camera2CaptureEngine == null && capture == null) {
            showIslandNotice("Kamera belum siap — coba lagi")
            return
        }
        capture?.targetRotation = targetRotationForDevice()
        if (camera2CaptureEngine != null && !camera2PreviewReady) {
            showIslandNotice("Preview kamera masih disiapkan — coba lagi")
            return
        }
        isCapturingPhoto = true

        coroutineScope.launch {
            try {
                // Lokasi memakai data terakhir yang tersimpan; shutter tidak menunggu GPS/geocoder/weather.
                // Jika belum tersedia, foto tetap diproses dan baris lokasi kosong otomatis dilewati.
                val configSnapshot = wmConfig
                val mirrorSnapshot = useFrontCamera && mirrorSelfieEnabled

                val now = Date()
                val name = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(now)
                if (shutterSoundEnabled) {
                    try {
                        mediaActionSound.play(MediaActionSound.SHUTTER_CLICK)
                    } catch (_: Exception) {
                    }
                }
                shutterFlashAlpha = 0.55f

                if (camera2CaptureEngine != null) {
                    val tempFile = File.createTempFile("emark_camera2_$name", ".jpg", context.cacheDir)
                    val logoSnapshot = processedLogoBitmap
                    val filterSnapshot = cameraFilter
                    val codeSnapshot = generatePhotoCode()
                    previewPhotoCode = codeSnapshot
                    pendingCamera2PhotoCancel = {
                        pendingCamera2PhotoHandler = null
                        tempFile.delete()
                        isCapturingPhoto = false
                    }
                    pendingCamera2PhotoHandler = { jpegBytes ->
                        pendingCamera2PhotoHandler = null
                        pendingCamera2PhotoCancel = null
                        coroutineScope.launch {
                            try {
                                val savedUri = withContext(Dispatchers.IO) {
                                    tempFile.writeBytes(jpegBytes)
                                    try {
                                        if (configSnapshot.enabled) savePhotoWithWatermarkTemplate(
                                            context, tempFile, "eMARK_$name.jpg", configSnapshot,
                                            logoSnapshot, now, codeSnapshot, filterSnapshot, mirrorSnapshot
                                        ) else savePhotoWithFilter(
                                            context, tempFile, "eMARK_$name.jpg", filterSnapshot,
                                            mirrorHorizontally = mirrorSnapshot
                                        )
                                    } finally { tempFile.delete() }
                                }
                                if (savedUri != null) {
                                    latestMediaUri = savedUri
                                    latestThumbBitmap = withContext(Dispatchers.IO) { loadLatestMedia(context)?.second }
                                    showIslandNotice(if (configSnapshot.enabled) "Foto dengan watermark tersimpan" else "Foto tersimpan")
                                } else showIslandNotice("Gagal menyimpan foto")
                            } catch (exception: Exception) {
                                tempFile.delete()
                                showIslandNotice("Gagal memproses foto: ${exception.localizedMessage ?: "unknown error"}")
                            } finally { isCapturingPhoto = false }
                        }
                    }
                    camera2CaptureEngine.captureStill { message ->
                        pendingCamera2PhotoHandler = null
                        pendingCamera2PhotoCancel = null
                        tempFile.delete()
                        isCapturingPhoto = false
                        showIslandNotice(message)
                    }
                    return@launch
                }

                val cameraXCapture = capture ?: run {
                    isCapturingPhoto = false
                    showIslandNotice("Kamera foto belum siap — coba lagi")
                    return@launch
                }
                cameraXCapture.targetRotation = targetRotationForDevice()

                if (!configSnapshot.enabled && cameraFilter.isOriginal && !mirrorSnapshot) {
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, "eMARK_$name.jpg")
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/eMARK")
                        }
                    }
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(
                        context.contentResolver,
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        contentValues
                    ).build()
                    cameraXCapture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                isCapturingPhoto = false
                                latestMediaUri = outputFileResults.savedUri
                                coroutineScope.launch {
                                    latestThumbBitmap = withContext(Dispatchers.IO) { loadLatestMedia(context)?.second }
                                }
                                showIslandNotice("Foto tersimpan")
                            }
                            override fun onError(exception: ImageCaptureException) {
                                isCapturingPhoto = false
                                showIslandNotice("Gagal mengambil foto")
                            }
                        }
                    )
                    return@launch
                }

                val tempFile = File.createTempFile("emark_raw_$name", ".jpg", context.cacheDir)
                val tempOutputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                val logoSnapshot = processedLogoBitmap
                val filterSnapshot = cameraFilter
                val codeSnapshot = generatePhotoCode()
                previewPhotoCode = codeSnapshot

                cameraXCapture.takePicture(
                    tempOutputOptions,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            coroutineScope.launch {
                                try {
                                    val savedUri = withContext(Dispatchers.IO) {
                                        try {
                                            if(configSnapshot.enabled) savePhotoWithWatermarkTemplate(context=context,sourceFile=tempFile,displayName="eMARK_$name.jpg",config=configSnapshot,logoBitmap=logoSnapshot,captureDate=now,photoCode=codeSnapshot,filter=filterSnapshot,mirrorHorizontally=mirrorSnapshot)
                                            else savePhotoWithFilter(context,tempFile,"eMARK_$name.jpg",filterSnapshot,mirrorHorizontally=mirrorSnapshot)
                                        } finally { tempFile.delete() }
                                    }
                                    if (savedUri != null) {
                                        latestMediaUri = savedUri
                                        latestThumbBitmap = withContext(Dispatchers.IO) { loadLatestMedia(context)?.second }
                                        showIslandNotice(
                                            if (configSnapshot.enabled) "Foto dengan watermark tersimpan"
                                            else "Foto tersimpan"
                                        )
                                    } else {
                                        showIslandNotice("Gagal menyimpan foto watermark")
                                    }
                                } finally {
                                    isCapturingPhoto = false
                                }
                            }
                        }
                        override fun onError(exception: ImageCaptureException) {
                            tempFile.delete()
                            isCapturingPhoto = false
                            showIslandNotice("Gagal mengambil foto")
                        }
                    }
                )
            } catch (exception: Exception) {
                isCapturingPhoto = false
                showIslandNotice("Gagal menyiapkan foto: ${exception.localizedMessage ?: "unknown error"}")
            }
        }
    }

    LaunchedEffect(countdownRemaining, countdownIsActive) {
        if (!countdownIsActive) return@LaunchedEffect
        if (countdownRemaining > 0) {
            delay(1000L)
            countdownRemaining -= 1
        } else {
            countdownIsActive = false
            takePhoto()
        }
    }

    fun requestPhotoCapture() {
        if (countdownIsActive) return
        if (timerSeconds == 0) {
            takePhoto()
        } else {
            countdownRemaining = timerSeconds
            countdownIsActive = true
        }
    }

    // Dashboard Capture selalu mengambil foto. Jika kamera sedang di mode VIDEO,
    // pindah ke PHOTO lalu tunggu ImageCapture terikat sebelum memicu shutter.
    fun requestStudioPhotoCapture() {
        if (isCameraReconfigurationBlocked) {
            showIslandNotice(if (isPreparingVideo) "Tunggu persiapan video selesai sebelum mengambil foto" else "Hentikan rekaman sebelum mengambil foto")
            return
        }
        if (selectedMode == "PHOTO") {
            requestPhotoCapture()
            return
        }
        countdownIsActive = false
        countdownRemaining = 0
        selectedMode = "PHOTO"
        showIslandNotice("Beralih ke PHOTO…")
        coroutineScope.launch {
            repeat(40) {
                delay(150L)
                if (imageCapture != null || camera2PreviewReady) {
                    requestPhotoCapture()
                    return@launch
                }
            }
            showIslandNotice("Kamera foto belum siap — coba lagi")
        }
    }

    fun cancelPhotoCountdown() {
        countdownIsActive = false
        countdownRemaining = 0
    }

    fun toggleVideoPause() {
        if (!isRecording) return
        if (camera2PreviewActive && selectedMode == "VIDEO") {
            if (camera2VideoStopPending || camera2VideoPausePending) return
            val engine = camera2Engine ?: return
            camera2VideoPausePending = true
            if (isRecordingPaused) {
                engine.resumeVideoRecording { success ->
                    camera2VideoPausePending = false
                    if (!camera2VideoStopPending && isRecording) {
                        if (success) isRecordingPaused = false
                        else showIslandNotice("Video gagal dilanjutkan")
                    }
                }
            } else {
                engine.pauseVideoRecording { success ->
                    camera2VideoPausePending = false
                    if (!camera2VideoStopPending && isRecording) {
                        if (success) isRecordingPaused = true
                        else showIslandNotice("Video gagal dijeda")
                    }
                }
            }
            return
        }
        val recording = activeRecording ?: return
        if (isRecordingPaused) {
            recording.resume()
            isRecordingPaused = false
        } else {
            recording.pause()
            isRecordingPaused = true
        }
    }

    fun toggleVideoRecording() {
        if (selectedMode == "VIDEO" && camera2PreviewActive) {
            val engine = camera2Engine
            if (isRecording) {
                if (camera2VideoStopPending) return
                if (engine == null) {
                    showIslandNotice("Kamera video terputus")
                    return
                }
                val finalize = camera2VideoFinalize
                camera2VideoPausePending = false
                camera2VideoStopPending = true
                engine.stopVideoRecording { file, error ->
                    if (finalize != null) finalize(file, error)
                    else {
                        file?.delete()
                        camera2VideoStopPending = false
                        isRecording = false
                        isRecordingPaused = false
                        isPreparingVideo = false
                    }
                }
                return
            }
            if (isPreparingVideo) return
            if (engine == null || !camera2PreviewReady) {
                showIslandNotice("Kamera video sedang disiapkan. Coba lagi.")
                return
            }

            val videoWatermarkConfig = wmConfig
            val videoWatermarkLogo = processedLogoBitmap
            val videoWatermarkDate = Date()
            val videoWatermarkCode = generatePhotoCode()
            val videoCameraFilter = cameraFilter
            val name = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(videoWatermarkDate)
            val file = File(context.cacheDir, "emark_video_$name.mp4")
            val longSide = when (videoResolution) {
                "UHD" -> 3840
                "HD" -> 1280
                "SD" -> 640
                else -> 1920
            }
            // Camera2 recorder output sizes are reported in sensor/landscape coordinates.
            // The orientation hint rotates playback for portrait capture.
            val requestedVideoSize = when (videoAspectRatio) {
                "3:4" -> Size(longSide, longSide * 3 / 4)
                "1:1" -> Size(longSide, longSide)
                else -> Size(longSide, longSide * 9 / 16)
            }
            val hasAudioPermission = audioGranted &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

            var camera2VideoStarted = false
            val finalizeCamera2Video: (File?, String?) -> Unit = { finalizedFile, error ->
                camera2VideoFinalize = null
                camera2VideoStopPending = false
                isRecording = false
                isRecordingPaused = false
                camera2VideoPausePending = false
                isPreparingVideo = false
                if (finalizedFile == null || !finalizedFile.exists() || finalizedFile.length() <= 0L) {
                    finalizedFile?.delete()
                    file.delete()
                    if (!camera2VideoStarted) {
                        // Some devices expose a CameraX quality/FPS combination that their
                        // MediaRecorder path cannot configure. Fall back rather than strand VIDEO.
                        camera2ForceCameraX = true
                        showIslandNotice("Camera2 tidak dapat memulai video. Beralih ke CameraX.")
                    } else {
                        showIslandNotice("Perekaman gagal: ${error ?: "file video tidak terbentuk"}")
                    }
                } else {
                    coroutineScope.launch {
                        try {
                            val processedFile = if (videoWatermarkConfig.enabled || !videoCameraFilter.isOriginal) {
                                val processed = File(context.cacheDir, "emark_video_processed_$name.mp4")
                                try {
                                    createPhotoWatermarkOverlayForVideo(
                                        context = context,
                                        sourceFile = finalizedFile,
                                        outputFile = processed,
                                        config = videoWatermarkConfig,
                                        logoBitmap = videoWatermarkLogo,
                                        captureDate = videoWatermarkDate,
                                        photoCode = videoWatermarkCode,
                                        filter = videoCameraFilter
                                    )
                                    processed
                                } catch (exception: Exception) {
                                    processed.delete()
                                    throw exception
                                }
                            } else finalizedFile
                            val savedUri = try {
                                withContext(Dispatchers.IO) {
                                    saveVideoToMediaStore(context, processedFile, "eMARK_VID_$name.mp4")
                                }
                            } finally {
                                if (processedFile != finalizedFile) processedFile.delete()
                            }
                            latestMediaUri = savedUri
                            latestThumbBitmap = withContext(Dispatchers.IO) { loadLatestMedia(context)?.second }
                            showIslandNotice(if (videoWatermarkConfig.enabled) "Video dengan watermark tersimpan" else "Video tersimpan")
                        } catch (exception: Exception) {
                            showIslandNotice("Gagal menyimpan video: ${exception.localizedMessage ?: exception.javaClass.simpleName}")
                        } finally {
                            finalizedFile.delete()
                        }
                    }
                }
            }
            camera2VideoFinalize = finalizeCamera2Video
            camera2VideoStopPending = false
            camera2VideoPausePending = false
            isPreparingVideo = true
            engine.setVideoOptions(videoFps, superSteadyEnabled)
            engine.startVideoRecording(
                outputFile = file,
                withAudio = hasAudioPermission,
                requestedSize = requestedVideoSize,
                onStarted = {
                    camera2VideoStarted = true
                    isPreparingVideo = false
                    recordingElapsedSeconds = 0
                    isRecording = true
                    isRecordingPaused = false
                },
                onFinalized = finalizeCamera2Video
            )
            return
        }

        val currentRec = activeRecording
        if (currentRec != null && isRecording) {
            currentRec.stop()
            return
        }
        if (isPreparingVideo) return
        val vidCap = videoCapture
        if (vidCap == null) {
            showIslandNotice("Kamera video sedang disiapkan. Coba lagi.")
            return
        }
        vidCap.targetRotation = targetRotationForDevice()
        isPreparingVideo = true
        val videoWatermarkConfig = wmConfig
        val videoWatermarkLogo = processedLogoBitmap
        val videoWatermarkDate = Date()
        val videoWatermarkCode = generatePhotoCode()
        val videoCameraFilter = cameraFilter

        coroutineScope.launch {
            var outputFile: File? = null
            try {
                val name = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(videoWatermarkDate)
                val file = File(context.cacheDir, "emark_video_$name.mp4")
                outputFile = file
                val fileOutput = FileOutputOptions.Builder(file).build()
                val pendingRecording = vidCap.output.prepareRecording(context, fileOutput).apply {
                    if (audioGranted && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        withAudioEnabled()
                    }
                }

                activeRecording = pendingRecording.start(ContextCompat.getMainExecutor(context)) { event ->
                    when (event) {
                        is VideoRecordEvent.Start -> {
                            isPreparingVideo = false
                            recordingElapsedSeconds = 0
                            isRecording = true
                            isRecordingPaused = false
                        }
                        is VideoRecordEvent.Finalize -> {
                            isRecording = false
                            isRecordingPaused = false
                            isPreparingVideo = false
                            activeRecording = null
                            if (!event.hasError() && file.exists() && file.length() > 0L) {
                                coroutineScope.launch {
                                    try {
                                        val processedFile = if (videoWatermarkConfig.enabled || !videoCameraFilter.isOriginal) {
                                            val processed = File(context.cacheDir, "emark_video_processed_$name.mp4")
                                            try {
                                                createPhotoWatermarkOverlayForVideo(
                                                    context = context,
                                                    sourceFile = file,
                                                    outputFile = processed,
                                                    config = videoWatermarkConfig,
                                                    logoBitmap = videoWatermarkLogo,
                                                    captureDate = videoWatermarkDate,
                                                    photoCode = videoWatermarkCode,
                                                    filter = videoCameraFilter
                                                )
                                                processed
                                            } catch (exception: Exception) {
                                                processed.delete()
                                                throw exception
                                            }
                                        } else file
                                        val savedUri = try {
                                            withContext(Dispatchers.IO) {
                                                saveVideoToMediaStore(context, processedFile, "eMARK_VID_$name.mp4")
                                            }
                                        } finally {
                                            if (processedFile != file) processedFile.delete()
                                        }
                                        latestMediaUri = savedUri
                                        latestThumbBitmap = withContext(Dispatchers.IO) { loadLatestMedia(context)?.second }
                                        showIslandNotice(if (videoWatermarkConfig.enabled) "Video dengan watermark tersimpan" else "Video tersimpan")
                                    } catch (exception: Exception) {
                                        showIslandNotice("Gagal menyimpan video: ${exception.localizedMessage ?: exception.javaClass.simpleName}")
                                    } finally {
                                        file.delete()
                                    }
                                }
                            } else {
                                file.delete()
                                val reason = event.cause?.localizedMessage ?: "kode ${event.error}"
                                showIslandNotice("Perekaman gagal: $reason")
                            }
                        }
                    }
                }
            } catch (exception: Exception) {
                outputFile?.delete()
                activeRecording = null
                isRecording = false
                isRecordingPaused = false
                isPreparingVideo = false
                showIslandNotice("Tidak dapat memulai video: ${exception.localizedMessage ?: "kamera tidak siap"}")
            }
        }
    }

    fun openGallery() {
        val uri = latestMediaUri
        val mimeType = uri?.let { runCatching { context.contentResolver.getType(it) }.getOrNull() }
            ?: if (selectedMode == "VIDEO") "video/*" else "image/*"

        val intent = if (uri != null) {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val collection = if (selectedMode == "VIDEO") {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            Intent(Intent.ACTION_PICK, collection)
        }

        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            showIslandNotice("Tidak ada aplikasi galeri yang tersedia")
        }
    }

    fun editLatestMedia() {
        val uri = latestMediaUri
        if (uri == null) {
            showIslandNotice("Belum ada media untuk diedit")
            return
        }

        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            ?: if (selectedMode == "VIDEO") "video/mp4" else "image/jpeg"
        val editIntent = Intent(Intent.ACTION_EDIT).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }

        try {
            context.startActivity(Intent.createChooser(editIntent, "Edit media eMARK"))
        } catch (_: Exception) {
            showIslandNotice("Aplikasi editor eksternal tidak tersedia. Membuka media untuk ditinjau.")
            openGallery()
        }
    }


    when {
        granted && showLogoStudio -> {
            LogoStudioScreen(
                config = wmConfig,
                processedLogo = processedLogoBitmap,
                rawLogo = rawLogoBitmap,
                currentTimeMillis = currentTimeMillis,
                photoCode = previewPhotoCode,
                onUpdateConfig = ::updateWatermark,
                onApplyCrop = { cropped ->
                    coroutineScope.launch {
                        withContext(Dispatchers.IO) { persistWatermarkBitmap(context, cropped) }
                        rawLogoBitmap = cropped
                        showIslandNotice("Logo berhasil dipotong")
                    }
                },
                onChangeLogo = {
                    showLogoStudio = false
                    showAddLogoScreen = true
                },
                onBack = { showLogoStudio = false },
                onSave = {
                    updateWatermark { it.copy(enabled = true, logoEnabled = true) }
                    showLogoStudio = false
                }
            )
        }

        granted && showAddLogoScreen -> {
            AddLogoScreen(
                onLogoSelected = { uri ->
                    coroutineScope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            saveCustomWatermarkLogo(context, uri)
                        }
                        if (saved != null) {
                            rawLogoBitmap = saved
                            updateWatermark { it.copy(enabled = true, logoEnabled = true) }
                            showAddLogoScreen = false
                            showLogoStudio = true
                        } else {
                            showIslandNotice("Gagal memuat gambar logo")
                        }
                    }
                },
                onTextLogoGenerated = { generatedBitmap ->
                    coroutineScope.launch {
                        withContext(Dispatchers.IO) {
                            persistWatermarkBitmap(context, generatedBitmap)
                        }
                        rawLogoBitmap = generatedBitmap
                        updateWatermark { it.copy(enabled = true, logoEnabled = true) }
                        showAddLogoScreen = false
                        showLogoStudio = true
                    }
                },
                tickerConfig = textTickerConfig,
                onBack = { showAddLogoScreen = false }
            )
        }


        granted -> {
            var headerBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            var cameraRootPosition by remember { mutableStateOf(Offset.Zero) }
            var zoomPresetBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            var filterPanelBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.80f))
                    .onGloballyPositioned { cameraRootPosition = it.positionInRoot() }
                    .pointerInput(cameraControlsExpanded, selectedMode, cameraFilter.preset, showRatioPopup, showFlashPopup, showTimerPopup, showFilterPanel, filterAdjustmentExpanded, headerBoundsInRoot, filterPanelBoundsInRoot, cameraRootPosition) {
                        if (cameraControlsExpanded || showFilterPanel) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val startLocal = down.position
                                val startRoot = startLocal + cameraRootPosition
                                var endLocal = startLocal
                                var moved = false
                                var multiPointer = false
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } > 1) multiPointer = true
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change != null) {
                                        endLocal = change.position
                                        if ((endLocal - startLocal).getDistance() > 12f) moved = true
                                    }
                                } while (event.changes.any { it.pressed })

                                val deltaX = endLocal.x - startLocal.x
                                if (!multiPointer && showFilterPanel && selectedMode == "PHOTO" && filterPanelBoundsInRoot?.contains(startRoot) != true && kotlin.math.abs(deltaX) > 42.dp.toPx() &&
                                    kotlin.math.abs(deltaX) > kotlin.math.abs(endLocal.y - startLocal.y) * 1.15f
                                ) {
                                    val presets = listOf("ORIGINAL", "VIVID", "WARM", "COOL", "MONO", "FILM")
                                    val currentIndex = presets.indexOf(cameraFilter.preset).coerceAtLeast(0)
                                    val nextIndex = (currentIndex + if (deltaX > 0f) 1 else -1).coerceIn(0, presets.lastIndex)
                                    if (nextIndex != currentIndex) {
                                        updateCameraFilter(cameraFilter.copy(preset = presets[nextIndex]))
                                    }
                                } else if (!multiPointer && !moved && headerBoundsInRoot?.contains(startRoot) != true &&
                                    (!showFilterPanel || filterPanelBoundsInRoot?.contains(startRoot) != true)
                                ) {
                                    if (showFilterPanel) {
                                        if (filterAdjustmentExpanded) {
                                            filterAdjustmentExpanded = false
                                        } else {
                                            showFilterPanel = false
                                            isComparingOriginal = false
                                        }
                                    } else if (showRatioPopup || showFlashPopup || showTimerPopup) {
                                        showRatioPopup = false
                                        showFlashPopup = false
                                        showTimerPopup = false
                                    } else {
                                        cameraControlsExpanded = false
                                    }
                                }
                            }
                        }
                    }
                    .pointerInput(zoomPresetsExpanded, zoomPresetBoundsInRoot, cameraRootPosition) {
                        if (zoomPresetsExpanded) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val start = down.position + cameraRootPosition
                                var moved = false
                                var multiPointer = false
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } > 1) multiPointer = true
                                    if (event.changes.any { it.id == down.id && (it.position - down.position).getDistance() > 12f }) moved = true
                                } while (event.changes.any { it.pressed })
                                if (!multiPointer && !moved && zoomPresetBoundsInRoot?.contains(start) != true) {
                                    zoomPresetsExpanded = false
                                }
                            }
                        }
                    }
            ) {
                Box(Modifier.fillMaxSize()) {
                if (previewDiagnosticsEnabled) {
                    Box(
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 42.dp).zIndex(100f)
                    ) {
                        Text(
                            text = "DIAG",
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                .background(Color(0xCC20242B))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { showPreviewDiagnostics = true }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    if (showPreviewDiagnostics) {
                        AlertDialog(
                            onDismissRequest = { showPreviewDiagnostics = false },
                            title = { Text("Preview diagnostics") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Pilih label posisi fisik sesuai posisi HP saat ini:")
                                    listOf("0° • Tegak", "90° • Kanan", "180° • Terbalik", "270° • Kiri").forEach { label ->
                                        Text(
                                            text = if (previewDiagnosticPosition == label) "✓  " + label else label,
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                                .background(if (previewDiagnosticPosition == label) Color(0x553B82F6) else Color(0x22111111))
                                                .clickable { previewDiagnosticPosition = label }
                                                .padding(9.dp),
                                            color = Color.White, fontSize = 13.sp
                                        )
                                    }
                                    Text("Salin satu rekaman setelah preview stabil pada posisi tersebut.", color = Color.LightGray, fontSize = 11.sp)
                                    TextButton(onClick = {
                                        showPreviewDiagnostics = false
                                        coroutineScope.launch {
                                            androidx.compose.runtime.withFrameNanos { }
                                            val saved = savePreviewDiagnosticScreenshot()
                                            showIslandNotice(
                                                if (saved) "Gambar preview tersimpan di Pictures/eMARK Diagnostics"
                                                else "Gagal menyimpan gambar preview"
                                            )
                                        }
                                    }) { Text("SIMPAN GAMBAR PREVIEW") }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    showPreviewDiagnostics = false
                                    coroutineScope.launch {
                                        androidx.compose.runtime.withFrameNanos { }
                                        val report = buildPreviewDiagnosticReport()
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("eMARK Preview Diagnostic", report))
                                        showIslandNotice("Data diagnostik berhasil disalin")
                                    }
                                }) { Text("SALIN DATA") }
                            },
                            dismissButton = { TextButton(onClick = { showPreviewDiagnostics = false }) { Text("TUTUP") } },
                            containerColor = Color(0xFF20242B),
                            titleContentColor = Color.White,
                            textContentColor = Color.White
                        )
                    }
                }
                // Koordinat UI kamera selalu portrait; hanya bidang preview yang
                // mengikuti orientasi fisik perangkat. Kontrol dan toolbar tidak diputar.
                val isLandscapeLayout = false
                val isDeviceLandscape = deviceOrientationDegrees == 90 || deviceOrientationDegrees == 270
                val portraitPreviewAspectRatio = if (showTemplateEditor) {
                    1.58f
                } else if (selectedMode == "VIDEO") {
                    when (videoAspectRatio) {
                        "9:16" -> 9f / 16f
                        "3:4" -> 3f / 4f
                        "1:1" -> 1f
                        else -> 9f / 16f
                    }
                } else when (photoAspectRatio) {
                    "9:16" -> 9f / 16f
                    "1:1" -> 1f
                    "FULL" -> fullPreviewAspectRatio
                    "3:4" -> 3f / 4f
                    else -> 3f / 4f
                }
                // Geometri bingkai dihitung terpisah dari surface preview, mengikuti pola
                // Samsung: orientasi fisik + rasio pilihan menentukan Rect bingkai terlebih dahulu.
                // Activity dan kontrol tetap portrait-locked; hanya Rect preview yang menjadi
                // landscape. Contoh 9:16 -> 16:9, 3:4 -> 4:3, sedangkan 1:1 tetap.
                val previewAspectRatio = CameraPreviewGeometry.orientedAspectRatio(
                    portraitPreviewAspectRatio,
                    isDeviceLandscape && !showTemplateEditor
                )

                // Preview dibatasi ke rasio aktif; area di luar bingkai menjadi letterbox,
                // sehingga framing yang terlihat sama dengan crop hasil capture.
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp)
                        .onSizeChanged { size ->
                            if (size.width > 0 && size.height > 0 &&
                                (fullPreviewSize.width != size.width || fullPreviewSize.height != size.height)
                            ) {
                                fullPreviewSize = Size(size.width, size.height)
                            }
                        },
                    contentAlignment = if (showTemplateEditor) Alignment.TopCenter else Alignment.Center
                ) {
                    val fittedFrame = CameraPreviewGeometry.fitFrame(
                        maxWidth.value,
                        maxHeight.value,
                        previewAspectRatio
                    )
                    val targetFrameWidth = fittedFrame.widthDp.dp
                    val targetFrameHeight = fittedFrame.heightDp.dp
                    // Ukuran dan anchor memakai spesifikasi animasi identik agar kedua tepi bergerak serempak.
                    val frameWidth by animateDpAsState(
                        targetValue = targetFrameWidth,
                        animationSpec = tween(320, easing = FastOutSlowInEasing),
                        label = "preview_ratio_width"
                    )
                    val frameHeight by animateDpAsState(
                        targetValue = targetFrameHeight,
                        animationSpec = tween(320, easing = FastOutSlowInEasing),
                        label = "preview_ratio_height"
                    )
                    // 9:16 dan 3:4 berbagi anchor atas; 1:1 dan FULL bergerak simetris dari tengah.
                    val portraitAnchorAspect = 9f / 16f
                    val portraitAnchorHeight = CameraPreviewGeometry.fitFrame(
                        maxWidth.value,
                        maxHeight.value,
                        portraitAnchorAspect
                    ).heightDp.dp
                    val targetFrameTopOffset = if (!isLandscapeLayout && !isDeviceLandscape && !showTemplateEditor &&
                        (photoAspectRatio == "9:16" || photoAspectRatio == "3:4") && selectedMode != "VIDEO"
                    ) {
                        (targetFrameHeight - portraitAnchorHeight) / 2f
                    } else {
                        0.dp
                    }
                    val frameTopOffset by animateDpAsState(
                        targetValue = targetFrameTopOffset,
                        animationSpec = tween(320, easing = FastOutSlowInEasing),
                        label = "preview_ratio_top_anchor"
                    )
                    Box(
                        modifier = Modifier
                            .size(width = frameWidth, height = frameHeight)
                            .clipToBounds()
                            .offset(y = when {
                                showTemplateEditor -> 70.dp
                                isLandscapeLayout -> 0.dp
                                else -> -30.dp
                            })
                            .offset(y = frameTopOffset)
                            .graphicsLayer {
                                rotationX = cameraFlipRotation.value
                                val density = this.density
                                cameraDistance = 12f * density
                                scaleX = cameraFlipScale.value
                                scaleY = cameraFlipScale.value
                            }
                            
                    ) {
                    // The frame dimensions already follow the physical orientation, and
                    // CameraX applies the Preview targetRotation to its TextureView content.
                    // Do not rotate the AndroidView again in a Compose graphicsLayer: that adds
                    // a second transform over TextureView's own correction matrix on landscape.
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .requiredSize(width = targetFrameWidth, height = targetFrameHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        if (camera2PreviewActive) {
                            AndroidView(
                                factory = { camera2TextureView },
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                                    .onGloballyPositioned { previewLayoutCoordinates = it }
                            )
                        } else {
                            AndroidView(
                                factory = { previewView },
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                                    .onGloballyPositioned { previewLayoutCoordinates = it }
                            )
                        }
                        // Bingkai dan grid berada pada lapisan rotasi yang sama dengan preview.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
                        )
                        if (gridEnabled) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(28.dp))
                            ) {
                                val thirdWidth = size.width / 3f
                                val thirdHeight = size.height / 3f
                                for (line in 1..2) {
                                    drawLine(
                                        Color.White.copy(alpha = 0.48f),
                                        Offset(thirdWidth * line, 0f),
                                        Offset(thirdWidth * line, size.height),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    drawLine(
                                        Color.White.copy(alpha = 0.48f),
                                        Offset(0f, thirdHeight * line),
                                        Offset(size.width, thirdHeight * line),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                            }
                        }
                    }


                    // Pratinjau Watermark Timemark-style langsung di layar kamera
                    if (wmConfig.enabled && selectedMode in listOf("PHOTO", "PORTRAIT", "VIDEO") && !showTemplateEditor) {
                        WatermarkCameraPreview(
                            config = wmConfig,
                            logoBitmap = processedLogoBitmap,
                            currentTimeMillis = currentTimeMillis,
                            photoCode = previewPhotoCode,
                            modifier = Modifier.fillMaxSize().zIndex(2f)
                        )
                    }

                    if (!showTemplateEditor) {
                    SafeTapFocus(
                        previewView = previewView,
                        camera = cameraInstance,
                        previewCoordinates = previewLayoutCoordinates,
                        camera2Engine = camera2Engine,
                        camera2ZoomRatio = zoomRatio,
                        camera2MinZoomRatio = minZoom,
                        camera2MaxZoomRatio = maxZoom,
                        camera2ExposureRange = camera2ExposureRange,
                        onCamera2ZoomChange = { next ->
                            zoomRatio = next
                            zoomRatioStateHolder.floatValue = next
                        },
                        modifier = Modifier.matchParentSize(),
                        previewSwipeEnabled = !showFilterPanel,
                        onPreviewSwipe = { axis, deltaX, deltaY ->
                            if (axis == CameraTouchArbitrator.SwipeAxis.HORIZONTAL) {
                                if (!isCameraReconfigurationBlocked) {
                                    val modes = listOf("VIDEO", "PHOTO", "PORTRAIT")
                                    val currentIndex = modes.indexOf(selectedMode).coerceAtLeast(0)
                                    val nextIndex = (currentIndex + if (deltaX > 0f) 1 else -1).coerceIn(0, modes.lastIndex)
                                    val nextMode = modes[nextIndex]
                                    if (nextMode != selectedMode) {
                                        if (countdownIsActive) cancelPhotoCountdown()
                                        if (nextMode != "PHOTO") {
                                            showRatioPopup = false
                                            if (nightModeEnabled) {
                                                nightModeEnabled = false
                                                showIslandNotice("Mode malam dimatikan")
                                            }
                                        }
                                        selectedMode = nextMode
                                        zoomRatio = 1.0f
                                        zoomRatioStateHolder.floatValue = 1.0f
                                        showZoomDial = false
                                        zoomPresetsExpanded = false
                                    }
                                }
                            } else if (!isCameraReconfigurationBlocked && !isCameraFlipAnimating) {
                                flipCameraTo(deltaY < 0f)
                            }
                        }
                    )                    }
                    }
                }

                // FIX V3: TOP BAR glass morphism blur (dulu: gradient hitam tanpa blur).
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .height(120.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent
                                )
                            )
                        )
                        .align(Alignment.TopCenter)
                )

                if (countdownIsActive && countdownRemaining > 0) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = countdownRemaining.toString(),
                            color = Color.White,
                            fontSize = 88.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Efek kilatan singkat saat foto diambil
                if (animatedFlashAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = animatedFlashAlpha))
                    )
                }

                // Header Liquid Glass: enam aksi selalu tersedia saat pil dibuka.
                if (!showTemplateEditor) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            // Parent kontrol harus berada di atas scrim luar agar opsi rasio menerima tap.
                            .zIndex(if (showRatioPopup || showFlashPopup || showTimerPopup) 10f else 0f)
                    ) {
                    val headerFrame = CameraPreviewGeometry.fitFrame(
                        maxWidth.value,
                        maxHeight.value,
                        previewAspectRatio
                    )
                    val frameWidthForHeader = headerFrame.widthDp.dp
                    val frameHeightForHeader = headerFrame.heightDp.dp
                    val frameLeftForHeader = (maxWidth - frameWidthForHeader) / 2f
                    val frameTopForHeader = (maxHeight - frameHeightForHeader) / 2f

                    // Pintasan kanan atas: flash membuka opsi pada kapsul utama,
                    // resolusi langsung berpindah ke ukuran capture yang tersedia.
                    if (!isCameraReconfigurationBlocked) Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 36.dp, end = 14.dp)
                            .zIndex(12f),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedMode == "VIDEO") {
                            TopCameraIcon("flash", flashMode == "ON", enabled = !superSteadyEnabled, rotationDegrees = animatedControlRotationDegrees) {
                                if (!superSteadyEnabled) {
                                    flashMode = if (flashMode == "ON") "OFF" else "ON"
                                    cameraInstance?.cameraControl?.enableTorch(flashMode == "ON" && !useFrontCamera)
                                }
                            }
                            TopCameraIcon("steady", superSteadyEnabled, "SS", enabled = videoStabilizationSupported, rotationDegrees = animatedControlRotationDegrees) {
                                if (!videoStabilizationSupported) {
                                    showIslandNotice("Stabilisasi video tidak didukung kamera ini")
                                } else {
                                superSteadyEnabled = !superSteadyEnabled
                                if (superSteadyEnabled) {
                                    flashMode = "OFF"
                                    cameraInstance?.cameraControl?.enableTorch(false)
                                    showIslandNotice("Super Steady aktif")
                                }
                                cameraPreferences.edit().putBoolean("video_super_steady", superSteadyEnabled).apply()
                                }
                            }
                            TopCameraIcon("resolution", false, videoResolution, enabled = !superSteadyEnabled, rotationDegrees = animatedControlRotationDegrees) {
                                if (!superSteadyEnabled) {
                                    draftVideoResolution = videoResolution
                                    draftVideoFps = videoFps.takeIf { it in availableVideoFpsByResolution[videoResolution].orEmpty() }
                                        ?: if (30 in availableVideoFpsByResolution[videoResolution].orEmpty()) 30
                                        else availableVideoFpsByResolution[videoResolution]?.maxOrNull() ?: -1
                                    showVideoResolutionPopup = true
                                    videoPopupInteractionTick++
                                }
                            }
                        } else {
                            TopCameraIcon("flash", flashMode != "OFF", rotationDegrees = animatedControlRotationDegrees) {
                                showSettings = false
                                showRatioPopup = false
                                showTimerPopup = false
                                showFlashPopup = true
                                cameraControlsExpanded = true
                            }
                            Box(
                                modifier = Modifier.width(36.dp).height(44.dp).clip(CircleShape)
                                    .clickable(enabled = availablePhotoResolutions.isNotEmpty()) {
                                        val available = availablePhotoResolutions
                                        if (available.isNotEmpty()) {
                                            val currentIndex = available.indexOf(photoResolution).coerceAtLeast(0)
                                            photoResolution = available[(currentIndex + 1) % available.size]
                                            cameraPreferences.edit().putString("photo_resolution", photoResolution).apply()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    availablePhotoResolutions.firstOrNull { it == photoResolution }
                                        ?.substringBefore("MP")?.plus("MP") ?: "AUTO",
                                    modifier = Modifier.graphicsLayer { rotationZ = animatedControlRotationDegrees },
                                    color = if (availablePhotoResolutions.isNotEmpty()) Color.White else Color.Gray,
                                    fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1
                                )
                            }
                            if (selectedMode == "PHOTO") TopCameraIcon("filter", cameraFilter.preset != "ORIGINAL" || showFilterPanel, rotationDegrees = animatedControlRotationDegrees) {
                                if (!showFilterPanel) filterAdjustmentExpanded = false
                                showFilterPanel = !showFilterPanel
                                showZoomDial = false
                                zoomPresetsExpanded = false
                                showRatioPopup = false
                                showFlashPopup = false
                                showTimerPopup = false
                            }
                        }
                    }

                    val headerHorizontalInset = 12.dp
                    val expandedHeaderWidth = (frameWidthForHeader - headerHorizontalInset * 2).coerceAtLeast(0.dp)
                    val animatedHeaderWidth by animateDpAsState(
                        targetValue = if (cameraControlsExpanded) expandedHeaderWidth else 84.dp,
                        animationSpec = spring(dampingRatio = 0.92f, stiffness = 260f),
                        label = "header_width"
                    )
                    val activeCapsuleOption = showFlashPopup || showTimerPopup || showRatioPopup
                    val optionWidth = when {
                        showRatioPopup -> 60.dp * 4f + 2.dp * 3f + 8.dp
                        showTimerPopup -> 52.dp * 4f + 2.dp * 3f + 8.dp
                        showFlashPopup -> 56.dp * 3f + 2.dp * 2f + 8.dp
                        else -> expandedHeaderWidth
                    }
                    val capsuleExpandedForLayout = capsuleMotionPhase == "OPEN" ||
                        capsuleMotionPhase == "CLOSING_CONTROLS" ||
                        capsuleMotionPhase == "OPENING_CONTROLS"
                    val capsuleWidth by animateDpAsState(if (capsuleExpandedForLayout) optionWidth else 84.dp,
                        spring(dampingRatio = 0.92f, stiffness = 220f), label = "unified_capsule_width")
                    val capsuleHeight by animateDpAsState(if (capsuleExpandedForLayout) 40.dp else 28.dp,
                        spring(dampingRatio = 0.92f, stiffness = 220f), label = "unified_capsule_height")
                    val controlsMorphScale by animateFloatAsState(
                        if (capsuleMotionPhase == "OPEN" || capsuleMotionPhase == "OPENING_CONTROLS") 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.92f, stiffness = 260f),
                        label = "capsule_controls_morph"
                    )
                    val brandMorphScale by animateFloatAsState(
                        if (capsuleMotionPhase == "CLOSED_BRAND" || capsuleMotionPhase == "CLOSING_BRAND") 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.92f, stiffness = 260f),
                        label = "capsule_brand_morph"
                    )
                    // Pil zoom tetap di tengah (tidak disentuh/bergeser).
                    // Kapsul eMARK saat ringkas menempati sisi kanan preview.
                    // Saat expand, toolbar melebar dari anchor kanan yang sama.
                    val expandedCapsuleX = frameLeftForHeader + frameWidthForHeader -
                        headerHorizontalInset - capsuleWidth
                    val capsuleX = expandedCapsuleX
                    val zoomBounds = zoomPresetBoundsInRoot
                    val capsuleY = zoomBounds?.let {
                        with(LocalDensity.current) {
                            (it.center.y - cameraRootPosition.y).toDp() - capsuleHeight / 2f
                        }
                    } ?: (maxHeight - 198.dp - capsuleHeight - 5.dp)
                    Box(
                        modifier = Modifier.offset(x = capsuleX, y = capsuleY)
                            .width(capsuleWidth).height(if (isCameraReconfigurationBlocked || showFilterPanel) 0.dp else capsuleHeight).zIndex(10f)
                            .onGloballyPositioned { headerBoundsInRoot = it.boundsInRoot() }
                            .clickable(
                                enabled = !cameraControlsExpanded,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true)
                            ) { cameraControlsExpanded = true }
                            .clip(RoundedCornerShape(50)).background(Color(0xFF2C2C2E), RoundedCornerShape(50))
                    ) {
                        androidx.compose.animation.AnimatedContent(
                            targetState = when {
                                capsuleMotionPhase == "CLOSED_BRAND" || capsuleMotionPhase == "CLOSING_BRAND" || capsuleMotionPhase == "OPENING_BRAND" -> "BRAND"
                                showRatioPopup -> "RATIO"
                                showFlashPopup -> "FLASH"
                                showTimerPopup -> "TIMER"
                                else -> "MAIN"
                            },
                            transitionSpec = {
                                (expandHorizontally(expandFrom = Alignment.CenterHorizontally, animationSpec = tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(150))) togetherWith
                                (shrinkHorizontally(shrinkTowards = Alignment.CenterHorizontally, animationSpec = tween(190, easing = FastOutSlowInEasing)) + fadeOut(tween(110)))
                            }, label = "unified_capsule_content"
                        ) { contentMode ->
                            Box(
                                Modifier.fillMaxSize().padding(horizontal = 4.dp)
                                    .graphicsLayer {
                                        val morph = if (contentMode == "BRAND") brandMorphScale else controlsMorphScale
                                        scaleX = morph
                                        alpha = morph
                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin.Center
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when (contentMode) {
                                    "BRAND" -> Text("eMARK", Modifier.fillMaxWidth(), color = Color.White, fontSize = 15.sp,
                                        fontWeight = FontWeight.Black, letterSpacing = 0.2.sp, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
                                    "FLASH" -> {
                                        val opts = listOf("ON", "OFF", "AUTO"); val iw = 56.dp; val gap = 2.dp
                                        val idx = opts.indexOf(flashMode).coerceAtLeast(0)
                                        val anim by animateFloatAsState(idx.toFloat(), spring(dampingRatio = 0.92f, stiffness = 260f), label = "flash_idx")
                                        Box(Modifier.fillMaxSize().padding(4.dp)) {
                                            Box(Modifier.offset(x = (iw + gap) * anim).size(iw, 36.dp).clip(CircleShape).softGlassYellowIndicator())
                                            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                                                opts.forEach { opt -> Box(Modifier.size(iw,36.dp).clip(CircleShape).clickable(interactionSource=remember{MutableInteractionSource()},indication=ripple(bounded=true)){
                                                    when { nightModeEnabled -> showIslandNotice("Flash tidak tersedia dalam mode malam")
                                                        useFrontCamera || cameraInstance?.cameraInfo?.hasFlashUnit()==false -> showIslandNotice("Flash tidak tersedia pada kamera ini")
                                                        else -> flashMode=opt }
                                                },contentAlignment=Alignment.Center){ Text(opt,color=if(flashMode==opt) ScreenBlack else Color.White.copy(alpha=.88f),fontSize=11.sp,fontWeight=FontWeight.Bold) } }
                                            }
                                        }
                                    }
                                    "TIMER" -> {
                                        val opts=listOf(0,3,5,10); val labels=listOf("OFF","3s","5s","10s"); val iw=52.dp; val gap=2.dp
                                        val idx=opts.indexOf(timerSeconds).coerceAtLeast(0)
                                        val anim by animateFloatAsState(idx.toFloat(),spring(dampingRatio = 0.92f, stiffness = 260f),label="timer_idx")
                                        Box(Modifier.fillMaxSize().padding(4.dp)){
                                            Box(Modifier.offset(x=(iw+gap)*anim).size(iw,36.dp).clip(CircleShape).softGlassYellowIndicator())
                                            Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(gap),verticalAlignment=Alignment.CenterVertically){
                                                opts.forEachIndexed{i,v->Box(Modifier.size(iw,36.dp).clip(CircleShape).clickable(interactionSource=remember{MutableInteractionSource()},indication=ripple(bounded=true)){
                                                    timerSeconds=v;cameraPreferences.edit().putInt("timer_seconds",v).apply()
                                                },contentAlignment=Alignment.Center){Text(labels[i],color=if(timerSeconds==v)ScreenBlack else Color.White.copy(alpha=.88f),fontSize=11.sp,fontWeight=FontWeight.Bold)}}
                                            }
                                        }
                                    }
                                    "RATIO" -> {
                                        val opts=if(selectedMode=="VIDEO") availableVideoAspectRatios else listOf("3:4","9:16","1:1","FULL");val iw=60.dp;val gap=2.dp
                                        val activeRatio=if(selectedMode=="VIDEO") videoAspectRatio else photoAspectRatio
                                        val idx=opts.indexOf(activeRatio).coerceAtLeast(0)
                                        val anim by animateFloatAsState(idx.toFloat(),spring(dampingRatio = 0.92f, stiffness = 260f),label="ratio_idx")
                                        Box(Modifier.fillMaxSize().padding(4.dp)){
                                            Box(Modifier.offset(x=(iw+gap)*anim).size(iw,36.dp).clip(CircleShape).softGlassYellowIndicator())
                                            Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(gap),verticalAlignment=Alignment.CenterVertically){
                                                opts.forEach{v->Box(Modifier.size(iw,36.dp).clip(CircleShape).clickable(interactionSource=remember{MutableInteractionSource()},indication=ripple(bounded=true)){
                                                    if(selectedMode=="VIDEO"){videoAspectRatio=v;cameraPreferences.edit().putString("video_aspect_ratio",v).apply()}else{photoAspectRatio=v;cameraPreferences.edit().putString("photo_aspect_ratio",v).apply()}
                                                },contentAlignment=Alignment.Center){Text(v,modifier=Modifier.graphicsLayer{rotationZ=animatedControlRotationDegrees},color=if(activeRatio==v)ScreenBlack else Color.White.copy(alpha=.88f),fontSize=12.sp,fontWeight=FontWeight.Bold)}}
                                            }
                                        }
                                    }
                                    else -> Row(Modifier.fillMaxSize().padding(horizontal=4.dp),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
                                        TopCameraIcon("settings",showSettings, rotationDegrees = animatedControlRotationDegrees){cancelPhotoCountdown();showRatioPopup=false;showFlashPopup=false;showTimerPopup=false;showSettings=!showSettings}
                                        TopCameraIcon("edit",showTemplateEditor, rotationDegrees = animatedControlRotationDegrees){cancelPhotoCountdown();showRatioPopup=false;showFlashPopup=false;showTimerPopup=false;showSettings=false;showTemplateEditor=true}
                                        TopCameraIcon("timer",timerSeconds>0,timerSeconds.takeIf{it>0}?.let{"${it}s"}, rotationDegrees = animatedControlRotationDegrees){showSettings=false;showRatioPopup=false;showFlashPopup=false;showTimerPopup=true}
                                        TopCameraIcon("flash",flashMode!="OFF",if(flashMode=="AUTO")"AUTO" else if(flashMode=="ON")"ON" else null, rotationDegrees = animatedControlRotationDegrees){showSettings=false;showRatioPopup=false;showTimerPopup=false;showFlashPopup=true}
                                        TopCameraIcon("night",nightModeEnabled, rotationDegrees = animatedControlRotationDegrees){
                                            when { selectedMode!="PHOTO"->showIslandNotice("Mode malam hanya tersedia untuk foto")
                                                useFrontCamera->showIslandNotice("Mode malam hanya tersedia di kamera belakang")
                                                nightExtensionAvailable==true->{if(!nightModeEnabled)flashMode="OFF";nightModeEnabled=!nightModeEnabled}
                                                nightExtensionAvailable==false->showIslandNotice("Mode malam tidak didukung kamera ini")
                                                else->showIslandNotice("Sedang memeriksa dukungan mode malam") }
                                        }
                                        Box(Modifier.size(28.dp).clip(CircleShape).clickable(
                                            enabled = selectedMode != "VIDEO",
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = true)
                                        ) {
                                            showSettings=false;showFlashPopup=false;showTimerPopup=false;showRatioPopup=true
                                        },contentAlignment=Alignment.Center){
                                            Text(
                                                photoAspectRatio,
                                                modifier = Modifier.graphicsLayer { rotationZ = animatedControlRotationDegrees },
                                                color = if (selectedMode == "VIDEO") Color.Gray else AccentYellow,
                                                fontSize=10.sp,fontWeight=FontWeight.Bold,maxLines=1,softWrap=false
                                            )
                                        }
                                        TopCameraIcon("grid",gridEnabled, rotationDegrees = animatedControlRotationDegrees){gridEnabled=!gridEnabled;cameraPreferences.edit().putBoolean("grid_enabled",gridEnabled).apply()}
                                        TopCameraIcon("close",false, rotationDegrees = animatedControlRotationDegrees){showRatioPopup=false;showFlashPopup=false;showTimerPopup=false;cameraControlsExpanded=false}
                                    }
                                }
                            }
                        }
                    }

                    // Pil REC menetap di header layar, tidak mengikuti perubahan rasio preview.
                    AnimatedVisibility(
                        visible = selectedMode == "VIDEO",
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 32.dp)
                            .zIndex(11f),
                        enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 0.9f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                    ) {
                        RecordingStatusPill(
                            isRecording = isRecording,
                            elapsedSeconds = recordingElapsedSeconds,
                            dotAlpha = if (isRecording && recordingDotVisible) 1f else 0.22f
                        )
                    }
                    }
                }

                if (showVideoResolutionPopup && selectedMode == "VIDEO") {
                    val videoOptions = availableVideoResolutions
                    val supportedFpsForResolution = availableVideoFpsByResolution[draftVideoResolution].orEmpty()
                    val fpsOptions = availableVideoFpsChoices
                    Box(
                        modifier = Modifier.fillMaxSize().zIndex(29f)
                            .background(Color.Black.copy(alpha = 0.38f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showVideoResolutionPopup = false }
                    )
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 22.dp)
                            .zIndex(30f)
                            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 22.dp, bottomEnd = 22.dp))
                            .background(Color(0xF21A1C20))
                            .border(1.dp, Color.White.copy(alpha = .18f), RoundedCornerShape(26.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { videoPopupInteractionTick++ }
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(15.dp)
                    ) {
                        Box(Modifier.width(38.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = .30f)).align(Alignment.CenterHorizontally))
                        Text("Resolusi Video", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        if (videoOptions.isEmpty()) {
                            Text(
                                "Resolusi video belum dapat dibaca dari kamera ini.",
                                color = Color.White.copy(alpha = .65f),
                                fontSize = 11.sp
                            )
                        } else Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            videoOptions.forEach { option ->
                                val selected = draftVideoResolution == option
                                Column(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                                        .background(if (selected) AccentYellow.copy(alpha = .16f) else Color.White.copy(alpha = .06f))
                                        .border(1.dp, if (selected) AccentYellow else Color.White.copy(alpha = .12f), RoundedCornerShape(15.dp))
                                        .clickable {
                                            draftVideoResolution = option
                                            val supportedForNewResolution = availableVideoFpsByResolution[option].orEmpty()
                                            val previousFps = draftVideoFps
                                            draftVideoFps = when {
                                                previousFps in supportedForNewResolution -> previousFps
                                                30 in supportedForNewResolution -> 30
                                                else -> supportedForNewResolution.maxOrNull() ?: -1
                                            }
                                            if (previousFps > 30 && draftVideoFps == 30) showIslandNotice("FPS diubah otomatis ke 30")
                                            videoPopupInteractionTick++
                                        }.padding(vertical = 14.dp, horizontal = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    val longEdge = when (option) {
                                        "UHD" -> 3840
                                        "FHD" -> 1920
                                        "HD" -> 1280
                                        else -> 640
                                    }
                                    val frameSize = when (videoAspectRatio) {
                                        "9:16" -> (longEdge * 9 / 16) to longEdge
                                        "3:4" -> (longEdge * 3 / 4) to longEdge
                                        "1:1" -> longEdge to longEdge
                                        else -> longEdge to (longEdge * 9 / 16)
                                    }
                                    Text(if (option == "UHD") "4K ($videoAspectRatio)" else "$option ($videoAspectRatio)",
                                        color = if (selected) AccentYellow else Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${frameSize.first} × ${frameSize.second}", color = Color.White.copy(alpha = .72f), fontSize = 10.sp, maxLines = 1)
                                    Text(if (draftVideoFps > 0) "$draftVideoFps FPS" else "FPS —",
                                        color = if (selected) AccentYellow else Color.White.copy(alpha = .62f), fontSize = 9.sp, maxLines = 1)
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Frame rate", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                fpsOptions.forEach { fps ->
                                    val enabled = fps in supportedFpsForResolution
                                    val selected = draftVideoFps == fps && enabled
                                    Column(
                                        modifier = Modifier.weight(1f)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(if (selected) AccentYellow else Color.White.copy(alpha = if (enabled) .08f else .035f))
                                            .clickable(enabled = enabled) {
                                                draftVideoFps = fps
                                                videoPopupInteractionTick++
                                            }.padding(horizontal = 5.dp, vertical = 9.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text("$fps", color = if (selected) Color.Black else if (enabled) Color.White else Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            if (enabled) "FPS" else if (availableCameraFpsRanges.none { fps in it.lower..it.upper }) "HP tidak support" else "Terlalu berat",
                                            color = if (selected) Color.Black.copy(alpha = .68f) else Color.Gray,
                                            fontSize = 8.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            when (draftVideoResolution) {
                                "UHD" -> "Ultra HD • Frame rate mengikuti dukungan kamera perangkat."
                                "HD" -> "Resolusi HD • FPS mengikuti kemampuan kamera."
                                "SD" -> "Resolusi SD • FPS mengikuti kemampuan kamera."
                                else -> "Resolusi video • FPS mengikuti kemampuan kamera."
                            },
                            color = Color.White.copy(alpha = .62f), fontSize = 10.sp
                        )
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(AccentYellow)
                                .clickable(enabled = fpsOptions.isNotEmpty() && draftVideoFps in fpsOptions) {
                                    videoResolution = draftVideoResolution
                                    videoFps = draftVideoFps
                                    cameraPreferences.edit()
                                        .putString("video_resolution", videoResolution)
                                        .putInt("video_fps", videoFps)
                                        .apply()
                                    showVideoResolutionPopup = false
                                    showIslandNotice("Pengaturan video diterapkan")
                                }.padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Selesai", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                // Ketukan di luar kapsul menutup popup rasio, flash, atau Settings.
                if (showRatioPopup || showFlashPopup || showTimerPopup || showSettings) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(9f)
                            .background(if (showSettings) Color.Black.copy(alpha = 0.42f) else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (showRatioPopup || showFlashPopup || showTimerPopup) {
                                    // Menutup popup tidak ikut meruntuhkan kapsul eMARK.
                                    showRatioPopup = false
                                    showFlashPopup = false
                                    showTimerPopup = false
                                } else {
                                    showSettings = false

                                }
                            }
                    )
                }






                // Layer scrim berdiri sendiri di belakang kontrol bawah; dial tetap di layer preview transparan.
                if (!showTemplateEditor) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        // Area kontrol bawah tetap menyediakan ruang dan inset navigasi,
                        // tetapi tanpa background, tint, blur, atau border agar preview terlihat penuh.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .height(200.dp)
                        )
                        // Zoom badge + dial melayang di atas panel, di luar Column kontrol bawah.
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 198.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedVisibility(
                                visible = showZoomDial && capsuleMotionPhase == "CLOSED_BRAND",
                                enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220, easing = FastOutSlowInEasing)),
                                exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                            ) {
                                IphoneArcZoomDial(
                                    zoomRatio = zoomRatio,
                                    minZoom = minZoom,
                                    maxZoom = maxZoom,
                                    onZoomChange = { zoomRatio = it.coerceIn(minZoom, maxZoom) },
                                    onPresetSelected = {
                                        zoomRatio = it.coerceIn(minZoom, maxZoom)
                                    },
                                    onOutsidePresetTap = { zoomPresetsExpanded = false },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            AnimatedVisibility(
                                visible = !cameraControlsExpanded && !showFilterPanel,
                                enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220, easing = FastOutSlowInEasing)),
                                exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                            ) {
                                ZoomPresetSelector(
                                    zoomRatio = zoomRatio,
                                    minZoom = minZoom,
                                    maxZoom = maxZoom,
                                    expanded = zoomPresetsExpanded,
                                    onExpandedChange = { zoomPresetsExpanded = it },
                                    onPresetSelected = { zoomRatio = it.coerceIn(minZoom, maxZoom) },
                                    onZoomDrag = { dragAmount ->
                                        val range = (maxZoom - minZoom).coerceAtLeast(0.1f)
                                        zoomRatio = (zoomRatio + (dragAmount / 220f) * range).coerceIn(minZoom, maxZoom)
                                    },
                                    onOpenDial = { showZoomDial = true },
                                    onCloseDial = { showZoomDial = false },
                                    modifier = Modifier
                                        .padding(bottom = 2.dp)
                                        .onGloballyPositioned { zoomPresetBoundsInRoot = it.boundsInRoot() }
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 22.dp)
                                .padding(top = 14.dp, bottom = 55.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                        Spacer(modifier = Modifier.height(12.dp))

                        AnimatedVisibility(
                            visible = showFilterPanel && selectedMode == "PHOTO" && !isCameraReconfigurationBlocked,
                            enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                expandVertically(tween(260, easing = FastOutSlowInEasing), expandFrom = Alignment.Bottom) +
                                scaleIn(initialScale = 0.97f, animationSpec = tween(240, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                                shrinkVertically(
                                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                                    shrinkTowards = Alignment.Bottom
                                ) +
                                scaleOut(
                                    targetScale = 0.97f,
                                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                                )
                        ) {
                            val filterName = when (cameraFilter.preset) {
                                "VIVID" -> "Vivid"
                                "WARM" -> "Hangat"
                                "COOL" -> "Dingin"
                                "MONO" -> "Mono"
                                "FILM" -> "Film"
                                else -> "Asli"
                            }
                            val adjustmentValue = when (selectedFilterAdjustment) {
                                "Suhu" -> cameraFilter.warmth
                                "Warna" -> cameraFilter.tint
                                "Kontras" -> cameraFilter.contrast
                                "Saturasi" -> cameraFilter.saturation
                                else -> cameraFilter.intensity
                            }
                            val adjustmentRange = when (selectedFilterAdjustment) {
                                "Suhu", "Warna" -> -0.3f..0.3f
                                "Kontras" -> 0.7f..1.4f
                                "Saturasi" -> 0f..1.8f
                                else -> 0f..1f
                            }
                            val gradientColors = when (cameraFilter.preset) {
                                "WARM" -> listOf(Color(0xFF57402E), Color(0xFFFFB45E), Color(0xFFFFE5B8))
                                "COOL" -> listOf(Color(0xFF243F68), Color(0xFF5DA6D8), Color(0xFFD5F1FF))
                                "VIVID" -> listOf(Color(0xFF493A8F), Color(0xFF28A879), Color(0xFFFFC247))
                                "MONO" -> listOf(Color(0xFF303030), Color(0xFF929292), Color(0xFFECECEC))
                                "FILM" -> listOf(Color(0xFF493B32), Color(0xFFB18B63), Color(0xFFE6CBA4))
                                else -> listOf(Color(0xFF555B64), Color(0xFFB9C0C8), Color(0xFFFFFFFF))
                            }
                            val applyRulerValue: (Float) -> Unit = { fraction ->
                                val v = adjustmentRange.start + (adjustmentRange.endInclusive - adjustmentRange.start) * fraction.coerceIn(0f, 1f)
                                when (selectedFilterAdjustment) {
                                    "Suhu" -> updateCameraFilter(cameraFilter.copy(warmth = v))
                                    "Warna" -> updateCameraFilter(cameraFilter.copy(tint = v))
                                    "Kontras" -> updateCameraFilter(cameraFilter.copy(contrast = v))
                                    "Saturasi" -> updateCameraFilter(cameraFilter.copy(saturation = v))
                                    else -> updateCameraFilter(cameraFilter.copy(intensity = v))
                                }

                            }
                            val animatedRulerHeight by animateDpAsState(
                                targetValue = if (filterAdjustmentExpanded) 48.dp else 24.dp,
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                label = "filter_ruler_height"
                            )
                            val tickHeightProgress by animateFloatAsState(
                                targetValue = if (filterAdjustmentExpanded) 1f else 0f,
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                label = "filter_tick_height"
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color(0xF2171A20))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                                    .onGloballyPositioned { filterPanelBoundsInRoot = it.boundsInRoot() }
                                    .animateContentSize(tween(260, easing = FastOutSlowInEasing))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(filterName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    if (!cameraFilter.isOriginal) {
                                        Box(
                                            modifier = Modifier
                                                .height(24.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(Color.White.copy(alpha = 0.10f))
                                                .pointerInput(Unit) {
                                                    detectTapGestures(
                                                        onLongPress = { isComparingOriginal = true },
                                                        onPress = {
                                                            try {
                                                                tryAwaitRelease()
                                                            } finally {
                                                                isComparingOriginal = false
                                                            }
                                                        }
                                                    )
                                                }
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Asli", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = filterAdjustmentExpanded,
                                    enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                                    exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) + shrinkVertically(tween(200, easing = FastOutSlowInEasing))
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().height(24.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf("Intensitas", "Suhu", "Warna", "Kontras", "Saturasi").forEach { type ->
                                            val selected = selectedFilterAdjustment == type
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 1.dp)
                                                    .height(24.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .then(if (selected) Modifier.border(1.dp, AccentYellow, RoundedCornerShape(50)) else Modifier)
                                                    .clickable { selectedFilterAdjustment = type },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    type,
                                                    color = if (selected) AccentYellow else Color.White.copy(alpha = 0.78f),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                val adjustmentSpan = (adjustmentRange.endInclusive - adjustmentRange.start).coerceAtLeast(0.0001f)
                                val adjustmentFraction = ((adjustmentValue - adjustmentRange.start) / adjustmentSpan).coerceIn(0f, 1f)
                                val latestAdjustmentFraction by rememberUpdatedState(adjustmentFraction)
                                val latestApplyRulerValue by rememberUpdatedState(applyRulerValue)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .align(Alignment.CenterHorizontally)
                                        .height(animatedRulerHeight)
                                        .clickable(enabled = !filterAdjustmentExpanded) {
                                            filterAdjustmentExpanded = true
                                        }
                                        .pointerInput(selectedFilterAdjustment, filterAdjustmentExpanded) {
                                            var dragStartFraction = latestAdjustmentFraction
                                            var totalDrag = 0f
                                            detectHorizontalDragGestures(
                                                onDragStart = {
                                                    dragStartFraction = latestAdjustmentFraction
                                                    totalDrag = 0f
                                                    if (!filterAdjustmentExpanded) filterAdjustmentExpanded = true
                                                },
                                                onHorizontalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    totalDrag += dragAmount
                                                    // Dial bergerak relatif terhadap titik awal gesture,
                                                    // sehingga tick terus mengalir di bawah indikator tengah.
                                                    val fraction = (dragStartFraction +
                                                        totalDrag / (size.width * 0.8f)).coerceIn(0f, 1f)
                                                    latestApplyRulerValue(fraction)
                                                }
                                            )
                                        }
                                ) {
                                    val centerY = size.height * 0.52f
                                    val tickSpacing = 8.dp.toPx()
                                    val centerIndex = adjustmentFraction * 120f
                                    val firstTick = kotlin.math.floor(centerIndex - size.width / (2f * tickSpacing)).toInt() - 1
                                    val lastTick = kotlin.math.ceil(centerIndex + size.width / (2f * tickSpacing)).toInt() + 1
                                    for (index in firstTick..lastTick) {
                                        val x = size.width / 2f + (index - centerIndex) * tickSpacing
                                        if (x < -tickSpacing || x > size.width + tickSpacing) continue
                                        val major = index % 5 == 0
                                        val center = kotlin.math.abs(index - centerIndex) < 0.18f
                                        val tickHeight = when {
                                             major -> size.height * (0.48f + 0.30f * tickHeightProgress)
                                             else -> size.height * (0.20f + 0.18f * tickHeightProgress)
                                         }
                                        drawLine(
                                            brush = Brush.horizontalGradient(gradientColors),
                                            start = Offset(x, centerY - tickHeight / 2f),
                                            end = Offset(x, centerY + tickHeight / 2f),
                                            strokeWidth = if (center) 3.5f else if (major) 2.2f else 1.35f
                                        )
                                    }
                                    drawLine(
                                        color = Color.White,
                                        start = Offset(size.width / 2f, 0f),
                                        end = Offset(size.width / 2f, size.height),
                                        strokeWidth = 2.5f
                                    )
                                }

                                AnimatedVisibility(
                                    visible = !filterAdjustmentExpanded,
                                    enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                                    exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) + shrinkVertically(tween(200, easing = FastOutSlowInEasing))
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 44.dp, height = 76.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White.copy(alpha = 0.10f))
                                                .clickable { updateCameraFilter(CameraFilterConfig()) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Reset filter", tint = Color.White, modifier = Modifier.size(21.dp))
                                        }
                                        listOf(
                                            "ORIGINAL" to Color(0xFF777777),
                                            "VIVID" to Color(0xFF4D956D),
                                            "WARM" to Color(0xFFB97848),
                                            "COOL" to Color(0xFF5687B5),
                                            "MONO" to Color(0xFF777777),
                                            "FILM" to Color(0xFF90765A)
                                        ).forEach { item ->
                                            val selected = cameraFilter.preset == item.first
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(if (selected) 2.dp else 1.dp, if (selected) AccentYellow else Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                                                    .clickable { updateCameraFilter(cameraFilter.copy(preset = item.first)) }
                                                    .padding(3.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Box(
                                                    Modifier.fillMaxWidth().height(55.dp).clip(RoundedCornerShape(7.dp)).background(item.second)
                                                ) {
                                                    val sample = filterPreviewBitmap
                                                     val matrix = remember(item.first) { cameraFilterMatrix(CameraFilterConfig(preset = item.first)).array }
                                                     AnimatedContent(
                                                         targetState = sample,
                                                         transitionSpec = {
                                                             fadeIn(tween(120, easing = FastOutSlowInEasing)) togetherWith
                                                                 fadeOut(tween(120, easing = FastOutSlowInEasing))
                                                         },
                                                         label = "filter_live_frame_${item.first}"
                                                     ) { frame ->
                                                         if (frame != null && !frame.isRecycled) {
                                                             Image(
                                                                 bitmap = frame.asImageBitmap(),
                                                                 contentDescription = "Live filter preview",
                                                                 contentScale = ContentScale.Crop,
                                                                 colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(matrix)),
                                                                 modifier = Modifier.fillMaxSize()
                                                             )
                                                         } else {
                                                             Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                                 Text("eM", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                                             }
                                                         }
                                                     }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!isCameraReconfigurationBlocked && !showFilterPanel) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                ModeSelectorLiquidGlass(
                                    selectedMode = selectedMode,
                                    onModeSelected = {
                                        if (isCameraReconfigurationBlocked) {
                                            showIslandNotice(if (isPreparingVideo) "Tunggu persiapan video selesai sebelum ganti mode" else "Hentikan rekaman dulu sebelum ganti mode")
                                            return@ModeSelectorLiquidGlass
                                        }
                                        if (countdownIsActive) cancelPhotoCountdown()
                                        if (it != "PHOTO") {
                                            showRatioPopup = false
                                            if (nightModeEnabled) {
                                                nightModeEnabled = false
                                                showIslandNotice("Mode malam dimatikan")
                                            }
                                        }
                                        selectedMode = it
                                        val neutralZoom = 1.0f
                                        zoomRatio = neutralZoom
                                        zoomRatioStateHolder.floatValue = neutralZoom
                                        showZoomDial = false
                                        zoomPresetsExpanded = false
                                    },
                                    rotationDegrees = animatedControlRotationDegrees
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Galeri — shutter — alih kamera berada pada satu garis horizontal.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoundControl(
                                symbol = if (isRecordingPaused) "resume" else "pause",
                                active = false,
                                size = 46,
                                rotationDegrees = animatedControlRotationDegrees,
                                onClick = { if (isRecording) toggleVideoPause() else if (!isPreparingVideo) openGallery() },
                                onLongClick = { if (!isCameraReconfigurationBlocked) editLatestMedia() },
                                gallery = !isCameraReconfigurationBlocked,
                                thumbnail = latestThumbBitmap
                            )
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, Color.White, CircleShape)
                                    .padding(5.dp)
                                    .clip(CircleShape)
                                    .background(if (selectedMode == "VIDEO") Color(0xFFE53945) else Color.White)
                                    .clickable {
                                        if (selectedMode == "VIDEO") toggleVideoRecording()
                                        else requestPhotoCapture()
                                    }
                            )
                            if (!isCameraReconfigurationBlocked) RoundControl(
                                symbol = "switch",
                                active = false,
                                size = 46,
                                rotationDegrees = animatedControlRotationDegrees,
                                onClick = {
                                    if (countdownIsActive) cancelPhotoCountdown()
                                    if (!useFrontCamera && nightModeEnabled) {
                                        showIslandNotice("Mode malam dimatikan untuk kamera depan")
                                    }
                                    flipCameraTo(!useFrontCamera)
                                }
                            ) else Spacer(modifier = Modifier.size(46.dp))
                        }
                        }
                    }
                }

                // Pengaturan Liquid Glass berada di atas preview; rasio tetap memakai kartu melayang tersendiri.
                AnimatedVisibility(
                    visible = showSettings && !showTemplateEditor,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(12f)
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                ) {
                    CameraQuickSettingsCard(
                        previewView = previewView,
                        granted = granted,
                        cameraInstance = cameraInstance,
                        cameraBindVersion = cameraBindVersion,
                        isCameraFlipAnimating = isCameraFlipAnimating,
                        zoomRatio = zoomRatio,
                        minZoom = minZoom,
                        maxZoom = maxZoom,
                        onZoomChange = { value ->
                            zoomRatioStateHolder.floatValue = value.coerceIn(minZoom, maxZoom)
                        },
                        onCapturePhoto = { requestStudioPhotoCapture() },
                        resolution = photoResolution,
                        availableResolutions = availablePhotoResolutions,
                        onResolutionChange = { selected ->
                            photoResolution = selected
                            cameraPreferences.edit().putString("photo_resolution", selected).apply()
                        },
                        isWatermarkEnabled = wmConfig.enabled,
                        onWatermarkToggle = { enabled ->
                            updateWatermark { it.copy(enabled = enabled) }
                        },
                        onOpenWatermarkEditor = {
                            showSettings = false
                            showTemplateEditor = true
                        },
                        isGpsWeatherEnabled = wmConfig.coordEnabled || wmConfig.weatherEnabled,
                        onGpsWeatherToggle = { enabled ->
                            updateWatermark {
                                it.copy(
                                    coordEnabled = enabled,
                                    weatherEnabled = enabled,
                                    addressEnabled = enabled || it.addressEnabled
                                )
                            }
                            if (enabled) refreshWatermarkLocation()
                        },
                        isShutterSoundEnabled = shutterSoundEnabled,
                        onShutterSoundToggle = { enabled ->
                            shutterSoundEnabled = enabled
                            cameraPreferences.edit().putBoolean("shutter_sound_enabled", enabled).apply()
                        },
                        isMirrorSelfieEnabled = mirrorSelfieEnabled,
                        onMirrorSelfieToggle = { enabled ->
                            mirrorSelfieEnabled = enabled
                            cameraPreferences.edit().putBoolean("mirror_selfie_enabled", enabled).apply()
                        },
                        tickerConfig = textTickerConfig,
                        onTickerConfigChange = { updated -> updateTextTicker { updated } },
                        cameraFilter = cameraFilter,
                        onCameraFilterChange = { updateCameraFilter(it) },
                        onDismiss = { showSettings = false }
                    )
                }

                }

                // Overlay Editor Template Watermark (seperti layar "Edit template" dengan pratinjau di atas)
                AnimatedVisibility(
                    visible = islandNotice != null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(40f)
                        .statusBarsPadding()
                        .padding(top = 32.dp, start = 22.dp, end = 22.dp),
                    enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.88f, animationSpec = tween(220, easing = FastOutSlowInEasing)) + expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 0.92f, animationSpec = tween(180, easing = FastOutSlowInEasing)) + shrinkVertically(animationSpec = tween(180, easing = FastOutSlowInEasing))
                ) {
                    val noticeColor = when (islandNoticeKind) {
                        "SUCCESS" -> Color(0xFF35C879)
                        "WARNING" -> Color(0xFFFFC247)
                        "ERROR" -> Color(0xFFFF5A62)
                        else -> Color(0xFF70B7FF)
                    }
                    Row(
                        modifier = Modifier
                            .widthIn(min = 120.dp, max = 280.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xF0181A1F))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(noticeColor)
                        )
                        Text(
                            text = islandNotice.orEmpty(),
                            color = Color.White,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showTemplateEditor,
                    modifier = Modifier.fillMaxSize().zIndex(15f),
                    enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) + slideInVertically(animationSpec = tween(240, easing = FastOutSlowInEasing)) { it / 3 },
                    exit = fadeOut(tween(200, easing = FastOutSlowInEasing)) + slideOutVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) { it / 3 }
                ) {
                    WatermarkTemplateEditorOverlay(
                        previewView = previewView,
                        config = wmConfig,
                        processedLogo = processedLogoBitmap,
                        currentTimeMillis = currentTimeMillis,
                        photoCode = previewPhotoCode,
                        isFetchingLocation = isFetchingLocation,
                        onUpdateConfig = ::updateWatermark,
                        onRefreshLocation = ::refreshWatermarkLocation,
                        onOpenAddLogo = {
                            showLogoStudio = false
                            showAddLogoScreen = true
                        },
                        onOpenLogoStudio = { showLogoStudio = true },
                        onClose = { closeTemplateEditor() }
                    )
                }
            }
        }

        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF101010)),
                contentAlignment = Alignment.Center
            ) {
                Text("Izin kamera diperlukan untuk membuka eMARK", color = Color.White)
            }
        }
    }
}

@Composable
private fun RecordingStatusPill(
    isRecording: Boolean,
    elapsedSeconds: Int,
    dotAlpha: Float
) {
    val hours = elapsedSeconds / 3600
    val minutes = (elapsedSeconds % 3600) / 60
    val seconds = elapsedSeconds % 60
    val timerLabel = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)

    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(50))
            .background(BrandRed)
            .padding(horizontal = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (isRecording) 8.dp else 7.dp)
                .alpha(if (isRecording) dotAlpha else 0.9f)
                .background(Color.White, CircleShape)
        )
        Text(
            text = if (isRecording) timerLabel else "REC",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.35.sp
        )
    }
}


@Composable
private fun SafeTapFocus(
    previewView: PreviewView,
    camera: Camera?,
    previewCoordinates: LayoutCoordinates?,
    camera2Engine: Camera2Engine? = null,
    camera2ZoomRatio: Float = 1f,
    camera2MinZoomRatio: Float = 1f,
    camera2MaxZoomRatio: Float = 1f,
    camera2ExposureRange: android.util.Range<Int>? = null,
    onCamera2ZoomChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
    previewSwipeEnabled: Boolean = true,
    onPreviewSwipe: (CameraTouchArbitrator.SwipeAxis, Float, Float) -> Unit
) {
    val uiSession = remember { AeAfUiSession() }
    var exposureIndex by remember(camera) {
        mutableIntStateOf(camera?.cameraInfo?.exposureState?.exposureCompensationIndex ?: 0)
    }
    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    var overlayCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestPreviewCoordinates by rememberUpdatedState(previewCoordinates)
    val latestOverlayCoordinates by rememberUpdatedState(overlayCoordinates)
    val latestCamera2Engine by rememberUpdatedState(camera2Engine)
    val latestCamera2Zoom by rememberUpdatedState(camera2ZoomRatio)
    val latestCamera2MinZoom by rememberUpdatedState(camera2MinZoomRatio)
    val latestCamera2MaxZoom by rememberUpdatedState(camera2MaxZoomRatio)
    val latestOnCamera2ZoomChange by rememberUpdatedState(onCamera2ZoomChange)
    var exposureBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var exposurePointBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val exposureRange = camera?.cameraInfo?.exposureState?.exposureCompensationRange ?: camera2ExposureRange
    val latestExposureBounds by rememberUpdatedState(exposureBounds)
    val latestExposurePointBounds by rememberUpdatedState(exposurePointBounds)
    val latestRootPosition by rememberUpdatedState(rootPosition)
    val latestExposureIndex by rememberUpdatedState(exposureIndex)
    val latestOnPreviewSwipe by rememberUpdatedState(onPreviewSwipe)
    val latestPreviewSwipeEnabled by rememberUpdatedState(previewSwipeEnabled)
    val aeAfPreviewController = remember(previewView) { AeAfPreviewController(previewView) }
    val density = LocalDensity.current

    fun focusAtPreviewPoint(currentCamera: Camera?, point: Offset, lock: Boolean, onResult: (Boolean) -> Unit) {
        if (currentCamera != null) {
            aeAfPreviewController.focusAt(currentCamera, point, lock = lock) { onResult(it) }
        } else {
            val engine = latestCamera2Engine ?: return
            val preview = latestPreviewCoordinates ?: return
            if (preview.size.width <= 0 || preview.size.height <= 0) return
            engine.focusAt(
                (point.x / preview.size.width).coerceIn(0f, 1f),
                (point.y / preview.size.height).coerceIn(0f, 1f),
                preview.size.width,
                preview.size.height
            )
            onResult(true)
        }
    }

    LaunchedEffect(camera, camera2Engine) {
        aeAfPreviewController.onCameraChanged()
        uiSession.onCameraChanged()
        exposurePointBounds = null
        exposureIndex = camera?.cameraInfo?.exposureState?.exposureCompensationIndex ?: 0
    }

    // Long-press lock tidak memakai timer; tap biasa tetap menyembunyikan overlay setelah 3 detik.
    LaunchedEffect(uiSession.showUi, uiSession.focusUiRequest, uiSession.focusLocked) {
        if (uiSession.showUi && !uiSession.focusLocked) {
            delay(3_000L)
            uiSession.hide()
        } else if (!uiSession.showUi) {
            aeAfPreviewController.clearInteraction()
            exposureBounds = null
            exposurePointBounds = null
            uiSession.setExposurePoint(null)
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned {
                rootPosition = it.positionInRoot()
                overlayCoordinates = it
            }
            .pointerInput(camera, camera2Engine, previewView, exposureRange) {
                val pointerEventCollector = CameraPointerEventCollector(this)
                val slop = viewConfiguration.touchSlop
                val swipeThreshold = with(density) { 55.dp.toPx() }
                // Camera focus gesture contract: tap < 500 ms, AF/AE lock >= 500 ms.
                val longPressTimeout = 500L
                fun mapFocusPointToPreview(point: Offset): Offset? {
                    val overlay = latestOverlayCoordinates ?: return null
                    val preview = latestPreviewCoordinates ?: return null
                    if (!overlay.isAttached || !preview.isAttached) return null
                    return PreviewMeteringPointMapper.mapPoint(
                        point = point,
                        previewWidth = preview.size.width,
                        previewHeight = preview.size.height
                    ) { overlayPoint ->
                        preview.localPositionOf(overlay, overlayPoint)
                    }
                }
                pointerEventCollector.collectGestures {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val currentCamera = camera
                    val startRoot = down.position + latestRootPosition
                    val sliderHit = latestExposureBounds?.contains(startRoot) == true
                    val exposurePointHit = latestExposurePointBounds?.contains(startRoot) == true
                    val touchDispatcher = CameraTouchEventDispatcher(
                        touchSlopPx = slop,
                        swipeThresholdPx = swipeThreshold,
                        longPressTimeoutMs = longPressTimeout
                    )
                    val actionRouter = CameraPreviewGestureActionRouter(touchDispatcher)
                    touchDispatcher.down(
                        down.id.value,
                        down.position.x, down.position.y, down.uptimeMillis,
                        startedOnExposureSlider = sliderHit && (currentCamera != null || latestCamera2Engine != null) && exposureRange != null,
                        startedOnExposurePoint = !sliderHit && exposurePointHit && currentCamera != null
                    )
                    try {
                    if (sliderHit && (currentCamera != null || latestCamera2Engine != null) && exposureRange != null) {
                        val stepPx = with(density) { 18.dp.toPx() }
                        touchDispatcher.beginExposure(
                            initialIndex = latestExposureIndex,
                            lowerBound = exposureRange.lower,
                            upperBound = exposureRange.upper,
                            stepSizePx = stepPx
                        )
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            touchDispatcher.updatePointers(event.changes.filter { it.pressed }.map { it.id.value })
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change?.pressed == true) {
                                actionRouter.dispatchExposure(change.positionChange().y) { next ->
                                    exposureIndex = next
                                    if (currentCamera != null) {
                                        aeAfPreviewController.setExposureCompensation(currentCamera, next)
                                    } else {
                                        latestCamera2Engine?.setExposureCompensation(next)
                                    }
                                }
                            }
                            // EV owns the complete pointer sequence, including a second finger.
                            event.changes.forEach { it.consume() }
                            if (event.changes.none { it.pressed }) break
                        }
                        touchDispatcher.finishExposure()
                        touchDispatcher.finish(down.uptimeMillis + longPressTimeout)
                    } else if (exposurePointHit && currentCamera != null) {
                        var movedExposurePoint = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            touchDispatcher.updatePointers(event.changes.filter { it.pressed }.map { it.id.value })
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change?.pressed == true) {
                                val decision = touchDispatcher.move(
                                    change.id.value,
                                    change.position.x,
                                    change.position.y
                                )
                                actionRouter.dispatchExposurePoint(decision) {
                                    mapFocusPointToPreview(change.position)?.let { previewPoint ->
                                        uiSession.setExposurePoint(change.position)
                                        aeAfPreviewController.moveExposurePoint(previewPoint)
                                        movedExposurePoint = true
                                    }
                                }
                            }
                            // AE handle owns the complete sequence; it cannot become pinch or preview swipe.
                            event.changes.forEach { it.consume() }
                            if (event.changes.none { it.pressed }) break
                        }
                        if (movedExposurePoint) {
                            aeAfPreviewController.startSeparatedFocus(currentCamera, lock = uiSession.focusLocked) {
                                uiSession.setFocusResult(it)
                            }
                        } else {
                            // A tap on the AE handle remains a normal refocus gesture;
                            // only a real drag separates the AE metering point.
                            uiSession.beginFocus(down.position)
                            mapFocusPointToPreview(down.position)?.let { previewPoint ->
                                uiSession.setExposurePoint(down.position)
                                focusAtPreviewPoint(currentCamera, previewPoint, lock = false) { uiSession.setFocusResult(it) }
                            }
                        }
                        touchDispatcher.finish(down.uptimeMillis + longPressTimeout)
                    } else {
                        uiSession.beginFocus(down.position)
                        var finished = false
                        var longPressClaimed = false
                        var lastEventTime = down.uptimeMillis
                        val systemInsets = androidx.core.view.ViewCompat
                            .getRootWindowInsets(previewView)
                            ?.getInsets(WindowInsetsCompat.Type.systemGestures())
                        val windowWidth = previewView.rootView.width.toFloat()
                        val windowHeight = previewView.rootView.height.toFloat()
                        val overlayWindowOrigin = latestOverlayCoordinates
                            ?.takeIf { it.isAttached }
                            ?.localToWindow(Offset.Zero) ?: Offset.Zero
                        val gestureInsets = if (systemInsets != null) {
                            PreviewGestureInsetsMapper.map(
                                overlayWindowOrigin = overlayWindowOrigin,
                                overlayWidth = size.width.toFloat(),
                                overlayHeight = size.height.toFloat(),
                                windowWidth = windowWidth,
                                windowHeight = windowHeight,
                                systemLeft = systemInsets.left.toFloat(),
                                systemRight = systemInsets.right.toFloat(),
                                systemBottom = systemInsets.bottom.toFloat()
                            )
                        } else PreviewGestureInsetsMapper.Insets(0f, 0f, 0f)
                        touchDispatcher.beginPreviewSwipe(
                            startX = down.position.x,
                            startY = down.position.y,
                            width = size.width.toFloat(),
                            height = size.height.toFloat(),
                            leftInset = gestureInsets.left,
                            rightInset = gestureInsets.right,
                            bottomInset = gestureInsets.bottom,
                            enabled = latestPreviewSwipeEnabled
                        )

                        val longPressDeadline = down.uptimeMillis + longPressTimeout
                        fun claimLongPress(): Boolean {
                            val decision = touchDispatcher.longPress(longPressDeadline)
                            return actionRouter.dispatchFocus(
                                decision,
                                onTap = {},
                                onLock = {
                                    // Claim the sequence even if the camera was rebound or detached.
                                    longPressClaimed = true
                                    if (currentCamera != null || latestCamera2Engine != null) {
                                        uiSession.lockFocus()
                                        mapFocusPointToPreview(down.position)?.let { point ->
                                            uiSession.setExposurePoint(down.position)
                                            focusAtPreviewPoint(currentCamera, point, lock = true) { uiSession.setFocusResult(it) }
                                        }
                                    }
                                }
                            )
                        }
                        while (!finished && !longPressClaimed) {
                            val event = if (touchDispatcher.owner == CameraTouchArbitrator.Owner.PENDING) {
                                val remainingLongPress = (longPressDeadline - lastEventTime).coerceAtLeast(1L)
                                withTimeoutOrNull(remainingLongPress) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                }
                            } else {
                                awaitPointerEvent(PointerEventPass.Initial)
                            }
                            if (event == null) {
                                claimLongPress()
                                continue
                            }

                            val active = event.changes.filter { it.pressed }
                            lastEventTime = event.changes.maxOfOrNull { it.uptimeMillis } ?: lastEventTime
                            // Resolve the deadline from event uptime before a late move or
                            // second pointer can claim swipe/pinch ownership.
                            if (touchDispatcher.owner == CameraTouchArbitrator.Owner.PENDING &&
                                lastEventTime >= longPressDeadline && claimLongPress()
                            ) {
                                event.changes.forEach { it.consume() }
                                if (active.isEmpty()) {
                                    touchDispatcher.finish(lastEventTime)
                                    finished = true
                                }
                                continue
                            }
                            val pointerTransition = touchDispatcher.updatePointers(active.map { it.id.value })
                            if (active.size >= 2) {
                                val claim = pointerTransition
                                if (claim.action == CameraTouchArbitrator.Action.PINCH_START) {
                                    uiSession.hide()
                                    touchDispatcher.beginPinch((active[0].position - active[1].position).getDistance())
                                }
                                if (touchDispatcher.owner == CameraTouchArbitrator.Owner.PINCH) {
                                    val span = (active[0].position - active[1].position).getDistance()
                                    val state = currentCamera?.cameraInfo?.zoomState?.value
                                    val hasCamera2 = latestCamera2Engine != null
                                    if (state != null || hasCamera2) {
                                        actionRouter.dispatchPinch(
                                            span = span,
                                            currentZoomRatio = state?.zoomRatio ?: latestCamera2Zoom,
                                            minZoomRatio = state?.minZoomRatio ?: latestCamera2MinZoom,
                                            maxZoomRatio = state?.maxZoomRatio ?: latestCamera2MaxZoom
                                        ) { nextZoom ->
                                            if (currentCamera != null) {
                                                currentCamera.cameraControl.setZoomRatio(nextZoom)
                                                zoomRatioStateHolder.floatValue = nextZoom
                                            } else {
                                                latestCamera2Engine?.setZoomRatio(nextZoom)
                                                latestOnCamera2ZoomChange(nextZoom)
                                            }
                                        }
                                    }
                                    event.changes.forEach { it.consume() }
                                } else if (touchDispatcher.owner == CameraTouchArbitrator.Owner.FOCUS_LOCK ||
                                    touchDispatcher.owner == CameraTouchArbitrator.Owner.PREVIEW_SWIPE
                                ) {
                                    event.changes.forEach { it.consume() }
                                }
                            } else if (active.size == 1) {
                                if (touchDispatcher.owner == CameraTouchArbitrator.Owner.PINCH_FINISHED) {
                                    touchDispatcher.endPinch()
                                }
                                val change = active.first()
                                val decision = touchDispatcher.move(change.id.value, change.position.x, change.position.y)
                                if (actionRouter.dispatchPreviewSwipe(decision) { axis, deltaX, deltaY ->
                                        latestOnPreviewSwipe(axis, deltaX, deltaY)
                                    }) {
                                    change.consume()
                                } else if (touchDispatcher.owner == CameraTouchArbitrator.Owner.PINCH_FINISHED ||
                                    (touchDispatcher.owner == CameraTouchArbitrator.Owner.PREVIEW_SWIPE &&
                                        touchDispatcher.previewSwipeEligible)
                                ) {
                                    // Keep the claimed gesture from leaking to another pointer recognizer.
                                    change.consume()
                                }
                            } else {
                                val result = touchDispatcher.finish(lastEventTime)
                                if (currentCamera != null || latestCamera2Engine != null) {
                                    actionRouter.dispatchFocus(
                                        result,
                                        onTap = {
                                            mapFocusPointToPreview(down.position)?.let { previewPoint ->
                                                uiSession.setExposurePoint(down.position)
                                                focusAtPreviewPoint(currentCamera, previewPoint, lock = false) { uiSession.setFocusResult(it) }
                                            }
                                        },
                                        onLock = {
                                            uiSession.lockFocus()
                                            mapFocusPointToPreview(down.position)?.let { previewPoint ->
                                                uiSession.setExposurePoint(down.position)
                                                focusAtPreviewPoint(currentCamera, previewPoint, lock = true) { uiSession.setFocusResult(it) }
                                            }
                                        }
                                    )
                                }
                                finished = true
                            }
                        }

                        if (longPressClaimed && !finished) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                // A focus lock owns all pointers until the complete sequence ends.
                                touchDispatcher.updatePointers(event.changes.filter { it.pressed }.map { it.id.value })
                                event.changes.forEach { it.consume() }
                                if (event.changes.none { it.pressed }) break
                            }
                            touchDispatcher.finish(lastEventTime)
                        } else if (!finished) {
                            // A cancelled/incomplete stream must not retain gesture ownership.
                            touchDispatcher.cancel()
                        }
                    }
                    } finally {
                        // Also runs when pointerInput is cancelled by camera changes or composable disposal.
                        touchDispatcher.cancel()
                    }
                }
            }
    ) {
        AeAfOverlay(
            showUi = uiSession.showUi,
            tapPosition = uiSession.tapPos,
            focusSuccess = uiSession.focusSuccess,
            exposurePoint = uiSession.exposurePointOverlay,
            exposureIndex = exposureIndex,
            exposureLower = exposureRange?.lower,
            exposureUpper = exposureRange?.upper,
            onExposureBoundsChanged = { exposureBounds = it },
            onExposurePointBoundsChanged = { exposurePointBounds = it },
            modifier = Modifier.fillMaxSize()
        )
    }
}


@Composable
private fun TextTickerSettingsSection(
    config: TextTickerConfig,
    onConfigChange: (TextTickerConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EMarkVectorIcon("marquee-text", Color.White, 18) { SettingsIcon(kind = "text", size = 18) }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Teks Berjalan", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Tampil di luar kartu Tambah Template", color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = { onConfigChange(config.copy(enabled = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ScreenBlack,
                    checkedTrackColor = AccentYellow,
                    uncheckedThumbColor = Color.LightGray,
                    uncheckedTrackColor = Color(0xFF2C2F36),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
        if (config.enabled) {
            OutlinedTextField(
                value = config.text,
                onValueChange = { onConfigChange(config.copy(text = it.take(120))) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Isi teks") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = AccentYellow,
                    focusedLabelColor = AccentYellow,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.72f),
                    focusedBorderColor = AccentYellow,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.38f)
                )
            )
            Text("Warna teks", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(0xFFFFFFFFL, 0xFFFFD54FL, 0xFF80DEEAL, 0xFFFF8A80L, 0xFFB39DDBL).forEach { hex ->
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                if (config.colorHex == hex) 2.dp else 1.dp,
                                if (config.colorHex == hex) AccentYellow else Color.White.copy(alpha = 0.35f),
                                CircleShape
                            )
                            .clickable { onConfigChange(config.copy(colorHex = hex)) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gaya", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
                listOf(false to "Normal", true to "Bold").forEach { (bold, label) ->
                    Box(
                        modifier = Modifier.clip(CircleShape)
                            .background(if (config.bold == bold) AccentYellow else Color.White.copy(alpha = 0.10f))
                            .clickable { onConfigChange(config.copy(bold = bold)) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(label, color = if (config.bold == bold) ScreenBlack else Color.White, fontSize = 11.sp,
                            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            Text("Ukuran · ${config.size} sp", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
            Slider(
                value = config.size.toFloat(),
                onValueChange = { onConfigChange(config.copy(size = it.roundToInt().coerceIn(10, 22))) },
                valueRange = 10f..22f,
                steps = 11,
                colors = SliderDefaults.colors(thumbColor = AccentYellow, activeTrackColor = AccentYellow)
            )
            Text("Kecepatan", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
            Slider(
                value = config.speed.toFloat(),
                onValueChange = { onConfigChange(config.copy(speed = it.roundToInt().coerceIn(1, 10))) },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = AccentYellow, activeTrackColor = AccentYellow)
            )
        }
    }
}

@Composable
private fun TemplateTickerLine(config: TextTickerConfig, modifier: Modifier = Modifier) {
    if (!config.enabled || config.text.isBlank()) return
    var visibleCharacters by remember(config.text) { mutableIntStateOf(0) }
    LaunchedEffect(config.text, config.speed) {
        visibleCharacters = 0
        val typingDelay = (115L - config.speed * 9L).coerceAtLeast(25L)
        while (true) {
            while (visibleCharacters < config.text.length) {
                delay(typingDelay)
                visibleCharacters++
            }
            delay(900L)
            visibleCharacters = 0
        }
    }
    Box(
        modifier = modifier.fillMaxWidth().height(32.dp).clipToBounds(),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = config.text.take(visibleCharacters) + "|",
            color = Color(config.colorHex),
            fontSize = config.size.sp,
            fontWeight = if (config.bold) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TemplateTickerBrandPill(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "eMARK • Capture every moment • Your identity",
            color = Color.White.copy(alpha = 0.94f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun LogoStudioTickSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    gradientColors: List<Color>,
    expanded: Boolean,
    onExpand: () -> Unit,
    onValueChange: (Float) -> Unit
) {
    val span = (range.endInclusive - range.start).coerceAtLeast(0.0001f)
    val fraction = ((value.coerceIn(range.start, range.endInclusive) - range.start) / span).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    var dragStartedOnThumb by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestRange by rememberUpdatedState(range)
    val hapticFeedback = androidx.compose.ui.platform.LocalHapticFeedback.current
    LaunchedEffect(fraction) { if (!dragging) dragFraction = fraction }
    val displayedFraction by animateFloatAsState(
        targetValue = if (dragging) dragFraction else fraction,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
        label = "studio_filter_tick_position"
    )
    Canvas(
        modifier = Modifier.fillMaxWidth().height(if (expanded) 48.dp else 24.dp)
            .pointerInput(range, expanded) {
                detectTapGestures { if (!expanded) onExpand() }
            }
            .pointerInput(range, expanded) {
                detectHorizontalDragGestures(
                    onDragStart = { point ->
                        val hitRadius = 16.dp.toPx()
                        dragStartedOnThumb = expanded && kotlin.math.abs(point.x - size.width / 2f) <= hitRadius
                        if (dragStartedOnThumb) {
                            dragging = true
                            hapticFeedback.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (dragStartedOnThumb) {
                            change.consume()
                            dragFraction = (dragFraction + dragAmount / size.width).coerceIn(0f, 1f)
                            latestOnValueChange(latestRange.start + (latestRange.endInclusive - latestRange.start) * dragFraction)
                        }
                    },
                    onDragEnd = { dragging = false; dragStartedOnThumb = false },
                    onDragCancel = { dragging = false; dragStartedOnThumb = false }
                )
            }
    ) {
        val tickSpacing = 8.dp.toPx()
        val centerIndex = displayedFraction * 100f
        val firstTick = kotlin.math.floor(centerIndex - size.width / (2f * tickSpacing)).toInt() - 1
        val lastTick = kotlin.math.ceil(centerIndex + size.width / (2f * tickSpacing)).toInt() + 1
        val centerY = size.height * 0.52f
        val tickBrush = Brush.horizontalGradient(gradientColors, startX = 0f, endX = size.width)
        for (index in firstTick..lastTick) {
            val x = size.width / 2f + (index - centerIndex) * tickSpacing
            if (x < -tickSpacing || x > size.width + tickSpacing) continue
            val major = index % 5 == 0
            val center = kotlin.math.abs(index - centerIndex) < 0.18f
            val proximity = (1f - kotlin.math.abs(index - centerIndex)).coerceIn(0f, 1f)
            val baseHeight = if (major) size.height * 0.72f else size.height * 0.36f
            val tickHeight = baseHeight * (0.82f + proximity * 0.18f)
            drawLine(
                brush = tickBrush,
                start = Offset(x, centerY - tickHeight / 2f),
                end = Offset(x, centerY + tickHeight / 2f),
                strokeWidth = if (center) 3.2f else if (major) 2.1f else 1.3f,
                cap = StrokeCap.Round
            )
        }
        drawLine(color = Color.White.copy(alpha = 0.55f), start = Offset(size.width / 2f, 1.dp.toPx()), end = Offset(size.width / 2f, size.height - 1.dp.toPx()), strokeWidth = 2.2f, cap = StrokeCap.Round)
        drawCircle(color = AccentYellow, radius = 14.dp.toPx(), center = Offset(size.width / 2f, centerY))
        drawCircle(color = Color(0xFF202329), radius = 5.dp.toPx(), center = Offset(size.width / 2f, centerY))
    }
}


@Composable
private fun CameraQuickSettingsCard(
    previewView: PreviewView,
    granted: Boolean,
    cameraInstance: Camera?,
    cameraBindVersion: Int,
    isCameraFlipAnimating: Boolean,
    zoomRatio: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChange: (Float) -> Unit,
    onCapturePhoto: () -> Unit,
    resolution: String,
    availableResolutions: List<String>,
    onResolutionChange: (String) -> Unit,
    isWatermarkEnabled: Boolean,
    onWatermarkToggle: (Boolean) -> Unit,
    onOpenWatermarkEditor: () -> Unit,
    isGpsWeatherEnabled: Boolean,
    onGpsWeatherToggle: (Boolean) -> Unit,
    isShutterSoundEnabled: Boolean,
    onShutterSoundToggle: (Boolean) -> Unit,
    isMirrorSelfieEnabled: Boolean,
    onMirrorSelfieToggle: (Boolean) -> Unit,
    tickerConfig: TextTickerConfig,
    onTickerConfigChange: (TextTickerConfig) -> Unit,
    cameraFilter: CameraFilterConfig,
    onCameraFilterChange: (CameraFilterConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    val resolutionDescriptions = mapOf(
        "8MP" to "Hemat memori",
        "12MP" to "Seimbang",
        "48MP" to "Paling detail"
    )

    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                topColor = Color(0xEB24272D),
                bottomColor = Color(0xEB15171B)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
            .heightIn(max = 620.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        // Header: tombol kembali dan tutup sama-sama menutup kartu, tanpa membuat layar baru.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SettingsIcon(kind = "back", size = 18)
                }
                Text(
                    text = "Pengaturan",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .liquidGlassSurface(shape = CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                SettingsIcon(kind = "close", size = 14)
            }
        }


        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Resolusi Foto",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(9.dp))
        if (availableResolutions.isEmpty()) {
            Text(
                "Resolusi asli belum terbaca dari kamera. Mode otomatis digunakan.",
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 11.sp
            )
        } else Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availableResolutions.forEach { option ->
                val selected = option == resolution
                Column(
                    modifier = Modifier
                        .widthIn(min = 88.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) AccentYellow.copy(alpha = 0.14f)
                            else Color.White.copy(alpha = 0.055f)
                        )
                        .border(
                            width = if (selected) 1.3.dp else 1.dp,
                            color = if (selected) AccentYellow else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onResolutionChange(option) }
                        .padding(horizontal = 4.dp, vertical = 13.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = option.substringBefore(" · "),
                        color = if (selected) AccentYellow else Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = option.substringAfter(" · ", resolutionDescriptions[option] ?: "Resolusi foto"),
                        color = if (selected) AccentYellow.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.48f),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                    if (selected) {
                        SettingsIcon(kind = "check", size = 13)
                    } else {
                        Spacer(modifier = Modifier.height(13.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        SettingsRowDivider()
        SettingsSwitchRow(
            iconKind = "watermark",
            label = "Watermark eMARK",
            checked = isWatermarkEnabled,
            onCheckedChange = onWatermarkToggle
        )
        SettingsRowDivider()
        SettingsSwitchRow(
            iconKind = "location",
            label = "Lokasi GPS & Cuaca",
            checked = isGpsWeatherEnabled,
            onCheckedChange = onGpsWeatherToggle
        )
        SettingsRowDivider()
        SettingsSwitchRow(
            iconKind = "sound",
            label = "Suara Shutter",
            checked = isShutterSoundEnabled,
            onCheckedChange = onShutterSoundToggle
        )
        SettingsRowDivider()
        SettingsSwitchRow(
            iconKind = "switch",
            label = "Mirror Selfie",
            checked = isMirrorSelfieEnabled,
            onCheckedChange = onMirrorSelfieToggle
        )
        Text(
            text = "Balik hasil foto kamera depan secara horizontal. Tidak memengaruhi kamera belakang atau preview.",
            color = Color.White.copy(alpha = 0.52f),
            fontSize = 10.sp,
            modifier = Modifier.padding(start = 30.dp, top = 2.dp, bottom = 6.dp)
        )
        SettingsRowDivider()
        TextTickerSettingsSection(
            config = tickerConfig,
            onConfigChange = onTickerConfigChange
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.07f))
                .clickable(onClick = onOpenWatermarkEditor)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIcon(kind = "edit", size = 20)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Edit Watermark",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Ubah nama, alamat, logo, dan template",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp
                )
            }
            SettingsIcon(kind = "chevron-right", size = 20)
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentYellow)
        ) {
            Text(
                text = "Selesai",
                color = ScreenBlack,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
        
    }
    


}



@Composable
private fun CustomTimeDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    androidx.compose.ui.window.Dialog(
        onDismissRequest = {
            onDismiss()
    
        },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val labRed = Color(0xFFFF3655)
        val labMuted = Color(0xFF98A4B8)
        val labCard = Color(0xFF111722)
        Column(
            modifier = Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .background(Color(0xFF07090E))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("CUSTOM TIME", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                    Text("PENGATURAN WAKTU WATERMARK", color = labRed, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.35.sp)
                }
                TextButton(onClick = {
                    onDismiss()
    
                }) {
                    Text("TUTUP", color = labRed, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
    
            Column(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF111722), Color(0xFF090D15))
                        )
                    )
                    .border(1.6.dp, labRed, RoundedCornerShape(26.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                            .background(labRed.copy(alpha = 0.13f))
                            .border(1.dp, labRed.copy(alpha = 0.75f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        EMarkVectorIcon("time", labRed, 24) { SettingsIcon(kind = "edit", size = 24) }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("CUSTOM WAKTU WATERMARK", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.45.sp)
                        Text("Atur format waktu watermark.", color = labMuted, fontSize = 10.sp)
                    }
                }
                HorizontalDivider(color = Color(0xFF34303A), thickness = 1.dp)
    
    
                    val cameraPrefs = remember(context) {
                        context.getSharedPreferences("camera_preferences", Context.MODE_PRIVATE)
                    }
                    val timeFormats = listOf("HH:mm", "hh:mm a", "HH:mm:ss")
                    val dateFormats = listOf("dd MMMM yyyy", "dd/MM/yyyy", "EEEE, dd MMM yyyy")
                    var selectedTimeFormat by remember { mutableStateOf(cameraPrefs.getString("wm_time_format", "HH:mm") ?: "HH:mm") }
                    var selectedDateFormat by remember { mutableStateOf(cameraPrefs.getString("wm_date_format", "dd MMMM yyyy") ?: "dd MMMM yyyy") }
                    var timeMode by remember { mutableStateOf(cameraPrefs.getString("wm_time_mode", "AUTO") ?: "AUTO") }
                    var manualDate by remember { mutableStateOf(cameraPrefs.getString("wm_manual_date", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) ?: "") }
                    var manualTime by remember { mutableStateOf(cameraPrefs.getString("wm_manual_time", SimpleDateFormat("HH:mm", Locale.US).format(Date())) ?: "") }
                    var offsetMinutes by remember { mutableStateOf(cameraPrefs.getInt("wm_offset_minutes", 0).toString()) }
                    var timeZoneId by remember { mutableStateOf(cameraPrefs.getString("wm_time_zone", "DEVICE") ?: "DEVICE") }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(labCard).border(1.dp, labRed.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("CUSTOM WAKTU WATERMARK", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Atur format jam dan tanggal yang tercetak pada foto maupun video.", color = labMuted, fontSize = 10.sp)
                        Text("SUMBER WAKTU", color = labRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("AUTO" to "Otomatis", "MANUAL" to "Manual", "OFFSET" to "Koreksi").forEach { (mode, label) ->
                                val active = timeMode == mode
                                Text(label, Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                    .background(if (active) labRed else Color(0xFF202938))
                                    .clickable { timeMode = mode; cameraPrefs.edit().putString("wm_time_mode", mode).apply() }
                                    .padding(vertical = 9.dp), color = if (active) Color.White else labMuted,
                                    fontSize = 10.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (timeMode == "MANUAL") {
                            OutlinedTextField(value = manualDate, onValueChange = { value ->
                                manualDate = value
                                runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { isLenient = false }.parse("$manualDate $manualTime") }
                                    .getOrNull()?.let { cameraPrefs.edit().putLong("wm_manual_epoch", it.time).putString("wm_manual_date", manualDate).putString("wm_manual_time", manualTime).apply() }
                            }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true)
                            OutlinedTextField(value = manualTime, onValueChange = { value ->
                                manualTime = value
                                runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { isLenient = false }.parse("$manualDate $manualTime") }
                                    .getOrNull()?.let { cameraPrefs.edit().putLong("wm_manual_epoch", it.time).putString("wm_manual_date", manualDate).putString("wm_manual_time", manualTime).apply() }
                            }, label = { Text("Jam (HH:mm)") }, singleLine = true)
                        } else if (timeMode == "OFFSET") {
                            OutlinedTextField(value = offsetMinutes, onValueChange = { value ->
                                offsetMinutes = value.filter { it.isDigit() || it == '-' }.take(5)
                                offsetMinutes.toIntOrNull()?.let { cameraPrefs.edit().putInt("wm_offset_minutes", it.coerceIn(-10080, 10080)).apply() }
                            }, label = { Text("Koreksi menit (+/-), contoh 120 atau -30") }, singleLine = true)
                        }
                        Text("ZONA WAKTU", color = labRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("DEVICE" to "Perangkat", "Asia/Jakarta" to "WIB", "Asia/Makassar" to "WITA", "Asia/Jayapura" to "WIT").forEach { (zone, label) ->
                                val active = timeZoneId == zone
                                Text(label, Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                                    .background(if (active) labRed else Color(0xFF202938))
                                    .clickable { timeZoneId = zone; cameraPrefs.edit().putString("wm_time_zone", zone).apply() }
                                    .padding(vertical = 8.dp), color = if (active) Color.White else labMuted,
                                    fontSize = 9.sp, textAlign = TextAlign.Center)
                            }
                        }
                        Text("FORMAT JAM", color = labRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            timeFormats.forEach { format ->
                                val active = selectedTimeFormat == format
                                Text(
                                    format,
                                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                        .background(if (active) labRed else Color(0xFF202938))
                                        .clickable {
                                            selectedTimeFormat = format
                                            cameraPrefs.edit().putString("wm_time_format", format).apply()
                                        }.padding(vertical = 10.dp),
                                    color = if (active) Color.White else labMuted,
                                    fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                                )
                            }
                        }
                        Text("FORMAT TANGGAL", color = labRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            dateFormats.forEach { format ->
                                val active = selectedDateFormat == format
                                Text(
                                    format,
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                                        .background(if (active) labRed.copy(alpha = 0.22f) else Color(0xFF202938))
                                        .border(if (active) 1.dp else 0.dp, if (active) labRed else Color.Transparent, RoundedCornerShape(9.dp))
                                        .clickable {
                                            selectedDateFormat = format
                                            cameraPrefs.edit().putString("wm_date_format", format).apply()
                                        }.padding(horizontal = 11.dp, vertical = 9.dp),
                                    color = if (active) Color.White else labMuted,
                                    fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                        Text("Contoh: ${SimpleDateFormat(selectedTimeFormat, Locale("id", "ID")).format(Date())}  •  ${SimpleDateFormat(selectedDateFormat, Locale("id", "ID")).format(Date())}",
                            color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                    }
                
    
    
            }
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 8.dp),
        thickness = 0.8.dp,
        color = Color.White.copy(alpha = 0.12f)
    )
}


@Composable
private fun SettingsSwitchRow(
    iconKind: String,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRowClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onRowClick != null) Modifier.clickable(onClick = onRowClick) else Modifier)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EMarkVectorIcon(iconKind, Color.White, 18) { SettingsIcon(kind = iconKind) }
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, color = Color.White, fontSize = 14.sp)
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AccentYellow,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color.White.copy(alpha = 0.18f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.25f)
            )
        )
    }
}

@Composable
private fun SettingsIcon(kind: String, size: Int = 18) {
    CanvasGlyph(kind = kind, color = Color.White, size = size)
}

@Composable
private fun CanvasGlyph(
    kind: String,
    color: Color,
    size: Int = 18,
    modifier: Modifier = Modifier
) {
    val vector = when (kind) {
        "chevron-right" -> androidx.compose.material.icons.Icons.Rounded.ChevronRight
        "chevron-left" -> androidx.compose.material.icons.Icons.Rounded.ChevronLeft
        "back" -> androidx.compose.material.icons.Icons.Rounded.ArrowBack
        "close" -> androidx.compose.material.icons.Icons.Rounded.Close
        "plus" -> androidx.compose.material.icons.Icons.Rounded.Add
        "sun" -> androidx.compose.material.icons.Icons.Rounded.WbSunny
        "moon", "night" -> androidx.compose.material.icons.Icons.Rounded.DarkMode
        "edit" -> androidx.compose.material.icons.Icons.Rounded.Edit
        "location" -> androidx.compose.material.icons.Icons.Rounded.LocationOn
        "refresh" -> androidx.compose.material.icons.Icons.Rounded.Refresh
        "check" -> androidx.compose.material.icons.Icons.Rounded.Check
        "timer" -> androidx.compose.material.icons.Icons.Rounded.Timer
        "timer-off" -> androidx.compose.material.icons.Icons.Rounded.TimerOff
        "flash" -> androidx.compose.material.icons.Icons.Rounded.FlashOn
        "flash-off" -> androidx.compose.material.icons.Icons.Rounded.FlashOff
        "ratio", "aspect" -> androidx.compose.material.icons.Icons.Rounded.AspectRatio
        "grid" -> androidx.compose.material.icons.Icons.Rounded.GridOn
        "settings" -> androidx.compose.material.icons.Icons.Rounded.Tune
        "resolution" -> androidx.compose.material.icons.Icons.Rounded.HighQuality
        "steady" -> androidx.compose.material.icons.Icons.Rounded.Videocam
        "image" -> androidx.compose.material.icons.Icons.Rounded.Image
        "text" -> androidx.compose.material.icons.Icons.Rounded.TextFields
        "position" -> androidx.compose.material.icons.Icons.Rounded.OpenWith
        "size" -> androidx.compose.material.icons.Icons.Rounded.AspectRatio
        "opacity" -> androidx.compose.material.icons.Icons.Rounded.Opacity
        "outline" -> androidx.compose.material.icons.Icons.Rounded.BorderOuter
        "rounded" -> androidx.compose.material.icons.Icons.Rounded.RoundedCorner
        "remove-bg" -> androidx.compose.material.icons.Icons.Rounded.LayersClear
        "eraser" -> androidx.compose.material.icons.Icons.Rounded.AutoFixOff
        "scissors" -> androidx.compose.material.icons.Icons.Rounded.ContentCut
        "watermark" -> androidx.compose.material.icons.Icons.Rounded.BrandingWatermark
        "sound" -> androidx.compose.material.icons.Icons.Rounded.VolumeUp
        "pause" -> androidx.compose.material.icons.Icons.Rounded.Pause
        "resume" -> androidx.compose.material.icons.Icons.Rounded.PlayArrow
        "switch" -> androidx.compose.material.icons.Icons.Rounded.Cameraswitch
        else -> androidx.compose.material.icons.Icons.Rounded.Circle
    }
    androidx.compose.material3.Icon(
        imageVector = vector,
        contentDescription = null,
        tint = color,
        modifier = modifier.size(size.dp)
    )
}

@Composable
private fun MiniMapStamp(style: String, showDirection: Boolean, coordinates: String, onDrag: ((Offset) -> Unit)? = null, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val latestOnDrag by rememberUpdatedState(onDrag)
    val point = remember(coordinates) {
        Regex("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)").findAll(coordinates).mapNotNull { it.value.toDoubleOrNull() }.toList()
            .takeIf { it.size >= 2 && it[0] in -90.0..90.0 && it[1] in -180.0..180.0 }?.let { it[0] to it[1] }
    }
    LaunchedEffect(point) {
        val p = point ?: return@LaunchedEffect
        val key = String.format(Locale.US, "%.5f,%.5f", p.first, p.second)
        if (miniMapTileKeyState.value != key) {
            val tile = loadOpenStreetMapTile(p.first, p.second)
            if (tile != null) { miniMapTileBitmapState.value = tile; miniMapTileKeyState.value = key }
        }
    }
    val tile = miniMapTileBitmapState.value
    val markerFraction = remember(point) { point?.let { miniMapMarkerFraction(it.first, it.second) } ?: Offset(0.5f, 0.5f) }
    val shape = RoundedCornerShape(10.dp)
    Box(modifier
        .then(if (onDrag != null) Modifier.pointerInput(onDrag != null) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                latestOnDrag?.invoke(Offset(dragAmount.x / density.density, dragAmount.y / density.density))
            }
        } else Modifier)
        .clip(shape).background(Color(0xFF202A35)).border(1.dp, Color.White.copy(alpha=.86f), shape)) {
        if (tile != null) {
            Image(bitmap=tile.asImageBitmap(),contentDescription="Peta online OpenStreetMap",contentScale=ContentScale.Crop,
                colorFilter=if(style=="DARK") androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(
                    -.55f,0f,0f,0f,180f,0f,-.55f,0f,0f,180f,0f,0f,-.55f,0f,180f,0f,0f,0f,1f,0f
                ))) else null,modifier=Modifier.fillMaxSize())
        } else Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
            Text(if(point==null)"MENUNGGU GPS" else "MEMUAT PETA",color=Color.White.copy(alpha=.82f),fontSize=9.sp,fontWeight=FontWeight.Bold)
        }
        Canvas(Modifier.fillMaxSize()) {
            val center=Offset(size.width*markerFraction.x,size.height*markerFraction.y)
            drawCircle(Color.White,size.minDimension*.085f,center);drawCircle(Color(0xFFE53935),size.minDimension*.06f,center)
            if(showDirection) { val arrow=Path().apply { moveTo(center.x,center.y-size.minDimension*.30f);lineTo(center.x-size.minDimension*.07f,center.y-size.minDimension*.15f);lineTo(center.x+size.minDimension*.07f,center.y-size.minDimension*.15f);close() };drawPath(arrow,Color(0xFFFFD54F)) }
        }
        Text("© OpenStreetMap",color=Color.White,fontSize=6.sp,modifier=Modifier.align(Alignment.BottomEnd).background(Color.Black.copy(alpha=.48f),RoundedCornerShape(topStart=4.dp)).padding(horizontal=4.dp,vertical=2.dp))
    }
}

private fun miniMapMarkerFraction(latitude: Double, longitude: Double): Offset {
    val zoom = 16
    val n = (1 shl zoom).toDouble()
    val x = ((longitude + 180.0) / 360.0) * n
    val latRad = Math.toRadians(latitude.coerceIn(-85.0511, 85.0511))
    val y = ((1.0 - Math.log(Math.tan(latRad) + 1.0 / Math.cos(latRad)) / Math.PI) / 2.0) * n
    return Offset((x - kotlin.math.floor(x)).toFloat(), (y - kotlin.math.floor(y)).toFloat())
}

private suspend fun loadOpenStreetMapTile(latitude: Double, longitude: Double): Bitmap? = withContext(Dispatchers.IO) {
    val zoom=16; val latRad=Math.toRadians(latitude.coerceIn(-85.0511,85.0511)); val n=1 shl zoom
    val x=(((longitude+180.0)/360.0)*n).toInt().coerceIn(0,n-1)
    val y=(((1.0-Math.log(Math.tan(latRad)+1.0/Math.cos(latRad))/Math.PI)/2.0)*n).toInt().coerceIn(0,n-1)
    val connection=try { (URL("https://tile.openstreetmap.org/$zoom/$x/$y.png").openConnection() as HttpURLConnection).apply {
        connectTimeout=6000;readTimeout=6000;requestMethod="GET";setRequestProperty("User-Agent","eMARK-Android/1.0 (https://github.com/20eii/eMARK)")
    } } catch (_:Exception) { return@withContext null }
    try { connection.inputStream.use { BitmapFactory.decodeStream(it) } } catch (_:Exception) { null } finally { connection.disconnect() }
}

private fun watermarkDisplayDate(context: Context, captureDate: Date): Date {
    val prefs = context.getSharedPreferences("camera_preferences", Context.MODE_PRIVATE)
    return when (prefs.getString("wm_time_mode", "AUTO")) {
        "MANUAL" -> Date(prefs.getLong("wm_manual_epoch", captureDate.time))
        "OFFSET" -> Date(captureDate.time + prefs.getInt("wm_offset_minutes", 0) * 60_000L)
        else -> captureDate
    }
}

private fun watermarkTimeZone(context: Context): java.util.TimeZone {
    val prefs = context.getSharedPreferences("camera_preferences", Context.MODE_PRIVATE)
    val zoneId = prefs.getString("wm_time_zone", "DEVICE") ?: "DEVICE"
    return if (zoneId == "DEVICE") java.util.TimeZone.getDefault()
    else java.util.TimeZone.getTimeZone(zoneId)
}

@Composable
private fun WatermarkStampOverlay(
    config: WatermarkConfig,
    logoBitmap: Bitmap?,
    currentTimeMillis: Long,
    photoCode: String,
    modifier: Modifier = Modifier,
    editableMiniMap: Boolean = false,
    onMiniMapDrag: (Offset) -> Unit = {},
    editableGroup: Boolean = false,
    onGroupDrag: (Offset) -> Unit = {}
) {
    val localeId = remember { Locale("id", "ID") }
    val stampContext = androidx.compose.ui.platform.LocalContext.current
    val timePreferences = stampContext.getSharedPreferences("camera_preferences", Context.MODE_PRIVATE)
    val timeText = remember(currentTimeMillis) {
        val stampDate = watermarkDisplayDate(stampContext, Date(currentTimeMillis))
        val zone = watermarkTimeZone(stampContext)
        val pattern = timePreferences.getString("wm_time_format", "HH:mm") ?: "HH:mm"
        SimpleDateFormat(pattern, localeId).apply { timeZone = zone }.format(stampDate)
    }
    val dateText = remember(currentTimeMillis) {
        val stampDate = watermarkDisplayDate(stampContext, Date(currentTimeMillis))
        val zone = watermarkTimeZone(stampContext)
        val pattern = timePreferences.getString("wm_date_format", "dd MMMM yyyy") ?: "dd MMMM yyyy"
        SimpleDateFormat(pattern, localeId).apply { timeZone = zone }.format(stampDate)
    }
    val dayText = remember(currentTimeMillis) {
        val stampDate = watermarkDisplayDate(stampContext, Date(currentTimeMillis))
        SimpleDateFormat("EEEE", localeId).apply { timeZone = watermarkTimeZone(stampContext) }.format(stampDate)
    }
    val brandColor = Color(config.brandColorHex)
    val watermarkTextColor = Color(config.textColorHex)
    val watermarkFontFamily = when (config.textFont) {
        "SERIF" -> androidx.compose.ui.text.font.FontFamily.Serif
        "MONO" -> androidx.compose.ui.text.font.FontFamily.Monospace
        else -> androidx.compose.ui.text.font.FontFamily.SansSerif
    }
    val watermarkFontWeight = when (config.textFont) {
        "MONTSERRAT_EXTRABOLD", "POPPINS_EXTRABOLD", "GEOMETRIC_BOLD" -> FontWeight.ExtraBold
        else -> when (config.textWeight) { "NORMAL", "ITALIC" -> FontWeight.Normal; else -> FontWeight.Bold }
    }
    val watermarkFontStyle = if (config.textWeight == "ITALIC") androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal
    val textShadow = Shadow(color = Color.Black.copy(alpha = 0.65f), offset = Offset(0f, 2f), blurRadius = 6f)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = config.globalOffsetX * size.width
                translationY = config.globalOffsetY * size.height
            }
            .then(if (editableGroup) Modifier.pointerInput(editableGroup, config.globalOffsetX, config.globalOffsetY) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onGroupDrag(dragAmount)
                }
            } else Modifier)
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        // Blok timestamp & informasi di kiri bawah (gaya Timemark)
        val groupAlignment = when (config.logoPosition) {
            "TOP_LEFT" -> Alignment.TopStart
            "TOP_RIGHT" -> Alignment.TopEnd
            "CENTER" -> Alignment.Center
            else -> Alignment.BottomStart
        }
        Column(
            modifier = Modifier.align(groupAlignment).widthIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (config.logoEnabled && logoBitmap != null) {
                Image(
                    bitmap = logoBitmap.asImageBitmap(),
                    contentDescription = "Logo watermark",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .widthIn(max = (92f * config.logoScale).dp)
                        .heightIn(max = (54f * config.logoScale).dp)
                        .alpha(config.logoAlpha)
                )
            }

            if (config.timeEnabled) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = when (config.textCase) { "UPPER" -> timeText.uppercase(); "LOWER" -> timeText.lowercase(); else -> timeText },
                        color = watermarkTextColor,
                        fontSize = (36f * config.textSizeScale).sp,
                        fontWeight = watermarkFontWeight,
                        letterSpacing = (-1.2).sp,
                        style = TextStyle(shadow = textShadow, fontFamily = watermarkFontFamily, fontWeight = watermarkFontWeight, fontStyle = watermarkFontStyle)
                    )
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(34.dp)
                            .background(brandColor, RoundedCornerShape(2.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when (config.textCase) { "UPPER" -> dateText.uppercase(); "LOWER" -> dateText.lowercase(); else -> dateText },
                            color = watermarkTextColor,
                            fontSize = (13f * config.textSizeScale).sp,
                            fontWeight = watermarkFontWeight,
                            style = TextStyle(shadow = textShadow, fontFamily = watermarkFontFamily, fontWeight = watermarkFontWeight, fontStyle = watermarkFontStyle)
                        )
                        Text(
                            text = when (config.textCase) { "UPPER" -> dayText.uppercase(); "LOWER" -> dayText.lowercase(); else -> dayText },
                            color = watermarkTextColor,
                            fontSize = (13f * config.textSizeScale).sp,
                            fontWeight = watermarkFontWeight,
                            style = TextStyle(shadow = textShadow, fontFamily = watermarkFontFamily, fontWeight = watermarkFontWeight, fontStyle = watermarkFontStyle)
                        )
                    }
                }
            }

            if (config.companyEnabled && config.companyText.isNotBlank()) {
                Text(
                    text = when (config.textCase) { "UPPER" -> config.companyText.uppercase(); "LOWER" -> config.companyText.lowercase(); else -> config.companyText },
                    color = watermarkTextColor,
                    fontSize = (13f * config.textSizeScale).sp,
                    fontWeight = watermarkFontWeight,
                    style = TextStyle(shadow = textShadow, fontFamily = watermarkFontFamily, fontWeight = watermarkFontWeight, fontStyle = watermarkFontStyle)
                )
            }

            if (config.nameEnabled && config.nameText.isNotBlank()) {
                Text(
                    text = when (config.textCase) { "UPPER" -> config.nameText.uppercase(); "LOWER" -> config.nameText.lowercase(); else -> config.nameText },
                    color = watermarkTextColor.copy(alpha = 0.95f),
                    fontSize = (12f * config.textSizeScale).sp,
                    fontWeight = watermarkFontWeight,
                    style = TextStyle(shadow = textShadow, fontFamily = watermarkFontFamily, fontWeight = watermarkFontWeight, fontStyle = watermarkFontStyle)
                )
            }

            if (config.addressEnabled && config.addressText.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when (config.textCase) { "UPPER" -> config.addressText.uppercase(); "LOWER" -> config.addressText.lowercase(); else -> config.addressText },
                    color = watermarkTextColor,
                    fontSize = (11f * config.textSizeScale).sp,
                    fontWeight = watermarkFontWeight,
                    lineHeight = 14.sp,
                    modifier = Modifier.fillMaxWidth(0.78f),
                    style = TextStyle(shadow = textShadow, fontFamily = watermarkFontFamily, fontWeight = watermarkFontWeight, fontStyle = watermarkFontStyle)
                )
            }

            if (config.coordEnabled && config.coordText.isNotBlank()) {
                Text(
                    text = "Koordinat: ${config.coordText}",
                    color = watermarkTextColor.copy(alpha = 0.92f),
                    fontSize = (10f * config.textSizeScale).sp,
                    fontWeight = watermarkFontWeight,
                    style = TextStyle(shadow = textShadow, fontFamily = watermarkFontFamily, fontWeight = watermarkFontWeight, fontStyle = watermarkFontStyle)
                )
            }

            if ((config.weatherEnabled && config.weatherText.isNotBlank()) ||
                (config.altitudeEnabled && config.altitudeText.isNotBlank())
            ) {
                val extraLine = listOfNotNull(
                    config.weatherText.takeIf { config.weatherEnabled && it.isNotBlank() },
                    config.altitudeText.takeIf { config.altitudeEnabled && it.isNotBlank() }?.let { "Alt: $it" }
                ).joinToString(" • ")
                Text(
                    text = extraLine,
                    color = watermarkTextColor.copy(alpha = 0.92f),
                    fontSize = (10f * config.textSizeScale).sp,
                    fontWeight = watermarkFontWeight,
                    style = TextStyle(shadow = textShadow, fontFamily = watermarkFontFamily, fontWeight = watermarkFontWeight, fontStyle = watermarkFontStyle)
                )
            }

            if (config.miniMapEnabled) {
                MiniMapStamp(
                    style = config.miniMapStyle,
                    showDirection = config.miniMapShowDirection,
                    coordinates = config.coordText,
                    onDrag = if (editableMiniMap) onMiniMapDrag else null,
                    modifier = Modifier.offset(x = (config.miniMapOffsetX * 360f).dp, y = (config.miniMapOffsetY * 640f).dp)
                        .fillMaxWidth(config.miniMapSize).aspectRatio(1f)
                )
            }

            if (config.photoCodeEnabled) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.39f)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.28f))
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Canvas(Modifier.size(11.dp)) {
                        val w = size.width
                        val h = size.height
                        val shield = Path().apply {
                            moveTo(w * 0.5f, h * 0.06f)
                            lineTo(w * 0.90f, h * 0.22f)
                            lineTo(w * 0.90f, h * 0.55f)
                            cubicTo(w * 0.90f, h * 0.76f, w * 0.68f, h * 0.90f, w * 0.5f, h * 0.96f)
                            cubicTo(w * 0.32f, h * 0.90f, w * 0.10f, h * 0.76f, w * 0.10f, h * 0.55f)
                            lineTo(w * 0.10f, h * 0.22f)
                            close()
                        }
                        drawPath(shield, color = watermarkTextColor.copy(alpha = 0.85f), style = Stroke(width = 1.2.dp.toPx()))
                        val check = Path().apply {
                            moveTo(w * 0.30f, h * 0.52f)
                            lineTo(w * 0.45f, h * 0.66f)
                            lineTo(w * 0.72f, h * 0.38f)
                        }
                        drawPath(check, color = watermarkTextColor.copy(alpha = 0.85f), style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    Text(
                        text = "Kode Foto: $photoCode",
                        color = watermarkTextColor.copy(alpha = 0.85f),
                        fontSize = (10f * config.textSizeScale).sp,
                        fontWeight = watermarkFontWeight,
                        style = TextStyle(shadow = textShadow, fontFamily = watermarkFontFamily, fontWeight = watermarkFontWeight, fontStyle = watermarkFontStyle)
                    )
                }
            }
        }
    }
}


@Composable
private fun TemplateReferenceCard(
    title: String,
    iconKind: String,
    iconColor: Color,
    iconBackground: Color,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFFFFCF6))
            .border(1.dp, Color(0xFFECE3D6), RoundedCornerShape(20.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(iconBackground), contentAlignment = Alignment.Center) {
                EMarkVectorIcon(iconKind, iconColor, 19) {}
            }
            Text(title, Modifier.weight(1f), color = Color(0xFF172D4A), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            EMarkVectorIcon("more", Color(0xFF172D4A), 18) {}
        }
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFEDE5D9)))
        content()
    }
}

@Composable
private fun TemplateReferenceValue(
    label: String,
    value: String,
    onClick: () -> Unit = {},
    enabled: Boolean? = null,
    onEnabledChange: ((Boolean) -> Unit)? = null,
    onCopy: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label.uppercase(Locale.ROOT), color = Color(0xFF8B8175), fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .3.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(value, Modifier.weight(1f), color = Color(0xFF172D4A), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (onCopy != null) {
                Box(Modifier.clip(RoundedCornerShape(7.dp)).clickable { onCopy() }.padding(4.dp)) {
                    EMarkVectorIcon("copy", Color(0xFF263B5B), 15) {}
                }
            }
            if (enabled != null && onEnabledChange != null) {
                Switch(checked = enabled, onCheckedChange = onEnabledChange, modifier = Modifier.scale(.62f))
            }
        }
    }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0EBE3)))
}

@Composable
private fun WatermarkTemplateEditorOverlay(
    previewView: PreviewView,
    config: WatermarkConfig,
    processedLogo: Bitmap?,
    currentTimeMillis: Long,
    photoCode: String,
    isFetchingLocation: Boolean,
    onUpdateConfig: ((WatermarkConfig) -> WatermarkConfig) -> Unit,
    onRefreshLocation: () -> Unit,
    onOpenAddLogo: () -> Unit,
    onOpenLogoStudio: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val localeId = remember { Locale("id", "ID") }
    val dateLabel = remember(currentTimeMillis) { SimpleDateFormat("EEE dd MMM yyyy", localeId).format(Date(currentTimeMillis)) }
    var editingFieldKey by remember { mutableStateOf<String?>(null) }
    var editingFieldLabel by remember { mutableStateOf("") }
    var editingFieldValue by remember { mutableStateOf("") }
    var showPhotoCodeTokenDialog by remember { mutableStateOf(false) }
    var showMiniMapSettings by remember { mutableStateOf(false) }
    var showCustomTime by remember { mutableStateOf(false) }
    var photoCodeTokenInput by remember { mutableStateOf("") }
    var photoCodeTokenError by remember { mutableStateOf("") }
    val copyText: (String) -> Unit = { value ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("eMARK", value))
        Toast.makeText(context, "Disalin", Toast.LENGTH_SHORT).show()
    }
    val panel = Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(21.dp))
        .background(Color(0xFFF2EBDD))
        .border(1.dp, Color(0xFFE8DDCA), RoundedCornerShape(21.dp))
        .padding(6.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(Color.White)
        .border(1.dp, Color(0xFFF0E9DE), RoundedCornerShape(16.dp))
        .padding(11.dp)

    // Layout direkonstruksi mengikuti screenshot referensi: preview lebar,
    // dua kolom kartu, dan tombol aksi merah di footer.
    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFFFFF8EE))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Box(
            Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(17.dp))
                    .background(Color(0xFFFFFCF5))
                    .border(1.dp, Color(0xFFE9DCC8), RoundedCornerShape(17.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EMarkVectorIcon("edit", Color(0xFF182D4A), 21) {}
                Text("EDIT TEMPLATE", color = Color(0xFF182D4A), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .4.sp)
            }
        }

        // Dummy artwork hanya untuk kanvas editor; tidak pernah masuk ke hasil foto/video.
        // PreviewView kamera utama tetap di parent asal agar overlay aman dibuka.
        Box(
            Modifier.fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(238.dp)
                .clip(RoundedCornerShape(23.dp))
                .background(Color.Black)
                .border(2.dp, Color(0xFFE7DDCF), RoundedCornerShape(23.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.template_preview_dummy),
                contentDescription = "Contoh latar untuk pratinjau template watermark",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (config.enabled) {
                WatermarkCameraPreview(
                    config = config,
                    logoBitmap = processedLogo,
                    currentTimeMillis = currentTimeMillis,
                    photoCode = photoCode,
                    modifier = Modifier.fillMaxSize().zIndex(1f)
                )
            }
            Box(
                Modifier.align(Alignment.TopEnd).padding(12.dp)
                    .size(42.dp).clip(CircleShape).background(Color(0xFFFDFBF6)),
                contentAlignment = Alignment.Center
            ) { EMarkVectorIcon("focus", Color(0xFF182D4A), 21) {} }
        }

        Column(
            Modifier.weight(1f).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                TemplateReferenceCard("IDENTITAS", "name", Color(0xFF263B5B), Color(0xFFFFE8D2), Modifier.weight(1f)) {
                    TemplateReferenceValue("Nama", config.nameText.ifBlank { "Belum diatur" }, onClick = { editingFieldKey = "name"; editingFieldLabel = "Nama"; editingFieldValue = config.nameText })
                    TemplateReferenceValue("Perusahaan", config.companyText.ifBlank { "Belum diatur" }, onClick = { editingFieldKey = "company"; editingFieldLabel = "Perusahaan"; editingFieldValue = config.companyText })
                    TemplateReferenceValue("Waktu", dateLabel, enabled = config.timeEnabled, onEnabledChange = { v -> onUpdateConfig { it.copy(timeEnabled = v, enabled = true) } })
                    TemplateReferenceValue("Logo", if (processedLogo == null) "Tambah logo" else "Logo tersedia", onClick = { if (processedLogo == null) onOpenAddLogo() else onOpenLogoStudio() }, enabled = config.logoEnabled, onEnabledChange = { v -> if (v && processedLogo == null) onOpenAddLogo() else onUpdateConfig { it.copy(logoEnabled = v, enabled = true) } })
                }

                TemplateReferenceCard("CUACA & PETA", "weather", Color(0xFF2C75A9), Color(0xFFDCEBFA), Modifier.weight(1f)) {
                    TemplateReferenceValue("Cuaca terkini", config.weatherText.ifBlank { "Data cuaca belum tersedia" }, onClick = { editingFieldKey = "weather"; editingFieldLabel = "Cuaca"; editingFieldValue = config.weatherText }, enabled = config.weatherEnabled, onEnabledChange = { v -> onUpdateConfig { it.copy(weatherEnabled = v, enabled = true) } })
                    MiniMapStamp(
                        style = config.miniMapStyle,
                        showDirection = config.miniMapShowDirection,
                        coordinates = config.coordText,
                        modifier = Modifier.fillMaxWidth().height(126.dp)
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Peta mini", Modifier.weight(1f), color = Color(0xFF596273), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Switch(checked = config.miniMapEnabled, onCheckedChange = { v -> onUpdateConfig { it.copy(miniMapEnabled = v, enabled = true) }; if (v) onRefreshLocation() }, modifier = Modifier.scale(.72f))
                    }
                    Text("ATUR PETA MINI", Modifier.align(Alignment.End).clip(RoundedCornerShape(9.dp)).background(Color(0xFFEAF1FA)).clickable { showMiniMapSettings = true }.padding(horizontal = 10.dp, vertical = 7.dp), color = Color(0xFF2468B7), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                TemplateReferenceCard("LOKASI & GPS", "address", Color(0xFF39835A), Color(0xFFE1F1E2), Modifier.weight(1f)) {
                    TemplateReferenceValue("Alamat", config.addressText.ifBlank { "Alamat belum tersedia" }, onClick = { editingFieldKey = "address"; editingFieldLabel = "Alamat"; editingFieldValue = config.addressText }, enabled = config.addressEnabled, onEnabledChange = { v -> onUpdateConfig { it.copy(addressEnabled = v, enabled = true) } })
                    TemplateReferenceValue("Koordinat", config.coordText.ifBlank { "Belum tersedia" }, onClick = { editingFieldKey = "coord"; editingFieldLabel = "Koordinat"; editingFieldValue = config.coordText }, enabled = config.coordEnabled, onEnabledChange = { v -> onUpdateConfig { it.copy(coordEnabled = v, enabled = true) } }, onCopy = { if (config.coordText.isNotBlank()) copyText(config.coordText) })
                    TemplateReferenceValue("Ketinggian", config.altitudeText.ifBlank { "Belum tersedia" }, onClick = { editingFieldKey = "altitude"; editingFieldLabel = "Ketinggian"; editingFieldValue = config.altitudeText }, enabled = config.altitudeEnabled, onEnabledChange = { v -> onUpdateConfig { it.copy(altitudeEnabled = v, enabled = true) } })
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF1E7)).clickable(enabled = !isFetchingLocation) { onRefreshLocation() }.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        EMarkVectorIcon("navigation", Color(0xFFD34B3E), 16) {}
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFetchingLocation) "Memperbarui GPS…" else "Buka / Perbarui Lokasi", color = Color(0xFFB83D35), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                TemplateReferenceCard("KODE & WARNA", "code", Color(0xFF7651A1), Color(0xFFEDE3FA), Modifier.weight(1f)) {
                    TemplateReferenceValue("Kode Foto", photoCode, onClick = { copyText(photoCode) }, enabled = config.photoCodeEnabled, onEnabledChange = { v ->
                        if (v) onUpdateConfig { it.copy(photoCodeEnabled = true, enabled = true) }
                        else { photoCodeTokenInput = ""; photoCodeTokenError = ""; showPhotoCodeTokenDialog = true }
                    }, onCopy = { copyText(photoCode) })
                    Text("Warna Tema", color = Color(0xFF77716A), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    val brandChoices = listOf(
                        0xFFD7263DL to "Red",
                        0xFFFF6A00L to "Orange",
                        0xFF183153L to "Navy",
                        0xFF7CA17CL to "Green",
                        0xFFE8D9BFL to "Cream"
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        brandChoices.forEach { (hex, label) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    Modifier.size(27.dp).clip(CircleShape).background(Color(hex))
                                        .border(if (config.brandColorHex == hex) 2.dp else 1.dp, if (config.brandColorHex == hex) Color(0xFF263B5B) else Color(0xFFD9D0C4), CircleShape)
                                        .clickable { onUpdateConfig { it.copy(brandColorHex = hex, enabled = true) } }
                                )
                                Text(label, color = Color(0xFF5D5960), fontSize = 8.sp, maxLines = 1)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(Color(0xFFF3F0EA)).padding(horizontal = 9.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("#", color = Color(0xFF55515A), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(String.format(Locale.US, "%06X", 0xFFFFFF and config.brandColorHex.toInt()), Modifier.weight(1f).padding(start = 5.dp), color = Color(0xFF55515A), fontSize = 11.sp)
                        Text("✓ Tersimpan", color = Color(0xFF4C8C68), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFFEDE3FA))
                        .border(1.dp, Color(0xFFDCCCED), RoundedCornerShape(13.dp))
                        .clickable { showCustomTime = true }
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EMarkVectorIcon("time", Color(0xFF7651A1), 17) {}
                    Text("Custom Time", Modifier.weight(1f), color = Color(0xFF49365F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    EMarkVectorIcon("chevron-right", Color(0xFF7651A1), 15) {}
                }
            }
        }

        Box(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)
                .height(58.dp).clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFE52E32))
                .clickable { onUpdateConfig { it.copy(enabled = true) }; onClose() },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painter = painterResource(id = R.drawable.ic_studio_capture), contentDescription = null, modifier = Modifier.size(24.dp), colorFilter = ColorFilter.tint(Color.White))
                Text("AMBIL FOTO", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .4.sp)
            }
        }
    }

    if (showCustomTime) CustomTimeDialog(onDismiss = { showCustomTime = false })

    if(showMiniMapSettings) androidx.compose.ui.window.Dialog(onDismissRequest={showMiniMapSettings=false}) {
        Column(Modifier.fillMaxWidth().widthIn(max=380.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFFFFFEFB)).border(1.dp,Color(0xFFEADFCB),RoundedCornerShape(22.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically){Text("PETA MINI",Modifier.weight(1f),color=Color(0xFF493522),fontWeight=FontWeight.ExtraBold,fontSize=16.sp);Switch(config.miniMapEnabled,{v->onUpdateConfig{it.copy(miniMapEnabled=v,enabled=true)};if(v)onRefreshLocation()})}
            Text("GAYA PETA",color=Color(0xFF756657),fontWeight=FontWeight.Bold,fontSize=11.sp,letterSpacing=.8.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("STANDARD" to "Terang","DARK" to "Gelap").forEach{(v,l)->Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if(config.miniMapStyle==v)Color(0xFF2474D2)else Color(0xFFF0ECE5)).clickable{onUpdateConfig{it.copy(miniMapStyle=v)}}.padding(10.dp),contentAlignment=Alignment.Center){Text(l,color=if(config.miniMapStyle==v)Color.White else Color(0xFF493522),fontSize=12.sp,fontWeight=FontWeight.Bold)}}}
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Tampilkan arah foto",Modifier.weight(1f),color=Color(0xFF493522),fontSize=13.sp)
                Switch(config.miniMapShowDirection,{v->onUpdateConfig{it.copy(miniMapShowDirection=v,enabled=true)}})
            }
            Text("UKURAN PETA",color=Color(0xFF756657),fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=.8.sp)
            Slider(config.miniMapSize,{v->onUpdateConfig{it.copy(miniMapSize=v.coerceIn(0.14f,0.36f))}},valueRange=0.14f..0.36f)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
                TextButton(onClick={showMiniMapSettings=false}) { Text("BATAL",color=Color(0xFF756657),fontWeight=FontWeight.Bold) }
                TextButton(onClick={showMiniMapSettings=false}) { Text("SELESAI",color=Color(0xFF2474D2),fontWeight=FontWeight.Bold) }
            }
        }
    }

    if (showPhotoCodeTokenDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoCodeTokenDialog = false },
            title = { Text("Matikan Kode Foto", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Masukkan token untuk menonaktifkan kode foto.")
                    OutlinedTextField(
                        value = photoCodeTokenInput,
                        onValueChange = {
                            photoCodeTokenInput = it
                            photoCodeTokenError = ""
                        },
                        label = { Text("Token") },
                        singleLine = true
                    )
                    if (photoCodeTokenError.isNotBlank()) {
                        Text(
                            photoCodeTokenError,
                            color = Color(0xFFD32F2F),
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            PHOTO_CODE_DISABLE_TOKEN.isBlank() -> {
                                photoCodeTokenError = "Token belum diatur. Pengaturannya dilakukan nanti."
                            }
                            photoCodeTokenInput == PHOTO_CODE_DISABLE_TOKEN -> {
                                onUpdateConfig { it.copy(photoCodeEnabled = false, enabled = true) }
                                showPhotoCodeTokenDialog = false
                            }
                            else -> photoCodeTokenError = "Token tidak valid."
                        }
                    }
                ) {
                    Text("Verifikasi", color = BrandBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhotoCodeTokenDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (editingFieldKey != null) {
        AlertDialog(
            onDismissRequest = { editingFieldKey = null },
            title = { Text("Ubah $editingFieldLabel", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editingFieldValue,
                    onValueChange = { editingFieldValue = it },
                    label = { Text(editingFieldLabel) },
                    singleLine = editingFieldKey != "address",
                    maxLines = if (editingFieldKey == "address") 3 else 1
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val value = editingFieldValue.trim()
                        when (editingFieldKey) {
                            "company" -> onUpdateConfig { it.copy(companyText = value, companyEnabled = value.isNotEmpty(), enabled = true) }
                            "name" -> onUpdateConfig { it.copy(nameText = value, nameEnabled = value.isNotEmpty(), enabled = true) }
                            "address" -> onUpdateConfig { it.copy(addressText = value, addressEnabled = value.isNotEmpty(), enabled = true) }
                            "coord" -> onUpdateConfig { it.copy(coordText = value, coordEnabled = value.isNotEmpty(), enabled = true) }
                            "weather" -> onUpdateConfig { it.copy(weatherText = value, weatherEnabled = value.isNotEmpty(), enabled = true) }
                            "altitude" -> onUpdateConfig { it.copy(altitudeText = value, altitudeEnabled = value.isNotEmpty(), enabled = true) }
                        }
                        editingFieldKey = null
                    }
                ) {
                    Text("Simpan", color = BrandBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingFieldKey = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun EMarkVectorIcon(
    kind: String,
    color: Color,
    size: Int,
    fallback: @Composable () -> Unit
) {
    val drawableId = when (kind) {
        "map-light" -> R.drawable.ic_emark_map_light
        "map-dark" -> R.drawable.ic_emark_map_dark
        "settings" -> R.drawable.ic_emark_settings
        "timer", "timer-off" -> R.drawable.ic_emark_timer
        "night" -> R.drawable.ic_emark_night
        "grid" -> R.drawable.ic_emark_grid
        "gallery" -> R.drawable.ic_emark_gallery
        "logo-text" -> R.drawable.ic_emark_logo_text
        "watermark", "logo" -> R.drawable.ic_emark_watermark
        "company", "name", "type", "text" -> R.drawable.ic_emark_text
        "time" -> R.drawable.ic_emark_time
        "refresh", "location" -> R.drawable.ic_emark_refresh
        "address" -> R.drawable.ic_emark_address
        "coord" -> R.drawable.ic_emark_coordinate
        "weather" -> R.drawable.ic_emark_weather
        "altitude" -> R.drawable.ic_emark_altitude
        "minimap", "mini-map" -> R.drawable.ic_emark_mini_map
        "code" -> R.drawable.ic_emark_photo_code
        "copy" -> R.drawable.ic_emark_copy
        "effects" -> R.drawable.ic_emark_effects
        "position" -> R.drawable.ic_emark_position
        "size" -> R.drawable.ic_emark_size
        "opacity" -> R.drawable.ic_emark_opacity
        "image" -> R.drawable.ic_emark_replace_logo
        "outline" -> R.drawable.ic_emark_border
        "rounded" -> R.drawable.ic_emark_corner_radius
        "remove-bg" -> R.drawable.ic_emark_remove_bg
        "type", "text" -> R.drawable.ic_emark_text
        "chevron-right" -> R.drawable.ic_emark_chevron_right
        "sound", "shutter-sound" -> R.drawable.ic_emark_shutter_sound
        "marquee-text", "ticker" -> R.drawable.ic_emark_marquee_text
        "experimental" -> R.drawable.ic_emark_experimental
        else -> 0
    }
    if (drawableId != 0) {
        Image(
            painter = painterResource(id = drawableId),
            contentDescription = null,
            modifier = Modifier.size(size.dp),
            colorFilter = ColorFilter.tint(color)
        )
    } else {
        fallback()
    }
}



@Composable
private fun AddLogoScreen(
    onLogoSelected: (Uri) -> Unit,
    onTextLogoGenerated: (Bitmap) -> Unit,
    tickerConfig: TextTickerConfig,
    onBack: () -> Unit
) {
    val albumLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onLogoSelected(uri)
    }
    var showTextLogoDialog by remember { mutableStateOf(false) }
    var textLogoInput by remember { mutableStateOf("eMARK") }
    var textLogoColorHex by remember { mutableStateOf(0xFFF42A41L) }

    Box(
        modifier = Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (showTextLogoDialog) showTextLogoDialog = false else onBack() }
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TemplateTickerLine(config = tickerConfig)
            Column(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(
                        1.dp,
                        Color.White.copy(alpha = 0.24f),
                        RoundedCornerShape(28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    if (showTextLogoDialog) "Hasilkan Logo dengan Teks" else "Tambah Template",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (showTextLogoDialog) {
                    OutlinedTextField(
                        value = textLogoInput,
                        onValueChange = { textLogoInput = it },
                        label = { Text("Nama Merek / Perusahaan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF29251E),
                            unfocusedTextColor = Color(0xFF29251E),
                            focusedContainerColor = Color(0xFFFFFBF2),
                            unfocusedContainerColor = Color(0xFFFFFBF2),
                            cursorColor = Color(0xFFB87508),
                            focusedLabelColor = Color(0xFF9A620C),
                            unfocusedLabelColor = Color(0xFF78684F),
                            focusedBorderColor = Color(0xFFE3A12B),
                            unfocusedBorderColor = Color(0xFFD8C49F)
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(0xFFF42A41L, 0xFFF7B500L, 0xFF0088FFL, 0xFF111827L).forEach { hex ->
                            Box(
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(hex))
                                    .border(
                                        if (textLogoColorHex == hex) 2.5.dp else 1.dp,
                                        if (textLogoColorHex == hex) Color(0xFFE3A12B) else Color.LightGray,
                                        CircleShape
                                    )
                                    .clickable { textLogoColorHex = hex }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showTextLogoDialog = false }) { Text("Kembali", color = Color(0xFF9A620C)) }
                        TextButton(onClick = {
                            val cleanText = textLogoInput.trim().ifEmpty { "eMARK" }
                            onTextLogoGenerated(generateTextBadgeBitmap(cleanText, Color(textLogoColorHex).toArgb()))
                        }) { Text("Buat Logo", color = Color(0xFFB87508), fontWeight = FontWeight.Bold) }
                    }
                } else {
                    Text(
                        "Pilih sumber logo untuk identitas watermark.",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 13.sp
                    )
                    AddLogoOptionCard(
                        title = "Pilih dari album",
                        iconKind = "gallery",
                        onClick = { albumLauncher.launch("image/*") }
                    )
                    AddLogoOptionCard(
                        title = "Hasilkan logo dengan teks",
                        iconKind = "logo-text",
                        onClick = { showTextLogoDialog = true }
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(
                            "Batal",
                            color = Color.White.copy(alpha = 0.92f),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .clickable(onClick = onBack)
                                .padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }
            }
            TemplateTickerBrandPill()
        }
    }
}

@Composable
private fun AddLogoOptionCard(
    iconKind: String,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
             .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.07f)))),
            contentAlignment = Alignment.Center
        ) {
            EMarkVectorIcon(iconKind, Color.White.copy(alpha = 0.92f), 21) {
                CanvasGlyph(kind = iconKind, color = Color.White.copy(alpha = 0.92f), size = 21)
            }
        }
        Spacer(modifier = Modifier.width(11.dp))
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.96f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        EMarkVectorIcon("chevron-right", Color.White.copy(alpha = 0.72f), 20) {
            CanvasGlyph(kind = "chevron-right", color = Color.White.copy(alpha = 0.72f), size = 20)
        }
    }
}

@Composable
private fun ColorWheelPicker(color: Color, onColorChanged: (Color) -> Unit) {
    val hueColors = remember { (0..360 step 30).map { Color.hsv(it.toFloat(), 1f, 1f) } }
    fun pickAt(point: Offset, width: Float, height: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val dx = point.x - cx
        val dy = point.y - cy
        val radius = minOf(width, height) / 2f
        val distance = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtMost(radius)
        var hue = Math.toDegrees(kotlin.math.atan2(dy, dx).toDouble()).toFloat()
        if (hue < 0f) hue += 360f
        onColorChanged(Color.hsv(hue, (distance / radius).coerceIn(0f, 1f), 1f))
    }
    Canvas(
        modifier = Modifier.size(232.dp)
            .pointerInput(Unit) { detectTapGestures { pickAt(it, size.width.toFloat(), size.height.toFloat()) } }
            .pointerInput(Unit) { detectDragGestures { change, _ -> pickAt(change.position, size.width.toFloat(), size.height.toFloat()); change.consume() } }
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(brush = Brush.sweepGradient(hueColors, center = center), radius = radius)
        drawCircle(brush = Brush.radialGradient(listOf(Color.White, Color.Transparent), center = center, radius = radius), radius = radius)
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        val angle = Math.toRadians(hsv[0].toDouble())
        val marker = Offset(center.x + kotlin.math.cos(angle).toFloat() * radius * hsv[1], center.y + kotlin.math.sin(angle).toFloat() * radius * hsv[1])
        drawCircle(Color.Black.copy(alpha = 0.75f), radius = 9.dp.toPx(), center = marker, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
        drawCircle(Color.White, radius = 7.dp.toPx(), center = marker, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
    }
}

@Composable
private fun LogoCropDialog(
    source: Bitmap,
    onDismiss: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    val viewportDp = 260.dp
    val density = LocalDensity.current
    val viewportPx = with(density) { viewportDp.toPx() }
    val imageScale = minOf(viewportPx / source.width.toFloat(), viewportPx / source.height.toFloat())
    val imageWidth = source.width * imageScale
    val imageHeight = source.height * imageScale
    val imageLeft = (viewportPx - imageWidth) / 2f
    val imageTop = (viewportPx - imageHeight) / 2f
    var left by remember(source) { mutableFloatStateOf(imageLeft + imageWidth * 0.08f) }
    var top by remember(source) { mutableFloatStateOf(imageTop + imageHeight * 0.08f) }
    var right by remember(source) { mutableFloatStateOf(imageLeft + imageWidth * 0.92f) }
    var bottom by remember(source) { mutableFloatStateOf(imageTop + imageHeight * 0.92f) }
    val minEdge = with(density) { 28.dp.toPx() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Free Crop · Bebas", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.size(viewportDp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF20242B))
                        .pointerInput(source) {
                            var activeHandle = -1
                            detectDragGestures(
                                onDragStart = { point ->
                                    val handles = listOf(
                                        Offset(left, top), Offset(right, top),
                                        Offset(left, bottom), Offset(right, bottom)
                                    )
                                    activeHandle = handles.indices.minByOrNull { (handles[it] - point).getDistance() }
                                        ?.takeIf { (handles[it] - point).getDistance() < 42.dp.toPx() } ?: -1
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    val minX = imageLeft
                                    val maxX = imageLeft + imageWidth
                                    val minY = imageTop
                                    val maxY = imageTop + imageHeight
                                    if (activeHandle < 0) {
                                        val width = right - left
                                        val height = bottom - top
                                        val dx = amount.x.coerceIn(minX - left, maxX - right)
                                        val dy = amount.y.coerceIn(minY - top, maxY - bottom)
                                        left += dx; right = left + width
                                        top += dy; bottom = top + height
                                    } else {
                                        when (activeHandle) {
                                            0 -> { left = (left + amount.x).coerceIn(minX, right - minEdge); top = (top + amount.y).coerceIn(minY, bottom - minEdge) }
                                            1 -> { right = (right + amount.x).coerceIn(left + minEdge, maxX); top = (top + amount.y).coerceIn(minY, bottom - minEdge) }
                                            2 -> { left = (left + amount.x).coerceIn(minX, right - minEdge); bottom = (bottom + amount.y).coerceIn(top + minEdge, maxY) }
                                            3 -> { right = (right + amount.x).coerceIn(left + minEdge, maxX); bottom = (bottom + amount.y).coerceIn(top + minEdge, maxY) }
                                        }
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = source.asImageBitmap(),
                        contentDescription = "Gambar untuk dipotong",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        val shade = Color.Black.copy(alpha = 0.58f)
                        drawRect(shade, Offset.Zero, androidx.compose.ui.geometry.Size(size.width, top))
                        drawRect(shade, Offset(0f, bottom), androidx.compose.ui.geometry.Size(size.width, size.height - bottom))
                        drawRect(shade, Offset(0f, top), androidx.compose.ui.geometry.Size(left, bottom - top))
                        drawRect(shade, Offset(right, top), androidx.compose.ui.geometry.Size(size.width - right, bottom - top))
                        drawRect(Color.White, Offset(left, top), androidx.compose.ui.geometry.Size(right - left, bottom - top), style = Stroke(width = 2.dp.toPx()))
                        val handleRadius = 5.dp.toPx()
                        listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom)).forEach {
                            drawCircle(Color.White, handleRadius, it)
                            drawCircle(BrandBlue, handleRadius * 0.52f, it)
                        }
                    }
                }
                Text("Geser frame atau tarik handle sudut untuk crop bebas.", color = Color(0xFF64748B), fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cropLeft = ((left - imageLeft) / imageScale).roundToInt().coerceIn(0, source.width - 1)
                val cropTop = ((top - imageTop) / imageScale).roundToInt().coerceIn(0, source.height - 1)
                val cropRight = ((right - imageLeft) / imageScale).roundToInt().coerceIn(cropLeft + 1, source.width)
                val cropBottom = ((bottom - imageTop) / imageScale).roundToInt().coerceIn(cropTop + 1, source.height)
                onApply(Bitmap.createBitmap(source, cropLeft, cropTop, cropRight - cropLeft, cropBottom - cropTop))
            }) { Text("Terapkan", color = BrandBlue, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun LogoStudioScreen(
    config: WatermarkConfig,
    processedLogo: Bitmap?,
    rawLogo: Bitmap?,
    currentTimeMillis: Long,
    photoCode: String,
    onUpdateConfig: ((WatermarkConfig) -> WatermarkConfig) -> Unit,
    onApplyCrop: (Bitmap) -> Unit,
    onChangeLogo: () -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    // Sub-panel aktif: null (menu utama), "POSITION", "SIZE", "ALPHA"
    var activeSubPanel by remember { mutableStateOf<String?>(null) }
    var showColorWheel by remember { mutableStateOf(false) }
    var showLogoCropDialog by remember { mutableStateOf(false) }
    var wheelColor by remember { mutableStateOf(Color(config.brandColorHex)) }
    if (showLogoCropDialog && rawLogo != null) {
        LogoCropDialog(
            source = rawLogo,
            onDismiss = { showLogoCropDialog = false },
            onApply = { cropped ->
                onApplyCrop(cropped)
                showLogoCropDialog = false
            }
        )
    }
    if (showColorWheel) {
        AlertDialog(
            onDismissRequest = { showColorWheel = false },
            title = { Text("Pilih warna") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColorWheelPicker(color = wheelColor, onColorChanged = { wheelColor = it })
                    Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(10.dp)).background(wheelColor))
                }
            },
            confirmButton = { TextButton(onClick = {
                val argb = wheelColor.toArgb().toLong() and 0xFFFFFFFFL
                onUpdateConfig { it.copy(brandColorHex = argb, textColorHex = argb) }
                showColorWheel = false
            }) { Text("Pilih") } },
            dismissButton = { TextButton(onClick = { showColorWheel = false }) { Text("Batal") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF4B4B4D))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Area Pratinjau Watermark
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF6B6A66), Color(0xFF4D4B48))
                    )
                )
        ) {
            WatermarkStampOverlay(
                config = config.copy(enabled = true, logoEnabled = true),
                logoBitmap = processedLogo,
                currentTimeMillis = currentTimeMillis,
                photoCode = photoCode,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Panel Bawah: Kontrol Logo
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(Color.White)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (activeSubPanel) {
                "POSITION" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(28.dp).clip(CircleShape).clickable { activeSubPanel = null },
                            contentAlignment = Alignment.Center
                        ) {
                            CanvasGlyph(kind = "close", color = Color(0xFF1F2937), size = 16)
                        }
                        Text("Posisi", color = Color(0xFF111827), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Selesai",
                            color = BrandBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { activeSubPanel = null }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val positions = listOf(
                            "FOLLOW" to "Ikuti",
                            "TOP_LEFT" to "Kiri atas",
                            "TOP_RIGHT" to "Kanan atas",
                            "CENTER" to "Tengah"
                        )
                        positions.forEach { (key, label) ->
                            val selected = config.logoPosition == key
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onUpdateConfig { it.copy(logoPosition = key) } },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) Color(0xFFEAF2FF) else Color(0xFFE5E5E7))
                                        .border(
                                            width = if (selected) 1.5.dp else 0.dp,
                                            color = if (selected) BrandBlue else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(6.dp)
                                ) {
                                    // Miniatur garis teks timestamp di bawah
                                    Column(
                                        modifier = Modifier.align(Alignment.BottomStart),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(28.dp)
                                                .height(3.dp)
                                                .background(if (selected) BrandBlue.copy(alpha = 0.35f) else Color.Gray.copy(alpha = 0.35f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(38.dp)
                                                .height(3.dp)
                                                .background(if (selected) BrandBlue.copy(alpha = 0.25f) else Color.Gray.copy(alpha = 0.25f))
                                        )
                                    }

                                    // Kotak mini "LOGO" sesuai posisi
                                    val badgeAlign = when (key) {
                                        "TOP_LEFT" -> Alignment.TopStart
                                        "TOP_RIGHT" -> Alignment.TopEnd
                                        "CENTER" -> Alignment.Center
                                        else -> Alignment.BottomStart
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(badgeAlign)
                                            .padding(bottom = if (key == "FOLLOW") 14.dp else 0.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (selected) BrandBlue else Color(0xFF7D7D82))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text("LOGO", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(
                                    text = label,
                                    color = if (selected) BrandBlue else Color(0xFF1F2937),
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                "SIZE" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ukuran Logo", color = Color(0xFF111827), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Selesai",
                            color = BrandBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { activeSubPanel = null }
                        )
                    }
                    Slider(
                        value = config.logoScale,
                        onValueChange = { scale -> onUpdateConfig { it.copy(logoScale = scale) } },
                        valueRange = 0.5f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = BrandBlue, activeTrackColor = BrandBlue)
                    )
                }

                "ALPHA" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Transparansi", color = Color(0xFF111827), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Selesai",
                            color = BrandBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { activeSubPanel = null }
                        )
                    }
                    Slider(
                        value = config.logoAlpha,
                        onValueChange = { alpha -> onUpdateConfig { it.copy(logoAlpha = alpha) } },
                        valueRange = 0.25f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = BrandBlue, activeTrackColor = BrandBlue)
                    )
                }

                "TEXT" -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pengaturan Teks", color = Color(0xFF111827), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Selesai", color = BrandBlue, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { activeSubPanel = null })
                    }
                    val watermarkFontScales = listOf(0.7f, 0.8f, 0.9f, 1.0f, 1.1f, 1.2f, 1.3f, 1.4f, 1.6f)
                    val selectedWatermarkFontIndex = watermarkFontScales.indices.minByOrNull {
                        kotlin.math.abs(watermarkFontScales[it] - config.textSizeScale)
                    } ?: 3
                    Text("Ukuran teks · ${(watermarkFontScales[selectedWatermarkFontIndex] * 100).roundToInt()}%", color = Color(0xFF374151), fontSize = 12.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        watermarkFontScales.forEachIndexed { index, scale ->
                            Text("${(scale * 100).roundToInt()}", color = if (index == selectedWatermarkFontIndex) BrandBlue else Color(0xFF9CA3AF),
                                fontSize = 9.sp, fontWeight = if (index == selectedWatermarkFontIndex) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                    var textSizeTickExpanded by remember { mutableStateOf(true) }
                    LogoStudioTickSlider(
                        value = config.textSizeScale,
                        range = 0.7f..1.6f,
                        gradientColors = listOf(BrandBlue.copy(alpha = 0.45f), BrandBlue, BrandBlue.copy(alpha = 0.75f)),
                        expanded = textSizeTickExpanded,
                        onExpand = { textSizeTickExpanded = true },
                        onValueChange = { v ->
                            val stepped = watermarkFontScales.minByOrNull { kotlin.math.abs(it - v) } ?: 1.0f
                            onUpdateConfig { it.copy(textSizeScale = stepped) }
                        }
                    )
                    Text("Jenis teks", color = Color(0xFF374151), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "MONTSERRAT_EXTRABOLD" to "Montserrat ExtraBold",
                            "POPPINS_EXTRABOLD" to "Poppins ExtraBold",
                            "GEOMETRIC_BOLD" to "Bold Geometric Sans",
                            "SERIF" to "Serif",
                            "MONO" to "Mono"
                        ).chunked(2).forEach { rowOptions ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowOptions.forEach { (key, label) ->
                                    Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (config.textFont == key) BrandBlue.copy(alpha = 0.14f) else Color(0xFFF1F3F5)).clickable { onUpdateConfig { it.copy(textFont = key) } }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                        Text(label, color = if (config.textFont == key) BrandBlue else Color(0xFF374151), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                                    }
                                }
                                if (rowOptions.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    Text("Tipe teks", color = Color(0xFF374151), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NORMAL" to "Normal", "UPPER" to "HURUF BESAR", "LOWER" to "huruf kecil").forEach { (key, label) ->
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (config.textCase == key) BrandBlue.copy(alpha = 0.14f) else Color(0xFFF1F3F5)).clickable { onUpdateConfig { it.copy(textCase = key) } }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) { Text(label, color = if (config.textCase == key) BrandBlue else Color(0xFF374151), fontSize = 9.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    Text("Gaya teks", color = Color(0xFF374151), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NORMAL" to "Reguler", "BOLD" to "Tebal", "ITALIC" to "Miring").forEach { (key, label) ->
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (config.textWeight == key) BrandBlue.copy(alpha = 0.14f) else Color(0xFFF1F3F5)).clickable { onUpdateConfig { it.copy(textWeight = key) } }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) { Text(label, color = if (config.textWeight == key) BrandBlue else Color(0xFF374151), fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    // Warna teks dikelola melalui menu Custom Text.
                }
                else -> {
                    // Header eMARK STUDIO dengan animasi ketik seperti kartu Tambah Template.
                    var studioTitleCharacters by remember { mutableIntStateOf(0) }
                    var studioTitleDots by remember { mutableIntStateOf(0) }
                    var studioCursorVisible by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        while (true) {
                            studioTitleCharacters = 0
                            studioTitleDots = 0
                            studioCursorVisible = true
                            while (studioTitleCharacters < "eMARK STUDIO".length) {
                                delay(150L)
                                studioTitleCharacters++
                            }
                            for (dots in 1..3) {
                                delay(260L)
                                studioTitleDots = dots
                            }
                            repeat(5) {
                                studioCursorVisible = false
                                delay(320L)
                                studioCursorVisible = true
                                delay(320L)
                            }
                            delay(700L)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "eMARK STUDIO".take(studioTitleCharacters) + ".".repeat(studioTitleDots) + if (studioCursorVisible) "|" else "",
                            color = Color(0xFF111827),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(BrandBlue)
                                .clickable(onClick = onSave)
                                .padding(horizontal = 17.dp, vertical = 9.dp)
                        ) {
                            Text("SIMPAN", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(0xFFF7B500L, 0xFFF42A41L, 0xFF0088FFL, 0xFF22C55EL).forEach { hex ->
                            val selected = config.brandColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .clickable { onUpdateConfig { it.copy(brandColorHex = hex) } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    CanvasGlyph(kind = "check", color = Color.White, size = 15)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape)
                                .background(Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                                .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                .clickable { wheelColor = Color(config.brandColorHex); showColorWheel = true },
                            contentAlignment = Alignment.Center
                        ) { Text("+", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .background(Color(0xFFF1F3F5))
                                .clickable {
                                    onUpdateConfig {
                                        it.copy(textColorHex = 0xFFFFFFFFL)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            CanvasGlyph("eraser", Color(0xFF374151), 17)
                        }
                        Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFF1F3F5)).clickable { showLogoCropDialog = true }, contentAlignment = Alignment.Center) {
                            CanvasGlyph("scissors", Color(0xFF374151), 17)
                        }
                    }

                    // Pengaturan Logo (2 baris ikon)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LogoToolAction("position", "Posisi", false) { activeSubPanel = "POSITION" }
                        LogoToolAction("size", "Ukuran", false) { activeSubPanel = "SIZE" }
                        LogoToolAction("opacity", "Transparansi", false) { activeSubPanel = "ALPHA" }
                        LogoToolAction("image", "Ganti Logo", false) { onChangeLogo() }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LogoToolAction("outline", "Outline", config.logoOutline) {
                            onUpdateConfig { it.copy(logoOutline = !it.logoOutline) }
                        }
                        LogoToolAction("rounded", "Rounded", config.logoRounded) {
                            onUpdateConfig { it.copy(logoRounded = !it.logoRounded) }
                        }
                        LogoToolAction("remove-bg", "Hapus latar", config.logoRemoveBg) {
                            onUpdateConfig { it.copy(logoRemoveBg = !it.logoRemoveBg) }
                        }
                        LogoToolAction("type", "Teks", activeSubPanel == "TEXT") { activeSubPanel = "TEXT" }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogoToolAction(
    iconKind: String,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        EMarkVectorIcon(iconKind, if (active) BrandBlue else Color(0xFF374151), 21) {
            CanvasGlyph(kind = iconKind, color = if (active) BrandBlue else Color(0xFF374151), size = 21)
        }
        Text(
            text = label,
            color = if (active) BrandBlue else Color(0xFF4B5563),
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp
        )
    }
}


private fun loadWatermarkConfig(prefs: android.content.SharedPreferences): WatermarkConfig {
    return WatermarkConfig(
        enabled = prefs.getBoolean("wm_enabled", true),
        logoEnabled = prefs.getBoolean("wm_logo_enabled", true),
        logoPosition = prefs.getString("wm_logo_position", "FOLLOW") ?: "FOLLOW",
        logoScale = prefs.getFloat("wm_logo_scale", 1.0f),
        logoAlpha = prefs.getFloat("wm_logo_alpha", 1.0f),
        logoOutline = prefs.getBoolean("wm_logo_outline", true),
        logoRounded = prefs.getBoolean("wm_logo_rounded", true),
        logoRemoveBg = prefs.getBoolean("wm_logo_remove_bg", false),
        brandColorHex = prefs.getLong("wm_brand_color", 0xFFF42A41L),
        companyEnabled = prefs.getBoolean("wm_company_enabled", false),
        companyText = prefs.getString("wm_company_text", "") ?: "",
        nameEnabled = prefs.getBoolean("wm_name_enabled", false),
        nameText = prefs.getString("wm_name_text", "") ?: "",
        timeEnabled = prefs.getBoolean("wm_time_enabled", true),
        addressEnabled = prefs.getBoolean("wm_address_enabled", true),
        addressText = prefs.getString("wm_address_text", "") ?: "",
        coordEnabled = prefs.getBoolean("wm_coord_enabled", false),
        coordText = prefs.getString("wm_coord_text", "") ?: "",
        weatherEnabled = prefs.getBoolean("wm_weather_enabled", false),
        weatherText = prefs.getString("wm_weather_text", "") ?: "",
        altitudeEnabled = prefs.getBoolean("wm_altitude_enabled", false),
        altitudeText = prefs.getString("wm_altitude_text", "") ?: "",
        photoCodeEnabled = prefs.getBoolean("wm_photo_code_enabled", true),
        textSizeScale = prefs.getFloat("wm_text_size_scale", 1.0f).coerceIn(0.7f, 1.6f),
        textFont = prefs.getString("wm_text_font", "SANS") ?: "SANS",
        textCase = prefs.getString("wm_text_case", "NORMAL") ?: "NORMAL",
        textWeight = prefs.getString("wm_text_weight", "BOLD") ?: "BOLD",
        textColorHex = prefs.getLong("wm_text_color", 0xFFFFFFFFL),
        miniMapEnabled = prefs.getBoolean("wm_minimap_enabled", false),
        miniMapStyle = prefs.getString("wm_minimap_style", "STANDARD")?.takeIf { it == "STANDARD" || it == "DARK" } ?: "STANDARD",
        miniMapShowDirection = prefs.getBoolean("wm_minimap_direction", false),
        miniMapSize = prefs.getFloat("wm_minimap_size", 0.22f).coerceIn(0.14f, 0.36f),
        miniMapOffsetX = prefs.getFloat("wm_minimap_offset_x", 0f).coerceIn(-0.30f, 0.30f),
        miniMapOffsetY = prefs.getFloat("wm_minimap_offset_y", 0f).coerceIn(-0.30f, 0.30f),
        globalOffsetX = prefs.getFloat("wm_global_offset_x", 0f).coerceIn(-0.30f, 0.30f),
        globalOffsetY = prefs.getFloat("wm_global_offset_y", 0f).coerceIn(-0.30f, 0.30f),
    )
}

private fun saveWatermarkConfig(prefs: android.content.SharedPreferences, c: WatermarkConfig) {
    prefs.edit()
        .putBoolean("wm_enabled", c.enabled)
        .putBoolean("wm_logo_enabled", c.logoEnabled)
        .putString("wm_logo_position", c.logoPosition)
        .putFloat("wm_logo_scale", c.logoScale)
        .putFloat("wm_logo_alpha", c.logoAlpha)
        .putBoolean("wm_logo_outline", c.logoOutline)
        .putBoolean("wm_logo_rounded", c.logoRounded)
        .putBoolean("wm_logo_remove_bg", c.logoRemoveBg)
        .putLong("wm_brand_color", c.brandColorHex)
        .putBoolean("wm_company_enabled", c.companyEnabled)
        .putString("wm_company_text", c.companyText)
        .putBoolean("wm_name_enabled", c.nameEnabled)
        .putString("wm_name_text", c.nameText)
        .putBoolean("wm_time_enabled", c.timeEnabled)
        .putBoolean("wm_address_enabled", c.addressEnabled)
        .putString("wm_address_text", c.addressText)
        .putBoolean("wm_coord_enabled", c.coordEnabled)
        .putString("wm_coord_text", c.coordText)
        .putBoolean("wm_weather_enabled", c.weatherEnabled)
        .putString("wm_weather_text", c.weatherText)
        .putBoolean("wm_altitude_enabled", c.altitudeEnabled)
        .putString("wm_altitude_text", c.altitudeText)
        .putBoolean("wm_photo_code_enabled", c.photoCodeEnabled)
        .putFloat("wm_text_size_scale", c.textSizeScale)
        .putString("wm_text_font", c.textFont)
        .putString("wm_text_case", c.textCase)
        .putString("wm_text_weight", c.textWeight)
        .putLong("wm_text_color", c.textColorHex)
        .putBoolean("wm_minimap_enabled", c.miniMapEnabled)
        .putString("wm_minimap_style", c.miniMapStyle)
        .putBoolean("wm_minimap_direction", c.miniMapShowDirection)
        .putFloat("wm_minimap_size", c.miniMapSize)
        .putFloat("wm_minimap_offset_x", c.miniMapOffsetX)
        .putFloat("wm_minimap_offset_y", c.miniMapOffsetY)
        .putFloat("wm_global_offset_x", c.globalOffsetX)
        .putFloat("wm_global_offset_y", c.globalOffsetY)
        .apply()
}

private fun generatePhotoCode(): String = "eMARK-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)

private fun decodeSampledFile(path: String, maxSide: Int = MAX_PHOTO_DECODE_SIDE): Bitmap? {
    // FIX P0: full-res decode of 12MP+ photos / huge logos OOMs on low-RAM devices.
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888; inMutable = true }
        BitmapFactory.decodeFile(path, opts)
    } catch (_: Exception) { null } catch (_: OutOfMemoryError) { null }
}
private fun loadSavedWatermarkLogo(context: Context): Bitmap? {
    val file = File(context.filesDir, CUSTOM_WATERMARK_FILENAME)
    if (!file.exists()) return null
    return decodeSampledFile(file.absolutePath, 512)
}

private fun persistWatermarkBitmap(context: Context, bitmap: Bitmap) {
    // FIX P1: atomic write — crash mid-write previously left a corrupt 0-byte logo file.
    val outFile = File(context.filesDir, CUSTOM_WATERMARK_FILENAME)
    val tmp = File(context.filesDir, "$CUSTOM_WATERMARK_FILENAME.tmp")
    FileOutputStream(tmp).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    if (!tmp.renameTo(outFile)) { tmp.copyTo(outFile, overwrite = true); tmp.delete() }
}

private fun saveCustomWatermarkLogo(context: Context, uri: Uri): Bitmap? {
    return try {
        // FIX: decode via temp file + sampled decode instead of unbounded decodeStream (OOM + no EXIF).
        val tmp = File.createTempFile("emark_logo_", ".tmp", context.cacheDir)
        try { context.contentResolver.openInputStream(uri)?.use { inp -> tmp.outputStream().use { inp.copyTo(it) } } } catch (_: Exception) { return null }
        val rawBitmap = decodeSampledFile(tmp.absolutePath, 512) ?: return null
        tmp.delete()

        val maxSide = 512f
        val scale = min(1f, maxSide / maxOf(rawBitmap.width, rawBitmap.height).toFloat())
        val finalBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                rawBitmap,
                (rawBitmap.width * scale).roundToInt().coerceAtLeast(1),
                (rawBitmap.height * scale).roundToInt().coerceAtLeast(1),
                true
            ).also {
                if (it !== rawBitmap) rawBitmap.recycle()
            }
        } else {
            rawBitmap
        }

        persistWatermarkBitmap(context, finalBitmap)
        finalBitmap
    } catch (_: Exception) {
        null
    }
}

private fun generateDefaultTextLogoBitmap(): Bitmap {
    val text = "eMARK"
    val textSize = 64f
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        this.textSize = textSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val metrics = textPaint.fontMetrics
    val paddingX = 22
    val paddingY = 14
    val width = (textPaint.measureText(text) + paddingX * 2).roundToInt().coerceAtLeast(1)
    val height = (metrics.descent - metrics.ascent + paddingY * 2).roundToInt().coerceAtLeast(1)
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.rgb(244, 42, 65))
        val baseline = height / 2f - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(text, width / 2f, baseline, textPaint)
    }
}

private fun generateTextBadgeBitmap(text: String, bgColor: Int): Bitmap {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 54f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val textWidth = paint.measureText(text)
    val padX = 40
    val padY = 26
    val w = (textWidth + padX * 2).roundToInt().coerceAtLeast(140)
    val h = (paint.fontMetrics.descent - paint.fontMetrics.ascent + padY * 2).roundToInt().coerceAtLeast(80)

    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
    canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 22f, 22f, bgPaint)
    val textY = h / 2f - (paint.fontMetrics.ascent + paint.fontMetrics.descent) / 2f
    canvas.drawText(text, (w - textWidth) / 2f, textY, paint)
    return bitmap
}

private fun processLogoBitmap(
    source: Bitmap,
    removeBg: Boolean,
    addOutline: Boolean,
    roundedCorners: Boolean
): Bitmap {
    var working = source.copy(Bitmap.Config.ARGB_8888, true)

    if (removeBg) {
        val w = working.width
        val h = working.height
        val pixels = IntArray(w * h)
        working.getPixels(pixels, 0, w, 0, 0, w, h)
        val corners = intArrayOf(pixels[0], pixels[w - 1], pixels[(h - 1) * w], pixels[h * w - 1])
            .filter { android.graphics.Color.alpha(it) > 128 }
        if (corners.isNotEmpty()) {
            val br = corners.map { android.graphics.Color.red(it) }.average().roundToInt()
            val bg = corners.map { android.graphics.Color.green(it) }.average().roundToInt()
            val bb = corners.map { android.graphics.Color.blue(it) }.average().roundToInt()
            for (i in pixels.indices) {
                val p = pixels[i]
                if (android.graphics.Color.alpha(p) == 0) continue
                val distance = abs(android.graphics.Color.red(p) - br) +
                    abs(android.graphics.Color.green(p) - bg) +
                    abs(android.graphics.Color.blue(p) - bb)
                if (distance < 75) pixels[i] = android.graphics.Color.TRANSPARENT
            }
            working.setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    // Preserve the true cutout silhouette; rounded-corner masking would clip hair/shoulders.
    if (roundedCorners && !removeBg) {
        val rounded = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(rounded)
        val mask = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = min(working.width, working.height) * 0.18f
        canvas.drawRoundRect(RectF(0f, 0f, working.width.toFloat(), working.height.toFloat()), radius, radius, mask)
        mask.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(working, 0f, 0f, mask)
        mask.xfermode = null
        working.recycle()
        working = rounded
    }

    if (addOutline) {
        val stroke = max(2, (min(working.width, working.height) * 0.035f).roundToInt())
        val pad = stroke + 2
        val outW = working.width + pad * 2
        val outH = working.height + pad * 2
        val alphaMask = Bitmap.createBitmap(outW, outH, Bitmap.Config.ALPHA_8)
        val maskCanvas = android.graphics.Canvas(alphaMask)
        // Dilate the source alpha silhouette with crisp antialiased copies.
        // This follows every visible component of any transparent PNG, not its canvas bounds.
        val alphaPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val samples = 64
        for (i in 0 until samples) {
            val angle = (2.0 * Math.PI * i / samples)
            val dx = (kotlin.math.cos(angle) * stroke).toFloat()
            val dy = (kotlin.math.sin(angle) * stroke).toFloat()
            maskCanvas.drawBitmap(working, pad + dx, pad + dy, alphaPaint)
        }
        maskCanvas.drawBitmap(working, pad.toFloat(), pad.toFloat(), alphaPaint)

        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val resultCanvas = android.graphics.Canvas(result)
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC)
        }
        resultCanvas.drawBitmap(alphaMask, 0f, 0f, whitePaint)
        whitePaint.xfermode = null
        resultCanvas.drawBitmap(working, pad.toFloat(), pad.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        alphaMask.recycle()
        working.recycle()
        working = result
    }

    return working
}

private fun decodeRotatedBitmap(file: File): Bitmap? {
    val decoded = decodeSampledFile(file.absolutePath) ?: return null
    val orientation = try {
        ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    } catch (_: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        // FIX P0: previously missing — front-camera / some OEMs emit these and photos came out mirrored+rotated.
        ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
        else -> return decoded
    }

    val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    if (rotated !== decoded) {
        decoded.recycle()
    }
    return rotated
}

private fun drawMiniMapStamp(canvas: android.graphics.Canvas, width: Float, bottomY: Float, config: WatermarkConfig) {
    val shortSide=min(width,bottomY.coerceAtLeast(1f))
    val side = shortSide * config.miniMapSize.coerceIn(0.14f, 0.36f)
    val margin=shortSide*.042f
    val left=(margin+width*config.miniMapOffsetX).coerceIn(margin,(width-side-margin).coerceAtLeast(margin))
    val top=(bottomY-side-shortSide*.012f+bottomY*config.miniMapOffsetY).coerceIn(margin,(bottomY-side).coerceAtLeast(margin))
    val rect=RectF(left,top,left+side,top+side)
    val radius=side*.055f
    val clip=android.graphics.Path().apply { addRoundRect(rect,radius,radius,android.graphics.Path.Direction.CW) }
    val save=canvas.save();canvas.clipPath(clip)
    val tile=miniMapTileBitmapState.value
    if(tile!=null&&!tile.isRecycled) {
        canvas.drawBitmap(tile,null,rect,Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        if(config.miniMapStyle=="DARK") canvas.drawRect(rect,Paint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.argb(88,5,12,22) })
    } else {
        canvas.drawRect(rect,Paint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.rgb(32,42,53) })
        val label=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.WHITE;textSize=side*.075f;textAlign=Paint.Align.CENTER;typeface=Typeface.create("sans-serif",Typeface.BOLD) }
        canvas.drawText("MEMUAT PETA",rect.centerX(),rect.centerY(),label)
    }
    val coordinateValues = Regex("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)").findAll(config.coordText).mapNotNull { it.value.toDoubleOrNull() }.toList()
    val markerFraction = if (coordinateValues.size >= 2 && coordinateValues[0] in -90.0..90.0 && coordinateValues[1] in -180.0..180.0) miniMapMarkerFraction(coordinateValues[0], coordinateValues[1]) else Offset(.5f, .5f)
    val cx=rect.left+rect.width()*markerFraction.x;val cy=rect.top+rect.height()*markerFraction.y
    val marker=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.WHITE }
    canvas.drawCircle(cx,cy,side*.105f,marker);marker.color=android.graphics.Color.rgb(229,57,53);canvas.drawCircle(cx,cy,side*.075f,marker)
    if(config.miniMapShowDirection) {
        val arrow=android.graphics.Path().apply { moveTo(cx,cy-side*.31f);lineTo(cx-side*.075f,cy-side*.16f);lineTo(cx+side*.075f,cy-side*.16f);close() }
        marker.color=android.graphics.Color.rgb(255,213,79);canvas.drawPath(arrow,marker)
    }
    canvas.restoreToCount(save)
    canvas.drawRoundRect(rect,radius,radius,Paint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.WHITE;style=Paint.Style.STROKE;strokeWidth=side*.012f })
    canvas.drawText("© OpenStreetMap",rect.right-side*.04f,rect.bottom-side*.035f,Paint(Paint.ANTI_ALIAS_FLAG).apply { color=android.graphics.Color.WHITE;textSize=side*.045f;textAlign=Paint.Align.RIGHT;setShadowLayer(2f,0f,1f,android.graphics.Color.BLACK) })
}

private fun createPhotoWatermarkOverlay(
    context: Context,
    width: Int,
    height: Int,
    config: WatermarkConfig,
    logoBitmap: Bitmap?,
    captureDate: Date,
    photoCode: String
): Bitmap {
    val overlay = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    var canvas = android.graphics.Canvas(overlay)
    val w = width.toFloat()
    val h = height.toFloat()
    val shortSide = min(w, h)
        val margin = (shortSide * 0.042f).coerceAtLeast(28f)
        val shadowColor = android.graphics.Color.argb(185, 0, 0, 0)
    
        // Gradien halus di bagian bawah agar teks tetap kontras di latar terang
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f,
                h * 0.74f,
                0f,
                h,
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.argb(72, 0, 0, 0),
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, h * 0.74f, w, h, scrimPaint)
        // Render the complete watermark group offscreen; placement is calculated from
        // its actual alpha bounds after all enabled elements have been drawn.
        val groupLayer = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        canvas = android.graphics.Canvas(groupLayer)
    
        val localeId = Locale("id", "ID")
        fun formatWatermarkText(value: String): String = when (config.textCase) {
            "UPPER" -> value.uppercase(localeId)
            "LOWER" -> value.lowercase(localeId)
            else -> value
        }
        val timePrefs = context.getSharedPreferences("camera_preferences", Context.MODE_PRIVATE)
        val displayDate = watermarkDisplayDate(context, captureDate)
        val displayZone = watermarkTimeZone(context)
        val timePattern = timePrefs.getString("wm_time_format", "HH:mm") ?: "HH:mm"
        val datePattern = timePrefs.getString("wm_date_format", "dd MMMM yyyy") ?: "dd MMMM yyyy"
        val timeStr = formatWatermarkText(SimpleDateFormat(timePattern, localeId).apply { timeZone = displayZone }.format(displayDate))
        val dateStr = formatWatermarkText(SimpleDateFormat(datePattern, localeId).apply { timeZone = displayZone }.format(displayDate))
        val dayStr = formatWatermarkText(SimpleDateFormat("EEEE", localeId).apply { timeZone = displayZone }.format(displayDate))
    
        // Siapkan logo jika aktif
        var scaledLogo: Bitmap? = null
        if (config.logoEnabled && logoBitmap != null) {
            val targetW = (shortSide * 0.22f * config.logoScale).coerceIn(80f, w * 0.45f)
            val ratio = targetW / logoBitmap.width.toFloat()
            val targetH = (logoBitmap.height * ratio).coerceAtMost(h * 0.25f)
            val finalW = (targetH / logoBitmap.height.toFloat() * logoBitmap.width.toFloat()).roundToInt().coerceAtLeast(1)
            val finalH = targetH.roundToInt().coerceAtLeast(1)
            scaledLogo = Bitmap.createScaledBitmap(logoBitmap, finalW, finalH, true)
    
            // Logo is drawn with the text/map group below so position controls move all elements together.
        }
    
        // Gambar blok teks dari bawah ke atas (di kiri bawah)
        var cursorBottomY = h - margin
    
        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(210, 255, 255, 255)
            textSize = (shortSide * 0.021f * config.textSizeScale).coerceIn(14f, 58f)
            typeface = when (config.textFont) {
                "SERIF" -> Typeface.create("serif", Typeface.BOLD)
                "MONO" -> Typeface.create("monospace", Typeface.BOLD)
                "MONTSERRAT_EXTRABOLD", "POPPINS_EXTRABOLD", "GEOMETRIC_BOLD" -> Typeface.create("sans-serif-black", Typeface.NORMAL)
                else -> Typeface.create("sans-serif", when (config.textWeight) { "NORMAL" -> Typeface.NORMAL; "ITALIC" -> Typeface.ITALIC; else -> Typeface.BOLD })
            }
            color = android.graphics.Color.parseColor(String.format("#%08X", config.textColorHex))
            setShadowLayer(4f, 0f, 2f, shadowColor)
        }
    
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = (shortSide * 0.026f * config.textSizeScale).coerceIn(16f, 72f)
            typeface = when (config.textFont) {
                "SERIF" -> Typeface.create("serif", Typeface.BOLD)
                "MONO" -> Typeface.create("monospace", Typeface.BOLD)
                "MONTSERRAT_EXTRABOLD", "POPPINS_EXTRABOLD", "GEOMETRIC_BOLD" -> Typeface.create("sans-serif-black", Typeface.NORMAL)
                else -> Typeface.create("sans-serif", when (config.textWeight) { "NORMAL" -> Typeface.NORMAL; "ITALIC" -> Typeface.ITALIC; else -> Typeface.BOLD })
            }
            color = android.graphics.Color.parseColor(String.format("#%08X", config.textColorHex))
            setShadowLayer(6f, 0f, 2f, shadowColor)
        }
    
        if (config.photoCodeEnabled) {
            val fm = codePaint.fontMetrics
            val textH = fm.descent - fm.ascent
            val textY = cursorBottomY - fm.descent
            val iconSize = textH * 0.85f
            val iconTop = cursorBottomY - textH + (textH - iconSize) * 0.5f
            val shieldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(215, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = (shortSide * 0.0022f).coerceAtLeast(2f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                setShadowLayer(4f, 0f, 2f, shadowColor)
            }
            val shieldPath = android.graphics.Path().apply {
                moveTo(margin + iconSize * 0.5f, iconTop + iconSize * 0.06f)
                lineTo(margin + iconSize * 0.90f, iconTop + iconSize * 0.22f)
                lineTo(margin + iconSize * 0.90f, iconTop + iconSize * 0.55f)
                cubicTo(
                    margin + iconSize * 0.90f, iconTop + iconSize * 0.76f,
                    margin + iconSize * 0.68f, iconTop + iconSize * 0.90f,
                    margin + iconSize * 0.5f, iconTop + iconSize * 0.96f
                )
                cubicTo(
                    margin + iconSize * 0.32f, iconTop + iconSize * 0.90f,
                    margin + iconSize * 0.10f, iconTop + iconSize * 0.76f,
                    margin + iconSize * 0.10f, iconTop + iconSize * 0.55f
                )
                lineTo(margin + iconSize * 0.10f, iconTop + iconSize * 0.22f)
                close()
            }
            canvas.drawPath(shieldPath, shieldPaint)
            val checkPath = android.graphics.Path().apply {
                moveTo(margin + iconSize * 0.30f, iconTop + iconSize * 0.52f)
                lineTo(margin + iconSize * 0.45f, iconTop + iconSize * 0.66f)
                lineTo(margin + iconSize * 0.72f, iconTop + iconSize * 0.38f)
            }
            canvas.drawPath(checkPath, shieldPaint)
    
            canvas.drawText(formatWatermarkText("Kode Foto: $photoCode"), margin + iconSize + shortSide * 0.012f, textY, codePaint)
            cursorBottomY -= textH + shortSide * 0.014f
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(140, 255, 255, 255)
                strokeWidth = (shortSide * 0.002f).coerceAtLeast(2f)
                setShadowLayer(4f, 0f, 1.5f, shadowColor)
            }
            canvas.drawLine(margin, cursorBottomY, margin + (w - margin * 2f) * 0.39f, cursorBottomY, linePaint)
            cursorBottomY -= shortSide * 0.018f
        }

        // Bottom-up rendering: photo code -> divider -> mini map -> text -> logo.
        // This produces the requested top-down composition: logo -> text -> mini map -> divider -> photo code.
        if (config.miniMapEnabled) {
            val mapSide = shortSide * config.miniMapSize.coerceIn(0.14f, 0.36f)
            drawMiniMapStamp(canvas, w, cursorBottomY, config)
            cursorBottomY -= mapSide + shortSide * .018f
        }
    
        fun drawWrappedLine(text: String, paint: Paint) {
            if (text.isBlank()) return
            val maxLineWidth = (w - margin * 2) * 0.84f
            val lines = mutableListOf<String>()
            text.split('\n').forEach { paragraph ->
                if (paragraph.isBlank()) {
                    lines.add("")
                } else {
                    var current = ""
                    for (word in paragraph.split(" ")) {
                        val candidate = if (current.isEmpty()) word else "$current $word"
                        if (paint.measureText(candidate) <= maxLineWidth) {
                            current = candidate
                        } else {
                            if (current.isNotEmpty()) lines.add(current)
                            current = word
                        }
                    }
                    if (current.isNotEmpty()) lines.add(current)
                }
            }
    
            val fm = paint.fontMetrics
            val lineH = fm.descent - fm.ascent
            for (line in lines.reversed()) {
                if (line.isNotBlank()) canvas.drawText(line, margin, cursorBottomY - fm.descent, paint)
                cursorBottomY -= lineH * 1.02f
            }
            cursorBottomY -= shortSide * 0.005f
        }
    
        if (config.weatherEnabled || config.altitudeEnabled) {
            val extra = listOfNotNull(
                config.weatherText.takeIf { config.weatherEnabled && it.isNotBlank() },
                config.altitudeText.takeIf { config.altitudeEnabled && it.isNotBlank() }?.let { "Alt: $it" }
            ).joinToString(" • ")
            drawWrappedLine(formatWatermarkText(extra), codePaint)
        }
    
        if (config.coordEnabled) {
            drawWrappedLine(formatWatermarkText("Koordinat: ${config.coordText}"), codePaint)
        }
    
        if (config.addressEnabled) {
            drawWrappedLine(formatWatermarkText(config.addressText), bodyPaint)
        }
    
        if (config.nameEnabled) {
            drawWrappedLine(formatWatermarkText(config.nameText), bodyPaint)
        }
    
        if (config.companyEnabled) {
            drawWrappedLine(formatWatermarkText(config.companyText), bodyPaint)
        }
    
        if (config.timeEnabled) {
            val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = (shortSide * 0.090f * config.textSizeScale).coerceIn(45f, 220f)
                typeface = when (config.textFont) {
                    "SERIF" -> Typeface.create("serif", Typeface.BOLD)
                    "MONO" -> Typeface.create("monospace", Typeface.BOLD)
                    "MONTSERRAT_EXTRABOLD", "POPPINS_EXTRABOLD", "GEOMETRIC_BOLD" -> Typeface.create("sans-serif-black", Typeface.NORMAL)
                    else -> Typeface.create("sans-serif-condensed", when (config.textWeight) { "NORMAL" -> Typeface.NORMAL; "ITALIC" -> Typeface.ITALIC; else -> Typeface.BOLD })
                }
                color = android.graphics.Color.parseColor(String.format("#%08X", config.textColorHex))
                textScaleX = 0.90f
                setShadowLayer(8f, 0f, 3f, shadowColor)
            }
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = (shortSide * 0.032f * config.textSizeScale).coerceIn(18f, 84f)
                typeface = Typeface.create(if (config.textFont == "SERIF") "serif" else if (config.textFont == "MONO") "monospace" else "sans-serif", when (config.textWeight) { "NORMAL" -> Typeface.NORMAL; "ITALIC" -> Typeface.ITALIC; else -> Typeface.BOLD })
                color = android.graphics.Color.parseColor(String.format("#%08X", config.textColorHex))
                setShadowLayer(6f, 0f, 2f, shadowColor)
            }
            val timeFm = timePaint.fontMetrics
            val timeHeight = timeFm.descent - timeFm.ascent
            val timeBaseline = cursorBottomY - timeFm.descent
            canvas.drawText(timeStr, margin, timeBaseline, timePaint)
    
            val timeWidth = timePaint.measureText(timeStr)
            val barX = margin + timeWidth + shortSide * 0.022f
            val barTop = cursorBottomY - timeHeight * 0.86f
            val barBottom = cursorBottomY - timeHeight * 0.12f
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color(config.brandColorHex).toArgb()
                strokeWidth = (shortSide * 0.0065f).coerceAtLeast(5f)
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(barX, barTop, barX, barBottom, barPaint)
    
            val rightX = barX + shortSide * 0.024f
            val dateFm = datePaint.fontMetrics
            canvas.drawText(dateStr, rightX, barTop - dateFm.ascent, datePaint)
            canvas.drawText(dayStr, rightX, barBottom - dateFm.descent, datePaint)
    
            cursorBottomY -= timeHeight * 0.96f + shortSide * 0.018f
        }
    
        // Logo remains attached to the watermark content group for every position.
        if (scaledLogo != null) {
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (config.logoAlpha * 255).roundToInt().coerceIn(40, 255)
            }
            val topY = (cursorBottomY - scaledLogo.height - shortSide * 0.015f).coerceAtLeast(margin)
            canvas.drawBitmap(scaledLogo, margin, topY, logoPaint)
        }
        if (scaledLogo != null && scaledLogo !== logoBitmap) scaledLogo.recycle()

        // Find exact visible content bounds (including logo, text and mini map).
        val row = IntArray(groupLayer.width)
        var minX = groupLayer.width
        var minY = groupLayer.height
        var maxX = -1
        var maxY = -1
        for (y in 0 until groupLayer.height) {
            groupLayer.getPixels(row, 0, groupLayer.width, 0, y, groupLayer.width, 1)
            for (x in row.indices) {
                if ((row[x] ushr 24) != 0) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX >= minX && maxY >= minY) {
            val content = Bitmap.createBitmap(groupLayer, minX, minY, maxX - minX + 1, maxY - minY + 1)
            val contentW = content.width.toFloat()
            val contentH = content.height.toFloat()
            val targetX = when (config.logoPosition) {
                "TOP_RIGHT" -> w - margin - contentW
                "CENTER" -> (w - contentW) / 2f
                else -> margin
            }
            val targetY = when (config.logoPosition) {
                "TOP_LEFT", "TOP_RIGHT" -> margin
                "CENTER" -> (h - contentH) / 2f
                else -> h - margin - contentH
            }
            val dx = targetX - minX + config.globalOffsetX * w
            val dy = targetY - minY + config.globalOffsetY * h
            android.graphics.Canvas(overlay).drawBitmap(
                groupLayer, dx, dy,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            content.recycle()
        }
        groupLayer.recycle()

        return overlay
}

private fun savePhotoWithWatermarkTemplate(
    context: Context,
    sourceFile: File,
    displayName: String,
    config: WatermarkConfig,
    logoBitmap: Bitmap?,
    captureDate: Date,
    photoCode: String,
    filter: CameraFilterConfig = CameraFilterConfig(),
    mirrorHorizontally: Boolean = false
): Uri? {
    val decodedBase = decodeRotatedBitmap(sourceFile) ?: return null
    val baseBitmap = if (mirrorHorizontally) {
        android.graphics.Bitmap.createBitmap(
            decodedBase, 0, 0, decodedBase.width, decodedBase.height,
            android.graphics.Matrix().apply {
                setScale(-1f, 1f)
                postTranslate(decodedBase.width.toFloat(), 0f)
            }, true
        ).also { decodedBase.recycle() }
    } else decodedBase
    var workingBitmap: Bitmap? = null
    var overlay: Bitmap? = null
    var uri: Uri? = null
    try {
        workingBitmap = if (baseBitmap.isMutable && baseBitmap.config == Bitmap.Config.ARGB_8888) {
            baseBitmap
        } else {
            baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
                ?: throw java.io.IOException("Tidak dapat menyiapkan bitmap foto")
        }
        if (workingBitmap !== baseBitmap) baseBitmap.recycle()

        val filteredBitmap = applyCameraFilterBitmap(workingBitmap, filter)
        if (filteredBitmap !== workingBitmap) {
            workingBitmap.recycle()
            workingBitmap = filteredBitmap
        }
        val outputBitmap = workingBitmap

        overlay = createPhotoWatermarkOverlay(
            context = context,
            width = outputBitmap.width,
            height = outputBitmap.height,
            config = config,
            logoBitmap = logoBitmap,
            captureDate = captureDate,
            photoCode = photoCode
        )
        android.graphics.Canvas(workingBitmap).drawBitmap(overlay, 0f, 0f, null)
        overlay.recycle()
        overlay = null

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/eMARK")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val destinationUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return null
        uri = destinationUri

        val compressed = resolver.openOutputStream(destinationUri)?.use { output ->
            outputBitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)
        } ?: throw java.io.IOException("Tidak dapat membuka file hasil")
        if (!compressed) throw java.io.IOException("Gagal mengompres foto")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val doneValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            if (resolver.update(destinationUri, doneValues, null, null) <= 0) {
                throw java.io.IOException("Foto tersimpan sementara tetapi gagal difinalisasi")
            }
        }
        return destinationUri
    } catch (_: Exception) {
        uri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
        return null
    } finally {
        overlay?.let { if (!it.isRecycled) it.recycle() }
        workingBitmap?.let { if (!it.isRecycled) it.recycle() }
        if (workingBitmap !== baseBitmap && !baseBitmap.isRecycled) baseBitmap.recycle()
        if (workingBitmap == null && !baseBitmap.isRecycled) baseBitmap.recycle()
    }
}
private data class WatermarkLocationData(
    val address: String,
    val coordinates: String,
    val weather: String,
    val altitude: String
)

@android.annotation.SuppressLint("MissingPermission")
private suspend fun requestSingleLocation(manager: LocationManager, provider: String): Location? {
    return withTimeoutOrNull(12_000L) {
        suspendCancellableCoroutine { continuation ->
            val listener = object : android.location.LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (continuation.isActive) continuation.resume(location)
                    try { manager.removeUpdates(this) } catch (_: SecurityException) { }
                }

                @Deprecated("Deprecated in Android API")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
            try {
                @Suppress("DEPRECATION")
                manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            } catch (_: Exception) {
                if (continuation.isActive) continuation.resume(null)
            }
            continuation.invokeOnCancellation {
                try { manager.removeUpdates(listener) } catch (_: SecurityException) { }
            }
        }
    }
}

private fun formatWatermarkAddress(raw: String): String {
    val plusCodePattern = Regex("^[A-Z0-9]{2,}\\+[A-Z0-9]{2,}$", RegexOption.IGNORE_CASE)
    val postalPattern = Regex("\\b\\d{5}\\b")
    val parts = raw.split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() && !plusCodePattern.matches(it) }
    if (parts.isEmpty()) return ""

    val postal = parts.firstNotNullOfOrNull { postalPattern.find(it)?.value }.orEmpty()
    val cleaned = parts.map { postalPattern.replace(it, "").trim() }.filter { it.isNotBlank() }
    val country = cleaned.lastOrNull().orEmpty()
    val middle = cleaned.dropLast(1)

    if (middle.size >= 4) {
        val firstLine = middle.take(2).joinToString(", ")
        val secondLine = middle.drop(2).take(2).joinToString(", ")
        val finalLine = listOf(postal, country).filter { it.isNotBlank() }.joinToString(", ")
        return listOf(firstLine, secondLine, finalLine).filter { it.isNotBlank() }.joinToString("\n")
    }

    val grouped = middle.chunked(2).map { it.joinToString(", ") }.toMutableList()
    if (postal.isNotBlank() || country.isNotBlank()) {
        grouped.add(listOf(postal, country).filter { it.isNotBlank() }.joinToString(", "))
    }
    return grouped.filter { it.isNotBlank() }.joinToString("\n")
}

private suspend fun fetchWatermarkLocation(context: Context): WatermarkLocationData? {
    return withContext(Dispatchers.IO) {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return@withContext null

        try {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .filter { provider ->
                    try { manager.isProviderEnabled(provider) } catch (_: Exception) { false }
                }

            // Minta NETWORK dan GPS secara paralel. Beberapa OEM lambat/tidak konsisten
            // pada salah satu provider; jangan biarkan provider pertama menahan provider lain.
            val currentFix = if (providers.isEmpty()) null else supervisorScope {
                val channel = Channel<Location>(Channel.CONFLATED)
                val requests = providers.map { provider ->
                    launch {
                        val fix = try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                withTimeoutOrNull(12_000L) {
                                    suspendCancellableCoroutine<Location?> { continuation ->
                                        val cancellationSignal = android.os.CancellationSignal()
                                        continuation.invokeOnCancellation { cancellationSignal.cancel() }
                                        try {
                                            manager.getCurrentLocation(provider, cancellationSignal, context.mainExecutor) { result ->
                                                if (continuation.isActive) continuation.resume(result)
                                            }
                                        } catch (_: Exception) {
                                            if (continuation.isActive) continuation.resume(null)
                                        }
                                    }
                                }
                            } else {
                                requestSingleLocation(manager, provider)
                            }
                        } catch (_: Exception) {
                            null
                        }
                        if (fix != null) channel.trySend(fix)
                    }
                }
                val result = withTimeoutOrNull(12_000L) { channel.receive() }
                requests.forEach { it.cancel() }
                channel.close()
                result
            }

            // Watermark hanya memakai fix yang baru diminta pada sesi ini.
            // Last-known/cache sengaja tidak dipakai agar lokasi lama tidak disamarkan sebagai lokasi terkini.
            val fix = currentFix ?: return@withContext null

            val coordinates = String.format(Locale.US, "%.6f, %.6f", fix.latitude, fix.longitude)
            val address = try {
                if (!Geocoder.isPresent()) {
                    ""
                } else {
                    val geocoder = Geocoder(context, Locale("id", "ID"))
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        withTimeoutOrNull(5_000L) {
                            suspendCancellableCoroutine<String> { continuation ->
                                geocoder.getFromLocation(
                                    fix.latitude,
                                    fix.longitude,
                                    1,
                                    object : Geocoder.GeocodeListener {
                                        override fun onGeocode(addresses: MutableList<android.location.Address>) {
                                            if (continuation.isActive) {
                                                continuation.resume(addresses.firstOrNull()?.getAddressLine(0)?.let(::formatWatermarkAddress).orEmpty())
                                            }
                                        }

                                        override fun onError(errorMessage: String?) {
                                            if (continuation.isActive) continuation.resume("")
                                        }
                                    }
                                )
                            }
                        }.orEmpty()
                    } else {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(fix.latitude, fix.longitude, 1)
                            ?.firstOrNull()
                            ?.getAddressLine(0)
                            ?.let(::formatWatermarkAddress)
                            .orEmpty()
                    }
                }
            } catch (_: Exception) { "" }

            val altitude = if (fix.hasAltitude()) {
                String.format(Locale("id", "ID"), "%.1f m", fix.altitude)
            } else ""

            val weather = try {
                val endpoint = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=${fix.latitude}&longitude=${fix.longitude}&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m&timezone=auto"
                )
                val connection = (endpoint.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 3000
                    readTimeout = 3000
                    requestMethod = "GET"
                }
                try {
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val current = json.getJSONObject("current")
                    val code = current.optInt("weather_code", -1)
                    val description = when (code) {
                        0 -> "Cerah"
                        1, 2 -> "Cerah berawan"
                        3 -> "Berawan"
                        45, 48 -> "Berkabut"
                        51, 53, 55, 56, 57 -> "Gerimis"
                        61, 63, 65, 66, 67 -> "Hujan"
                        71, 73, 75, 77 -> "Salju"
                        80, 81, 82 -> "Hujan lokal"
                        85, 86 -> "Hujan salju"
                        95, 96, 99 -> "Badai petir"
                        else -> "Cuaca"
                    }
                    val temp = current.optDouble("temperature_2m", Double.NaN)
                    val humidity = current.optInt("relative_humidity_2m", -1)
                    if (temp.isNaN()) description else
                        "$description • ${String.format(Locale.US, "%.1f", temp)}°C" +
                            if (humidity >= 0) " • RH $humidity%" else ""
                } finally {
                    connection.disconnect()
                }
            } catch (_: Exception) { "" }

            WatermarkLocationData(
                address = address,
                coordinates = coordinates,
                weather = weather,
                altitude = altitude
            )
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }
}


@OptIn(markerClass = [UnstableApi::class])
@UnstableApi
private suspend fun createPhotoWatermarkOverlayForVideo(
    context: Context,
    sourceFile: File,
    outputFile: File,
    config: WatermarkConfig,
    logoBitmap: Bitmap?,
    captureDate: Date,
    photoCode: String,
    filter: CameraFilterConfig = CameraFilterConfig()
) {
    if (!sourceFile.exists() || sourceFile.length() <= 0L) {
        throw IOException("File video sumber kosong")
    }

    val overlayBitmap = if (config.enabled) {
        val retriever = android.media.MediaMetadataRetriever()
        val dimensions = try {
            retriever.setDataSource(sourceFile.absolutePath)
            val sourceWidth = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                ?: throw IOException("Lebar video tidak terbaca")
            val sourceHeight = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                ?: throw IOException("Tinggi video tidak terbaca")
            val rotation = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            VideoWatermarkFrameTransform.fromEncodedFrame(sourceWidth, sourceHeight, rotation)
        } finally {
            retriever.release()
        }
        val displayOverlay = createPhotoWatermarkOverlay(
            context = context,
            width = dimensions.displayWidth,
            height = dimensions.displayHeight,
            config = config,
            logoBitmap = logoBitmap,
            captureDate = captureDate,
            photoCode = photoCode
        )
        if (dimensions.overlayCounterRotationDegrees == 0) {
            displayOverlay
        } else {
            val rotationMatrix = android.graphics.Matrix().apply {
                setRotate(dimensions.overlayCounterRotationDegrees.toFloat())
            }
            try {
                val frameOverlay = Bitmap.createBitmap(
                    displayOverlay,
                    0,
                    0,
                    displayOverlay.width,
                    displayOverlay.height,
                    rotationMatrix,
                    true
                )
                if (frameOverlay.width != dimensions.encodedWidth ||
                    frameOverlay.height != dimensions.encodedHeight
                ) {
                    frameOverlay.recycle()
                    throw IOException("Dimensi watermark tidak cocok dengan frame video")
                }
                frameOverlay
            } finally {
                displayOverlay.recycle()
            }
        }
    } else null

    try {
        outputFile.delete()
        val videoEffects = buildList<androidx.media3.common.Effect> {
            if (!filter.isOriginal) {
                val androidMatrix = cameraFilterMatrix(filter).array
                val media3Matrix = colorMatrix4x5ToOpenGl4x4(androidMatrix)
                add(object : RgbMatrix {
                    override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray =
                        media3Matrix
                })
            }
            overlayBitmap?.let { bitmap ->
                add(OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(bitmap))))
            }
        }

        val editedItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(sourceFile)))
            .setEffects(Effects(emptyList(), videoEffects))
            .build()
        kotlinx.coroutines.suspendCancellableCoroutine<Unit> { continuation ->
            val transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (continuation.isActive) continuation.resume(Unit)
                    }
                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        if (continuation.isActive) continuation.resumeWithException(exportException)
                    }
                })
                .build()
            continuation.invokeOnCancellation {
                // Transformer is bound to its application looper; cancel on the main executor.
                context.mainExecutor.execute {
                    runCatching { transformer.cancel() }
                }
            }
            try {
                transformer.start(editedItem, outputFile.absolutePath)
            } catch (exception: Exception) {
                if (continuation.isActive) continuation.resumeWithException(exception)
            }
        }
        if (!outputFile.exists() || outputFile.length() <= 0L) {
            throw IOException("Hasil pemrosesan video kosong")
        }
    } finally {
        overlayBitmap?.recycle()
    }
}

private fun saveVideoToMediaStore(context: Context, sourceFile: File, displayName: String): Uri {
    if (!sourceFile.exists() || !sourceFile.isFile || sourceFile.length() <= 0L) {
        throw java.io.IOException("File sumber video kosong atau tidak tersedia")
    }

    val safeName = if (displayName.endsWith(".mp4", ignoreCase = true)) displayName else "$displayName.mp4"
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
        put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Video.Media.RELATIVE_PATH, "DCIM/eMARK")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }

    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        ?: throw java.io.IOException("Android gagal membuat entri video di MediaStore")

    try {
        val expectedBytes = sourceFile.length()
        val copiedBytes = resolver.openOutputStream(uri, "w")?.use { output ->
            FileInputStream(sourceFile).use { input -> input.copyTo(output) }
        } ?: throw java.io.IOException("Android gagal membuka lokasi penyimpanan video")

        if (copiedBytes != expectedBytes) {
            throw java.io.IOException("Penyalinan video tidak lengkap ($copiedBytes/$expectedBytes byte)")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val ready = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            val updated = resolver.update(uri, ready, null, null)
            if (updated <= 0) {
                throw java.io.IOException("Video tersalin tetapi gagal difinalisasi di galeri")
            }
        }
        return uri
    } catch (exception: Exception) {
        resolver.delete(uri, null, null)
        throw exception
    }
}


private fun loadLatestMedia(context: Context): Pair<Uri, Bitmap?>? {
    return try {
        fun findLatest(collection: Uri, idColumn: String, dateColumn: String): Pair<Uri, Long>? {
            // Only surface eMARK-owned captures; querying the whole library can
            // return another app's media and mismatch the latest-media thumbnail.
            val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ?"
            } else null
            val selectionArgs = if (selection != null) arrayOf("DCIM/eMARK/") else null
            return context.contentResolver.query(
                collection,
                arrayOf(idColumn, dateColumn),
                selection,
                selectionArgs,
                "$dateColumn DESC"
            )?.use { cursor ->
                if (!cursor.moveToFirst()) {
                    null
                } else {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(idColumn))
                    val date = cursor.getLong(cursor.getColumnIndexOrThrow(dateColumn))
                    Uri.withAppendedPath(collection, id.toString()) to date
                }
            }
        }

        val latestImage = findLatest(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_ADDED
        )
        val latestVideo = findLatest(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATE_ADDED
        )
        val latest = listOfNotNull(latestImage, latestVideo).maxByOrNull { it.second } ?: return null
        val uri = latest.first
        val thumb = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.loadThumbnail(uri, Size(128, 128), null)
            } else {
                @Suppress("DEPRECATION")
                ThumbnailUtils.extractThumbnail(
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri),
                    128,
                    128
                )
            }
        } catch (_: Exception) {
            null
        }
        uri to thumb
    } catch (_: Exception) {
        null
    }
}

private fun Modifier.softGlassYellowIndicator(): Modifier =
    this
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFE98A),
                    Color(0xFFFFD21F),
                    Color(0xFFE9AE00)
                )
            ),
            CircleShape
        )
        .border(
            width = 0.8.dp,
            color = Color.White.copy(alpha = 0.38f),
            shape = CircleShape
        )

@Composable
private fun WatermarkCameraPreview(
    config: WatermarkConfig,
    logoBitmap: Bitmap?,
    currentTimeMillis: Long,
    photoCode: String,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val previewWidthPx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val previewHeightPx = with(density) { maxHeight.roundToPx() }.coerceAtLeast(1)
        val previewContext = androidx.compose.ui.platform.LocalContext.current
        val captureDate = remember(currentTimeMillis) { Date(currentTimeMillis) }
        val previewBitmap = remember(
            config, logoBitmap, currentTimeMillis, photoCode, previewWidthPx, previewHeightPx
        ) {
            createPhotoWatermarkOverlay(
                context = previewContext,
                width = previewWidthPx,
                height = previewHeightPx,
                config = config,
                logoBitmap = logoBitmap,
                captureDate = captureDate,
                photoCode = photoCode
            )
        }
        androidx.compose.runtime.DisposableEffect(previewBitmap) {
            onDispose {
                if (!previewBitmap.isRecycled) previewBitmap.recycle()
            }
        }
        Image(
            bitmap = previewBitmap.asImageBitmap(),
            contentDescription = "Pratinjau watermark kamera",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ZoomPresetSelector(
    zoomRatio: Float,
    minZoom: Float,
    maxZoom: Float,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onPresetSelected: (Float) -> Unit,
    onZoomDrag: (Float) -> Unit,
    onOpenDial: () -> Unit,
    onCloseDial: () -> Unit,
    modifier: Modifier = Modifier
) {
    fun formatZoom(value: Float): String {
        val formatted = String.format(Locale.US, "%.1f", value)
        return if (formatted.endsWith(".0")) {
            formatted.dropLast(2) + "x"
        } else {
            formatted + "x"
        }
    }

    val safeMin = minZoom.coerceAtLeast(0.1f)
    val safeMax = maxZoom.coerceAtLeast(safeMin).coerceAtMost(25f)

    // Tampilkan hanya rasio ultrawide yang benar-benar berada di dalam
    // rentang CameraX. Jangan membulatkan minZoom 0.7x menjadi preset 0.6x.
    // Ini memvalidasi rasio yang dapat diminta CameraX, bukan menjamin
    // perpindahan lensa fisik pada setiap vendor; itu tetap perlu uji perangkat.
    val widePreset = when {
        safeMin <= 0.5f -> 0.5f
        safeMin <= 0.6f -> 0.6f
        else -> null
    }

    val (mainPresets, extraPresets) = remember(widePreset, safeMax) {
        val main = listOfNotNull(widePreset) +
            listOf(1f, 2f) +
            (if (widePreset == null) listOf(3f) else emptyList())

        val extra = listOf(5f, 10f)
            .filter { it <= safeMax }
            .filter { it !in main }

        main to extra
    }

    var activeExtraPreset by remember { mutableStateOf<Float?>(null) }
    var dismissedForZoom by remember { mutableStateOf<Float?>(null) }
    var capsuleInteractionTick by remember { mutableIntStateOf(0) }

    val isExtraExpandedLatest by rememberUpdatedState(expanded)
    val activeExtraPresetLatest by rememberUpdatedState(activeExtraPreset)

    fun closeExtra() {
        onExpandedChange(false)
        dismissedForZoom = zoomRatio
    }

    // Auto-collapse preset tambahan setelah 6 detik tanpa interaksi pada kapsul.
    LaunchedEffect(expanded, capsuleInteractionTick) {
        if (expanded) {
            delay(6_000L)
            closeExtra()
        }
    }

    val showActualPill = remember(zoomRatio, mainPresets, extraPresets) {
        val allPresets = mainPresets + extraPresets
        allPresets.none { kotlin.math.abs(it - zoomRatio) < 0.01f }
    }

    val activeMainIndex = remember(zoomRatio, mainPresets) {
        mainPresets.indexOfFirst { kotlin.math.abs(it - zoomRatio) < 0.01f }
    }

    LaunchedEffect(zoomRatio, extraPresets, dismissedForZoom) {
        val matchedExtra = extraPresets.firstOrNull {
            kotlin.math.abs(it - zoomRatio) < 0.01f
        }

        if (activeExtraPresetLatest != null && activeExtraPresetLatest !in extraPresets) {
            activeExtraPreset = null
        } else if (activeExtraPresetLatest != matchedExtra) {
            activeExtraPreset = matchedExtra
        }

        if (dismissedForZoom != null && matchedExtra == null) {
            dismissedForZoom = null
            return@LaunchedEffect
        }

        val isDismissed = dismissedForZoom != null &&
            kotlin.math.abs(dismissedForZoom!! - zoomRatio) < 0.01f

        if (matchedExtra != null && !isExtraExpandedLatest && !isDismissed) {
            onExpandedChange(true)
        }
    }

    Row(
        modifier = modifier.animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Kapsul utama: 84dp x 28dp, tiga slot masing-masing 28dp.
        Box(
            modifier = Modifier
                .width(84.dp)
                .height(28.dp)
                .background(Color(0xFF2C2C2E), CircleShape)
                .pointerInput(safeMin, safeMax) {
                    detectHorizontalDragGestures(
                        onDragStart = { onOpenDial() },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            onZoomDrag(dragAmount)
                        },
                        onDragEnd = { onCloseDial() },
                        onDragCancel = { onCloseDial() }
                    )
                }
        ) {
            if (activeMainIndex >= 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 28.dp * activeMainIndex)
                        .size(28.dp)
                        .softGlassYellowIndicator()
                )
            }

            Row {
                mainPresets.forEachIndexed { index, preset ->
                    val isActive = index == activeMainIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isActive) Color.Black else Color.White,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "zoom_main_text"
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                capsuleInteractionTick++
                                activeExtraPreset = null
                                dismissedForZoom = null
                                onPresetSelected(preset.coerceIn(safeMin, safeMax))
                                if (extraPresets.isNotEmpty()) onExpandedChange(true)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatZoom(preset),
                            color = textColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Preset tambahan: 7dp dari kapsul utama, 6dp antar-pill.
        AnimatedVisibility(
            visible = expanded && extraPresets.isNotEmpty(),
            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + expandHorizontally(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Start
            ),
            exit = fadeOut(tween(220, easing = FastOutSlowInEasing)) + shrinkHorizontally(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Start
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(7.dp))

                extraPresets.forEachIndexed { index, preset ->
                    if (index > 0) Spacer(modifier = Modifier.width(6.dp))
                    val isActive = activeExtraPreset == preset
                    val textColor by animateColorAsState(
                        targetValue = if (isActive) Color.Black else Color.White,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "zoom_extra_text"
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                if (isActive) Color.Yellow else Color(0xFF2C2C2E),
                                CircleShape
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                capsuleInteractionTick++
                                if (activeExtraPreset == preset) {
                                    closeExtra()
                                } else {
                                    activeExtraPreset = preset
                                    dismissedForZoom = null
                                    onPresetSelected(preset.coerceIn(safeMin, safeMax))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatZoom(preset),
                            color = textColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Pill zoom aktual adalah indikator non-interaktif.
        AnimatedVisibility(
            visible = showActualPill,
            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + expandHorizontally(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Start
            ),
            exit = fadeOut(tween(220, easing = FastOutSlowInEasing)) + shrinkHorizontally(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Start
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(7.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .softGlassYellowIndicator(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatZoom(zoomRatio),
                        color = Color.Black,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun IphoneArcZoomDial(
    zoomRatio: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChange: (Float) -> Unit,
    onPresetSelected: (Float) -> Unit,
    onOutsidePresetTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeMin = minZoom.coerceAtLeast(0.1f)
    val safeMax = maxZoom.coerceAtLeast(safeMin).coerceAtMost(25.0f)
    val safeRange = (safeMax - safeMin).coerceAtLeast(0.1f)
    // Ambil nilai zoom terbaru selama gesture tanpa me-restart pointerInput tiap frame.
    val latestZoomRatio by rememberUpdatedState(zoomRatio)
    val latestOnZoomChange by rememberUpdatedState(onZoomChange)

    val degreesPerZoomUnit = if (safeRange <= 6f) 26f else 12f
    val textMeasurer = rememberTextMeasurer()

    val scaleMarks = remember(safeMin, safeMax) {
        listOf(
            0.5f to "13 MM",
            1.0f to "26 MM",
            2.0f to "52 MM",
            3.0f to "78 MM",
            5.0f to "120 MM",
            10.0f to "240 MM",
            15.0f to "360 MM",
            25.0f to "600 MM"
        ).filter { (value, _) -> value in (safeMin - 0.01f)..(safeMax + 0.01f) }
    }

    val activeZoomLabel = remember(zoomRatio) {
        String.format(Locale.US, "%.1fx", zoomRatio)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(174.dp)
            .pointerInput(onOutsidePresetTap) {
                detectTapGestures(onTap = { onOutsidePresetTap() })
            }
            .pointerInput(safeMin, safeMax) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val deltaZoom = (dragAmount / 220f) * safeRange
                    latestOnZoomChange((latestZoomRatio + deltaZoom).coerceIn(safeMin, safeMax))
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            val w = size.width

            val arcTopY = 18.dp.toPx()
            val radiusPx = w * 0.56f
            val centerX = w / 2f
            val centerY = arcTopY + radiusPx

            drawCircle(
                brush = Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.40f),
                    0.65f to Color.Black.copy(alpha = 0.28f),
                    1.0f to Color.Black.copy(alpha = 0.14f)
                ),
                radius = radiusPx,
                center = Offset(centerX, centerY)
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.30f),
                radius = radiusPx,
                center = Offset(centerX, centerY),
                style = Stroke(width = 1.2.dp.toPx())
            )

            val stepDeg = 2.0f
            val minAngleDeg = -90f + (safeMin - zoomRatio) * degreesPerZoomUnit
            val maxAngleDeg = -90f + (safeMax - zoomRatio) * degreesPerZoomUnit

            val startIdx = floor((minAngleDeg - (-90f)) / stepDeg).toInt()
            val endIdx = ceil((maxAngleDeg - (-90f)) / stepDeg).toInt()

            for (idx in startIdx..endIdx) {
                val angleDeg = -90f + idx * stepDeg
                if (angleDeg < -148f || angleDeg > -32f) continue

                val angleRad = Math.toRadians(angleDeg.toDouble())
                val isMajor = idx % 5 == 0
                val tickLen = if (isMajor) 10.5.dp.toPx() else 5.5.dp.toPx()
                val outerR = radiusPx - 3.dp.toPx()
                val innerR = outerR - tickLen

                val pOuter = Offset(
                    x = centerX + (outerR * cos(angleRad)).toFloat(),
                    y = centerY + (outerR * sin(angleRad)).toFloat()
                )
                val pInner = Offset(
                    x = centerX + (innerR * cos(angleRad)).toFloat(),
                    y = centerY + (innerR * sin(angleRad)).toFloat()
                )

                val isCenterPointerTick = abs(angleDeg - (-90f)) < (stepDeg * 0.55f)
                drawLine(
                    color = when {
                        isCenterPointerTick -> AccentYellow
                        isMajor -> Color.White.copy(alpha = 0.78f)
                        else -> Color.White.copy(alpha = 0.34f)
                    },
                    start = pInner,
                    end = pOuter,
                    strokeWidth = if (isCenterPointerTick) 2.2.dp.toPx() else if (isMajor) 1.4.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            scaleMarks.forEach { (markZoom, mmText) ->
                val angleDeg = -90f + (markZoom - zoomRatio) * degreesPerZoomUnit
                if (angleDeg < -144f || angleDeg > -36f) return@forEach

                val angleRad = Math.toRadians(angleDeg.toDouble())
                val labelRadius = radiusPx - 28.dp.toPx()
                val lx = centerX + (labelRadius * cos(angleRad)).toFloat()
                val ly = centerY + (labelRadius * sin(angleRad)).toFloat()

                val isNearActive = abs(zoomRatio - markZoom) < 0.35f
                val numString = if (markZoom == 1.0f) {
                    "1"
                } else {
                    String.format(Locale.US, "%.1f", markZoom).removeSuffix(".0")
                }

                val numStyle = TextStyle(
                    color = if (isNearActive) AccentYellow else Color.White.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    fontWeight = if (isNearActive) FontWeight.Bold else FontWeight.SemiBold
                )
                val numLayout = textMeasurer.measure(text = numString, style = numStyle)
                drawText(
                    textLayoutResult = numLayout,
                    topLeft = Offset(
                        x = lx - numLayout.size.width / 2f,
                        y = ly - numLayout.size.height / 2f
                    )
                )

                val mmStyle = TextStyle(
                    color = if (isNearActive) AccentYellow.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.52f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium
                )
                val mmLayout = textMeasurer.measure(text = mmText, style = mmStyle)
                drawText(
                    textLayoutResult = mmLayout,
                    topLeft = Offset(
                        x = lx - mmLayout.size.width / 2f,
                        y = ly + numLayout.size.height / 2f + 1.dp.toPx()
                    )
                )
            }

            val tipY = arcTopY - 2.dp.toPx()
            val baseY = tipY - 8.5.dp.toPx()
            val halfW = 5.5.dp.toPx()
            val pointerPath = Path().apply {
                moveTo(centerX, tipY)
                lineTo(centerX - halfW, baseY)
                lineTo(centerX + halfW, baseY)
                close()
            }
            drawPath(pointerPath, color = AccentYellow)

            drawRect(
                brush = Brush.horizontalGradient(
                    0.00f to Color.Transparent,
                    0.08f to Color.Black,
                    0.92f to Color.Black,
                    1.00f to Color.Transparent
                ),
                blendMode = BlendMode.DstIn
            )
        }

        Text(
            text = activeZoomLabel,
            color = AccentYellow,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 96.dp)
        )
    }
}

@Composable
fun ModeSelectorLiquidGlass(
    selectedMode: String,
    onModeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    rotationDegrees: Float = 0f
) {
    val modes = listOf("VIDEO", "PHOTO", "PORTRAIT")
    val selectedIndex = modes.indexOf(selectedMode).coerceAtLeast(0)
    val density = LocalDensity.current

    val pillWidth = 68.dp
    val pillHeight = 32.dp
    val gapWidth = 4.dp
    val travelPx = with(density) { (pillWidth + gapWidth).toPx() }

    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var dragVelocityBoost by remember { mutableFloatStateOf(0f) }

    val targetProgress = if (isDragging) dragProgress else selectedIndex.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(
            dampingRatio = 0.92f,
            stiffness = if (isDragging) Spring.StiffnessHigh else 260f
        ),
        label = "liquid_pill_slide"
    )

    val stretchTarget = if (isDragging) {
        dragVelocityBoost.coerceIn(0.15f, 1f)
    } else {
        (abs(animatedProgress - selectedIndex.toFloat()) * 1.6f).coerceIn(0f, 1f)
    }
    val animatedStretch by animateFloatAsState(
        targetValue = stretchTarget,
        animationSpec = spring(
            dampingRatio = 0.92f,
            stiffness = 260f
        ),
        label = "liquid_pill_stretch"
    )

    val currentModeState by rememberUpdatedState(selectedMode)

    Box(
        modifier = modifier
            .wrapContentSize()
            .liquidGlassSurface(shape = CircleShape)
            .padding(4.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragProgress = modes.indexOf(currentModeState).coerceAtLeast(0).toFloat()
                        dragVelocityBoost = 0.25f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val nextProgress = (dragProgress + dragAmount / travelPx).coerceIn(0f, 2f)
                        dragProgress = nextProgress
                        dragVelocityBoost = (abs(dragAmount) / 18f).coerceIn(0.2f, 1f)
                        val crossedIndex = nextProgress.roundToInt().coerceIn(0, 2)
                        val crossedMode = modes[crossedIndex]
                        if (crossedMode != currentModeState && abs(nextProgress - crossedIndex) <= 0.48f) {
                            onModeSelected(crossedMode)
                        }
                    },
                    onDragEnd = {
                        val finalMode = modes[dragProgress.roundToInt().coerceIn(0, 2)]
                        if (finalMode != currentModeState) {
                            onModeSelected(finalMode)
                        }
                        isDragging = false
                        dragVelocityBoost = 0f
                    },
                    onDragCancel = {
                        isDragging = false
                        dragVelocityBoost = 0f
                    }
                )
            }
    ) {
        // Pil aktif berwarna kuning #FFD200 (sesuai mockup)
        Box(
            modifier = Modifier
                .offset { IntOffset((animatedProgress * travelPx).roundToInt(), 0) }
                .size(pillWidth, pillHeight)
                .graphicsLayer {
                    scaleX = 1f + (0.04f * animatedStretch)
                    scaleY = 1f - (0.03f * animatedStretch)
                }
                .clip(CircleShape)
                .softGlassYellowIndicator()
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(gapWidth),
            verticalAlignment = Alignment.CenterVertically
        ) {
            modes.forEachIndexed { index, mode ->
                val isSelected = if (isDragging) {
                    abs(animatedProgress - index.toFloat()) < 0.5f
                } else {
                    mode == selectedMode
                }
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) ScreenBlack else Color.White.copy(alpha = 0.88f),
                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 260f),
                    label = "pill_text_color_$mode"
                )

                Box(
                    modifier = Modifier
                        .size(pillWidth, pillHeight)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onModeSelected(mode)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode,
                        modifier = Modifier.graphicsLayer { rotationZ = rotationDegrees },
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}


@Composable
private fun TopCameraIcon(
    kind: String,
    active: Boolean,
    valueLabel: String? = null,
    enabled: Boolean = true,
    rotationDegrees: Float = 0f,
    onClick: () -> Unit
) {
    val tint = if (!enabled) Color.Gray else if (active) AccentYellow else Color.White
    val iconKind = when (kind) {
        "timer" -> if (active) "timer" else "timer-off"
        "flash" -> if (active) "flash" else "flash-off"
        else -> kind
    }
    Box(
        modifier = Modifier
            .width(if (valueLabel != null) 38.dp else 34.dp)
            .height(42.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.graphicsLayer { rotationZ = rotationDegrees },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val drawableId = when (kind) {
                "flash" -> R.drawable.ic_emark_flash
                "filter" -> R.drawable.ic_emark_effects
                "steady" -> R.drawable.ic_emark_super_steady
                "settings" -> R.drawable.ic_emark_settings
                "timer" -> R.drawable.ic_emark_timer
                "night" -> R.drawable.ic_emark_night
                "grid" -> R.drawable.ic_emark_grid
                "resolution" -> R.drawable.ic_emark_resolution
                else -> 0
            }
            if (drawableId != 0) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = null,
                    modifier = Modifier.size(if (valueLabel == null) 20.dp else 17.dp),
                    colorFilter = ColorFilter.tint(tint)
                )
            } else {
                CanvasGlyph(kind = iconKind, color = tint, size = if (valueLabel == null) 20 else 17)
            }
            valueLabel?.let { label ->
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    label,
                    color = tint,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.1.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun RoundControl(
    symbol: String,
    active: Boolean = false,
    size: Int = 46,
    rotationDegrees: Float = 0f,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    gallery: Boolean = false,
    thumbnail: Bitmap? = null
) {
    if (gallery) {
        Box(
            modifier = Modifier
                .size(size.dp)
                .clip(CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(Color.Black)
                .pointerInput(onClick, onLongClick) {
                    detectTapGestures(
                        onTap = { onClick() },
                        onLongPress = { onLongClick?.invoke() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = "Galeri terakhir",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .size(size.dp)
                .liquidGlassSurface(shape = CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (symbol == "pause" || symbol == "resume" || symbol == "switch") {
                Box(Modifier.graphicsLayer { rotationZ = rotationDegrees }) {
                    CanvasGlyph(
                        kind = symbol,
                        color = Color.White,
                        size = if (symbol == "switch") 24 else 22
                    )
                }
            }
        }
    }
}


