package com.emark.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

private val ScreenBlack = Color(0xFF08090B)
private val PanelColor = Color(0xFF151619)
private val ControlColor = Color(0xFF242629)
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
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var permissionRequested by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf("PHOTO") }
    var flashEnabled by remember { mutableStateOf(false) }
    var showingMore by remember { mutableStateOf(false) }
    var panelExpanded by remember { mutableStateOf(false) }
    var nightModeEnabled by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = it }

    LaunchedEffect(Unit) {
        if (!granted && !permissionRequested) {
            permissionRequested = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (granted) {
        Box(modifier = Modifier.fillMaxSize().background(ScreenBlack)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    val previewView = PreviewView(viewContext).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(viewContext)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA,
                                preview
                            )
                        } catch (_: Exception) {
                            // Camera binding errors are handled in a later camera-controls stage.
                        }
                    }, ContextCompat.getMainExecutor(viewContext))
                    previewView
                },
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        try {
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA,
                                preview
                            )
                        } catch (_: Exception) { }
                    }, ContextCompat.getMainExecutor(context))
                }
            )

            // Top glass strip: flash and night icons centered like the reference.
            Row(
                modifier = Modifier.align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(Color(0x77000000))
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopCameraIcon(kind = "flash", active = flashEnabled, onClick = { flashEnabled = !flashEnabled })
                Spacer(Modifier.width(8.dp))
                TopCameraIcon(kind = "night", active = nightModeEnabled, onClick = { nightModeEnabled = !nightModeEnabled })
            }

            // Reference-matched translucent lower deck behind shutter and mode selector.
            Box(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(Color(0x55302A25))
            )

            // Raise the shutter and mode row to the same screen proportions as rev.jpg.
            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .height(146.dp)
                        .padding(start = 26.dp, end = 26.dp, bottom = 8.dp)
                ) {
                    Box(
                        modifier = Modifier.align(Alignment.Center)
                            .size(92.dp).clip(CircleShape)
                            .background(Color(0xFF77716A))
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(if (selectedMode == "VIDEO") Color(0xFFE53945) else Color.White)
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) { }
                    Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                        RoundControl(
                            symbol = "dots",
                            active = showingMore,
                            size = 60,
                            onClick = { showingMore = !showingMore }
                        )
                    }
                }

                if (panelExpanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0x663C4654))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("PENGATURAN KAMERA", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Grid   •   Timer   •   Rasio   •   Pengaturan", color = Color(0xFFE0E4EA), fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth()
                        .background(Color(0x18000000))
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundControl(symbol = "gallery", active = false, size = 52, onClick = { }, gallery = true)
                    Row(
                        modifier = Modifier.clip(CircleShape)
                            .background(Color(0x66302F2C))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(horizontal = 5.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ModeOption("VIDEO", selectedMode == "VIDEO") { selectedMode = "VIDEO" }
                        ModeOption("PHOTO", selectedMode == "PHOTO") { selectedMode = "PHOTO" }
                    }
                    RoundControl(symbol = "switch", active = false, size = 52, onClick = { useFrontCamera = !useFrontCamera })
                }

            }
        }
    } else {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFF101010)),
            contentAlignment = Alignment.Center
        ) {
            Text("Izin kamera diperlukan untuk membuka eMARK", color = Color.White)
        }
    }
}

@Composable
private fun TopCameraIcon(kind: String, active: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(28.dp)) {
            val tint = if (active) AccentYellow else Color.White
            val w = size.width
            val h = size.height
            if (kind == "flash") {
                val bolt = Path().apply {
                    moveTo(w * .57f, h * .05f)
                    lineTo(w * .25f, h * .53f)
                    lineTo(w * .48f, h * .53f)
                    lineTo(w * .38f, h * .95f)
                    lineTo(w * .77f, h * .40f)
                    lineTo(w * .54f, h * .40f)
                    close()
                }
                drawPath(bolt, tint)
            } else {
                val moon = Path().apply {
                    moveTo(w * .68f, h * .08f)
                    cubicTo(w * .25f, h * .12f, w * .12f, h * .72f, w * .55f, h * .91f)
                    cubicTo(w * .20f, h * .88f, w * .04f, h * .56f, w * .16f, h * .30f)
                    cubicTo(w * .27f, h * .08f, w * .49f, h * .01f, w * .68f, h * .08f)
                    close()
                }
                drawPath(moon, tint)
            }
            if (!active) drawLine(tint, androidx.compose.ui.geometry.Offset(w * .12f, h * .88f),
                androidx.compose.ui.geometry.Offset(w * .88f, h * .12f), 2.4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@Composable
private fun RoundControl(
    symbol: String,
    active: Boolean = false,
    size: Int = 46,
    onClick: () -> Unit,
    gallery: Boolean = false
) {
    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape)
            .background(if (gallery) Color.Black else if (active) Color(0x5534363A) else Color(0x66202124))
            .border(1.dp, Color.White.copy(alpha = if (active) 0.22f else 0.12f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (!gallery && symbol == "dots") {
            Canvas(Modifier.size(25.dp)) {
                for (r in 0..2) for (c in 0..2) drawCircle(Color.White, 2.2.dp.toPx(),
                    androidx.compose.ui.geometry.Offset(this.size.width * (0.2f + c * 0.3f), this.size.height * (0.2f + r * 0.3f)))
            }
        } else if (!gallery && symbol == "switch") Text("↻", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ModeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(CircleShape)
            .background(if (selected) Color(0x22F3DE45) else Color.Transparent)
            .border(
                width = if (selected) 1.2.dp else 0.dp,
                color = if (selected) Color.White.copy(alpha = 0.55f) else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) AccentYellow else Color(0xFFEEEEEE),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
