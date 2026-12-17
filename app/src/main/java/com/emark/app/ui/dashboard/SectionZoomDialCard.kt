package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

@Composable
internal fun SectionZoomDialCard(
    zoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChange: (Float) -> Unit
) {
    val safeMin = minZoom.coerceAtLeast(0.1f)
    val safeMax = maxZoom.coerceAtLeast(safeMin)
    val range = (safeMax - safeMin).coerceAtLeast(0f)
    val progress = if (range > 0f) ((zoom - safeMin) / range).coerceIn(0f, 1f) else 0f
    NeonCard(glowColor = Neon.Yellow, modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            SectionHeading("04", "ZOOM DIAL", Neon.Yellow, "RUNTIME")
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Neon.CardBg2.copy(alpha = 0.60f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(width = 116.dp, height = 68.dp)) {
                        val stroke = 7.dp.toPx()
                        drawArc(Color.White.copy(alpha = 0.12f), 180f, 180f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        if (progress > 0f) {
                            drawArc(Neon.Yellow, 180f, progress * 180f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        }
                    }
                    Text("ZOOM AKTIF", color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("%.1fx".format(java.util.Locale.US, zoom), color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                    Text(
                        "Rentang perangkat",
                        color = Neon.TextMuted,
                        fontSize = 8.sp
                    )
                    Text(
                        "%.1f×  —  %.1f×".format(java.util.Locale.US, safeMin, safeMax),
                        color = Neon.Yellow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (range > 0.001f) {
                Slider(
                    value = zoom.coerceIn(safeMin, safeMax),
                    onValueChange = onZoomChange,
                    valueRange = safeMin..safeMax,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text("Rentang zoom perangkat tidak tersedia", color = Neon.TextMuted, fontSize = 9.sp)
            }
        }
    }
}
