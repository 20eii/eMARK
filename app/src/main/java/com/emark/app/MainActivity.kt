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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner

private val ScreenBlack = Color(0xFF08090B)
private val PanelColor = Color(0xFF151619)
private val ControlColor = Color(0xFF242629)
private val AccentYellow = Color(0xFFF3DE45)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                    .background(Color(0x66302D29))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopCameraIcon(
                    symbol = if (flashEnabled) "ϟ" else "ϟ̸",
                    active = flashEnabled,
                    onClick = { flashEnabled = !flashEnabled }
                )
                Spacer(Modifier.width(24.dp))
                TopCameraIcon(
                    symbol = "☾",
                    active = nightModeEnabled,
                    onClick = { nightModeEnabled = !nightModeEnabled }
                )
            }

            // Lower camera controls: centered shutter, right-side menu, slim mode strip.
            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .height(112.dp)
                        .padding(start = 26.dp, end = 26.dp, bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier.align(Alignment.Center)
                            .size(92.dp).clip(CircleShape)
                            .background(Color.White)
                            .padding(4.dp)
                            .clip(CircleShape).background(Color(0xFF17191D))
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(if (selectedMode == "VIDEO") Color(0xFFE53945) else Color.White)
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) { }
                    Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                        RoundControl(
                            symbol = "⠿",
                            active = showingMore,
                            size = 56,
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
                        .background(Color(0x55302F2D))
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundControl(symbol = "▧", active = false, size = 52, onClick = { })
                    ModeOption("VIDEO", selectedMode == "VIDEO") { selectedMode = "VIDEO" }
                    ModeOption("PHOTO", selectedMode == "PHOTO") { selectedMode = "PHOTO" }
                    RoundControl(symbol = "⇄", active = false, size = 52, onClick = { useFrontCamera = !useFrontCamera })
                }

                Spacer(Modifier.height(5.dp))

                // Independent translucent handle, visually distinct from the deck.
                Box(
                    modifier = Modifier.width(72.dp).height(15.dp)
                        .clip(CircleShape)
                        .background(Color(0x887F8B9A))
                        .border(1.dp, Color.White.copy(alpha = 0.48f), CircleShape)
                        .clickable { panelExpanded = !panelExpanded },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.width(28.dp).height(3.dp)
                            .clip(CircleShape).background(Color(0xFFF1F4F8))
                    )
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
private fun TopCameraIcon(symbol: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(48.dp).clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            symbol,
            color = if (active) AccentYellow else Color.White,
            fontSize = 29.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun RoundControl(
    symbol: String,
    active: Boolean = false,
    size: Int = 46,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape)
            .background(if (active) Color(0xFF34363A) else Color(0xCC202124))
            .border(1.dp, Color.White.copy(alpha = if (active) 0.22f else 0.12f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ModeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(CircleShape)
            .background(if (selected) Color(0x55F3DE45) else Color.Transparent)
            .border(
                width = if (selected) 1.2.dp else 0.dp,
                color = if (selected) AccentYellow.copy(alpha = 0.9f) else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Color.Black else Color(0xFFBDBDC1),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
