package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.CameraFilterConfig
import com.emark.app.LmcImportResult
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

@Composable
internal fun LmcStudioDashboardScreen(
    cameraFilter: CameraFilterConfig,
    importMetrics: LmcImportResult?,
    importStatus: String,
    cameraDiagnostic: String,
    zoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onOpenStudioFilter: () -> Unit,
    onImportXml: () -> Unit
) {
    val zoomRange = (maxZoom - minZoom).coerceAtLeast(0f)
    val zoomProgress = if (zoomRange > 0f) ((zoom - minZoom) / zoomRange).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("LMC STUDIO", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                Text("FILTER  •  XML  •  CAMERA", color = Neon.Cyan.copy(alpha = 0.78f), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.15.sp)
            }
            Box(
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(Neon.Purple.copy(alpha = 0.16f))
                    .border(1.dp, Neon.Purple.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Text("EXPERIMENTAL", color = Neon.Purple, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
            }
        }

        NeonCard(glowColor = Neon.Purple, modifier = Modifier.fillMaxWidth(), contentPadding = 15.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("01 / STUDIO FILTER", color = Neon.Purple, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Studio Filter Live", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Preset aktif: ${cameraFilter.preset}", color = Neon.TextMuted, fontSize = 10.sp)
                    }
                    androidx.compose.material3.TextButton(onClick = onOpenStudioFilter) {
                        Text("BUKA", color = Neon.Purple, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(
                        "INT" to cameraFilter.intensity,
                        "TEMP" to cameraFilter.warmth,
                        "CON" to cameraFilter.contrast,
                        "SAT" to cameraFilter.saturation
                    ).forEach { (label, value) ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(Color.White.copy(alpha = 0.055f))
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(label, color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            Text("%.2f".format(java.util.Locale.US, value), color = Neon.Purple, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }
                }
            }
        }

        NeonCard(glowColor = Neon.Pink, modifier = Modifier.fillMaxWidth(), contentPadding = 15.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("02 / LMC XML • IMPORT ANALYTICS", color = Neon.Pink, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(104.dp)) {
                            val stroke = 12.dp.toPx()
                            drawArc(Color.White.copy(alpha = 0.10f), -90f, 360f, false, style = Stroke(stroke))
                            val total = (importMetrics?.totalParameters ?: 0).coerceAtLeast(0)
                            val recognized = (importMetrics?.recognized ?: 0).coerceIn(0, total)
                            val sweep = if (total > 0) 360f * recognized / total.toFloat() else 0f
                            if (sweep > 0f) drawArc(Neon.Cyan, -90f, sweep, false, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                            if (total > 0 && sweep < 360f) drawArc(Neon.Pink, -90f + sweep, 360f - sweep, false, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(importMetrics?.recognized?.toString() ?: "—", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
                            Text("DITERAPKAN", color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricLine("Total parameter", importMetrics?.totalParameters?.toString() ?: "Belum ada data", Neon.Cyan)
                        MetricLine("Diterapkan", importMetrics?.recognized?.toString() ?: "—", Neon.Cyan)
                        MetricLine("Belum dipetakan", importMetrics?.skipped?.toString() ?: "—", Neon.Pink)
                    }
                }
                androidx.compose.material3.Button(onClick = onImportXml) {
                    Text("IMPORT XML")
                }
                if (importStatus.isNotBlank()) Text(importStatus, color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp)
                if (importMetrics == null) Text("Belum ada XML yang diimpor.", color = Neon.TextMuted, fontSize = 9.sp)
            }
        }

        NeonCard(glowColor = Neon.Cyan, modifier = Modifier.fillMaxWidth(), contentPadding = 15.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("03 / CAMERA2 RUNTIME", color = Neon.Cyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Neon.Cyan))
                    Spacer(Modifier.size(8.dp))
                    Text("STATUS DIAGNOSTIK", color = Neon.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text(cameraDiagnostic, color = Color.White, fontSize = 11.sp)
                Text("Hanya menampilkan informasi runtime yang benar-benar tersedia.", color = Neon.TextMuted, fontSize = 9.sp)
            }
        }

        NeonCard(glowColor = Neon.Purple, modifier = Modifier.fillMaxWidth(), contentPadding = 15.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("04 / ZOOM DIAL", color = Neon.Purple, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Canvas(Modifier.size(width = 118.dp, height = 64.dp)) {
                        val stroke = 7.dp.toPx()
                        drawArc(Color.White.copy(alpha = 0.12f), 180f, 180f, false, style = Stroke(stroke))
                        drawArc(Neon.Purple, 180f, zoomProgress * 180f, false, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("%.1fx".format(java.util.Locale.US, zoom), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text("Zoom runtime", color = Neon.TextMuted, fontSize = 9.sp)
                    }
                }
                Text(
                    "Rentang perangkat: %.1f–%.1fx".format(java.util.Locale.US, minZoom, maxZoom),
                    color = Neon.TextMuted,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
private fun MetricLine(label: String, value: String, accent: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Neon.TextMuted, fontSize = 9.sp)
        Text(value, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
