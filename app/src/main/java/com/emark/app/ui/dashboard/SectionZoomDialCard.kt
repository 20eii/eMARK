package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

@Composable
internal fun SectionZoomDialCard(zoom: Float, minZoom: Float, maxZoom: Float) {
    val range = (maxZoom - minZoom).coerceAtLeast(0f)
    val progress = if (range > 0f) ((zoom - minZoom) / range).coerceIn(0f, 1f) else 0f
    NeonCard(glowColor = Neon.Purple, modifier = Modifier.fillMaxWidth(), contentPadding = 15.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("04 / ZOOM DIAL", color = Neon.Purple, fontSize = 10.sp, letterSpacing = 1.1.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Canvas(Modifier.size(width = 118.dp, height = 64.dp)) {
                    val stroke = 7.dp.toPx()
                    drawArc(Color.White.copy(alpha = 0.12f), 180f, 180f, false, style = Stroke(stroke))
                    drawArc(Neon.Purple, 180f, progress * 180f, false, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("%.1fx".format(java.util.Locale.US, zoom), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text("Zoom runtime", color = Neon.TextMuted, fontSize = 9.sp)
                }
            }
            Text("Rentang perangkat: %.1f–%.1fx".format(java.util.Locale.US, minZoom, maxZoom), color = Neon.TextMuted, fontSize = 9.sp)
        }
    }
}
