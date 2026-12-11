package com.emark.app

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private val ScreenBlack = Color(0xFF08090B)
private val AccentYellow = Color(0xFFF3DE45)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ScreenBlack) {
                    CameraFoundationScreen()
                }
            }
        }
    }
}

@Composable
private fun CameraFoundationScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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
    var flashEnabled by remember { mutableStateOf(false) }
    var showingMore by remember { mutableStateOf(false) }
    var nightModeEnabled by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }

    var cameraInstance by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var shutterFlashAlpha by remember { mutableFloatStateOf(0f) }

    var latestMediaUri by remember { mutableStateOf<Uri?>(null) }
    var latestThumbBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var minZoom by remember { mutableFloatStateOf(1.0f) }
    var maxZoom by remember { mutableFloatStateOf(5.0f) }
    var showZoomDial by remember { mutableStateOf(false) }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        granted = result[Manifest.permission.CAMERA] == true || granted
        audioGranted = result[Manifest.permission.RECORD_AUDIO] == true || audioGranted
    }

    LaunchedEffect(Unit) {
        if (!granted && !permissionRequested) {
            permissionRequested = true
            permissionsLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        } else if (granted) {
            val latest = loadLatestMedia(context)
            latestMediaUri = latest?.first
            latestThumbBitmap = latest?.second
        }
    }

    LaunchedEffect(granted) {
        if (granted && latestThumbBitmap == null) {
            val latest = loadLatestMedia(context)
            latestMediaUri = latest?.first
            latestThumbBitmap = latest?.second
        }
    }

    // Bind CameraX Preview + ImageCapture + VideoCapture
    LaunchedEffect(granted, useFrontCamera, selectedMode) {
        if (granted) {
            // Hentikan perekaman aktif jika mode atau kamera diganti
            activeRecording?.stop()
            activeRecording = null
            isRecording = false

            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val builtImageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    val recorder = Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
                        .build()
                    val builtVideoCapture = VideoCapture.withOutput(recorder)

                    cameraProvider.unbindAll()

                    val selector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }

                    val boundCamera = if (selectedMode == "VIDEO") {
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            builtVideoCapture
                        )
                    } else {
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            builtImageCapture
                        )
                    }

                    cameraInstance = boundCamera
                    imageCapture = builtImageCapture
                    videoCapture = builtVideoCapture

                    val zoomState = boundCamera.cameraInfo.zoomState.value
                    val newMin = zoomState?.minZoomRatio ?: 1.0f
                    val newMax = (zoomState?.maxZoomRatio ?: 5.0f).coerceAtLeast(newMin + 0.5f)
                    minZoom = newMin
                    maxZoom = newMax
                    zoomRatio = zoomRatio.coerceIn(newMin, newMax)
                    boundCamera.cameraControl.setZoomRatio(zoomRatio)

                    if (boundCamera.cameraInfo.hasFlashUnit() && !useFrontCamera) {
                        boundCamera.cameraControl.enableTorch(flashEnabled)
                    } else {
                        flashEnabled = false
                    }
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    LaunchedEffect(zoomRatio, cameraInstance) {
        try {
            cameraInstance?.cameraControl?.setZoomRatio(zoomRatio)
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(flashEnabled, cameraInstance, useFrontCamera) {
        try {
            val cam = cameraInstance ?: return@LaunchedEffect
            if (cam.cameraInfo.hasFlashUnit() && !useFrontCamera) {
                cam.cameraControl.enableTorch(flashEnabled)
            }
        } catch (_: Exception) {
        }
    }

    val animatedFlashAlpha by animateFloatAsState(
        targetValue = shutterFlashAlpha,
        label = "shutter_flash_alpha"
    )

    LaunchedEffect(shutterFlashAlpha) {
        if (shutterFlashAlpha > 0f) {
            kotlinx.coroutines.delay(90L)
            shutterFlashAlpha = 0f
        }
    }

    fun takePhoto() {
        val capture = imageCapture ?: return
        val name = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "eMARK_$name")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/eMARK")
            }
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        shutterFlashAlpha = 0.55f
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val savedUri = outputFileResults.savedUri
                    latestMediaUri = savedUri
                    latestThumbBitmap = loadLatestMedia(context)?.second
                    Toast.makeText(context, "Foto tersimpan", Toast.LENGTH_SHORT).show()
                }

                override fun onError(exception: ImageCaptureException) {
                    Toast.makeText(context, "Gagal mengambil foto", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    fun toggleVideoRecording() {
        val currentRec = activeRecording
        if (currentRec != null && isRecording) {
            currentRec.stop()
            activeRecording = null
            isRecording = false
            return
        }

        val vidCap = videoCapture ?: return
        val name = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "eMARK_VID_$name")
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/eMARK")
            }
        }
        val mediaStoreOutput = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(contentValues).build()

        val pendingRecording = vidCap.output.prepareRecording(context, mediaStoreOutput).apply {
            if (audioGranted && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                withAudioEnabled()
            }
        }

        activeRecording = pendingRecording.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    isRecording = true
                }
                is VideoRecordEvent.Finalize -> {
                    isRecording = false
                    activeRecording = null
                    if (!event.hasError()) {
                        latestMediaUri = event.outputResults.outputUri
                        latestThumbBitmap = loadLatestMedia(context)?.second
                        Toast.makeText(context, "Video tersimpan", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Gagal menyimpan video", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun openGallery() {
        val uri = latestMediaUri
        val intent = if (uri != null) {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, if (selectedMode == "VIDEO") "video/*" else "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak ada aplikasi galeri yang tersedia", Toast.LENGTH_SHORT).show()
        }
    }

    if (granted) {
        Box(modifier = Modifier.fillMaxSize().background(ScreenBlack)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { previewView }
            )

            // Efek kilatan singkat saat foto diambil
            if (animatedFlashAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = animatedFlashAlpha))
                )
            }

            // Baris Kontrol Atas: Flash di kiri atas & Bulan Sabit di kanan atas
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(88.dp)
                    .background(Color(0x66000000))
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopCameraIcon(
                    kind = "flash",
                    active = flashEnabled,
                    onClick = { flashEnabled = !flashEnabled }
                )

                if (isRecording) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xAA18181A))
                            .border(1.dp, Color(0xFFE53945).copy(alpha = 0.8f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "● REC",
                            color = Color(0xFFE53945),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                TopCameraIcon(
                    kind = "night",
                    active = nightModeEnabled,
                    onClick = { nightModeEnabled = !nightModeEnabled }
                )
            }

            // Dek Kontrol Bawah
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0x6622201E))
                    .navigationBarsPadding()
                    .padding(top = 12.dp, bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = showZoomDial,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f)
                ) {
                    IphoneArcZoomDial(
                        zoomRatio = zoomRatio,
                        minZoom = minZoom,
                        maxZoom = maxZoom,
                        onZoomChange = { zoomRatio = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (showingMore) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xAA1E2024))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "PENGATURAN KAMERA",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Grid   •   Timer   •   Rasio   •   Pengaturan",
                            color = Color(0xFFE0E4EA),
                            fontSize = 12.sp
                        )
                    }
                }

                // Tombol zoom kecil di atas mode selector & shutter
                ZoomTriggerBadge(
                    zoomRatio = zoomRatio,
                    isExpanded = showZoomDial,
                    onLongPressStart = { showZoomDial = true },
                    onDragZoomDelta = { deltaX ->
                        showZoomDial = true
                        val range = (maxZoom - minZoom).coerceAtLeast(0.5f)
                        val next = zoomRatio + (deltaX / 260f) * range
                        zoomRatio = next.coerceIn(minZoom, maxZoom)
                    },
                    onDragRelease = {
                        showZoomDial = false
                    },
                    onQuickTap = {
                        val nextPreset = if (zoomRatio < 1.5f) 2.0f else 1.0f
                        zoomRatio = nextPreset.coerceIn(minZoom, maxZoom)
                    },
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Pemilih mode VIDEO / PHOTO di atas tombol shutter
                ModeSelectorLiquidGlass(
                    selectedMode = selectedMode,
                    onModeSelected = { selectedMode = it },
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                // Baris Tengah: tombol shutter di tengah, 9 titik di kanan
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .padding(horizontal = 26.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(
                                if (isRecording) Color(0xFFE53945).copy(alpha = 0.35f)
                                else Color.White.copy(alpha = 0.28f)
                            )
                            .padding(5.dp)
                            .clip(if (isRecording) RoundedCornerShape(24.dp) else CircleShape)
                            .background(
                                if (selectedMode == "VIDEO") Color(0xFFE53945) else Color.White
                            )
                            .clickable {
                                if (selectedMode == "VIDEO") {
                                    toggleVideoRecording()
                                } else {
                                    takePhoto()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {}

                    Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                        RoundControl(
                            symbol = "dots",
                            active = showingMore,
                            size = 54,
                            onClick = { showingMore = !showingMore }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Baris Bawah: galeri di kiri & alih kamera di kanan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundControl(
                        symbol = "gallery",
                        active = false,
                        size = 52,
                        onClick = { openGallery() },
                        gallery = true,
                        thumbnail = latestThumbBitmap
                    )

                    RoundControl(
                        symbol = "switch",
                        active = false,
                        size = 52,
                        onClick = { useFrontCamera = !useFrontCamera }
                    )
                }
            }
        }
    } else {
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

private fun loadLatestMedia(context: Context): Pair<Uri, Bitmap?>? {
    return try {
        val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_ADDED)
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                val uri = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id.toString())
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
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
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
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onLongPressStart() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragZoomDelta(dragAmount.x - dragAmount.y * 0.4f)
                    },
                    onDragEnd = { onDragRelease() },
                    onDragCancel = { onDragRelease() }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onQuickTap
            ),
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
    modifier: Modifier = Modifier
) {
    val safeMin = minZoom.coerceAtLeast(0.5f)
    val safeMax = maxZoom.coerceAtLeast(safeMin + 1.0f).coerceAtMost(25.0f)
    val safeRange = (safeMax - safeMin).coerceAtLeast(0.5f)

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
            .height(156.dp)
            .pointerInput(safeMin, safeMax) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val deltaZoom = (dragAmount / 220f) * safeRange
                    onZoomChange((zoomRatio + deltaZoom).coerceIn(safeMin, safeMax))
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
            val radiusPx = w * 1.0f
            val centerX = w / 2f
            val centerY = arcTopY + radiusPx

            drawCircle(
                brush = Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.72f),
                    0.45f to Color.Black.copy(alpha = 0.45f),
                    1.0f to Color.Black.copy(alpha = 0.12f)
                ),
                radius = radiusPx,
                center = Offset(centerX, centerY)
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.30f),
                radius = radiusPx,
                center = Offset(centerX, centerY),
                style = Stroke(width = 1.3.dp.toPx())
            )

            val stepDeg = 2.0f
            val minAngleDeg = -90f + (safeMin - zoomRatio) * degreesPerZoomUnit
            val maxAngleDeg = -90f + (safeMax - zoomRatio) * degreesPerZoomUnit

            val startIdx = floor((minAngleDeg - (-90f)) / stepDeg).toInt()
            val endIdx = ceil((maxAngleDeg - (-90f)) / stepDeg).toInt()

            for (idx in startIdx..endIdx) {
                val angleDeg = -90f + idx * stepDeg
                if (angleDeg < -138f || angleDeg > -42f) continue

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
                if (angleDeg < -132f || angleDeg > -48f) return@forEach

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
                .padding(top = 52.dp)
        )
    }
}

