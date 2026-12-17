package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.LmcImportResult
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

@Composable
internal fun SectionImportXmlCard(metrics: LmcImportResult?, status: String, onImport: () -> Unit) {
    NeonCard(glowColor = Neon.Cyan, modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            SectionHeading("02", "LMC XML • IMPORT", Neon.Cyan, "IMPORT")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                Box(Modifier.size(82.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(82.dp)) {
                        val stroke = 8.dp.toPx()
                        drawArc(Color.White.copy(alpha = 0.10f), -90f, 360f, false, style = Stroke(stroke))
                        val total = (metrics?.totalParameters ?: 0).coerceAtLeast(0)
                        val recognized = (metrics?.recognized ?: 0).coerceIn(0, total)
                        val sweep = if (total > 0) 360f * recognized / total.toFloat() else 0f
                        if (sweep > 0f) drawArc(Neon.Cyan, -90f, sweep, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        if (total > 0 && sweep < 360f) drawArc(Neon.Pink, -90f + sweep, 360f - sweep, false, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(metrics?.recognized?.toString() ?: "—", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("DITERAPKAN", color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    XmlMetric("TOTAL PARAMETER", metrics?.totalParameters?.toString() ?: "—", Neon.Cyan)
                    XmlMetric("DITERAPKAN", metrics?.recognized?.toString() ?: "—", Neon.Green)
                    XmlMetric("BELUM DIPETAKAN", metrics?.skipped?.toString() ?: "—", Neon.Pink)
                }
            }
            Button(
                onClick = onImport,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Neon.Cyan.copy(alpha = 0.14f), contentColor = Neon.Cyan)
            ) {
                Text("PILIH FILE XML", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
            }
            when {
                status.startsWith("Import gagal:", ignoreCase = true) -> {
                    Text(status, color = Neon.Pink, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                metrics != null -> {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(Neon.CardBg2.copy(alpha = 0.48f))
                            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("XML TERSIMPAN • ARSIP ASLI DIPERTAHANKAN", color = Neon.Green, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                        XmlDiagnostic("FILE ASLI", metrics.originalFile.substringAfterLast('/'))
                        XmlDiagnostic("ARSIP", metrics.archiveFile.substringAfterLast('/'))
                        XmlDiagnostic("KATEGORI", metrics.categorySummary)
                        XmlDiagnostic("ENCODING", metrics.encodingDiagnostics)
                        XmlDiagnostic("PROFIL", metrics.profileDiagnostics)
                    }
                }
                status.isNotBlank() -> Text(status, color = Color.White.copy(alpha = 0.76f), fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                else -> Text("Belum ada XML yang diimpor.", color = Neon.TextMuted, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun XmlMetric(label: String, value: String, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.35.sp)
        Text(value, color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun XmlDiagnostic(label: String, value: String) {
    if (value.isBlank()) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, modifier = Modifier.size(width = 58.dp, height = 14.dp), color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
        Text(value, modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.78f), fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun SectionHeading(number: String, title: String, accent: Color, tag: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(accent))
        Text(number, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.3.sp)
        Text(
            tag,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(accent.copy(alpha = 0.12f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp),
            color = accent,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
