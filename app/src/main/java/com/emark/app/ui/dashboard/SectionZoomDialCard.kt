package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val DialYellow = Color(0xFFFFC400)
private val DialCyan = Color(0xFF00DDF5)
private val DialPurple = Color(0xFF8750FF)
private val DialRed = Color(0xFFFF426F)
private val DialMuted = Color(0xFF8490A3)
private val DialPanel = Color(0xFF0C1423)

@Composable
internal fun SectionZoomDialCard(
    zoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChange: (Float) -> Unit
) {
    val low = minZoom.coerceAtLeast(0.1f)
    val high = maxZoom.coerceAtLeast(low)
    val current = zoom.coerceIn(low, high)
    val range = (high - low).coerceAtLeast(0f)
    val progress = if (range > 0.001f) ((current - low) / range).coerceIn(0f, 1f) else 0f
    val step = (current * 0.1f).coerceAtLeast(0.1f)
    val lenses = listOf(
        DialLens("TELE", "3x – 10x", 3f, DialRed),
        DialLens("WIDE", "1x – 2x", 1f, DialCyan),
        DialLens("ULTRA-WIDE", "0.5x – 0.9x", 0.5f, DialPurple)
    )

    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF070A12))
            .border(2.dp, DialYellow, RoundedCornerShape(24.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "04",
                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF30270A))
                    .border(1.dp, DialYellow.copy(alpha = .7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                color = DialYellow, fontSize = 18.sp, fontWeight = FontWeight.Black
            )
            Column(Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("UJI ZOOM DIAL", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("Optical + Digital Hybrid", color = DialMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                Modifier.clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF2A2108))
                    .border(1.dp, DialYellow.copy(alpha = .65f), RoundedCornerShape(7.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text("TEST MODE", color = DialYellow, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Row(
            Modifier.fillMaxWidth().height(226.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZoomGauge(
                modifier = Modifier.weight(1.08f),
                zoom = current,
                progress = progress,
                low = low,
                high = high
            )
            Column(
                Modifier.weight(1.12f),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                lenses.forEach { lens ->
                    val available = lens.factor in low..high
                    val selected = available && abs(current - lens.factor) < 0.06f
                    Row(
                        Modifier.fillMaxWidth().weight(1f)
                            .clip(RoundedCornerShape(19.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(lens.color.copy(alpha = if (selected) .16f else .10f), DialPanel)
                                )
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = lens.color.copy(alpha = if (selected) 1f else .22f),
                                shape = RoundedCornerShape(19.dp)
                            )
                            .clickable(enabled = available) { onZoomChange(lens.factor) }
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape)
                                .background(lens.color.copy(alpha = .10f))
                                .border(1.dp, lens.color.copy(alpha = .55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier.size(if (selected) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (available) lens.color else DialMuted)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(lens.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            Text(lens.rangeLabel, color = DialMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DialStepButton("−", enabled = current > low) {
                onZoomChange((current - step).coerceAtLeast(low))
            }
            if (range > 0.001f) {
                Slider(
                    value = current,
                    onValueChange = onZoomChange,
                    valueRange = low..high,
                    modifier = Modifier.weight(1f).height(34.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFD99BFF),
                        activeTrackColor = DialCyan,
                        inactiveTrackColor = Color(0xFF30333C),
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    )
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            DialStepButton("+", enabled = current < high) {
                onZoomChange((current + step).coerceAtMost(high))
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 44.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("0.5x", "1.0x", "2x", "5x", "10x").forEach {
                Text(it, color = DialMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DialStatusPill("Stabilisasi: EIS ON", Color(0xFF00D98A), Modifier.weight(1f))
            DialStatusPill("Focus: AF Locked", DialCyan, Modifier.weight(1f))
            DialStatusPill("Preview: 1080p", Color(0xFFB99AFF), Modifier.weight(1f))
        }
    }
}

@Composable
private fun ZoomGauge(
    modifier: Modifier,
    zoom: Float,
    progress: Float,
    low: Float,
    high: Float
) {
    Box(modifier = modifier.height(214.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().height(190.dp)) {
            val cx = size.width / 2f
            val cy = size.height * .59f
            val radius = minOf(size.width * .42f, size.height * .48f)
            val stroke = 7.dp.toPx()
            val colors = listOf(DialCyan, Color(0xFF8ACB75), DialYellow, Color(0xFFFF8B35))
            val start = 150f
            val sweep = 240f
            colors.forEachIndexed { index, color ->
                drawArc(
                    color = color,
                    startAngle = start + index * (sweep / colors.size),
                    sweepAngle = sweep / colors.size + 1.5f,
                    useCenter = false,
                    topLeft = Offset(cx - radius, cy - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            for (i in 0..40) {
                val angle = (start + sweep * i / 40f) * PI / 180.0
                val inner = radius - if (i % 5 == 0) 12.dp.toPx() else 8.dp.toPx()
                val outer = radius - 2.dp.toPx()
                drawLine(
                    color = if (i % 5 == 0) DialCyan.copy(alpha = .9f) else DialCyan.copy(alpha = .38f),
                    start = Offset(cx + cos(angle).toFloat() * inner, cy + sin(angle).toFloat() * inner),
                    end = Offset(cx + cos(angle).toFloat() * outer, cy + sin(angle).toFloat() * outer),
                    strokeWidth = if (i % 5 == 0) 1.7.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val needleAngle = (start + sweep * progress) * PI / 180.0
            val needle = Offset(
                cx + cos(needleAngle).toFloat() * (radius - 5.dp.toPx()),
                cy + sin(needleAngle).toFloat() * (radius - 5.dp.toPx())
            )
            drawCircle(Color(0xFFD89BFF).copy(alpha = .16f), 12.dp.toPx(), needle)
            drawCircle(Color(0xFFD89BFF), 8.dp.toPx(), needle)
            drawCircle(Color.White, 5.dp.toPx(), needle)
        }
        Column(
            Modifier.align(Alignment.Center).padding(top = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(String.format(Locale.US, "%.1fx", zoom), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black)
            Text("ZOOM", color = DialMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        }
        Text("0.5x", Modifier.align(Alignment.CenterStart).padding(start = 0.dp, top = 3.dp), color = DialMuted, fontSize = 10.sp)
        Text("1.0x", Modifier.align(Alignment.TopCenter).padding(top = 1.dp), color = DialMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text("2x", Modifier.align(Alignment.TopEnd).padding(end = 0.dp, top = 38.dp), color = DialMuted, fontSize = 10.sp)
        Text("5x", Modifier.align(Alignment.CenterEnd).padding(end = 0.dp, top = 13.dp), color = DialMuted, fontSize = 10.sp)
        Text("3x", Modifier.align(Alignment.BottomCenter).padding(bottom = 0.dp), color = DialMuted, fontSize = 10.sp)
        Text("10x", Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 0.dp), color = DialMuted, fontSize = 10.sp)
    }
}

private data class DialLens(val name: String, val rangeLabel: String, val factor: Float, val color: Color)

@Composable
private fun DialStepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape)
            .background(Color(0xFF111A30))
            .border(1.dp, Color(0xFF29344F), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (enabled) Color.White else DialMuted, fontSize = 23.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DialStatusPill(label: String, accent: Color, modifier: Modifier) {
    Box(
        modifier.height(36.dp).clip(RoundedCornerShape(50))
            .background(Color(0xFF101525))
            .border(1.dp, Color(0xFF222B40), RoundedCornerShape(50))
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
    }
}