@Composable
fun ModeSelectorLiquidGlass(
    selectedMode: String,
    onModeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = listOf("VIDEO", "PHOTO")
    val selectedIndex = modes.indexOf(selectedMode).coerceAtLeast(0)

    var isDragging by remember { mutableStateOf(false) }
    var dragAccumulatedX by remember { mutableFloatStateOf(0f) }
    var stretchIntensity by remember { mutableFloatStateOf(0f) }

    val animatedStretch by animateFloatAsState(
        targetValue = if (isDragging) stretchIntensity else 0f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquid_pill_stretch"
    )

    val outerCapsuleBg = Brush.verticalGradient(
        colors = listOf(
            Color(0x99242321),
            Color(0x77161514)
        )
    )
    val outerCapsuleBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.28f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.18f)
        )
    )

    Row(
        modifier = modifier
            .wrapContentSize()
            .clip(CircleShape)
            .background(outerCapsuleBg)
            .border(1.dp, outerCapsuleBorder, CircleShape)
            .padding(4.dp)
            .pointerInput(selectedIndex) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragAccumulatedX = 0f
                        stretchIntensity = 0.35f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulatedX += dragAmount
                        stretchIntensity = (abs(dragAmount) / 26f).coerceIn(0.25f, 1f)
                        if (dragAccumulatedX > 28f && selectedMode != "PHOTO") {
                            onModeSelected("PHOTO")
                            dragAccumulatedX = 0f
                        } else if (dragAccumulatedX < -28f && selectedMode != "VIDEO") {
                            onModeSelected("VIDEO")
                            dragAccumulatedX = 0f
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        dragAccumulatedX = 0f
                        stretchIntensity = 0f
                    },
                    onDragCancel = {
                        isDragging = false
                        dragAccumulatedX = 0f
                        stretchIntensity = 0f
                    }
                )
            },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        modes.forEach { mode ->
            val isSelected = mode == selectedMode
            val scaleX by animateFloatAsState(
                targetValue = if (isSelected && isDragging) 1f + (0.06f * animatedStretch) else 1f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
                label = "pill_scale_x_$mode"
            )
            val scaleY by animateFloatAsState(
                targetValue = if (isSelected && isDragging) 1f - (0.06f * animatedStretch) else 1f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
                label = "pill_scale_y_$mode"
            )

            val activePillBrush = Brush.verticalGradient(
                colors = listOf(
                    AccentYellow.copy(alpha = 0.34f),
                    AccentYellow.copy(alpha = 0.14f)
                )
            )
            val activePillBorder = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.88f),
                    AccentYellow.copy(alpha = 0.62f),
                    Color.White.copy(alpha = 0.25f)
                )
            )

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        this.scaleX = scaleX
                        this.scaleY = scaleY
                    }
                    .clip(CircleShape)
                    .background(if (isSelected) activePillBrush else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                    .border(
                        width = if (isSelected) 1.2.dp else 0.dp,
                        brush = if (isSelected) activePillBorder else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onModeSelected(mode)
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode,
                    color = if (isSelected) AccentYellow else Color.White.copy(alpha = 0.82f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun TopCameraIcon(kind: String, active: Boolean, onClick: () -> Unit) {
    val tint = if (active) AccentYellow else Color.White
    val bgColor = if (active) AccentYellow.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.10f)
    val borderColor = if (active) AccentYellow.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.35f)

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val strokeStyle = Stroke(
                width = 1.45.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            if (kind == "flash") {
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
            } else {
                val moon = Path().apply {
                    moveTo(w * 0.46f, h * 0.14f)
                    cubicTo(w * 0.14f, h * 0.20f, w * 0.14f, h * 0.82f, w * 0.54f, h * 0.86f)
                    cubicTo(w * 0.72f, h * 0.88f, w * 0.86f, h * 0.76f, w * 0.90f, h * 0.62f)
                    cubicTo(w * 0.62f, h * 0.72f, w * 0.36f, h * 0.46f, w * 0.46f, h * 0.14f)
                    close()
                }
                drawPath(moon, color = tint, style = strokeStyle)
            }
        }
    }
}

