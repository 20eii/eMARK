package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import java.util.Locale

@Composable
internal fun SectionZoomDialCard(
    zoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChange: (Float) -> Unit
) {
    val safeMin = minZoom.coerceAtLeast(0.1f)
    val safeMax = maxZoom.coerceAtLeast(safeMin)
    val safeZoom = zoom.coerceIn(safeMin, safeMax)
    val range = (safeMax - safeMin).coerceAtLeast(0f)
    val progress = if (range > 0f) ((safeZoom - safeMin) / range).coerceIn(0f, 1f) else 0f
    val step = (safeZoom * 0.1f).coerceAtLeast(0.1f)
    val presets = listOf(safeMin, 1f, 2f, 5f, safeMax)
        .filter { it in safeMin..safeMax }
        .distinct()
        .sorted()

    NeonCard(glowColor = Neon.Yellow, modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("04", Modifier.clip(RoundedCornerShape(6.dp)).background(Neon.Yellow.copy(alpha = 0.14f)).border(1.dp, Neon.Yellow.copy(alpha = 0.6f), RoundedCornerShape(6.dp)).padding(horizontal = 9.dp, vertical = 5.dp), color = Neon.Yellow, fontSize = 16.sp, fontWeight = FontWeight.Black)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("ZOOM DIAL", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Text("CAMERA", color = Neon.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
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
                    Canvas(Modifier.size(width = 108.dp, height = 62.dp)) {
                        val stroke = 7.dp.toPx()
                        drawArc(Color.White.copy(alpha = 0.12f), 180f, 180f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        if (progress > 0f) {
                            drawArc(Neon.Yellow, 180f, progress * 180f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        }
                    }
                    Text("ZOOM AKTIF", color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("%.1f×".format(Locale.US, safeMin), color = Neon.TextMuted, fontSize = 7.sp)
                        Text("%.1f×".format(Locale.US, safeMax), color = Neon.TextMuted, fontSize = 7.sp)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ZOOM REAL-TIME", color = Neon.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "%.1f×".format(Locale.US, safeZoom),
                        color = Color.White,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Black
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZoomStepButton("−", enabled = safeZoom > safeMin) {
                            onZoomChange((safeZoom - step).coerceAtLeast(safeMin))
                        }
                        ZoomStepButton("+", enabled = safeZoom < safeMax) {
                            onZoomChange((safeZoom + step).coerceAtMost(safeMax))
                        }
                    }
                    Text(
                        "%.1f× — %.1f×".format(Locale.US, safeMin, safeMax),
                        color = Neon.Yellow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (range > 0.001f) {
                Slider(
                    value = safeZoom,
                    onValueChange = onZoomChange,
                    valueRange = safeMin..safeMax,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text("Rentang zoom perangkat tidak tersedia", color = Neon.TextMuted, fontSize = 9.sp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { preset ->
                    val selected = kotlin.math.abs(safeZoom - preset) < 0.05f
                    Text(
                        text = "%.1f×".format(Locale.US, preset),
                        modifier = Modifier.weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) Neon.Yellow.copy(alpha = 0.18f) else Neon.CardBg2)
                            .border(
                                1.dp,
                                if (selected) Neon.Yellow else Color.White.copy(alpha = 0.10f),
                                RoundedCornerShape(7.dp)
                            )
                            .clickable { onZoomChange(preset) }
                            .padding(vertical = 7.dp),
                        color = if (selected) Neon.Yellow else Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomStepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        modifier = Modifier
            .size(width = 38.dp, height = 28.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (enabled) Neon.Yellow.copy(alpha = 0.14f) else Neon.CardBg2)
            .border(1.dp, Neon.Yellow.copy(alpha = if (enabled) 0.55f else 0.16f), RoundedCornerShape(7.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 3.dp),
        color = if (enabled) Neon.Yellow else Neon.TextMuted,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}
