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

            // Top camera controls: flash, more menu, and front/back camera.
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 26.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundControl(symbol = if (flashEnabled) "ϟ" else "ϟ", active = flashEnabled,
                    onClick = { flashEnabled = !flashEnabled })
                Box {
                    RoundControl(symbol = "⋮", active = showingMore, onClick = { showingMore = !showingMore })
                    if (showingMore) {
                        Column(
                            modifier = Modifier.padding(top = 58.dp).width(176.dp)
                                .clip(RoundedCornerShape(18.dp)).background(PanelColor)
                                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Pengaturan kamera", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Menu lainnya akan ditambahkan", color = Color.LightGray, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                RoundControl(symbol = "⇄", onClick = { useFrontCamera = !useFrontCamera })
            }

            // Photo / video selector.
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 218.dp)
                    .clip(CircleShape).background(Color(0xDD202124)).padding(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModeOption("PHOTO", selectedMode == "PHOTO") { selectedMode = "PHOTO" }
                ModeOption("VIDEO", selectedMode == "VIDEO") { selectedMode = "VIDEO" }
            }

            // Bottom camera panel. Right-side counter intentionally omitted.
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(PanelColor)
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.07f),
                        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                    )
                    .navigationBarsPadding()
                    .padding(top = 10.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.width(62.dp).height(6.dp)
                        .clip(CircleShape).background(Color(0xFF55565A))
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier.size(82.dp).clip(RoundedCornerShape(24.dp))
                            .background(ControlColor)
                            .border(1.5.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(24.dp))
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("▧", color = Color.White, fontSize = 34.sp)
                    }
                    Box(
                        modifier = Modifier.size(122.dp).clip(CircleShape)
                            .background(Color.White)
                            .padding(8.dp)
                            .clip(CircleShape).background(ScreenBlack)
                            .padding(6.dp)
                            .clip(CircleShape).background(Color.White)
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) {
                        // Shutter appearance only; capture pipeline comes in the next stage.
                    }
                    Spacer(Modifier.size(82.dp))
                }
                Spacer(Modifier.height(8.dp))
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