@Composable
private fun RoundControl(
    symbol: String,
    active: Boolean = false,
    size: Int = 52,
    onClick: () -> Unit,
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
                .clickable(onClick = onClick),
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
                .clip(CircleShape)
                .background(if (active) Color(0x5534363A) else Color(0x4418181A))
                .border(1.dp, Color.White.copy(alpha = if (active) 0.35f else 0.20f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (symbol == "dots") {
                Canvas(Modifier.size(22.dp)) {
                    for (r in 0..2) {
                        for (c in 0..2) {
                            drawCircle(
                                color = Color.White,
                                radius = 2.dp.toPx(),
                                center = Offset(
                                    this.size.width * (0.2f + c * 0.3f),
                                    this.size.height * (0.2f + r * 0.3f)
                                )
                            )
                        }
                    }
                }
            } else if (symbol == "switch") {
                Canvas(Modifier.size(24.dp)) {
                    val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val w = this.size.width
                    val h = this.size.height
                    drawArc(
                        color = Color.White,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.15f, h * 0.15f),
                        size = androidx.compose.ui.geometry.Size(w * 0.7f, h * 0.7f),
                        style = stroke
                    )
                    val topArrow = Path().apply {
                        moveTo(w * 0.83f, h * 0.25f)
                        lineTo(w * 0.83f, h * 0.42f)
                        lineTo(w * 0.66f, h * 0.42f)
                    }
                    drawPath(topArrow, Color.White, style = stroke)

                    drawArc(
                        color = Color.White,
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.15f, h * 0.15f),
                        size = androidx.compose.ui.geometry.Size(w * 0.7f, h * 0.7f),
                        style = stroke
                    )
                    val bottomArrow = Path().apply {
                        moveTo(w * 0.17f, h * 0.75f)
                        lineTo(w * 0.17f, h * 0.58f)
                        lineTo(w * 0.34f, h * 0.58f)
                    }
                    drawPath(bottomArrow, Color.White, style = stroke)
                }
            }
        }
    }
}