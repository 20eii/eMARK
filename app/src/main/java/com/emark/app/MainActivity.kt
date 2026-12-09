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

            // Top controls: flash and night mode, positioned over the live preview.
            Row(
                modifier = Modifier.align(Alignment.TopCenter)
                    .fillMaxWidth().statusBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.clip(CircleShape)
                        .background(Color(0x55323842))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(start = 72.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundControl(
                        symbol = if (flashEnabled) "⚡" else "ϟ̸",
                        active = flashEnabled,
                        onClick = { flashEnabled = !flashEnabled }
                    )
                    RoundControl(
                        symbol = "☾",
                        active = showingMore,
                        onClick = { showingMore = !showingMore }
                    )
                }
            }

            // Bottom camera glass deck: shutter, six-dot menu, mode bar and independent handle.
            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0x66383D47))
                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(30.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Shutter row: the menu is a separate circular glass control on its right.
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.width(70.dp))
                    Box(
                        modifier = Modifier.size(82.dp).clip(CircleShape)
                            .background(Color.White)
                            .padding(5.dp)
                            .clip(CircleShape).background(Color(0xFF17191D))
                            .padding(5.dp)
                            .clip(CircleShape).background(if (selectedMode == "VIDEO") Color(0xFFE53945) else Color.White)
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) { }
                    Box(
                        modifier = Modifier.width(70.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RoundControl(
                            symbol = "⠿",
                            active = showingMore,
                            onClick = { showingMore = !showingMore }
                        )
                    }
                }

                if (showingMore) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0x5530353E))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("PENGATURAN KAMERA", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Grid • Timer • Rasio • Pengaturan", color = Color(0xFFD5D8DE), fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // One glass capsule: Gallery / VIDEO / PHOTO / camera switch.
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color(0x66303640))
                        .border(1.dp, Color.White.copy(alpha = 0.17f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundControl(symbol = "▧", active = false, onClick = { })
                    ModeOption("VIDEO", selectedMode == "VIDEO") { selectedMode = "VIDEO" }
                    ModeOption("PHOTO", selectedMode == "PHOTO") { selectedMode = "PHOTO" }
                    RoundControl(symbol = "⇄", active = false, onClick = { useFrontCamera = !useFrontCamera })
                }

                Spacer(Modifier.height(8.dp))

                // Handle has its own glass layer and contrast, independent from the panel.
                Box(
                    modifier = Modifier.width(76.dp).height(17.dp)
                        .clip(CircleShape)
                        .background(Color(0x887D8795))
                        .border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape)
                        .clickable { showingMore = !showingMore },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.width(30.dp).height(4.dp)
                            .clip(CircleShape).background(Color(0xFFE3E8EF))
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
private fun RoundControl(
    symbol: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(68.dp).clip(CircleShape)
            .background(if (active) Color(0xFF34363A) else Color(0xCC202124))
            .border(1.dp, Color.White.copy(alpha = if (active) 0.22f else 0.12f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ModeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(CircleShape)
            .background(if (selected) AccentYellow else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Color.Black else Color(0xFFBDBDC1),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
