package com.emark.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

private data class RuntimeCameraItem(
    val id: String,
    val facing: String,
    val focalLengths: String,
    val active: Boolean
)

@Composable
internal fun SectionCameraDiagCard(
    diagnostic: String,
    modifier: Modifier = Modifier
) {
    val activeId = remember(diagnostic) {
        Regex("""Aktif:\s*ID\s*([^\s(]+)""", RegexOption.IGNORE_CASE)
            .find(diagnostic)?.groupValues?.getOrNull(1)
    }
    val activeFacing = remember(diagnostic) {
        Regex("""Aktif:\s*ID\s*[^\s(]+\s*\(([^)]+)\)""", RegexOption.IGNORE_CASE)
            .find(diagnostic)?.groupValues?.getOrNull(1)?.trim()
    }
    val cameras = remember(diagnostic, activeId) {
        val detected = diagnostic.substringAfter("Terdeteksi:", "")
            .split(',')
            .mapNotNull { entry ->
                val match = Regex(
                    """^\s*ID\s+(\S+)\s+([^•]+?)(?:\s*•\s*(.*))?\s*$""",
                    RegexOption.IGNORE_CASE
                ).matchEntire(entry) ?: return@mapNotNull null
                RuntimeCameraItem(
                    id = match.groupValues[1],
                    facing = match.groupValues[2].trim(),
                    focalLengths = match.groupValues[3].trim(),
                    active = match.groupValues[1].equals(activeId, ignoreCase = true)
                )
            }
        detected.distinctBy { it.id }
    }
    val statusColor = if (activeId != null) Neon.Green else Neon.Yellow
    val context = androidx.compose.ui.platform.LocalContext.current
    var telemetry by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(PhoneTelemetry())
    }
    androidx.compose.runtime.LaunchedEffect(diagnostic) {
        var oldCpu = android.os.Process.getElapsedCpuTime()
        var oldWall = android.os.SystemClock.elapsedRealtime()
        var oldFrame = 0L
        while (true) {
            val frame = androidx.compose.runtime.withFrameNanos { it }
            if (oldFrame != 0L) {
                val frameMs = ((frame - oldFrame) / 1_000_000L).coerceAtLeast(1L)
                val cpuNow = android.os.Process.getElapsedCpuTime()
                val wallNow = android.os.SystemClock.elapsedRealtime()
                val cpu = (((cpuNow - oldCpu).coerceAtLeast(0L).toDouble() /
                    (wallNow - oldWall).coerceAtLeast(1L).toDouble()) * 100.0).toInt().coerceIn(0, 100)
                val memory = android.os.Debug.MemoryInfo()
                android.os.Debug.getMemoryInfo(memory)
                val battery = runCatching {
                    context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
                }.getOrNull()
                val rawTemp = battery?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
                val temp = if (rawTemp > 0) String.format(java.util.Locale.US, "%.1f°C", rawTemp / 10f) else "--"
                val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
                val thermal = if (android.os.Build.VERSION.SDK_INT >= 29 && pm != null) when (pm.currentThermalStatus) {
                    android.os.PowerManager.THERMAL_STATUS_NONE -> "NORMAL"
                    android.os.PowerManager.THERMAL_STATUS_LIGHT -> "LIGHT"
                    android.os.PowerManager.THERMAL_STATUS_MODERATE -> "MODERATE"
                    android.os.PowerManager.THERMAL_STATUS_SEVERE -> "SEVERE"
                    android.os.PowerManager.THERMAL_STATUS_CRITICAL -> "CRITICAL"
                    android.os.PowerManager.THERMAL_STATUS_EMERGENCY -> "EMERGENCY"
                    android.os.PowerManager.THERMAL_STATUS_SHUTDOWN -> "SHUTDOWN"
                    else -> "N/A"
                } else "N/A"
                telemetry = PhoneTelemetry(frameMs, cpu, memory.totalPss / 1024, temp, thermal)
                oldCpu = cpuNow
                oldWall = wallNow
            }
            oldFrame = frame
        }
    }

    NeonCard(
        glowColor = Neon.Cyan,
        modifier = modifier.fillMaxWidth(),
        contentPadding = 10.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SectionHeading("03", "DIAGNOSTIK KAMERA2", Neon.Cyan, "RUNTIME")
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Text(
                    text = activeId?.let { "AKTIF $it" } ?: "MENUNGGU",
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(statusColor.copy(alpha = 0.12f))
                        .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    color = statusColor,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Layout gambar 03: topology diagram kiri, runtime camera list kanan.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(0.82f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF080F1D))
                        .border(1.dp, Color(0xFF26364D), RoundedCornerShape(10.dp))
                        .padding(horizontal = 7.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text("CAMERA TOPOLOGY", color = Neon.Cyan, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                    Box(
                        modifier = Modifier.size(width = 82.dp, height = 118.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFF111B2C))
                            .border(1.5.dp, Color(0xFF52647C), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(Neon.Cyan))
                                Box(Modifier.size(5.dp).clip(CircleShape).background(Neon.Cyan.copy(alpha = .5f)))
                            }
                            Box(
                                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF080D17))
                                    .border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("LENS", color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                    Box(Modifier.size(29.dp).clip(CircleShape).background(Color(0xFF172B43)).border(2.dp, Neon.Cyan.copy(alpha = .8f), CircleShape), contentAlignment = Alignment.Center) {
                                        Box(Modifier.size(13.dp).clip(CircleShape).background(Color(0xFF050A12)).border(1.dp, Neon.Cyan, CircleShape))
                                    }
                                    Text("${cameras.size} MODULE", color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Box(Modifier.align(Alignment.CenterHorizontally).size(width = 20.dp, height = 3.dp).clip(CircleShape).background(Color.White.copy(alpha = .22f)))
                        }
                    }
                    Text("${cameras.size} CAMERA ID", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    Text("REAR ${cameras.count { it.facing.contains("BACK", true) || it.facing.contains("REAR", true) }}  •  FRONT ${cameras.count { it.facing.contains("FRONT", true) }}", color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(statusColor))
                        Text(if (activeId != null) "ONLINE" else "SCANNING", color = statusColor, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Column(
                    modifier = Modifier.weight(1.18f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF080F1D))
                        .border(1.dp, Color(0xFF26364D), RoundedCornerShape(10.dp))
                        .padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("RUNTIME CAMERAS", color = Neon.Cyan, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                    if (cameras.isEmpty()) {
                        Text(
                            diagnostic.ifBlank { "Menunggu data kamera…" },
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("Data perangkat tampil setelah kamera terdeteksi.", color = Neon.TextMuted, fontSize = 7.sp)
                    } else {
                        cameras.forEach { camera ->
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (camera.active) Neon.Green.copy(alpha = .10f) else Color.White.copy(alpha = .035f))
                                    .border(1.dp, if (camera.active) Neon.Green.copy(alpha = .45f) else Neon.BorderMuted, RoundedCornerShape(7.dp))
                                    .padding(horizontal = 6.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(if (camera.active) Neon.Green else Neon.TextMuted))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("ID ${camera.id}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        buildString {
                                            append(camera.facing)
                                            if (camera.focalLengths.isNotBlank()) append(" • ${camera.focalLengths}")
                                        },
                                        color = Neon.TextMuted,
                                        fontSize = 7.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (camera.active) Text("ACTIVE", color = Neon.Green, fontSize = 6.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhoneMetric("∿", "Latency", if (telemetry.frameMs > 0) "${telemetry.frameMs} ms" else "--", Neon.Pink)
                PhoneMetric("▤", "CPU", "${telemetry.cpu}%", Neon.Cyan)
                PhoneMetric("▥", "RAM", "${telemetry.ramMb} MB", Neon.Purple)
                PhoneMetric("♨", "Temp", telemetry.temp, Neon.Yellow)
            }
            Text(
                "Latency = interval frame UI • CPU/RAM = proses eMARK • Temp = sensor baterai • Thermal: ${telemetry.thermal}",
                color = Neon.TextMuted,
                fontSize = 7.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Hanya kamera yang dilaporkan runtime perangkat yang ditampilkan; tidak ada ID contoh.",
                color = Neon.TextMuted,
                fontSize = 8.sp
            )
        }
    }
}


@Composable
internal fun SectionHeading(number: String, title: String, accent: Color, tag: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(number, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Text(title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            tag,
            modifier = Modifier.clip(RoundedCornerShape(4.dp))
                .background(accent.copy(alpha = 0.12f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            color = accent,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private data class PhoneTelemetry(
    val frameMs: Long = 0L,
    val cpu: Int = 0,
    val ramMb: Int = 0,
    val temp: String = "--",
    val thermal: String = "N/A"
)

@Composable
private fun PhoneMetric(symbol: String, label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(symbol, color = color, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Text(label, color = Neon.TextMuted, fontSize = 7.sp)
        }
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}
