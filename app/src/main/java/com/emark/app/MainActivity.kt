package com.emark.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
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
    var permissionRequested by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf("PHOTO") }
    var flashEnabled by remember { mutableStateOf(false) }
    var showingMore by remember { mutableStateOf(false) }
    var nightModeEnabled by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }

    // State Zoom ala iPhone
    var cameraInstance by remember { mutableStateOf<Camera?>(null) }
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

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = it }

    LaunchedEffect(Unit) {
        if (!granted && !permissionRequested) {
            permissionRequested = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(granted, useFrontCamera) {
        if (granted) {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    cameraProvider.unbindAll()
                    val boundCamera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA,
                        preview
                    )
                    cameraInstance = boundCamera

                    val zoomState = boundCamera.cameraInfo.zoomState.value
                    val newMin = zoomState?.minZoomRatio ?: 1.0f
                    val newMax = (zoomState?.maxZoomRatio ?: 5.0f).coerceAtLeast(newMin + 0.5f)
                    minZoom = newMin
                    maxZoom = newMax
                    zoomRatio = 1.0f.coerceIn(newMin, newMax)
                    boundCamera.cameraControl.setZoomRatio(zoomRatio)
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    // Terapkan perubahan zoomRatio ke CameraX
    LaunchedEffect(zoomRatio, cameraInstance) {
        try {
            cameraInstance?.cameraControl?.setZoomRatio(zoomRatio)
        } catch (_: Exception) {
        }
    }

    if (granted) {
        Box(modifier = Modifier.fillMaxSize().background(ScreenBlack)) {
            // Live Camera Preview
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { previewView }
            )

            // Baris Kontrol Atas (Flash & Night Mode)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(Color(0x66000000))
                    .statusBarsPadding(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopCameraIcon(
                    kind = "flash",
                    active = flashEnabled,
                    onClick = { flashEnabled = !flashEnabled }
                )
                Spacer(Modifier.width(16.dp))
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
                    .padding(top = 12.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Dial Zoom Diagonal/Melengkung ala iPhone saat ditekan lama
                AnimatedVisibility(
                    visible = showZoomDial,
                    enter = fadeIn() + scaleIn(initialScale = 0.88f),
                    exit = fadeOut() + scaleOut(targetScale = 0.88f)
                ) {
                    IphoneDiagonalZoomDial(
                        zoomRatio = zoomRatio,
                        minZoom = minZoom,
                        maxZoom = maxZoom,
                        onZoomChange = { zoomRatio = it },
                        onDismiss = { showZoomDial = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 4.dp)
                    )
                }

                // Popup menu saat tombol 9 titik ditekan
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

                // Baris Tengah: Indikator Zoom (Tekan lama untuk dial diagonal), Shutter, dan Menu 9 Titik
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .padding(horizontal = 26.dp)
                ) {
                    // Tombol/Badge Zoom di sebelah kiri shutter: tekan & tahan beberapa detik lalu geser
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
                        onQuickTap = {
                            // Siklus cepat 1.0x -> 2.0x -> 1.0x saat tap biasa
                            val nextPreset = if (zoomRatio < 1.5f) 2.0f else 1.0f
                            zoomRatio = nextPreset.coerceIn(minZoom, maxZoom)
                        },
                        modifier = Modifier.align(Alignment.CenterStart)
                    )

                    // Tombol Shutter Utama
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.28f))
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(if (selectedMode == "VIDEO") Color(0xFFE53945) else Color.White)
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) {}

                    // Tombol 9 Titik di Samping Kanan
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

                // Baris Bawah: Galeri, Pemilih Mode Liquid Glass (VIDEO / PHOTO), dan Putar Kamera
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
                        onClick = { },
                        gallery = true
                    )

                    ModeSelectorLiquidGlass(
                        selectedMode = selectedMode,
                        onModeSelected = { selectedMode = it }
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

@Composable
private fun ZoomTriggerBadge(
    zoomRatio: Float,
    isExpanded: Boolean,
    onLongPressStart: () -> Unit,
    onDragZoomDelta: (Float) -> Unit,
    onQuickTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedZoom = String.format(Locale.US, "%.1fx", zoomRatio)
        .removeSuffix(".0x") + if (String.format(Locale.US, "%.1f", zoomRatio).endsWith(".0")) "x" else ""

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (isExpanded) AccentYellow.copy(alpha = 0.22f) else Color(0x5518181A))
            .border(
                width = 1.2.dp,
                color = if (isExpanded) AccentYellow else Color.White.copy(alpha = 0.28f),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onLongPressStart() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragZoomDelta(dragAmount.x - dragAmount.y * 0.45f)
                    },
                    onDragEnd = {},
                    onDragCancel = {}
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
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun IphoneDiagonalZoomDial(
    zoomRatio: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeRange = (maxZoom - minZoom).coerceAtLeast(0.5f)
    val fraction = ((zoomRatio - minZoom) / safeRange).coerceIn(0f, 1f)
    val zoomText = String.format(Locale.US, "%.1fx", zoomRatio)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xAA16171A))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .pointerInput(minZoom, maxZoom) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val next = zoomRatio + (dragAmount / 240f) * safeRange
                    onZoomChange(next.coerceIn(minZoom, maxZoom))
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GESER UNTUK ZOOM",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = zoomText,
                color = AccentYellow,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "TUTUP",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Busur diagonal melengkung ala roda zoom iPhone
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val w = size.width
            val h = size.height
            val startX = w * 0.10f
            val endX = w * 0.90f
            val controlX = w * 0.50f
            val controlY = h * 0.08f
            val baseY = h * 0.88f

            // Garis lintasan diagonal melengkung
            val trackPath = Path().apply {
                moveTo(startX, baseY)
                quadraticTo(controlX, controlY, endX, baseY * 0.45f)
            }
            drawPath(
                path = trackPath,
                color = Color.White.copy(alpha = 0.24f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Titik-titik tick sepanjang kurva diagonal
            val tickCount = 19
            for (i in 0..tickCount) {
                val t = i / tickCount.toFloat()
                val invT = 1f - t
                val tx = invT * invT * startX + 2f * invT * t * controlX + t * t * endX
                val ty = invT * invT * baseY + 2f * invT * t * controlY + t * t * (baseY * 0.45f)

                val isActiveTick = t <= fraction
                val isMajor = i % 3 == 0
                drawCircle(
                    color = if (isActiveTick) AccentYellow else Color.White.copy(alpha = 0.35f),
                    radius = if (isMajor) 2.6.dp.toPx() else 1.5.dp.toPx(),
                    center = Offset(tx, ty)
                )
            }

            // Knob penunjuk posisi zoom aktif di sepanjang kurva
            val invF = 1f - fraction
            val kx = invF * invF * startX + 2f * invF * fraction * controlX + fraction * fraction * endX
            val ky = invF * invF * baseY + 2f * invF * fraction * controlY + fraction * fraction * (baseY * 0.45f)

            drawCircle(
                color = AccentYellow.copy(alpha = 0.28f),
                radius = 11.dp.toPx(),
                center = Offset(kx, ky)
            )
            drawCircle(
                color = AccentYellow,
                radius = 5.5.dp.toPx(),
                center = Offset(kx, ky)
            )
        }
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

    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var stretchIntensity by remember { mutableFloatStateOf(0f) }

    val itemWidthPx = trackWidthPx / modes.size
    val targetOffsetPx = selectedIndex * itemWidthPx

    val animatedOffsetPx by animateFloatAsState(
        targetValue = if (isDragging) dragOffsetPx else targetOffsetPx,
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquid_pill_offset"
    )

    val animatedStretch by animateFloatAsState(
        targetValue = if (isDragging) stretchIntensity else 0f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquid_pill_stretch"
    )

    LaunchedEffect(selectedIndex, itemWidthPx) {
        if (!isDragging && itemWidthPx > 0f) {
            dragOffsetPx = selectedIndex * itemWidthPx
            stretchIntensity = 0f
        }
    }

    val containerGlassBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.06f)
        )
    )
    val containerBorderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.10f),
            Color.White.copy(alpha = 0.24f)
        )
    )
    val thumbGlassBrush = Brush.verticalGradient(
        colors = listOf(
            AccentYellow.copy(alpha = 0.36f),
            AccentYellow.copy(alpha = 0.14f)
        )
    )
    val thumbBorderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.88f),
            AccentYellow.copy(alpha = 0.58f),
            Color.White.copy(alpha = 0.25f)
        )
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerGlassBrush)
            .border(1.dp, containerBorderBrush, CircleShape)
            .padding(4.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .pointerInput(itemWidthPx, selectedIndex) {
                if (itemWidthPx <= 0f) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragOffsetPx = selectedIndex * itemWidthPx
                        stretchIntensity = 0.35f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val maxOffset = itemWidthPx * (modes.size - 1)
                        dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, maxOffset)

                        val speedFactor = (abs(dragAmount) / 28f).coerceIn(0.25f, 1f)
                        stretchIntensity = speedFactor
                    },
                    onDragEnd = {
                        isDragging = false
                        stretchIntensity = 0f
                        val nearestIndex = (dragOffsetPx / itemWidthPx)
                            .roundToInt()
                            .coerceIn(0, modes.lastIndex)
                        dragOffsetPx = nearestIndex * itemWidthPx
                        onModeSelected(modes[nearestIndex])
                    },
                    onDragCancel = {
                        isDragging = false
                        stretchIntensity = 0f
                        dragOffsetPx = selectedIndex * itemWidthPx
                    }
                )
            }
    ) {
        if (itemWidthPx > 0f) {
            val itemWidthDp = with(density) { itemWidthPx.toDp() }
            val scaleX = 1f + (0.07f * animatedStretch)
            val scaleY = 1f - (0.06f * animatedStretch)

            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
                    .width(itemWidthDp)
                    .matchParentSize()
                    .graphicsLayer {
                        this.scaleX = scaleX
                        this.scaleY = scaleY
                    }
                    .clip(CircleShape)
                    .background(thumbGlassBrush)
                    .border(
                        width = if (isDragging) 1.4.dp else 1.dp,
                        brush = thumbBorderBrush,
                        shape = CircleShape
                    )
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            modes.forEach { mode ->
                val isSelected = mode == selectedMode
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onModeSelected(mode)
                        }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode,
                        color = if (isSelected) AccentYellow else Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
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
            .size(42.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val strokeStyle = Stroke(
                width = 1.6.dp.toPx(),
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
                        strokeWidth = 1.6.dp.toPx(),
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
    gallery: Boolean = false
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
                .clickable(onClick = onClick)
        )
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
