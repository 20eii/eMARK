package com.emark.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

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

    // Binding kamera hanya berjalan ulang saat izin berubah atau kamera depan/belakang ditukar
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
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA,
                        preview
                    )
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(context))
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

            // Dek Kontrol Bawah (Shutter, Dots, Galeri, Mode Selector, Switch Camera)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0x6622201E))
                    .navigationBarsPadding()
                    .padding(top = 18.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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

                // Baris Tengah: Tombol Shutter & Menu 9 Titik
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .padding(horizontal = 26.dp)
                ) {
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

                Spacer(modifier = Modifier.height(16.dp))

                // Baris Bawah: Galeri, Pemilih Mode (VIDEO / PHOTO), dan Putar Kamera
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Lingkaran Hitam Preview Galeri dengan Cincin Putih
                    RoundControl(
                        symbol = "gallery",
                        active = false,
                        size = 52,
                        onClick = { },
                        gallery = true
                    )

                    // Kapsul Pemilih Mode
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x5518181A))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ModeOption("VIDEO", selectedMode == "VIDEO") { selectedMode = "VIDEO" }
                        ModeOption("PHOTO", selectedMode == "PHOTO") { selectedMode = "PHOTO" }
                    }

                    // Tombol Putar Kamera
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
        // Lingkaran Galeri: Cincin luar putih + latar hitam solid di dalam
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
                    // Panah melingkar atas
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

                    // Panah melingkar bawah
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

@Composable
private fun ModeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color(0x28F3DE45) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) Color.White.copy(alpha = 0.65f) else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) AccentYellow else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}
