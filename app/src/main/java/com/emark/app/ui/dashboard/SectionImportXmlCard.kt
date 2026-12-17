package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.LmcImportResult
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

@Composable
internal fun SectionImportXmlCard(metrics: LmcImportResult?, status: String, onImport: () -> Unit) {
    NeonCard(glowColor = Neon.Pink, modifier = Modifier.fillMaxWidth(), contentPadding = 15.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("02 / LMC XML • IMPORT ANALYTICS", color = Neon.Pink, fontSize = 10.sp, letterSpacing = 1.1.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(104.dp)) {
                        val stroke = 12.dp.toPx()
                        drawArc(Color.White.copy(alpha = 0.10f), -90f, 360f, false, style = Stroke(stroke))
                        val total = (metrics?.totalParameters ?: 0).coerceAtLeast(0)
                        val recognized = (metrics?.recognized ?: 0).coerceIn(0, total)
                        val sweep = if (total > 0) 360f * recognized / total.toFloat() else 0f
                        if (sweep > 0f) drawArc(Neon.Cyan, -90f, sweep, false, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                        if (total > 0 && sweep < 360f) drawArc(Neon.Pink, -90f + sweep, 360f - sweep, false, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(metrics?.recognized?.toString() ?: "—", color = Color.White, fontSize = 21.sp)
                        Text("DITERAPKAN", color = Neon.TextMuted, fontSize = 7.sp)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricLine("Total parameter", metrics?.totalParameters?.toString() ?: "Belum ada data", Neon.Cyan)
                    MetricLine("Diterapkan", metrics?.recognized?.toString() ?: "—", Neon.Cyan)
                    MetricLine("Belum dipetakan", metrics?.skipped?.toString() ?: "—", Neon.Pink)
                }
            }
            Button(onClick = onImport) { Text("IMPORT XML") }
            if (status.isNotBlank()) Text(status, color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp)
            if (metrics == null) Text("Belum ada XML yang diimpor.", color = Neon.TextMuted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun MetricLine(label: String, value: String, accent: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Neon.TextMuted, fontSize = 9.sp)
        Text(value, color = accent, fontSize = 12.sp)
    }
}
