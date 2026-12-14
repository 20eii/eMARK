package com.emark.app

// FIXED BUILD — see LAPORAN_AUDIT_eMARK.md for full changelog.
// P0 fixes: EXIF transpose, rotation, permission OR-bug,
// double-bind night extension, recording-stop race, OOM sampled decode, unique photo code.

import android.Manifest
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
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.media.MediaActionSound
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Rational
import android.view.Surface
import android.util.Size
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
import kotlin.random.Random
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

private data class WatermarkConfig(
    val enabled: Boolean = true,
    val logoEnabled: Boolean = false,
    val logoPosition: String = "FOLLOW", // FOLLOW, TOP_LEFT, TOP_RIGHT, CENTER
    val logoScale: Float = 1.0f,
    val logoAlpha: Float = 1.0f,
    val logoOutline: Boolean = false,
    val logoRounded: Boolean = false,
    val logoRemoveBg: Boolean = false,
    val brandColorHex: Long = 0xFFF7B500L,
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
    val photoCodeEnabled: Boolean = true
)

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
@Composable
private fun CameraFoundationScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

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

    var selectedMode by remember { mutableStateOf("PHOTO") }
    var flashMode by remember { mutableStateOf("OFF") }
    var cameraControlsExpanded by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    var showRatioPopup by remember { mutableStateOf(false) }
    var showFlashPopup by remember { mutableStateOf(false) }
    var showTimerPopup by remember { mutableStateOf(false) }
    var showTemplateEditor by remember { mutableStateOf(false) }
    var templateReturnAspectRatio by remember { mutableStateOf<String?>(null) }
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

    val cameraPreferences = remember(context) {
        context.getSharedPreferences("camera_preferences", Context.MODE_PRIVATE)
    }
    var gridEnabled by remember {
        mutableStateOf(cameraPreferences.getBoolean("grid_enabled", false))
    }
    var timerSeconds by remember {
        mutableIntStateOf(cameraPreferences.getInt("timer_seconds", 0).takeIf { it in listOf(0, 3, 5, 10) } ?: 0)
    }
    var shutterSoundEnabled by remember {
        mutableStateOf(cameraPreferences.getBoolean("shutter_sound_enabled", false))
    }
    var photo48MpSize by remember { mutableStateOf<Size?>(null) }
    var photoResolution by remember {
        mutableStateOf(
            cameraPreferences.getString("photo_resolution", "12MP")
                ?.let { if (it == "4K") "8MP" else it }
                ?.takeIf { it == "8MP" || it == "12MP" || it == "48MP" } ?: "12MP"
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

    var wmConfig by remember {
        mutableStateOf(loadWatermarkConfig(cameraPreferences))
    }
    fun updateWatermark(transform: (WatermarkConfig) -> WatermarkConfig) {
        val updated = transform(wmConfig)
        wmConfig = updated
        saveWatermarkConfig(cameraPreferences, updated)
    }

    var rawLogoBitmap by remember {
        mutableStateOf(loadSavedWatermarkLogo(context))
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
        templateReturnAspectRatio?.let { savedRatio ->
            photoAspectRatio = savedRatio
            templateReturnAspectRatio = null
        }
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
    var cameraBindVersion by remember { mutableIntStateOf(0) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isRecordingPaused by remember { mutableStateOf(false) }
    var recordingElapsedSeconds by remember { mutableIntStateOf(0) }
    var recordingDotVisible by remember { mutableStateOf(true) }
    var isPreparingVideo by remember { mutableStateOf(false) }
    var shutterFlashAlpha by remember { mutableFloatStateOf(0f) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var countdownIsActive by remember { mutableStateOf(false) }

    var latestMediaUri by remember { mutableStateOf<Uri?>(null) }
    var latestThumbBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var minZoom by remember { mutableFloatStateOf(1.0f) }
    var maxZoom by remember { mutableFloatStateOf(1.0f) }
    var showZoomDial by remember { mutableStateOf(false) }
    var zoomPresetsExpanded by remember { mutableStateOf(false) }

    fun flipCameraTo(targetFront: Boolean) {
        if (isCameraFlipAnimating || targetFront == useFrontCamera) return
        coroutineScope.launch {
            isCameraFlipAnimating = true
            try {
                cameraFlipRotation.snapTo(0f)
                cameraFlipScale.snapTo(1f)
                cameraFlipBlur.snapTo(0f)
                coroutineScope.launch {
                    cameraFlipBlur.animateTo(6f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                    cameraFlipBlur.animateTo(0f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                }
                cameraFlipScale.animateTo(0.88f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                cameraFlipRotation.animateTo(90f, animationSpec = tween(180, easing = FastOutSlowInEasing))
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

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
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
        if (!isGranted) {
            Toast.makeText(context, "Video akan direkam tanpa suara", Toast.LENGTH_SHORT).show()
        }
    }

    var isFetchingLocation by remember { mutableStateOf(false) }
    var isCapturingPhoto by remember { mutableStateOf(false) }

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
                    Toast.makeText(context, "Data GPS dan watermark diperbarui", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Lokasi belum tersedia. Aktifkan GPS dan coba lagi.", Toast.LENGTH_LONG).show()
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
            Toast.makeText(context, "Izin lokasi diperlukan untuk watermark GPS", Toast.LENGTH_LONG).show()
        }
    }

    fun refreshWatermarkLocation() {
        if (isFetchingLocation) return
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            loadAndApplyLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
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

    LaunchedEffect(selectedMode) {
        if (
            selectedMode == "VIDEO" &&
            !audioGranted &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
        ) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(granted) {
        if (granted && latestThumbBitmap == null) {
            val latest = withContext(Dispatchers.IO) { loadLatestMedia(context) }
            latestMediaUri = latest?.first
            latestThumbBitmap = latest?.second
        }
    }

    LaunchedEffect(granted, useFrontCamera, selectedMode, nightModeEnabled, photoAspectRatio, photoResolution, photo48MpSize, fullPreviewSize, isRecording) {
        // FIX P1-10/11: jangan rebind (dan jangan stop recording) di tengah rekaman.
        // Mode/kamera sudah diblokir di UI saat recording, jadi ini jaring pengaman terakhir.
        if (isRecording) return@LaunchedEffect
        if (!granted) return@LaunchedEffect

        val bindVersion = ++cameraBindVersion
        videoCapture = null
        imageCapture = null
        activeRecording?.stop()
        activeRecording = null
        isRecording = false

        val mainExecutor = ContextCompat.getMainExecutor(context)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(providerListener@{
            if (bindVersion != cameraBindVersion) return@providerListener

            try {
                val cameraProvider = cameraProviderFuture.get()
                val baseSelector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                @Suppress("DEPRECATION")
                fun bindCamera(selector: CameraSelector): Boolean {
                    try {
                        // Video selalu 16:9; foto mengikuti rasio yang dipilih pengguna.
                        val ratioKey = if (selectedMode == "VIDEO") "9:16" else photoAspectRatio // FIX V3: video selalu 9:16 portrait
                        // FIX V3: 3:4 & 9:16 punya targetAspect sendiri. FULL = tanpa crop (lihat viewPort=null).
                        val targetAspect = when (ratioKey) {
                            "9:16" -> AspectRatio.RATIO_16_9
                            "1:1" -> AspectRatio.RATIO_4_3 // 1:1 dicapai via ViewPort crop, bukan targetAspect
                            "FULL" -> AspectRatio.RATIO_4_3 // FULL = sensor native, jangan paksa 16:9
                            else -> AspectRatio.RATIO_4_3 // 3:4
                        }
                        val targetRotation = previewView.display?.rotation ?: Surface.ROTATION_0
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
                                Rational(fullPreviewSize.width, fullPreviewSize.height)
                            } else null
                            else -> if (isPortrait) Rational(3, 4) else Rational(4, 3) // 3:4
                        }

                        // Preview dan hasil capture memakai viewport crop yang sama.
                        // FIX V3: ViewPort HANYA jika ada crop. FULL = null -> preview & capture pakai sensor penuh,
                        // jadi yang lu lihat di preview = yang kesimpan (tidak ada crop tersembunyi).
                        val viewPort = cropRatio?.let {
                            ViewPort.Builder(it, targetRotation).setScaleType(ViewPort.FILL_CENTER).build()
                        }

                        fun createPreviewUseCase(): Preview {
                            return Preview.Builder()
                                .setTargetAspectRatio(targetAspect)
                                .setTargetRotation(targetRotation) // FIX P1: was missing — rotation relied on ViewPort only
                                .build()
                                .also { it.setSurfaceProvider(previewView.surfaceProvider) }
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
                        val targetPhotoSize = if (photoResolution == "48MP" && native48MpSize != null) {
                            if (photoAspectRatio == "FULL") native48MpSize
                            else Size(minOf(native48MpSize.width, native48MpSize.height), maxOf(native48MpSize.width, native48MpSize.height))
                        } else when (photoAspectRatio) {
                            "9:16" -> if (photoResolution == "12MP") Size(2268, 4032) else Size(2160, 3840)
                            "1:1" -> if (photoResolution == "12MP") Size(3024, 3024) else Size(2160, 2160)
                            "FULL" -> if (photoResolution == "12MP") Size(4032, 3024) else Size(4000, 3000) // sensor native, tanpa crop
                            else -> if (photoResolution == "12MP") Size(3024, 4032) else Size(2448, 3264) // 3:4 portrait
                        }
                        val preferredImageCapture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .setTargetResolution(targetPhotoSize)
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

                        val recorder = Recorder.Builder()
                            .setQualitySelector(QualitySelector.from(Quality.FHD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)))
                            .build()
                        val builtVideoCapture = VideoCapture.withOutput(recorder)

                        cameraProvider.unbindAll()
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
                                    .setTargetAspectRatio(targetAspect)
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
                        cameraInstance = boundCamera
                        val jpegSizes = runCatching {
                            val streamMap = Camera2CameraInfo.from(boundCamera.cameraInfo)
                                .getCameraCharacteristic(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                            streamMap?.getOutputSizes(ImageFormat.JPEG)?.toList().orEmpty()
                        }.getOrDefault(emptyList())
                        photo48MpSize = jpegSizes
                            .filter { it.width.toLong() * it.height.toLong() >= 40_000_000L }
                            .maxByOrNull { it.width.toLong() * it.height.toLong() }
                        if (photoResolution == "48MP" && photo48MpSize == null) {
                            photoResolution = "12MP"
                            cameraPreferences.edit().putString("photo_resolution", "12MP").apply()
                        }
                        imageCapture = binding.second
                        videoCapture = if (selectedMode == "VIDEO") builtVideoCapture else null

                        val zoomState = boundCamera.cameraInfo.zoomState.value
                        val newMin = zoomState?.minZoomRatio ?: 1.0f
                        val newMax = (zoomState?.maxZoomRatio ?: newMin).coerceAtLeast(newMin)
                        minZoom = newMin
                        maxZoom = newMax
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
                        Toast.makeText(context, "Kamera gagal diaktifkan: ${exception.localizedMessage}", Toast.LENGTH_LONG).show()
                        return false
                    }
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
                                bindCamera(baseSelector)
                                Toast.makeText(context, "Bokeh tidak didukung kamera ini. Portrait memakai kamera standar.", Toast.LENGTH_SHORT).show()
                            }
                        } catch (_: Exception) {
                            portraitBokehAvailable = false
                            portraitBokehActive = false
                            bindCamera(baseSelector)
                            Toast.makeText(context, "Efek bokeh tidak tersedia. Portrait memakai kamera standar.", Toast.LENGTH_SHORT).show()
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
                                bindCamera(extensionsManager.getExtensionEnabledCameraSelector(baseSelector, ExtensionMode.NIGHT))
                            } else {
                                if (nightModeEnabled && !available) {
                                    nightModeEnabled = false
                                    Toast.makeText(context, "Mode malam tidak didukung kamera ini", Toast.LENGTH_SHORT).show()
                                }
                                bindCamera(baseSelector)
                            }
                        } catch (exception: Exception) {
                            nightExtensionAvailable = false
                            if (nightModeEnabled) {
                                nightModeEnabled = false
                                Toast.makeText(context, "Mode malam tidak tersedia: ${exception.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                            bindCamera(baseSelector)
                        }
                    }, mainExecutor)
                } else {
                    nightExtensionAvailable = false
                    portraitBokehAvailable = null
                    portraitBokehActive = false
                    bindCamera(baseSelector)
                }
            } catch (exception: Exception) {
                cameraInstance = null
                Toast.makeText(context, "Kamera gagal diinisialisasi: ${exception.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }, mainExecutor)
    }

    // FIX V3: pinch di preview sekarang update zoomRatio state (dulu badge/dial ketinggalan).
    LaunchedEffect(zoomRatioStateHolder.floatValue) {
        val v = zoomRatioStateHolder.floatValue
        if (v != zoomRatio && v in minZoom..maxZoom) zoomRatio = v
    }
    LaunchedEffect(zoomRatio, cameraInstance) {
        cameraInstance?.let { cam ->
            try {
                cam.cameraControl.setZoomRatio(zoomRatio)
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(flashMode, imageCapture, cameraInstance, useFrontCamera, nightModeEnabled, selectedMode) {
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
        val capture = imageCapture ?: return
        isCapturingPhoto = true

        coroutineScope.launch {
            try {
                // Lokasi memakai data terakhir yang tersimpan; shutter tidak menunggu GPS/geocoder/weather.
                // Jika belum tersedia, foto tetap diproses dan baris lokasi kosong otomatis dilewati.
                val configSnapshot = wmConfig

                val now = Date()
                val name = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(now)
                if (shutterSoundEnabled) {
                    try {
                        mediaActionSound.play(MediaActionSound.SHUTTER_CLICK)
                    } catch (_: Exception) {
                    }
                }
                shutterFlashAlpha = 0.55f

                if (!configSnapshot.enabled) {
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, "eMARK_$name")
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
                    capture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                isCapturingPhoto = false
                                latestMediaUri = outputFileResults.savedUri
                                coroutineScope.launch {
                                    latestThumbBitmap = withContext(Dispatchers.IO) { loadLatestMedia(context)?.second }
                                }
                                Toast.makeText(context, "Foto tersimpan", Toast.LENGTH_SHORT).show()
                            }
                            override fun onError(exception: ImageCaptureException) {
                                isCapturingPhoto = false
                                Toast.makeText(context, "Gagal mengambil foto", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    return@launch
                }

                val tempFile = File.createTempFile("emark_raw_$name", ".jpg", context.cacheDir)
                val tempOutputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                val logoSnapshot = processedLogoBitmap
                val codeSnapshot = generatePhotoCode()
                previewPhotoCode = codeSnapshot

                capture.takePicture(
                    tempOutputOptions,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            coroutineScope.launch {
                                try {
                                    val savedUri = withContext(Dispatchers.IO) {
                                        try {
                                            savePhotoWithWatermarkTemplate(
                                                context = context,
                                                sourceFile = tempFile,
                                                displayName = "eMARK_$name",
                                                config = configSnapshot,
                                                logoBitmap = logoSnapshot,
                                                captureDate = now,
                                                photoCode = codeSnapshot
                                            )
                                        } finally {
                                            tempFile.delete()
                                        }
                                    }
                                    if (savedUri != null) {
                                        latestMediaUri = savedUri
                                        latestThumbBitmap = withContext(Dispatchers.IO) { loadLatestMedia(context)?.second }
                                        Toast.makeText(context, "Foto dengan watermark tersimpan", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Gagal menyimpan foto watermark", Toast.LENGTH_SHORT).show()
                                    }
                                } finally {
                                    isCapturingPhoto = false
                                }
                            }
                        }
                        override fun onError(exception: ImageCaptureException) {
                            tempFile.delete()
                            isCapturingPhoto = false
                            Toast.makeText(context, "Gagal mengambil foto", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            } catch (exception: Exception) {
                isCapturingPhoto = false
                Toast.makeText(context, "Gagal menyiapkan foto: ${exception.localizedMessage ?: "unknown error"}", Toast.LENGTH_LONG).show()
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

    fun cancelPhotoCountdown() {
        countdownIsActive = false
        countdownRemaining = 0
    }

    fun toggleVideoPause() {
        val recording = activeRecording ?: return
        if (!isRecording) return
        if (isRecordingPaused) {
            recording.resume()
            isRecordingPaused = false
        } else {
            recording.pause()
            isRecordingPaused = true
        }
    }

    fun toggleVideoRecording() {
        val currentRec = activeRecording
        if (currentRec != null && isRecording) {
            currentRec.stop()
            return
        }
        if (isPreparingVideo) return
        val vidCap = videoCapture
        if (vidCap == null) {
            Toast.makeText(context, "Kamera video sedang disiapkan. Coba lagi.", Toast.LENGTH_SHORT).show()
            return
        }
        isPreparingVideo = true

        coroutineScope.launch {
            var outputFile: File? = null
            try {
                val name = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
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
                                        val savedUri = withContext(Dispatchers.IO) {
                                            saveVideoToMediaStore(context, file, "eMARK_VID_$name.mp4")
                                        }
                                        latestMediaUri = savedUri
                                        latestThumbBitmap = withContext(Dispatchers.IO) { loadLatestMedia(context)?.second }
                                        Toast.makeText(context, "Video tersimpan", Toast.LENGTH_LONG).show()
                                    } catch (exception: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Gagal menyimpan video: ${exception.localizedMessage ?: exception.javaClass.simpleName}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } finally {
                                        file.delete()
                                    }
                                }
                            } else {
                                file.delete()
                                val reason = event.cause?.localizedMessage ?: "kode ${event.error}"
                                Toast.makeText(context, "Perekaman gagal: $reason", Toast.LENGTH_LONG).show()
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
                Toast.makeText(context, "Tidak dapat memulai video: ${exception.localizedMessage ?: "kamera tidak siap"}", Toast.LENGTH_LONG).show()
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
            Toast.makeText(context, "Tidak ada aplikasi galeri yang tersedia", Toast.LENGTH_SHORT).show()
        }
    }

    fun editLatestMedia() {
        val uri = latestMediaUri
        if (uri == null) {
            Toast.makeText(context, "Belum ada media untuk diedit", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(context, "Aplikasi editor eksternal tidak tersedia. Membuka media untuk ditinjau.", Toast.LENGTH_SHORT).show()
            openGallery()
        }
    }


    when {
        granted && showLogoStudio -> {
            LogoStudioScreen(
                config = wmConfig,
                processedLogo = processedLogoBitmap,
                currentTimeMillis = currentTimeMillis,
                photoCode = previewPhotoCode,
                onUpdateConfig = ::updateWatermark,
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
                            Toast.makeText(context, "Gagal memuat gambar logo", Toast.LENGTH_SHORT).show()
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
                onBack = { showAddLogoScreen = false }
            )
        }


        granted -> {
            var headerBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            var ratioCapsuleBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            var flashCapsuleBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            var timerCapsuleBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            var cameraRootPosition by remember { mutableStateOf(Offset.Zero) }
            var zoomPresetBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.80f))
                    .onGloballyPositioned { cameraRootPosition = it.positionInRoot() }
                    .pointerInput(cameraControlsExpanded, showRatioPopup, showFlashPopup, showTimerPopup, headerBoundsInRoot, ratioCapsuleBoundsInRoot, flashCapsuleBoundsInRoot, timerCapsuleBoundsInRoot, cameraRootPosition) {
                        if (cameraControlsExpanded) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val start = down.position + cameraRootPosition
                                var moved = false
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.any { (it.position - down.position).getDistance() > 12f }) moved = true
                                } while (event.changes.any { it.pressed })
                                if (!moved &&
                                    headerBoundsInRoot?.contains(start) != true &&
                                    ratioCapsuleBoundsInRoot?.contains(start) != true &&
                                    flashCapsuleBoundsInRoot?.contains(start) != true &&
                                    timerCapsuleBoundsInRoot?.contains(start) != true
                                ) {
                                    if (showRatioPopup || showFlashPopup || showTimerPopup) {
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
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.any { (it.position - down.position).getDistance() > 12f }) moved = true
                                } while (event.changes.any { it.pressed })
                                if (!moved && zoomPresetBoundsInRoot?.contains(start) != true) {
                                    zoomPresetsExpanded = false
                                }
                            }
                        }
                    }
            ) {
                val previewAspectRatio = if (selectedMode == "VIDEO") {
                    9f / 16f
                } else {
                    when (photoAspectRatio) {
                        "9:16" -> 9f / 16f
                        "1:1" -> 1f
                        "FULL" -> fullPreviewAspectRatio
                        "3:4" -> 3f / 4f
                        else -> 3f / 4f
                    }
                }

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
                    contentAlignment = Alignment.Center
                ) {
                    val frameWidth = minOf(maxWidth, maxHeight * previewAspectRatio)
                    val frameHeight = frameWidth / previewAspectRatio
                    Box(
                        modifier = Modifier
                            .size(width = frameWidth, height = frameHeight)
                            .clip(RoundedCornerShape(28.dp))
                            .blur(cameraFlipBlur.value.dp)
                            .graphicsLayer {
                                rotationX = cameraFlipRotation.value
                                val density = this.density
                                cameraDistance = 12f * density
                                scaleX = cameraFlipScale.value
                                scaleY = cameraFlipScale.value
                            }
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                            .pointerInput(isRecording, useFrontCamera, isCameraFlipAnimating) {
                                var verticalDistance = 0f
                                detectVerticalDragGestures(
                                    onVerticalDrag = { change, dragAmount ->
                                        verticalDistance += dragAmount
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        if (kotlin.math.abs(verticalDistance) >= 55f && !isRecording && !isCameraFlipAnimating) {
                                            // Swipe atas selalu menuju kamera depan; swipe bawah menuju belakang.
                                            flipCameraTo(verticalDistance < 0f)
                                        }
                                        verticalDistance = 0f
                                    },
                                    onDragCancel = { verticalDistance = 0f }
                                )
                            }
                    ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { previewView }
                    )

                    if (gridEnabled) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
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

                    // Pratinjau Watermark Timemark-style langsung di layar kamera
                    if (wmConfig.enabled && selectedMode in listOf("PHOTO", "PORTRAIT") && !showTemplateEditor) {
                        WatermarkStampOverlay(
                            config = wmConfig,
                            logoBitmap = processedLogoBitmap,
                            currentTimeMillis = currentTimeMillis,
                            photoCode = previewPhotoCode,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    SafeTapFocus(
                        previewView = previewView,
                        camera = cameraInstance,
                        modifier = Modifier.matchParentSize()
                    )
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
                val animatedHeaderOffset by animateDpAsState(
                    targetValue = if (isRecording && cameraControlsExpanded) 14.dp else 0.dp,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    label = "header_recording_offset"
                )
                val animatedRecOffset by animateDpAsState(
                    targetValue = if (cameraControlsExpanded) (-35).dp else 0.dp,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    label = "rec_header_offset"
                )

                if (!showTemplateEditor) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            // Parent kontrol harus berada di atas scrim luar agar opsi rasio menerima tap.
                            .zIndex(if (showRatioPopup || showFlashPopup || showTimerPopup) 10f else 0f)
                    ) {
                    val frameWidthForHeader = minOf(maxWidth, maxHeight * previewAspectRatio)
                    val frameHeightForHeader = frameWidthForHeader / previewAspectRatio
                    val frameLeftForHeader = (maxWidth - frameWidthForHeader) / 2f
                    val frameTopForHeader = (maxHeight - frameHeightForHeader) / 2f
                    val headerHorizontalInset = 12.dp
                    val expandedHeaderWidth = (frameWidthForHeader - headerHorizontalInset * 2 - if (isRecording) 14.dp else 0.dp).coerceAtLeast(0.dp)
                    val animatedHeaderWidth by animateDpAsState(
                        targetValue = if (cameraControlsExpanded) expandedHeaderWidth else 84.dp,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                        label = "header_width"
                    )
                    AnimatedVisibility(
                        visible = !showRatioPopup && !showFlashPopup && !showTimerPopup,
                        enter = fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.96f),
                        exit = fadeOut(animationSpec = tween(140)) + scaleOut(targetScale = 0.96f)
                    ) {
                    Box(
                        modifier = Modifier
                            .offset(
                                x = frameLeftForHeader + frameWidthForHeader - headerHorizontalInset - animatedHeaderWidth,
                                y = maxHeight - 198.dp - (if (cameraControlsExpanded) 40.dp else 28.dp) - 5.dp
                            )
                            .width(animatedHeaderWidth)
                            .zIndex(10f)
                            .onGloballyPositioned { headerBoundsInRoot = it.boundsInRoot() }
                    ) {
                        // FIX V4 — PIL eMARK, 4 bug sentuhan diperbaiki sekaligus:
                        // (1) DULU: clickable cuma nempel di Row dalam (tinggi 28dp, lebar ngepas teks) -> area
                        //     tap kecil banget, tap di pinggir pil tidak kehitung.
                        // (2) DULU: glassMorphSurface (RenderEffect blur + Offscreen layer) nempel DI Row yang sama
                        //     dengan clickable + animateContentSize -> saat pil mengembang/mengecil, hit-test
                        //     ikut goyang & tap di tengah animasi sering hilang / ke-swalip ikon sebelah.
                        // (3) DULU: ikon cuma 24dp, spasi 5dp -> gampang salah pencet.
                        // (4) DULU: tidak ada ripple/feedback -> tap yang masuk terasa seperti tidak ke-tap.
                        // SEKARANG: background kaca (blur) di Box belakang terpisah, konten + klik di Box depan
                        // tanpa RenderEffect. Pil utuh 44dp bisa di-tap, ikon 44dp, ada ripple.
                        Box(
                            modifier = Modifier
                                .offset(x = animatedHeaderOffset)
                                .height(if (isRecording) 0.dp else if (cameraControlsExpanded) 40.dp else 28.dp)
                                .fillMaxWidth()
                                .clipToBounds()
                                .animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = 0.88f,
                                        stiffness = 420f
                                    )
                                )
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF2C2C2E), RoundedCornerShape(50))
                                // Body kapsul hanya membuka saat tertutup; saat terbuka,
                                // hanya tombol X yang boleh menutup kapsul.
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true)
                                ) {
                                    if (!cameraControlsExpanded) {
                                        showSettings = false
                                        showRatioPopup = false
                                        cameraControlsExpanded = true
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = if (cameraControlsExpanded) 4.dp else 6.dp),
                                horizontalArrangement = if (cameraControlsExpanded) Arrangement.SpaceEvenly else Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (cameraControlsExpanded) {
                                    TopCameraIcon(
                                        kind = "settings",
                                        active = showSettings,
                                        onClick = {
                                            cancelPhotoCountdown()
                                            showRatioPopup = false
                                            showSettings = !showSettings
                                        }
                                    )
                                    AnimatedVisibility(
                                        modifier = Modifier.weight(1f),
                                        visible = cameraControlsExpanded,
                                        enter = fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
                                        exit = fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TopCameraIcon(
                                                kind = "edit",
                                                active = showTemplateEditor,
                                                onClick = {
                                                    cancelPhotoCountdown()
                                                    showRatioPopup = false
                                                    showSettings = false

                                                    templateReturnAspectRatio = photoAspectRatio
                                                    photoAspectRatio = "FULL"
                                                    showTemplateEditor = true
                                                }
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                TopCameraIcon(
                                                    kind = "timer",
                                                    active = timerSeconds > 0,
                                                    valueLabel = timerSeconds.takeIf { it > 0 }?.let { "${it}s" },
                                                    onClick = {
                                                        showSettings = false
                                                        showRatioPopup = false
                                                        showFlashPopup = false
                                                        showTimerPopup = !showTimerPopup
                                                    }
                                                )
                                            }
                                            TopCameraIcon(
                                                kind = "flash",
                                                active = flashMode != "OFF",
                                                valueLabel = if (flashMode == "AUTO") "A" else null,
                                                onClick = {
                                                    showSettings = false
                                                    showRatioPopup = false
                                                    showTimerPopup = false
                                                    showFlashPopup = !showFlashPopup
                                                }
                                            )
                                            TopCameraIcon(
                                                kind = "night",
                                                active = nightModeEnabled,
                                                onClick = {
                                                    when {
                                                        selectedMode != "PHOTO" -> Toast.makeText(context, "Mode malam hanya tersedia untuk foto", Toast.LENGTH_SHORT).show()
                                                        useFrontCamera -> Toast.makeText(context, "Mode malam hanya tersedia di kamera belakang", Toast.LENGTH_SHORT).show()
                                                        nightExtensionAvailable == true -> {
                                                            if (!nightModeEnabled) flashMode = "OFF"
                                                            nightModeEnabled = !nightModeEnabled
                                                        }
                                                        nightExtensionAvailable == false -> Toast.makeText(context, "Mode malam tidak didukung kamera ini", Toast.LENGTH_SHORT).show()
                                                        else -> Toast.makeText(context, "Sedang memeriksa dukungan mode malam", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = ripple(bounded = true)
                                                    ) {
                                                        showSettings = false
                                                        showFlashPopup = false
                                                        showTimerPopup = false
                                                        showRatioPopup = !showRatioPopup
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = photoAspectRatio,
                                                    color = AccentYellow,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            TopCameraIcon(
                                                kind = "grid",
                                                active = gridEnabled,
                                                onClick = {
                                                    gridEnabled = !gridEnabled
                                                    cameraPreferences.edit().putBoolean("grid_enabled", gridEnabled).apply()
                                                }
                                            )
                                        }
                                    }
                                    TopCameraIcon(
                                        kind = "close",
                                        active = false,
                                        onClick = { cameraControlsExpanded = false }
                                    )
                                } else {
                                    // Pil tertutup: seluruh area ini 1 tombol (teks eMARK ikut ke-tap).
                                    Box(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "eMARK",
                                            modifier = Modifier.fillMaxWidth(),
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.2.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }

                    // Kapsul rasio menggantikan kapsul eMARK pada posisi bawah yang sama.
                AnimatedVisibility(
                    visible = showRatioPopup,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = (-201).dp)
                        .zIndex(10f),
                    enter = expandHorizontally(
                        expandFrom = Alignment.CenterHorizontally,
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(140)),
                    exit = shrinkHorizontally(
                        shrinkTowards = Alignment.CenterHorizontally,
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(120))
                ) {
                    val ratioOptions = listOf("3:4", "9:16", "1:1", "FULL")
                    val ratioItemWidth = 60.dp
                    val ratioGap = 2.dp
                    val selectedRatioIndex = ratioOptions.indexOf(photoAspectRatio).coerceAtLeast(0)
                    val animatedRatioIndex by animateFloatAsState(
                        targetValue = selectedRatioIndex.toFloat(),
                        animationSpec = spring(
                            dampingRatio = 0.72f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "ratio_liquid_pill_slide"
                    )
                    val ratioTextColors = ratioOptions.map { ratio ->
                        animateColorAsState(
                            targetValue = if (photoAspectRatio == ratio) ScreenBlack else Color.White.copy(alpha = 0.88f),
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "ratio_text_color_$ratio"
                        ).value
                    }

                    Box(
                        modifier = Modifier
                            .width(ratioItemWidth * 4 + ratioGap * 3 + 8.dp)
                            .height(44.dp)
                            .onGloballyPositioned { ratioCapsuleBoundsInRoot = it.boundsInRoot() }
                            .clip(CircleShape)
                            .background(Color(0xFF2C2C2E), CircleShape)
                            .padding(4.dp)
                    ) {
                        // Indikator kuning bergerak halus seperti kapsul PHOTO/VIDEO.
                        Box(
                            modifier = Modifier
                                .offset(x = (ratioItemWidth + ratioGap) * animatedRatioIndex)
                                .size(width = ratioItemWidth, height = 36.dp)
                                .graphicsLayer {
                                    val movement = kotlin.math.abs(animatedRatioIndex - selectedRatioIndex.toFloat())
                                    scaleX = 1f + (0.07f * movement.coerceIn(0f, 1f))
                                    scaleY = 1f - (0.04f * movement.coerceIn(0f, 1f))
                                }
                                .clip(CircleShape)
                                .softGlassYellowIndicator()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(ratioGap),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ratioOptions.forEachIndexed { index, ratio ->
                                Box(
                                    modifier = Modifier
                                        .size(width = ratioItemWidth, height = 36.dp)
                                        .clip(CircleShape)
                                        .background(Color.Transparent, CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = true)
                                        ) {
                                            if (selectedMode == "VIDEO") selectedMode = "PHOTO"
                                            photoAspectRatio = ratio
                                            // Biarkan kapsul rasio terbuka agar user bisa menyesuaikan pilihan.
                                            // Popup hanya ditutup oleh tap di luar area kapsul.
                                            cameraPreferences.edit()
                                                .putString("photo_aspect_ratio", ratio)
                                                .apply()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ratio,
                                        color = ratioTextColors[index],
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }


                    // Pil REC mengikuti sudut kanan atas bingkai preview; bergeser saat menu eMARK dibuka.
                    AnimatedVisibility(
                        visible = selectedMode == "VIDEO",
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(
                                x = 0.dp,
                                y = frameTopForHeader + 12.dp + animatedRecOffset
                            )
                            .zIndex(11f),
                        enter = fadeIn() + scaleIn(initialScale = 0.88f),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f)
                    ) {
                        RecordingStatusPill(
                            isRecording = isRecording,
                            elapsedSeconds = recordingElapsedSeconds,
                            dotAlpha = if (isRecording && recordingDotVisible) 1f else 0.22f
                        )
                    }
                    }
                }

                AnimatedVisibility(
                    visible = showFlashPopup,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = (-201).dp)
                        .zIndex(10f),
                    enter = expandHorizontally(
                        expandFrom = Alignment.CenterHorizontally,
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(140)),
                    exit = shrinkHorizontally(
                        shrinkTowards = Alignment.CenterHorizontally,
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(120))
                ) {
                    val options = listOf("ON", "OFF", "AUTO")
                    val itemWidth = 56.dp
                    val gap = 2.dp
                    val selectedIndex = options.indexOf(flashMode).coerceAtLeast(0)
                    val animatedIndex by animateFloatAsState(
                        targetValue = selectedIndex.toFloat(),
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                        label = "flash_liquid_pill_slide"
                    )
                    Box(
                        modifier = Modifier
                            .width(itemWidth * 3 + gap * 2 + 8.dp)
                            .height(44.dp)
                            .onGloballyPositioned { flashCapsuleBoundsInRoot = it.boundsInRoot() }
                            .clip(CircleShape)
                            .background(Color(0xFF2C2C2E), CircleShape)
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = (itemWidth + gap) * animatedIndex)
                                .size(width = itemWidth, height = 36.dp)
                                .clip(CircleShape)
                                .softGlassYellowIndicator()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                            options.forEach { option ->
                                Box(
                                    modifier = Modifier
                                        .size(width = itemWidth, height = 36.dp)
                                        .clip(CircleShape)
                                        .background(Color.Transparent, CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = true)
                                        ) {
                                            when {
                                                nightModeEnabled -> Toast.makeText(context, "Flash tidak tersedia dalam mode malam", Toast.LENGTH_SHORT).show()
                                                useFrontCamera || cameraInstance?.cameraInfo?.hasFlashUnit() == false -> Toast.makeText(context, "Flash tidak tersedia pada kamera ini", Toast.LENGTH_SHORT).show()
                                                else -> flashMode = option
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option,
                                        color = if (flashMode == option) ScreenBlack else Color.White.copy(alpha = 0.88f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showTimerPopup,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = (-201).dp)
                        .zIndex(10f),
                    enter = expandHorizontally(
                        expandFrom = Alignment.CenterHorizontally,
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(140)),
                    exit = shrinkHorizontally(
                        shrinkTowards = Alignment.CenterHorizontally,
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(120))
                ) {
                    val options = listOf(0, 3, 5, 10)
                    val labels = listOf("OFF", "3s", "5s", "10s")
                    val itemWidth = 52.dp
                    val gap = 2.dp
                    val selectedIndex = options.indexOf(timerSeconds).coerceAtLeast(0)
                    val animatedIndex by animateFloatAsState(
                        targetValue = selectedIndex.toFloat(),
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                        label = "timer_liquid_pill_slide"
                    )
                    Box(
                        modifier = Modifier
                            .width(itemWidth * 4 + gap * 3 + 8.dp)
                            .height(44.dp)
                            .onGloballyPositioned { timerCapsuleBoundsInRoot = it.boundsInRoot() }
                            .clip(CircleShape)
                            .background(Color(0xFF2C2C2E), CircleShape)
                            .padding(4.dp)
                    ) {
                                                Box(
                            modifier = Modifier
                                .offset(x = (itemWidth + gap) * animatedIndex)
                                .size(width = itemWidth, height = 36.dp)
                                .clip(CircleShape)
                                .softGlassYellowIndicator()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                            options.forEachIndexed { index, seconds ->
                                Box(
                                    modifier = Modifier
                                        .size(width = itemWidth, height = 36.dp)
                                        .clip(CircleShape)
                                        .background(Color.Transparent, CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = true)
                                        ) {
                                            timerSeconds = seconds
                                            cameraPreferences.edit().putInt("timer_seconds", seconds).apply()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = labels[index],
                                        color = if (timerSeconds == seconds) ScreenBlack else Color.White.copy(alpha = 0.88f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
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
                                visible = showZoomDial && !cameraControlsExpanded,
                                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                                exit = fadeOut() + scaleOut(targetScale = 0.92f)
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
                                visible = !cameraControlsExpanded,
                                enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f),
                                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.96f)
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RoundControl(
                                symbol = if (isRecordingPaused) "resume" else "pause",
                                active = false,
                                size = 46,
                                onClick = {
                                    if (isRecording) toggleVideoPause() else openGallery()
                                },
                                onLongClick = {
                                    if (!isRecording) editLatestMedia()
                                },
                                gallery = !isRecording,
                                thumbnail = latestThumbBitmap
                            )

                            if (!isRecording) ModeSelectorLiquidGlass(
                                selectedMode = selectedMode,
                                onModeSelected = {
                                    // FIX P1-11: ganti mode saat recording = rebind = stop() mendadak + video terpotong.
                                    if (isRecording) { Toast.makeText(context, "Hentikan rekaman dulu sebelum ganti mode", Toast.LENGTH_SHORT).show(); return@ModeSelectorLiquidGlass }

                                    if (countdownIsActive) cancelPhotoCountdown()
                                    if (it != "PHOTO") {
                                        showRatioPopup = false
                                        if (nightModeEnabled) {
                                            nightModeEnabled = false
                                            Toast.makeText(context, "Mode malam dimatikan", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    selectedMode = it
                                    val neutralZoom = 1.0f
                                    zoomRatio = neutralZoom
                                    zoomRatioStateHolder.floatValue = neutralZoom
                                    showZoomDial = false
                                    zoomPresetsExpanded = false
                                }
                            )

                            if (!isRecording) RoundControl(
                                symbol = "switch",
                                active = false,
                                size = 46,
                                onClick = {
                                    // FIX P1-11: ganti kamera saat recording = rebind = video terpotong.
                                    if (isRecording) { Toast.makeText(context, "Hentikan rekaman dulu sebelum ganti kamera", Toast.LENGTH_SHORT).show(); return@RoundControl }

                                    if (countdownIsActive) cancelPhotoCountdown()
                                    if (!useFrontCamera && nightModeEnabled) {
                                        Toast.makeText(context, "Mode malam dimatikan untuk kamera depan", Toast.LENGTH_SHORT).show()
                                    }
                                    // Tombol dan gesture memakai transisi flip 3D yang sama.
                                    flipCameraTo(!useFrontCamera)
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Shutter utama tetap terpisah dan tidak lagi ditemani tombol Settings.
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, Color.White, CircleShape)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .background(if (selectedMode == "VIDEO") Color(0xFFE53945) else Color.White)
                                .clickable {

                                    if (selectedMode == "VIDEO") {
                                        toggleVideoRecording()
                                    } else {
                                        requestPhotoCapture()
                                    }
                                }
                        )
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
                    enter = fadeIn() + scaleIn(initialScale = 0.94f),
                    exit = fadeOut() + scaleOut(targetScale = 0.94f)
                ) {
                    CameraQuickSettingsCard(
                        resolution = photoResolution,
                        availableResolutions = if (photo48MpSize != null) listOf("8MP", "12MP", "48MP") else listOf("8MP", "12MP"),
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
                        onDismiss = { showSettings = false }
                    )
                }

                // Overlay Editor Template Watermark (seperti layar "Edit template" dengan pratinjau di atas)
                AnimatedVisibility(
                    visible = showTemplateEditor,
                    modifier = Modifier.fillMaxSize().zIndex(15f),
                    enter = fadeIn() + slideInVertically { it / 3 },
                    exit = fadeOut() + slideOutVertically { it / 3 }
                ) {
                    WatermarkTemplateEditorOverlay(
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
    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    val timerLabel = String.format(Locale.US, "%02d:%02d", minutes, seconds)

    Row(
        modifier = Modifier
            .height(28.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(50),
                topColor = Color(0xCC26282D),
                bottomColor = Color(0xB816181C)
            )
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .alpha(dotAlpha)
                .background(BrandRed, CircleShape)
        )
        Text(
            text = if (isRecording) "REC" else "RECORD",
            color = BrandRed,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
        if (isRecording) {
            Text(
                text = timerLabel,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun FocusBox(pos: Offset) {
    val boxSize = 80.dp
    val stroke = 2.dp
    val corner = 0.3f
    val density = LocalDensity.current
    val sizePx = with(density) { boxSize.toPx() }
    val half = sizePx / 2f

    Box(
        modifier = Modifier
            .offset { IntOffset((pos.x - half).toInt(), (pos.y - half).toInt()) }
            .requiredSize(boxSize)
            .clipToBounds()
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = sizePx
            val c = w * corner
            val s = stroke.toPx()
            val yellow = Color(0xFFFFEB3B)

            // kiri atas
            drawLine(yellow, Offset(0f, 0f), Offset(c, 0f), s, StrokeCap.Round)
            drawLine(yellow, Offset(0f, 0f), Offset(0f, c), s, StrokeCap.Round)
            // kanan atas
            drawLine(yellow, Offset(w, 0f), Offset(w - c, 0f), s, StrokeCap.Round)
            drawLine(yellow, Offset(w, 0f), Offset(w, c), s, StrokeCap.Round)
            // kiri bawah
            drawLine(yellow, Offset(0f, w), Offset(c, w), s, StrokeCap.Round)
            drawLine(yellow, Offset(0f, w), Offset(0f, w - c), s, StrokeCap.Round)
            // kanan bawah
            drawLine(yellow, Offset(w, w), Offset(w - c, w), s, StrokeCap.Round)
            drawLine(yellow, Offset(w, w), Offset(w, w - c), s, StrokeCap.Round)
        }
    }
}

@Composable
private fun SafeTapFocus(
    previewView: PreviewView,
    camera: Camera?,
    modifier: Modifier = Modifier
) {
    var showUi by remember { mutableStateOf(false) }
    var tapPos by remember { mutableStateOf(Offset.Zero) }
    var focusSuccess by remember { mutableStateOf<Boolean?>(null) }
    var focusLocked by remember { mutableStateOf(false) }
    var focusUiRequest by remember { mutableIntStateOf(0) }
    var exposureIndex by remember(camera) {
        mutableIntStateOf(camera?.cameraInfo?.exposureState?.exposureCompensationIndex ?: 0)
    }
    var rootPosition by remember { mutableStateOf(Offset.Zero) }
    var exposureBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val exposureRange = camera?.cameraInfo?.exposureState?.exposureCompensationRange
    val latestExposureBounds by rememberUpdatedState(exposureBounds)
    val latestRootPosition by rememberUpdatedState(rootPosition)
    val latestExposureIndex by rememberUpdatedState(exposureIndex)
    val density = LocalDensity.current

    val animatedScale by animateFloatAsState(
        targetValue = if (showUi) 1f else 1.45f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tap_focus_scale"
    )

    LaunchedEffect(camera) {
        showUi = false
        focusLocked = false
        focusSuccess = null
        exposureIndex = camera?.cameraInfo?.exposureState?.exposureCompensationIndex ?: 0
    }

    // Long-press lock tidak memakai timer; tap biasa tetap menyembunyikan overlay setelah 3 detik.
    LaunchedEffect(showUi, focusUiRequest, focusLocked) {
        if (showUi && !focusLocked) {
            delay(3_000L)
            showUi = false
            focusSuccess = null
        } else if (!showUi) {
            exposureBounds = null
        }
    }

    fun applyExposure(value: Int, activeCamera: Camera) {
        try {
            val future = activeCamera.cameraControl.setExposureCompensationIndex(value)
            future.addListener({
                try {
                    future.get()
                } catch (e: Exception) {
                    android.util.Log.e("SafeTapFocus", "Gagal menerapkan exposure", e)
                }
            }, ContextCompat.getMainExecutor(previewView.context))
        } catch (e: Exception) {
            android.util.Log.e("SafeTapFocus", "Gagal mengirim exposure", e)
        }
    }

    fun startFocus(activeCamera: Camera, point: Offset, lock: Boolean) {
        try {
            val meteringPoint = previewView.meteringPointFactory.createPoint(point.x, point.y)
            val builder = FocusMeteringAction.Builder(
                meteringPoint,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
            )
            if (lock) {
                builder.disableAutoCancel()
            } else {
                builder.setAutoCancelDuration(3, TimeUnit.SECONDS)
            }
            val future = activeCamera.cameraControl.startFocusAndMetering(builder.build())
            future.addListener({
                try {
                    focusSuccess = future.get().isFocusSuccessful
                } catch (e: Exception) {
                    focusSuccess = false
                    android.util.Log.e("SafeTapFocus", "Autofocus gagal", e)
                }
            }, ContextCompat.getMainExecutor(previewView.context))
        } catch (e: Exception) {
            focusSuccess = false
            android.util.Log.e("SafeTapFocus", "Gagal memulai autofocus", e)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .onGloballyPositioned { rootPosition = it.positionInRoot() }
            .pointerInput(camera, previewView, exposureRange) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val startRoot = down.position + latestRootPosition
                    val sliderHit = latestExposureBounds?.contains(startRoot) == true
                    val currentCamera = camera

                    if (sliderHit && currentCamera != null && exposureRange != null) {
                        var accumulated = 0f
                        var currentValue = latestExposureIndex
                        val stepPx = with(density) { 18.dp.toPx() }
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) break
                            accumulated += change.positionChange().y
                            val steps = (accumulated / stepPx).toInt()
                            if (steps != 0) {
                                val next = (currentValue - steps)
                                    .coerceIn(exposureRange.lower, exposureRange.upper)
                                if (next != currentValue) {
                                    currentValue = next
                                    exposureIndex = next
                                    applyExposure(next, currentCamera)
                                }
                                accumulated -= steps * stepPx
                            }
                            change.consume()
                        }
                    } else {
                        var isPinch = false
                        var lastSpan = 0f
                        var moved = false
                        var longPressed = false
                        tapPos = down.position
                        focusSuccess = null
                        focusLocked = false
                        focusUiRequest++
                        showUi = true

                        // Beri kesempatan pointer kedua masuk agar pinch tetap berfungsi.
                        var releasedDuringDetection = false
                        var releaseEvent: PointerEvent? = null
                        val second = withTimeoutOrNull(120L) {
                            var found: PointerEvent? = null
                            while (found == null && !releasedDuringDetection) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.count { it.pressed } > 1) found = event
                                if (event.changes.all { !it.pressed }) {
                                    releasedDuringDetection = true
                                    releaseEvent = event
                                }
                            }
                            found
                        }

                        if (second != null) {
                            isPinch = true
                            showUi = false
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.all { !it.pressed }) break
                                if (event.changes.count { it.pressed } >= 2) {
                                    val active = event.changes.filter { it.pressed }
                                    val span = (active[0].position - active[1].position).getDistance()
                                    if (lastSpan > 0f && span > 0f) {
                                        val state = currentCamera?.cameraInfo?.zoomState?.value
                                        if (currentCamera != null && state != null) {
                                            val factor = span / lastSpan
                                            val nextZoom = (state.zoomRatio * factor)
                                                .coerceIn(state.minZoomRatio, state.maxZoomRatio)
                                            currentCamera.cameraControl.setZoomRatio(nextZoom)
                                            zoomRatioStateHolder.value = nextZoom
                                        }
                                    }
                                    lastSpan = span
                                }
                                event.changes.forEach { it.consume() }
                            }
                        }

                        if (!isPinch) {
                            if (releasedDuringDetection) {
                                moved = releaseEvent?.changes?.firstOrNull { it.id == down.id }
                                    ?.let { (it.position - down.position).getDistance() > 12.dp.toPx() } ?: false
                            } else {
                                // Tahan 500ms untuk mengunci fokus; gerakan jari membatalkan long-press.
                                val completed = withTimeoutOrNull(500L) {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            return@withTimeoutOrNull true
                                        }
                                        if ((change.position - down.position).getDistance() > 12.dp.toPx()) {
                                            moved = true
                                            return@withTimeoutOrNull true
                                        }
                                    }
                                    @Suppress("UNREACHABLE_CODE")
                                    false
                                }
                                longPressed = completed == null
                            }

                            if (longPressed && currentCamera != null) {
                                focusLocked = true
                                showUi = true
                                startFocus(currentCamera, down.position, lock = true)
                                // Pertahankan gesture sampai jari dilepas agar tidak menjadi tap kedua.
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) break
                                    change.consume()
                                }
                            } else if (!moved && currentCamera != null) {
                                startFocus(currentCamera, down.position, lock = false)
                            } else if (moved) {
                                showUi = false
                            }
                        }
                    }
                }
            }
    ) {
        val boxSizePx = with(density) { 80.dp.toPx() }
        val sliderGapPx = with(density) { 8.dp.toPx() }
        val sliderWidthPx = with(density) { 28.dp.toPx() }
        val maxLeft = (constraints.maxWidth.toFloat() - boxSizePx).coerceAtLeast(0f)
        val maxTop = (constraints.maxHeight.toFloat() - boxSizePx).coerceAtLeast(0f)
        val focusLeft = (tapPos.x - boxSizePx / 2f).coerceIn(0f, maxLeft)
        val focusTop = (tapPos.y - boxSizePx / 2f).coerceIn(0f, maxTop)

        // EV selalu di sisi luar kotak fokus: kiri jika tersedia, selain itu otomatis ke kanan.
        val canPlaceSliderLeft = focusLeft >= sliderWidthPx + sliderGapPx
        val sliderLeft = if (canPlaceSliderLeft) {
            focusLeft - sliderWidthPx - sliderGapPx
        } else {
            (focusLeft + boxSizePx + sliderGapPx)
                .coerceAtMost((constraints.maxWidth.toFloat() - sliderWidthPx).coerceAtLeast(0f))
        }

        if (showUi) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(focusLeft.toInt(), focusTop.toInt()) }
                    .size(80.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                        }
                ) {
                    val arm = 17.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val c = when (focusSuccess) {
                        true -> Color.Yellow
                        false -> Color.Red
                        null -> Color.White
                    }
                    // Empat bracket sudut berbentuk L, tanpa garis penghubung.
                    drawLine(c, Offset(0f, 0f), Offset(arm, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(c, Offset(0f, 0f), Offset(0f, arm), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(c, Offset(size.width, 0f), Offset(size.width - arm, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(c, Offset(size.width, 0f), Offset(size.width, arm), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(c, Offset(0f, size.height), Offset(arm, size.height), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(c, Offset(0f, size.height), Offset(0f, size.height - arm), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(c, Offset(size.width, size.height), Offset(size.width - arm, size.height), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - arm), strokeWidth = stroke, cap = StrokeCap.Round)
                }
            }

            if (camera != null && exposureRange != null &&
                exposureRange.upper > exposureRange.lower
            ) {
                val progress = (
                    (exposureIndex - exposureRange.lower).toFloat() /
                        (exposureRange.upper - exposureRange.lower).toFloat()
                    ).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(sliderLeft.toInt(), focusTop.toInt()) }
                        .size(width = 28.dp, height = 80.dp)
                        .onGloballyPositioned { exposureBounds = it.boundsInRoot() }
                        .background(Color.Black.copy(alpha = 0.48f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxHeight().padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        CanvasGlyph(kind = "sun", color = Color.White, size = 12)
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .background(Color.White.copy(alpha = 0.35f), CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset {
                                        val trackHeight = with(density) { 44.dp.toPx() }
                                        IntOffset(0, ((1f - progress) * trackHeight).toInt())
                                    }
                                    .size(14.dp)
                                    .background(Color.White, CircleShape)
                            )
                        }
                        CanvasGlyph(kind = "moon", color = Color.White, size = 12)
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraQuickSettingsCard(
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
    onDismiss: () -> Unit
) {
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
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pengaturan",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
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

        Spacer(modifier = Modifier.height(12.dp))
        SettingsPillRow(
            iconKind = "resolution",
            label = "Resolusi Foto",
            options = availableResolutions,
            selectedOption = resolution,
            onSelect = onResolutionChange
        )
        SettingsRowDivider()
        SettingsSwitchRow(
            iconKind = "watermark",
            label = "Watermark eMARK",
            checked = isWatermarkEnabled,
            onCheckedChange = onWatermarkToggle,
            onRowClick = onOpenWatermarkEditor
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
private fun SettingsPillRow(
    iconKind: String,
    label: String,
    options: List<String>,
    selectedOption: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsIcon(kind = iconKind)
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, color = Color.White, fontSize = 14.sp)
        }

        Row(
            modifier = Modifier
                .liquidGlassSurface(shape = RoundedCornerShape(50))
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) AccentYellow else Color.Transparent)
                        .clickable { onSelect(option) }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        color = if (isSelected) ScreenBlack else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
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
            SettingsIcon(kind = iconKind)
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
    Canvas(Modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val tint = Color.White

        when (kind) {
            "close" -> {
                drawLine(tint, Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.8f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.8f, h * 0.2f), Offset(w * 0.2f, h * 0.8f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
            }
            "resolution" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.08f, h * 0.14f),
                    size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.72f),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                    style = stroke
                )
                val mountain = Path().apply {
                    moveTo(w * 0.18f, h * 0.72f)
                    lineTo(w * 0.42f, h * 0.45f)
                    lineTo(w * 0.58f, h * 0.62f)
                    lineTo(w * 0.72f, h * 0.50f)
                    lineTo(w * 0.84f, h * 0.72f)
                }
                drawPath(mountain, tint, style = stroke)
            }
            "aspect" -> {
                val seg = w * 0.24f
                val pad = w * 0.12f
                // Top-left
                drawLine(tint, Offset(pad, pad + seg), Offset(pad, pad), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(pad, pad), Offset(pad + seg, pad), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                // Top-right
                drawLine(tint, Offset(w - pad - seg, pad), Offset(w - pad, pad), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w - pad, pad), Offset(w - pad, pad + seg), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                // Bottom-left
                drawLine(tint, Offset(pad, h - pad - seg), Offset(pad, h - pad), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(pad, h - pad), Offset(pad + seg, h - pad), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                // Bottom-right
                drawLine(tint, Offset(w - pad - seg, h - pad), Offset(w - pad, h - pad), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w - pad, h - pad), Offset(w - pad, h - pad - seg), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
            "grid" -> {
                drawLine(tint, Offset(w * 0.35f, h * 0.12f), Offset(w * 0.30f, h * 0.88f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.70f, h * 0.12f), Offset(w * 0.65f, h * 0.88f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.12f, h * 0.35f), Offset(w * 0.88f, h * 0.35f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.12f, h * 0.65f), Offset(w * 0.88f, h * 0.65f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
            }
            "watermark" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.14f),
                    size = androidx.compose.ui.geometry.Size(w * 0.80f, h * 0.72f),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                    style = stroke
                )
                val check = Path().apply {
                    moveTo(w * 0.30f, h * 0.50f)
                    lineTo(w * 0.45f, h * 0.65f)
                    lineTo(w * 0.72f, h * 0.35f)
                }
                drawPath(check, tint, style = stroke)
            }
            "location" -> {
                val pin = Path().apply {
                    moveTo(w * 0.5f, h * 0.90f)
                    cubicTo(w * 0.18f, h * 0.58f, w * 0.18f, h * 0.14f, w * 0.5f, h * 0.14f)
                    cubicTo(w * 0.82f, h * 0.14f, w * 0.82f, h * 0.58f, w * 0.5f, h * 0.90f)
                    close()
                }
                drawPath(pin, tint, style = stroke)
                drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.40f), style = stroke)
            }
            "sound" -> {
                val speaker = Path().apply {
                    moveTo(w * 0.14f, h * 0.38f)
                    lineTo(w * 0.34f, h * 0.38f)
                    lineTo(w * 0.56f, h * 0.18f)
                    lineTo(w * 0.56f, h * 0.82f)
                    lineTo(w * 0.34f, h * 0.62f)
                    lineTo(w * 0.14f, h * 0.62f)
                    close()
                }
                drawPath(speaker, tint, style = stroke)
                drawArc(
                    color = tint,
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.56f, h * 0.30f),
                    size = androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.40f),
                    style = stroke
                )
            }
        }
    }
}

@Composable
private fun CanvasGlyph(
    kind: String,
    color: Color,
    size: Int = 18,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            "chevron-right" -> {
                drawLine(color, Offset(w * 0.36f, h * 0.18f), Offset(w * 0.66f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.66f, h * 0.50f), Offset(w * 0.36f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            "chevron-left", "back" -> {
                drawLine(color, Offset(w * 0.64f, h * 0.18f), Offset(w * 0.34f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.64f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                if (kind == "back") drawLine(color, Offset(w * 0.36f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            "close" -> {
                drawLine(color, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            "plus" -> {
                drawLine(color, Offset(w * 0.50f, h * 0.18f), Offset(w * 0.50f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            "sun" -> {
                val center = Offset(w * 0.5f, h * 0.5f)
                drawCircle(color, radius = w * 0.22f, center = center, style = stroke)
                for (i in 0 until 8) {
                    val angle = i * (Math.PI / 4.0)
                    drawLine(
                        color,
                        Offset(center.x + cos(angle).toFloat() * w * 0.32f, center.y + sin(angle).toFloat() * h * 0.32f),
                        Offset(center.x + cos(angle).toFloat() * w * 0.44f, center.y + sin(angle).toFloat() * h * 0.44f),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                }
            }
            "moon" -> {
                val moon = Path().apply {
                    moveTo(w * 0.43f, h * 0.12f)
                    cubicTo(w * 0.12f, h * 0.20f, w * 0.12f, h * 0.80f, w * 0.52f, h * 0.88f)
                    cubicTo(w * 0.72f, h * 0.90f, w * 0.88f, h * 0.76f, w * 0.91f, h * 0.59f)
                    cubicTo(w * 0.62f, h * 0.70f, w * 0.36f, h * 0.45f, w * 0.43f, h * 0.12f)
                    close()
                }
                drawPath(moon, color, style = stroke)
            }
            "edit" -> {
                val pencil = Path().apply {
                    moveTo(w * 0.18f, h * 0.82f)
                    lineTo(w * 0.24f, h * 0.58f)
                    lineTo(w * 0.68f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.32f)
                    lineTo(w * 0.42f, h * 0.76f)
                    close()
                }
                drawPath(pencil, color, style = stroke)
                drawLine(color, Offset(w * 0.58f, h * 0.24f), Offset(w * 0.76f, h * 0.42f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            "location" -> {
                val pin = Path().apply {
                    moveTo(w * 0.5f, h * 0.91f)
                    cubicTo(w * 0.18f, h * 0.58f, w * 0.18f, h * 0.14f, w * 0.5f, h * 0.14f)
                    cubicTo(w * 0.82f, h * 0.14f, w * 0.82f, h * 0.58f, w * 0.5f, h * 0.91f)
                    close()
                }
                drawPath(pin, color, style = stroke)
                drawCircle(color, radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.40f), style = stroke)
            }
            "refresh" -> {
                drawArc(color, 35f, 285f, false, Offset(w * 0.16f, h * 0.16f), androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.68f), style = stroke)
                val arrow = Path().apply {
                    moveTo(w * 0.72f, h * 0.12f)
                    lineTo(w * 0.88f, h * 0.16f)
                    lineTo(w * 0.82f, h * 0.32f)
                }
                drawPath(arrow, color, style = stroke)
            }
            "check" -> {
                val check = Path().apply {
                    moveTo(w * 0.18f, h * 0.52f)
                    lineTo(w * 0.41f, h * 0.74f)
                    lineTo(w * 0.84f, h * 0.26f)
                }
                drawPath(check, color, style = stroke)
            }
        }
    }
}

@Composable
private fun WatermarkStampOverlay(
    config: WatermarkConfig,
    logoBitmap: Bitmap?,
    currentTimeMillis: Long,
    photoCode: String,
    modifier: Modifier = Modifier
) {
    val localeId = remember { Locale("id", "ID") }
    val timeText = remember(currentTimeMillis) {
        SimpleDateFormat("HH:mm", localeId).format(Date(currentTimeMillis))
    }
    val dateText = remember(currentTimeMillis) {
        SimpleDateFormat("dd MMMM yyyy", localeId).format(Date(currentTimeMillis))
    }
    val dayText = remember(currentTimeMillis) {
        SimpleDateFormat("EEEE", localeId).format(Date(currentTimeMillis))
    }
    val brandColor = Color(config.brandColorHex)
    val textShadow = Shadow(color = Color.Black.copy(alpha = 0.65f), offset = Offset(0f, 2f), blurRadius = 6f)

    Box(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        // Logo di posisi terpisah jika bukan FOLLOW
        if (config.logoEnabled && logoBitmap != null && config.logoPosition != "FOLLOW") {
            val logoAlign = when (config.logoPosition) {
                "TOP_LEFT" -> Alignment.TopStart
                "TOP_RIGHT" -> Alignment.TopEnd
                "CENTER" -> Alignment.Center
                else -> Alignment.TopStart
            }
            Image(
                bitmap = logoBitmap.asImageBitmap(),
                contentDescription = "Logo watermark",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(logoAlign)
                    .widthIn(max = (92f * config.logoScale).dp)
                    .heightIn(max = (54f * config.logoScale).dp)
                    .alpha(config.logoAlpha)
            )
        }

        // Blok timestamp & informasi di kiri bawah (gaya Timemark)
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (config.logoEnabled && logoBitmap != null && config.logoPosition == "FOLLOW") {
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
                        text = timeText,
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.2).sp,
                        style = TextStyle(shadow = textShadow)
                    )
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(34.dp)
                            .background(brandColor, RoundedCornerShape(2.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = dateText,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(shadow = textShadow)
                        )
                        Text(
                            text = dayText,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(shadow = textShadow)
                        )
                    }
                }
            }

            if (config.companyEnabled && config.companyText.isNotBlank()) {
                Text(
                    text = config.companyText,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(shadow = textShadow)
                )
            }

            if (config.nameEnabled && config.nameText.isNotBlank()) {
                Text(
                    text = config.nameText,
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(shadow = textShadow)
                )
            }

            if (config.addressEnabled && config.addressText.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = config.addressText,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 14.sp,
                    modifier = Modifier.fillMaxWidth(0.78f),
                    style = TextStyle(shadow = textShadow)
                )
            }

            if (config.coordEnabled && config.coordText.isNotBlank()) {
                Text(
                    text = "Koordinat: ${config.coordText}",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(shadow = textShadow)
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
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(shadow = textShadow)
                )
            }

            if (config.photoCodeEnabled) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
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
                        drawPath(shield, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.2.dp.toPx()))
                        val check = Path().apply {
                            moveTo(w * 0.30f, h * 0.52f)
                            lineTo(w * 0.45f, h * 0.66f)
                            lineTo(w * 0.72f, h * 0.38f)
                        }
                        drawPath(check, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    Text(
                        text = "Kode Foto: $photoCode",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(shadow = textShadow)
                    )
                }
            }
        }
    }
}

@Composable
private fun WatermarkTemplateEditorOverlay(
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
    val localeId = remember { Locale("id", "ID") }
    val formattedPreviewTime = remember(currentTimeMillis) {
        SimpleDateFormat("EEEE, dd MMMM yyyy HH:mm", localeId).format(Date(currentTimeMillis))
    }

    var editingFieldKey by remember { mutableStateOf<String?>(null) }
    var editingFieldLabel by remember { mutableStateOf("") }
    var editingFieldValue by remember { mutableStateOf("") }
    var showPhotoCodeTokenDialog by remember { mutableStateOf(false) }
    var photoCodeTokenInput by remember { mutableStateOf("") }
    var photoCodeTokenError by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Kartu Pratinjau: live preview tetap memakai renderer watermark yang sama.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.32f)
                // Transparan agar live camera preview di belakang overlay tetap terlihat.
                .background(Color.Black.copy(alpha = 0.25f))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.14f))),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                Text(
                    text = "◉  PRATINJAU WATERMARK",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x66304460))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
                WatermarkStampOverlay(
                    config = config.copy(enabled = true),
                    logoBitmap = processedLogo,
                    currentTimeMillis = currentTimeMillis,
                    photoCode = photoCode,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Panel editor bergaya frosted glass; seluruh kontrol dan callback tetap dipertahankan.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.68f)
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF2F6FC), Color(0xFFE5ECF6))
                    )
                )
                .navigationBarsPadding()
        ) {
            // Kartu Edit Template
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF78A9F5), Color(0xFF356ED0)))),
                        contentAlignment = Alignment.Center
                    ) {
                        CanvasGlyph(kind = "edit", color = Color.White, size = 22)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Edit Template", color = Color(0xFF172A45), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Atur elemen watermark sesuai kebutuhan", color = Color(0xFF64748B), fontSize = 11.sp)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                // Kartu aksi Tambah Template: membuka alur tambah logo yang sudah ada.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.78f))
                        .border(1.dp, Color(0xFFD5E1F0), RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenAddLogo)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF6EA6FF), Color(0xFF2869D8)))),
                        contentAlignment = Alignment.Center
                    ) {
                        CanvasGlyph(kind = "plus", color = Color.White, size = 22)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Tambah Template", color = Color(0xFF1D3555), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Tambahkan logo atau identitas watermark", color = Color(0xFF718198), fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                // Baris Logo (dengan tombol + Tambah atau Edit)
                TemplateToggleRow(
                    checked = config.logoEnabled,
                    label = "Logo",
                    iconKind = "logo",
                    hasValue = processedLogo != null,
                    onCheckedChange = { checked ->
                        if (checked && processedLogo == null) {
                            onOpenAddLogo()
                        } else {
                            onUpdateConfig { it.copy(logoEnabled = checked, enabled = true) }
                        }
                    },
                    trailingContent = {
                        if (processedLogo == null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenAddLogo() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(BrandBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CanvasGlyph(kind = "plus", color = Color.White, size = 11)
                                }
                                Text(
                                    text = "Tambah",
                                    color = BrandBlue,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenLogoStudio() }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Image(
                                    bitmap = processedLogo.asImageBitmap(),
                                    contentDescription = "Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text("Atur", color = BrandBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    },
                    onRowClick = {
                        if (processedLogo == null) onOpenAddLogo() else onOpenLogoStudio()
                    }
                )

                TemplateToggleRow(
                    checked = config.companyEnabled,
                    label = if (config.companyText.isNotBlank()) "Perusahaan: ${config.companyText}" else "Perusahaan",
                    iconKind = "company",
                    hasValue = config.companyEnabled,
                    onCheckedChange = { c -> onUpdateConfig { it.copy(companyEnabled = c, enabled = true) } },
                    onRowClick = {
                        editingFieldKey = "company"
                        editingFieldLabel = "Perusahaan"
                        editingFieldValue = config.companyText
                    }
                )

                TemplateToggleRow(
                    checked = config.nameEnabled,
                    label = if (config.nameText.isNotBlank()) "Nama: ${config.nameText}" else "Nama",
                    iconKind = "name",
                    hasValue = config.nameEnabled,
                    onCheckedChange = { c -> onUpdateConfig { it.copy(nameEnabled = c, enabled = true) } },
                    onRowClick = {
                        editingFieldKey = "name"
                        editingFieldLabel = "Nama"
                        editingFieldValue = config.nameText
                    }
                )

                TemplateToggleRow(
                    checked = config.timeEnabled,
                    label = "Waktu: $formattedPreviewTime",
                    iconKind = "time",
                    hasValue = config.timeEnabled,
                    onCheckedChange = { c -> onUpdateConfig { it.copy(timeEnabled = c, enabled = true) } },
                    onRowClick = {
                        onUpdateConfig { it.copy(timeEnabled = !it.timeEnabled, enabled = true) }
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(17.dp))
                        .background(Color.White.copy(alpha = 0.82f))
                        .border(1.dp, Color(0xFFD8E3F1), RoundedCornerShape(17.dp))
                        .clickable(enabled = !isFetchingLocation) { onRefreshLocation() }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFFE4EEFF), Color(0xFFD4E3FA)))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isFetchingLocation) Text("…", color = Color(0xFF316CC4), fontSize = 22.sp) else CanvasGlyph(kind = "location", color = Color(0xFF316CC4), size = 21)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (isFetchingLocation) "Mengambil data lokasi…" else "Perbarui data GPS & cuaca",
                            color = Color(0xFF1D3555),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("Alamat, koordinat, cuaca dan ketinggian", color = Color(0xFF8493A8), fontSize = 10.sp)
                    }
                    CanvasGlyph(kind = "refresh", color = Color(0xFF3979D5), size = 20)
                }

                TemplateToggleRow(
                    checked = config.addressEnabled,
                    label = if (config.addressText.isNotBlank()) "Alamat: ${config.addressText}" else "Alamat",
                    iconKind = "address",
                    hasValue = config.addressEnabled,
                    onCheckedChange = { c -> onUpdateConfig { it.copy(addressEnabled = c, enabled = true) } },
                    onRowClick = {
                        editingFieldKey = "address"
                        editingFieldLabel = "Alamat"
                        editingFieldValue = config.addressText
                    }
                )

                TemplateToggleRow(
                    checked = config.coordEnabled,
                    label = if (config.coordText.isNotBlank()) "Koordinat: ${config.coordText}" else "Koordinat",
                    iconKind = "coord",
                    hasValue = config.coordEnabled,
                    onCheckedChange = { c -> onUpdateConfig { it.copy(coordEnabled = c, enabled = true) } },
                    onRowClick = {
                        editingFieldKey = "coord"
                        editingFieldLabel = "Koordinat"
                        editingFieldValue = config.coordText
                    }
                )

                TemplateToggleRow(
                    checked = config.weatherEnabled,
                    label = if (config.weatherText.isNotBlank()) "Cuaca: ${config.weatherText}" else "Cuaca",
                    iconKind = "weather",
                    hasValue = config.weatherEnabled,
                    onCheckedChange = { c -> onUpdateConfig { it.copy(weatherEnabled = c, enabled = true) } },
                    onRowClick = {
                        editingFieldKey = "weather"
                        editingFieldLabel = "Cuaca"
                        editingFieldValue = config.weatherText
                    }
                )

                TemplateToggleRow(
                    checked = config.altitudeEnabled,
                    label = if (config.altitudeText.isNotBlank()) "Ketinggian: ${config.altitudeText}" else "Ketinggian",
                    iconKind = "altitude",
                    hasValue = config.altitudeEnabled,
                    onCheckedChange = { c -> onUpdateConfig { it.copy(altitudeEnabled = c, enabled = true) } },
                    onRowClick = {
                        editingFieldKey = "altitude"
                        editingFieldLabel = "Ketinggian"
                        editingFieldValue = config.altitudeText
                    }
                )

                TemplateToggleRow(
                    checked = config.photoCodeEnabled,
                    label = "Kode Foto: $photoCode",
                    iconKind = "code",
                    hasValue = config.photoCodeEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            onUpdateConfig { it.copy(photoCodeEnabled = true, enabled = true) }
                        } else {
                            photoCodeTokenInput = ""
                            photoCodeTokenError = ""
                            showPhotoCodeTokenDialog = true
                        }
                    },
                    onRowClick = {
                        if (config.photoCodeEnabled) {
                            photoCodeTokenInput = ""
                            photoCodeTokenError = ""
                            showPhotoCodeTokenDialog = true
                        } else {
                            onUpdateConfig { it.copy(photoCodeEnabled = true, enabled = true) }
                        }
                    }
                )
            }

            HorizontalDivider(color = Color(0xFFE5E7EB))
            // Baris Bawah: Tombol Warna + Tombol Selesai biru
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.32f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFFD1D5DB), RoundedCornerShape(10.dp))
                        .clickable {
                            val nextColor = when (config.brandColorHex) {
                                0xFFF7B500L -> 0xFFF42A41L
                                0xFFF42A41L -> 0xFF0088FFL
                                else -> 0xFFF7B500L
                            }
                            onUpdateConfig { it.copy(brandColorHex = nextColor, enabled = true) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(config.brandColorHex))
                        )
                        Text(
                            text = "Warna",
                            color = Color(0xFF1F2937),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.68f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BrandBlue)
                        .clickable {
                            onUpdateConfig { it.copy(enabled = true) }
                            onClose()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Selesai",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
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
private fun TemplateToggleRow(
    checked: Boolean,
    label: String,
    hasValue: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRowClick: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null,
    iconKind: String = "watermark"
) {
    val iconGlyph = when (iconKind) {
        "logo" -> "▧"
        "company" -> "▤"
        "name" -> "◉"
        "time" -> "◷"
        "address" -> "⌖"
        "coord" -> "⌗"
        "weather" -> "☼"
        "altitude" -> "⌁"
        "code" -> "#"
        else -> "✦"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(Color.White.copy(alpha = 0.82f))
            .border(1.dp, Color(0xFFD8E3F1), RoundedCornerShape(17.dp))
            .clickable(onClick = onRowClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFE4EEFF), Color(0xFFD4E3FA)))),
            contentAlignment = Alignment.Center
        ) {
            Text(iconGlyph, color = Color(0xFF316CC4), fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(11.dp))
        Text(
            text = label,
            color = if (hasValue) Color(0xFF1D3555) else Color(0xFF8493A8),
            fontSize = 13.sp,
            fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        if (trailingContent != null) {
            trailingContent()
        } else {
        }
        Spacer(modifier = Modifier.width(4.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF3979D5),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFD6DFEB),
                uncheckedBorderColor = Color(0xFFC7D3E2)
            )
        )
    }
}

@Composable
private fun AddLogoScreen(
    onLogoSelected: (Uri) -> Unit,
    onTextLogoGenerated: (Bitmap) -> Unit,
    onBack: () -> Unit
) {
    val albumLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onLogoSelected(uri)
        }
    }

    var showTextLogoDialog by remember { mutableStateOf(false) }
    var textLogoInput by remember { mutableStateOf("eMARK") }
    var textLogoColorHex by remember { mutableStateOf(0xFFF42A41L) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F9FB))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.CenterStart
        ) {
            CanvasGlyph(kind = "chevron-left", color = Color(0xFF1F2937), size = 22)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Tambah Template",
                color = Color(0xFF1D3555),
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Pilih sumber logo untuk identitas watermark Anda",
                color = Color(0xFF718198),
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        AddLogoOptionCard(
            iconBg = BrandBlue,
            iconText = "🖼",
            title = "Pilih dari album",
            onClick = { albumLauncher.launch("image/*") }
        )

        AddLogoOptionCard(
            iconBg = Color(0xFF4CAF50),
            iconText = "T",
            title = "Hasilkan logo dengan teks",
            onClick = { showTextLogoDialog = true }
        )
    }

    if (showTextLogoDialog) {
        AlertDialog(
            onDismissRequest = { showTextLogoDialog = false },
            title = { Text("Buat Logo Teks", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = textLogoInput,
                        onValueChange = { textLogoInput = it },
                        label = { Text("Nama Merek / Perusahaan") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(0xFFF42A41L, 0xFFF7B500L, 0xFF0088FFL, 0xFF111827L).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (textLogoColorHex == hex) 2.5.dp else 1.dp,
                                        color = if (textLogoColorHex == hex) Color.Black else Color.LightGray,
                                        shape = CircleShape
                                    )
                                    .clickable { textLogoColorHex = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleanText = textLogoInput.trim().ifEmpty { "eMARK" }
                        val bmp = generateTextBadgeBitmap(cleanText, Color(textLogoColorHex).toArgb())
                        showTextLogoDialog = false
                        onTextLogoGenerated(bmp)
                    }
                ) {
                    Text("Buat Logo", color = BrandBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextLogoDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun AddLogoOptionCard(
    iconBg: Color,
    iconText: String,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Text(iconText, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = Color(0xFF374151),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        CanvasGlyph(kind = "chevron-right", color = Color(0xFF9CA3AF), size = 16)
    }
}

@Composable
private fun LogoStudioScreen(
    config: WatermarkConfig,
    processedLogo: Bitmap?,
    currentTimeMillis: Long,
    photoCode: String,
    onUpdateConfig: ((WatermarkConfig) -> WatermarkConfig) -> Unit,
    onChangeLogo: () -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    // Sub-panel aktif: null (menu utama), "POSITION", "SIZE", "ALPHA"
    var activeSubPanel by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF4B4B4D))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar Pratinjau
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                CanvasGlyph(kind = "chevron-left", color = Color(0xFF1F2937), size = 20)
            }
            Text(
                text = "Pratinjau",
                color = Color(0xFF111827),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(BrandBlue)
                    .clickable(onClick = onSave)
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text("Simpan", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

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

                else -> {
                    // Warna Merek
                    Text("Warna Merek", color = Color(0xFF111827), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        listOf(0xFFF7B500L, 0xFFF42A41L, 0xFF0088FFL).forEach { hex ->
                            val selected = config.brandColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .clickable { onUpdateConfig { it.copy(brandColorHex = hex) } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    CanvasGlyph(kind = "check", color = Color.White, size = 16)
                                }
                            }
                        }
                    }

                    // Pengaturan Logo (2 baris ikon)
                    Text("Pengaturan Logo", color = Color(0xFF111827), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LogoToolAction("❐", "Posisi", false) { activeSubPanel = "POSITION" }
                        LogoToolAction("⤢", "Ukuran", false) { activeSubPanel = "SIZE" }
                        LogoToolAction("◐", "Transparansi", false) { activeSubPanel = "ALPHA" }
                        LogoToolAction("🖼", "Ganti Logo", false) { onChangeLogo() }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LogoToolAction("▢", "Garis tepi", config.logoOutline) {
                            onUpdateConfig { it.copy(logoOutline = !it.logoOutline) }
                        }
                        LogoToolAction("▣", "Sudut Bulat", config.logoRounded) {
                            onUpdateConfig { it.copy(logoRounded = !it.logoRounded) }
                        }
                        LogoToolAction("✂", "Hapus latar\nbelakang", config.logoRemoveBg) {
                            onUpdateConfig { it.copy(logoRemoveBg = !it.logoRemoveBg) }
                        }
                        Spacer(modifier = Modifier.width(68.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LogoToolAction(
    icon: String,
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
        Text(
            text = icon,
            color = if (active) BrandBlue else Color(0xFF374151),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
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

@Composable
private fun CameraSettingsScreen(
    wmConfig: WatermarkConfig,
    processedLogo: Bitmap?,
    onWatermarkToggle: (Boolean) -> Unit,
    onOpenWatermarkEditor: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Pengaturan
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CanvasGlyph(kind = "back", color = AccentYellow, size = 15)
                    Text("Kembali", color = AccentYellow, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = "PENGATURAN KAMERA",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Spacer(modifier = Modifier.width(64.dp))
        }

        // Kartu Watermark & Template
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Watermark", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Tampilkan stempel waktu, alamat & logo di foto",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = wmConfig.enabled,
                    onCheckedChange = onWatermarkToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ScreenBlack,
                        checkedTrackColor = AccentYellow,
                        uncheckedThumbColor = Color.LightGray,
                        uncheckedTrackColor = Color(0xFF2C2F36),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenWatermarkEditor)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (processedLogo != null && wmConfig.logoEnabled) {
                        Image(
                            bitmap = processedLogo.asImageBitmap(),
                            contentDescription = "Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(wmConfig.brandColorHex))
                        )
                    }
                    Text(
                        text = "Edit template & custom logo",
                        color = AccentYellow,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                CanvasGlyph(kind = "chevron-right", color = AccentYellow, size = 15)
            }
        }
    }
}

private fun loadWatermarkConfig(prefs: android.content.SharedPreferences): WatermarkConfig {
    return WatermarkConfig(
        enabled = prefs.getBoolean("wm_enabled", true),
        logoEnabled = prefs.getBoolean("wm_logo_enabled", false),
        logoPosition = prefs.getString("wm_logo_position", "FOLLOW") ?: "FOLLOW",
        logoScale = prefs.getFloat("wm_logo_scale", 1.0f),
        logoAlpha = prefs.getFloat("wm_logo_alpha", 1.0f),
        logoOutline = prefs.getBoolean("wm_logo_outline", false),
        logoRounded = prefs.getBoolean("wm_logo_rounded", false),
        logoRemoveBg = prefs.getBoolean("wm_logo_remove_bg", false),
        brandColorHex = prefs.getLong("wm_brand_color", 0xFFF7B500L),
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
        photoCodeEnabled = prefs.getBoolean("wm_photo_code_enabled", true)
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
        val corners = listOf(
            pixels[0],
            pixels[w - 1],
            pixels[(h - 1) * w],
            pixels[h * w - 1]
        ).filter { android.graphics.Color.alpha(it) > 128 }

        if (corners.isNotEmpty()) {
            val cr = corners.map { android.graphics.Color.red(it) }.average().roundToInt()
            val cg = corners.map { android.graphics.Color.green(it) }.average().roundToInt()
            val cb = corners.map { android.graphics.Color.blue(it) }.average().roundToInt()
            for (i in pixels.indices) {
                val p = pixels[i]
                val r = android.graphics.Color.red(p)
                val g = android.graphics.Color.green(p)
                val b = android.graphics.Color.blue(p)
                val diff = abs(r - cr) + abs(g - cg) + abs(b - cb)
                if (diff < 75) {
                    pixels[i] = android.graphics.Color.TRANSPARENT
                }
            }
            working.setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    if (roundedCorners) {
        val rounded = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(rounded)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = min(working.width, working.height) * 0.18f
        canvas.drawRoundRect(
            RectF(0f, 0f, working.width.toFloat(), working.height.toFloat()),
            radius,
            radius,
            paint
        )
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(working, 0f, 0f, paint)
        working.recycle()
        working = rounded
    }

    if (addOutline) {
        val strokePx = max(4, (min(working.width, working.height) * 0.045f).roundToInt())
        val outlined = Bitmap.createBitmap(
            working.width + strokePx * 2,
            working.height + strokePx * 2,
            Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(outlined)
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN)
        }
        val offsets = listOf(
            -strokePx to 0, strokePx to 0, 0 to -strokePx, 0 to strokePx,
            -strokePx to -strokePx, strokePx to -strokePx, -strokePx to strokePx, strokePx to strokePx
        )
        offsets.forEach { (dx, dy) ->
            canvas.drawBitmap(working, (strokePx + dx).toFloat(), (strokePx + dy).toFloat(), whitePaint)
        }
        canvas.drawBitmap(working, strokePx.toFloat(), strokePx.toFloat(), null)
        working.recycle()
        working = outlined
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

private fun savePhotoWithWatermarkTemplate(
    context: Context,
    sourceFile: File,
    displayName: String,
    config: WatermarkConfig,
    logoBitmap: Bitmap?,
    captureDate: Date,
    photoCode: String
): Uri? {
    val baseBitmap = decodeRotatedBitmap(sourceFile) ?: return null
    val mutableBitmap = if (baseBitmap.isMutable && baseBitmap.config == Bitmap.Config.ARGB_8888) {
        baseBitmap
    } else {
        baseBitmap.copy(Bitmap.Config.ARGB_8888, true).also { baseBitmap.recycle() }
    } ?: return null

    val canvas = android.graphics.Canvas(mutableBitmap)
    val w = mutableBitmap.width.toFloat()
    val h = mutableBitmap.height.toFloat()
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

    val localeId = Locale("id", "ID")
    val timeStr = SimpleDateFormat("HH:mm", localeId).format(captureDate)
    val dateStr = SimpleDateFormat("dd MMMM yyyy", localeId).format(captureDate)
    val dayStr = SimpleDateFormat("EEEE", localeId).format(captureDate)

    // Siapkan logo jika aktif
    var scaledLogo: Bitmap? = null
    if (config.logoEnabled && logoBitmap != null) {
        val targetW = (shortSide * 0.22f * config.logoScale).coerceIn(80f, w * 0.45f)
        val ratio = targetW / logoBitmap.width.toFloat()
        val targetH = (logoBitmap.height * ratio).coerceAtMost(h * 0.25f)
        val finalW = (targetH / logoBitmap.height.toFloat() * logoBitmap.width.toFloat()).roundToInt().coerceAtLeast(1)
        val finalH = targetH.roundToInt().coerceAtLeast(1)
        scaledLogo = Bitmap.createScaledBitmap(logoBitmap, finalW, finalH, true)

        if (config.logoPosition != "FOLLOW") {
            val lx = when (config.logoPosition) {
                "TOP_RIGHT" -> w - scaledLogo.width - margin
                "CENTER" -> (w - scaledLogo.width) / 2f
                else -> margin
            }
            val ly = when (config.logoPosition) {
                "CENTER" -> (h - scaledLogo.height) / 2f
                else -> margin
            }
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = (config.logoAlpha * 255).roundToInt().coerceIn(40, 255)
            }
            canvas.drawBitmap(scaledLogo, lx, ly, logoPaint)
        }
    }

    // Gambar blok teks dari bawah ke atas (di kiri bawah)
    var cursorBottomY = h - margin

    val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(210, 255, 255, 255)
        textSize = (shortSide * 0.021f).coerceIn(18f, 44f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(4f, 0f, 2f, shadowColor)
    }

    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = (shortSide * 0.026f).coerceIn(22f, 54f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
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

        canvas.drawText("Kode Foto: $photoCode", margin + iconSize + shortSide * 0.012f, textY, codePaint)
        cursorBottomY -= textH + shortSide * 0.014f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(140, 255, 255, 255)
            strokeWidth = (shortSide * 0.002f).coerceAtLeast(2f)
            setShadowLayer(4f, 0f, 1.5f, shadowColor)
        }
        canvas.drawLine(margin, cursorBottomY, margin + w * 0.55f, cursorBottomY, linePaint)
        cursorBottomY -= shortSide * 0.018f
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
        drawWrappedLine(extra, codePaint)
    }

    if (config.coordEnabled) {
        drawWrappedLine("Koordinat: ${config.coordText}", codePaint)
    }

    if (config.addressEnabled) {
        drawWrappedLine(config.addressText, bodyPaint)
    }

    if (config.nameEnabled) {
        drawWrappedLine(config.nameText, bodyPaint)
    }

    if (config.companyEnabled) {
        drawWrappedLine(config.companyText, bodyPaint)
    }

    if (config.timeEnabled) {
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = (shortSide * 0.090f).coerceIn(64f, 184f)
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            textScaleX = 0.90f
            setShadowLayer(8f, 0f, 3f, shadowColor)
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = (shortSide * 0.032f).coerceIn(26f, 68f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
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

    // Logo posisi FOLLOW tepat di atas blok waktu
    if (scaledLogo != null && config.logoPosition == "FOLLOW") {
        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (config.logoAlpha * 255).roundToInt().coerceIn(40, 255)
        }
        val topY = (cursorBottomY - scaledLogo.height - shortSide * 0.015f).coerceAtLeast(margin)
        canvas.drawBitmap(scaledLogo, margin, topY, logoPaint)
    }
    if (scaledLogo != null && scaledLogo !== logoBitmap) {
        scaledLogo.recycle()
    }

    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/eMARK")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }

    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
    if (uri == null) {
        mutableBitmap.recycle()
        return null
    }

    return try {
        val output = resolver.openOutputStream(uri)
            ?: throw java.io.IOException("Tidak dapat membuka file hasil")
        val compressed = output.use { out ->
            mutableBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        if (!compressed) throw java.io.IOException("Gagal mengompres foto")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val doneValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
        }
        uri
    } catch (_: Exception) {
        resolver.delete(uri, null, null)
        null
    } finally {
        mutableBitmap.recycle()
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
            // Gunakan lokasi tersimpan yang benar-benar baru terlebih dahulu agar shutter tidak tertahan.
            // Network diprioritaskan karena biasanya memperoleh fix lebih cepat di dalam ruangan.
            val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .filter { provider ->
                    try { manager.isProviderEnabled(provider) } catch (_: Exception) { false }
                }
            if (providers.isEmpty()) return@withContext null

            val now = System.currentTimeMillis()
            var location: Location? = providers.mapNotNull { provider ->
                try { manager.getLastKnownLocation(provider) } catch (_: Exception) { null }
            }.filter { candidate ->
                val age = now - candidate.time
                age in 0L..120_000L
            }.maxByOrNull { it.time }

            for (provider in providers) {
                if (location != null) break
                val current = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    withTimeoutOrNull(15_000L) {
                        suspendCancellableCoroutine<Location?> { continuation ->
                            try {
                                manager.getCurrentLocation(provider, null, context.mainExecutor) { result ->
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
                if (current != null) {
                    location = current
                    break
                }
            }

            // Jika permintaan lokasi baru gagal, gunakan cache paling lama 2 menit.
            if (location == null) {
                location = providers.mapNotNull { provider ->
                    try { manager.getLastKnownLocation(provider) } catch (_: Exception) { null }
                }.filter { candidate ->
                    val age = System.currentTimeMillis() - candidate.time
                    age in 0L..120_000L
                }.maxByOrNull { it.time }
            }
            val fix = location ?: return@withContext null
            val locationAge = System.currentTimeMillis() - fix.time
            if (locationAge !in 0L..120_000L) return@withContext null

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
                    connectTimeout = 8000
                    readTimeout = 8000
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
            return context.contentResolver.query(
                collection,
                arrayOf(idColumn, dateColumn),
                null,
                null,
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

    val widePreset = when {
        safeMin <= 0.55f -> 0.5f
        safeMin < 0.75f -> 0.6f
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
        modifier = modifier.animateContentSize(animationSpec = tween(200)),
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
                        animationSpec = tween(150),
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
            enter = fadeIn(tween(200)) + expandHorizontally(
                animationSpec = tween(200),
                expandFrom = Alignment.Start
            ),
            exit = fadeOut(tween(200)) + shrinkHorizontally(
                animationSpec = tween(200),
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
                        animationSpec = tween(150),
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
            enter = fadeIn(tween(200)) + expandHorizontally(
                animationSpec = tween(200),
                expandFrom = Alignment.Start
            ),
            exit = fadeOut(tween(200)) + shrinkHorizontally(
                animationSpec = tween(200),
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
private fun ZoomTriggerBadge(
    zoomRatio: Float,
    isExpanded: Boolean,
    onLongPressStart: () -> Unit,
    onDragZoomDelta: (Float) -> Unit,
    onDragRelease: () -> Unit,
    onQuickTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedZoom = remember(zoomRatio) {
        val oneDec = String.format(Locale.US, "%.1f", zoomRatio)
        if (oneDec.endsWith(".0")) "${oneDec.removeSuffix(".0")}x" else "${oneDec}x"
    }

    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isExpanded) AccentYellow.copy(alpha = 0.22f) else Color(0x5518181A))
            .border(
                width = 1.1.dp,
                color = if (isExpanded) AccentYellow else Color.White.copy(alpha = 0.28f),
                shape = CircleShape
            )
            // FIX V3: dulu clickable + detectDragGesturesAfterLongPress nempel di Box yang sama ->
            // tap sering ke-swalip jadi long-press, long-press sering kehitung tap, dial kebuka-tutup sendiri.
            // Sekarang 1 gesture: tap murni (<200ms, geser <10px) = buka dial; tahan+geser = drag zoom.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val downTime = System.currentTimeMillis()
                    var isLongPressed = false
                    var released = false
                    while (!released) {
                        val e = awaitPointerEvent()
                        val held = System.currentTimeMillis() - downTime >= 220L
                        if (held && !isLongPressed) {
                            isLongPressed = true
                            onLongPressStart()
                        }
                        val moved = e.changes.any { (it.position - down.position).getDistance() > 10f }
                        if (isLongPressed && moved) {
                            e.changes.forEach { ch ->
                                val d = ch.previousPosition.let { ch.position - it }
                                if (d.getDistance() > 0f) onDragZoomDelta(d.x - d.y * 0.4f)
                                ch.consume()
                            }
                        }
                        if (e.changes.all { !it.pressed }) released = true
                    }
                    if (isLongPressed) onDragRelease() else onQuickTap()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = formattedZoom,
            color = if (isExpanded || zoomRatio > 1.05f) AccentYellow else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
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
    modifier: Modifier = Modifier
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
            dampingRatio = 0.72f,
            stiffness = if (isDragging) Spring.StiffnessHigh else Spring.StiffnessMediumLow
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
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMedium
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
                    scaleX = 1f + (0.09f * animatedStretch)
                    scaleY = 1f - (0.06f * animatedStretch)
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
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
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
    onClick: () -> Unit
) {
    val tint = if (active) AccentYellow else Color.White

    // Slot ikon 24dp agar delapan kontrol muat dalam kapsul 220x40dp.
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
        Canvas(Modifier.size(if (valueLabel == null) 16.dp else 15.dp)) {
            val w = size.width
            val h = size.height
            val strokeStyle = Stroke(
                width = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            when (kind) {
                "close" -> {
                    drawLine(tint, Offset(w * 0.24f, h * 0.24f), Offset(w * 0.76f, h * 0.76f), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(tint, Offset(w * 0.76f, h * 0.24f), Offset(w * 0.24f, h * 0.76f), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Round)
                }
                "edit" -> {
                    val pencil = Path().apply {
                        moveTo(w * 0.18f, h * 0.82f)
                        lineTo(w * 0.24f, h * 0.58f)
                        lineTo(w * 0.68f, h * 0.14f)
                        lineTo(w * 0.86f, h * 0.32f)
                        lineTo(w * 0.42f, h * 0.76f)
                        close()
                    }
                    drawPath(pencil, color = tint, style = strokeStyle)
                    drawLine(tint, Offset(w * 0.58f, h * 0.24f), Offset(w * 0.76f, h * 0.42f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                }
                "timer" -> {
                    drawLine(tint, Offset(w * 0.40f, h * 0.08f), Offset(w * 0.60f, h * 0.08f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(color = tint, radius = w * 0.35f, center = Offset(w * 0.5f, h * 0.55f), style = strokeStyle)
                    drawLine(color = tint, start = Offset(w * 0.5f, h * 0.55f), end = Offset(w * 0.5f, h * 0.34f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(color = tint, start = Offset(w * 0.5f, h * 0.55f), end = Offset(w * 0.67f, h * 0.65f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    if (!active) drawLine(tint, Offset(w * 0.12f, h * 0.18f), Offset(w * 0.88f, h * 0.82f), strokeWidth = 1.55.dp.toPx(), cap = StrokeCap.Round)
                }
                "flash" -> {
                    val bolt = Path().apply {
                        moveTo(w * 0.56f, h * 0.08f)
                        lineTo(w * 0.24f, h * 0.54f)
                        lineTo(w * 0.48f, h * 0.54f)
                        lineTo(w * 0.42f, h * 0.92f)
                        lineTo(w * 0.76f, h * 0.44f)
                        lineTo(w * 0.52f, h * 0.44f)
                        close()
                    }
                    drawPath(bolt, color = tint, style = strokeStyle)
                    if (!active) {
                        drawLine(
                            color = tint,
                            start = Offset(w * 0.14f, h * 0.22f),
                            end = Offset(w * 0.86f, h * 0.78f),
                            strokeWidth = 1.45.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                "ratio" -> {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.20f, h * 0.10f),
                        size = androidx.compose.ui.geometry.Size(w * 0.60f, h * 0.80f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f, h * 0.08f),
                        style = strokeStyle
                    )
                    drawLine(
                        tint,
                        Offset(w * 0.20f, h * 0.40f),
                        Offset(w * 0.80f, h * 0.40f),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        tint,
                        Offset(w * 0.50f, h * 0.40f),
                        Offset(w * 0.50f, h * 0.90f),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                "grid" -> {
                    for (i in 1..2) {
                        val p = i / 3f
                        drawLine(tint, Offset(w * p, h * 0.12f), Offset(w * p, h * 0.88f), strokeWidth = 1.35.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(tint, Offset(w * 0.12f, h * p), Offset(w * 0.88f, h * p), strokeWidth = 1.35.dp.toPx(), cap = StrokeCap.Round)
                    }
                    drawRoundRect(color = tint, topLeft = Offset(w * 0.12f, h * 0.12f), size = androidx.compose.ui.geometry.Size(w * 0.76f, h * 0.76f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f, h * 0.05f), style = strokeStyle)
                }
                "settings" -> {
                    val rows = listOf(0.28f, 0.50f, 0.72f)
                    val knobs = listOf(0.38f, 0.66f, 0.46f)
                    rows.forEachIndexed { index, y ->
                        drawLine(
                            tint,
                            Offset(w * 0.14f, h * y),
                            Offset(w * 0.86f, h * y),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = tint,
                            radius = w * 0.10f,
                            center = Offset(w * knobs[index], h * y),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
                "night" -> {
                    val moon = Path().apply {
                        moveTo(w * 0.46f, h * 0.14f)
                        cubicTo(w * 0.14f, h * 0.20f, w * 0.14f, h * 0.82f, w * 0.54f, h * 0.86f)
                        cubicTo(w * 0.72f, h * 0.88f, w * 0.86f, h * 0.76f, w * 0.90f, h * 0.62f)
                        cubicTo(w * 0.62f, h * 0.72f, w * 0.36f, h * 0.46f, w * 0.46f, h * 0.14f)
                        close()
                    }
                    drawPath(moon, color = tint, style = strokeStyle)
                }
                else -> {
                    val center = Offset(w * 0.5f, h * 0.5f)
                    drawCircle(color = tint, radius = w * 0.28f, center = center, style = strokeStyle)
                    for (i in 0 until 8) {
                        val angle = i * (Math.PI / 4.0)
                        val inner = w * 0.35f
                        val outer = w * 0.48f
                        drawLine(
                            color = tint,
                            start = Offset(center.x + cos(angle).toFloat() * inner, center.y + sin(angle).toFloat() * inner),
                            end = Offset(center.x + cos(angle).toFloat() * outer, center.y + sin(angle).toFloat() * outer),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = tint, radius = w * 0.10f, center = center, style = Stroke(width = 1.5.dp.toPx()))
                }
            }
        }
        valueLabel?.let { label ->
            Text(
                text = label,
                color = tint,
                fontSize = 7.sp,
                lineHeight = 8.sp,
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
            if (symbol == "pause" || symbol == "resume") {
                Canvas(Modifier.size(22.dp)) {
                    val tint = Color.White
                    val canvasSize = this.size
                    if (symbol == "pause") {
                        drawRoundRect(tint, topLeft = Offset(canvasSize.width * 0.25f, canvasSize.height * 0.18f), size = androidx.compose.ui.geometry.Size(canvasSize.width * 0.16f, canvasSize.height * 0.64f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                        drawRoundRect(tint, topLeft = Offset(canvasSize.width * 0.59f, canvasSize.height * 0.18f), size = androidx.compose.ui.geometry.Size(canvasSize.width * 0.16f, canvasSize.height * 0.64f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                    } else {
                        val path = Path().apply {
                            moveTo(canvasSize.width * 0.32f, canvasSize.height * 0.18f)
                            lineTo(canvasSize.width * 0.78f, canvasSize.height * 0.5f)
                            lineTo(canvasSize.width * 0.32f, canvasSize.height * 0.82f)
                            close()
                        }
                        drawPath(path, tint)
                    }
                }
            } else if (symbol == "switch") {
                // Ikon alih kamera profesional dengan dua panah rotasi dan lensa di tengah.
                Canvas(Modifier.size(24.dp)) {
                    val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    // Qualify DrawScope.size: the enclosing composable parameter is also named size.
                    val w = this.size.width
                    val h = this.size.height
                    drawArc(
                        color = Color.White, startAngle = 205f, sweepAngle = 145f,
                        useCenter = false, topLeft = Offset(w * 0.18f, h * 0.18f),
                        size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.64f), style = stroke
                    )
                    drawArc(
                        color = Color.White, startAngle = 25f, sweepAngle = 145f,
                        useCenter = false, topLeft = Offset(w * 0.18f, h * 0.18f),
                        size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.64f), style = stroke
                    )
                    val upperArrow = Path().apply {
                        moveTo(w * 0.18f, h * 0.28f)
                        lineTo(w * 0.18f, h * 0.08f)
                        lineTo(w * 0.38f, h * 0.13f)
                    }
                    val lowerArrow = Path().apply {
                        moveTo(w * 0.82f, h * 0.72f)
                        lineTo(w * 0.82f, h * 0.92f)
                        lineTo(w * 0.62f, h * 0.87f)
                    }
                    drawPath(upperArrow, Color.White, style = stroke)
                    drawPath(lowerArrow, Color.White, style = stroke)
                    drawCircle(Color.White, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                }
            }
        }
    }
}


