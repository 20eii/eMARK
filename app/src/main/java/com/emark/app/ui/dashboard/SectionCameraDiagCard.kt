package com.emark.app.ui.dashboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Debug
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class RuntimeCameraItem(val id: String, val facing: String, val details: String, val active: Boolean)
private data class PhoneTelemetry(val frameMs: Long = 0L, val cpu: Int? = null, val ramMb: Int? = null, val temp: String = "--", val thermal: String = "N/A")

@Composable
internal fun SectionCameraDiagCard(diagnostic: String, modifier: Modifier = Modifier) {
    val activeId = remember(diagnostic) {
        Regex("""Aktif:\s*ID\s*([^\s(]+)""", RegexOption.IGNORE_CASE).find(diagnostic)?.groupValues?.get(1)
    }
    val cameras = remember(diagnostic, activeId) {
        diagnostic.substringAfter("Terdeteksi:", "").split(',')
            .mapNotNull { entry ->
                val m = Regex("""^\s*ID\s+(\S+)\s+([^•]+?)(?:\s*•\s*(.*))?\s*$""", RegexOption.IGNORE_CASE).matchEntire(entry)
                    ?: return@mapNotNull null
                RuntimeCameraItem(m.groupValues[1], m.groupValues[2].trim(), m.groupValues[3].trim(), m.groupValues[1].equals(activeId, true))
            }.distinctBy { it.id }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    var telemetry by remember { mutableStateOf(PhoneTelemetry()) }
    LaunchedEffect(diagnostic) {
        var previousCpu = Process.getElapsedCpuTime()
        var previousWall = SystemClock.elapsedRealtime()
        var sampleStarted = previousWall
        var previousFrame = 0L
        var frameTotalMs = 0L
        var frameSamples = 0
        while (true) {
            val frame = withFrameNanos { it }
            if (previousFrame != 0L) {
                frameTotalMs += ((frame - previousFrame) / 1_000_000L).coerceAtLeast(1L)
                frameSamples++
            }
            val wallNow = SystemClock.elapsedRealtime()
            if (wallNow - sampleStarted >= 1000L) {
                val cpuNow = Process.getElapsedCpuTime()
                val cpu = (((cpuNow - previousCpu).coerceAtLeast(0L).toDouble() /
                    (wallNow - previousWall).coerceAtLeast(1L).toDouble()) * 100.0).toInt().coerceIn(0, 100)
                val memory = Debug.MemoryInfo()
                Debug.getMemoryInfo(memory)
                val battery = runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
                val rawTemp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
                val temp = if (rawTemp > 0) String.format(java.util.Locale.US, "%.1f°C", rawTemp / 10f) else "--"
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val thermal = if (android.os.Build.VERSION.SDK_INT >= 29 && pm != null) when (pm.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> "NORMAL"
                    PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
                    PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
                    PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE"
                    PowerManager.THERMAL_STATUS_CRITICAL -> "CRITICAL"
                    PowerManager.THERMAL_STATUS_EMERGENCY -> "EMERGENCY"
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> "SHUTDOWN"
                    else -> "N/A"
                } else "N/A"
                val averageFrameMs = if (frameSamples > 0) (frameTotalMs / frameSamples).coerceAtLeast(1L) else 0L
                telemetry = PhoneTelemetry(averageFrameMs, cpu, memory.totalPss / 1024, temp, thermal)
                previousCpu = cpuNow
                previousWall = wallNow
                sampleStarted = wallNow
                frameTotalMs = 0L
                frameSamples = 0
            }
            previousFrame = frame
        }
    }
    val gpuMode = remember(context) {
        val accelerated = (context as? Activity)?.window?.decorView?.isHardwareAccelerated
        when (accelerated) { true -> "HW"; false -> "SW"; null -> "N/A" }
    }

    val api = remember(diagnostic) { Regex("""API:\s*([^•\n]+)""", RegexOption.IGNORE_CASE).find(diagnostic)?.groupValues?.get(1)?.trim() ?: "Camera2" }
    val hal = remember(diagnostic) { Regex("""HAL\s*([0-9.]+)""", RegexOption.IGNORE_CASE).find(diagnostic)?.groupValues?.get(1)?.let { "HAL$it" } ?: "HAL —" }
    val level = remember(diagnostic) { Regex("""LEVEL[_ ]?([0-9]+)""", RegexOption.IGNORE_CASE).find(diagnostic)?.value?.uppercase() ?: "LEVEL —" }
    val fps = if (telemetry.frameMs > 0) (1000f / telemetry.frameMs).toInt().coerceIn(1, 999) else 0
    val accents = listOf(Color(0xFFFF245D), Color(0xFF00DDF5), Color(0xFF8B4DFF), Color(0xFFFFC400))

    Column(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xFF050B15))
            .border(2.dp, Color(0xFF00D987), RoundedCornerShape(30.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("03", Modifier.clip(RoundedCornerShape(7.dp)).background(Color(0xFF003D2D)).border(1.dp, Color(0xFF00D987), RoundedCornerShape(7.dp)).padding(horizontal = 10.dp, vertical = 5.dp), color = Color(0xFF00E994), fontSize = 20.sp, fontWeight = FontWeight.Black)
            Text("DIAGNOSTIK KAMERA2 RUNTIME", Modifier.weight(1f), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (fps >= 55) "∿ UI STABLE ${fps} FPS" else if (fps > 0) "∿ UI ${fps} FPS" else "∿ -- FPS",
                Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF003D2D)).border(1.dp, Color(0xFF008E62), RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 6.dp),
                color = Color(0xFF00E994), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Text("$api • $hal • $level", color = Color(0xFF9299A8), fontSize = 11.sp)

        Row(Modifier.fillMaxWidth().heightIn(min = 174.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(174.dp).clip(RoundedCornerShape(21.dp)).background(Color(0xFF0B1120)).border(1.dp, Color(0xFF202A3B), RoundedCornerShape(21.dp)).padding(8.dp)) {
                // Four live camera endpoints connected to the Camera2 API hub.
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val endpoints = listOf(
                        0f to 0f, size.width to 0f, 0f to size.height, size.width to size.height
                    )
                    endpoints.forEachIndexed { index, p ->
                        val path = Path().apply {
                            moveTo(cx, cy)
                            quadraticTo((cx + p.first) / 2f, (cy + p.second) / 2f, p.first, p.second)
                        }
                        drawPath(path, accents[index], style = Stroke(width = 2.2.dp.toPx()))
                    }
                }
                Box(Modifier.align(Alignment.Center).size(54.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF101E30)).border(2.dp, Color(0xFF00DDF5), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(27.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF063A4A)).border(1.dp, Color(0xFF00DDF5), RoundedCornerShape(5.dp)))
                }
                Text("Camera2 API", Modifier.align(Alignment.Center).offset(y = 39.dp), color = Color(0xFFB9C3D2), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                val nodePositions = listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd)
                cameras.take(4).forEachIndexed { index, camera ->
                    CameraTopologyNode(camera, accents[index], Modifier.align(nodePositions[index]))
                }
                if (cameras.isEmpty()) Text("Menunggu kamera terdeteksi", Modifier.align(Alignment.Center).offset(y = 54.dp), color = Color(0xFF9299A8), fontSize = 8.sp)
            }
            Column(Modifier.weight(0.96f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                cameras.take(4).forEachIndexed { index, camera ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF0D1424)).border(1.dp, accents[index].copy(alpha = .65f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Camera ID ${camera.id}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(camera.details.ifBlank { camera.facing }, color = Color(0xFF9299A8), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(if (camera.active) "● Aktif" else "● Standby", color = if (camera.active) Color(0xFF00E994) else Color(0xFFFFC400), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (cameras.isEmpty()) Text("Belum ada data runtime kamera", color = Color(0xFF9299A8), fontSize = 10.sp)
            }
        }
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF202633)))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            PhoneMetric("▦", "GPU", gpuMode, Color(0xFF00DDF5))
            PhoneMetric("∿", "UI Frame", if (telemetry.frameMs > 0) "${telemetry.frameMs} ms" else "--", Color(0xFFFF245D))
            PhoneMetric("▤", "CPU", telemetry.cpu?.let { "${it}%" } ?: "--", Color(0xFF00DDF5))
            PhoneMetric("▥", "RAM", telemetry.ramMb?.let { "${it} MB" } ?: "--", Color(0xFF8B4DFF))
            PhoneMetric("♨", "Temp", telemetry.temp, Color(0xFFFFC400))
        }
    }
}

@Composable
private fun CameraTopologyNode(camera: RuntimeCameraItem, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier.widthIn(min = 54.dp, max = 78.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF101827)).border(1.5.dp, accent, RoundedCornerShape(8.dp)).padding(horizontal = 5.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text("CAM ${camera.id}", color = accent, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(camera.facing.uppercase(), color = Color(0xFF9299A8), fontSize = 5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PhoneMetric(symbol: String, label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(symbol, color = color, fontSize = 12.sp, fontWeight = FontWeight.Black)
            Text(label, color = Color(0xFF9299A8), fontSize = 9.sp)
        }
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}
