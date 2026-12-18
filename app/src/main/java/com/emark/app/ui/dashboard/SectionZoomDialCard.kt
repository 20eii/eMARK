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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ZoomCyan = Color(0xFF00DDF5)
private val ZoomBlue = Color(0xFF398BFF)
private val ZoomYellow = Color(0xFFFFD43B)
private val ZoomOrange = Color(0xFFFF8A35)
private val ZoomMuted = Color(0xFF8190A8)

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
    val progress = if (range > 0.001f) ((safeZoom - safeMin) / range).coerceIn(0f, 1f) else 0f
    val step = (safeZoom * 0.1f).coerceAtLeast(0.1f)
    val lensOptions = listOf(
        ZoomLens("TELE", 2f, ZoomOrange),
        ZoomLens("WIDE", 1f, ZoomCyan),
        ZoomLens("ULTRA-WIDE", if (safeMin > 0.5f && safeMin <= 0.75f) safeMin else 0.5f, ZoomYellow)
    )

    NeonCard(glowColor = ZoomCyan, modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "03",
                    Modifier.clip(RoundedCornerShape(7.dp))
                        .background(ZoomCyan.copy(alpha = 0.13f))
                        .border(1.dp, ZoomCyan.copy(alpha = 0.75f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    color = ZoomCyan,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("UJI ZOOM DIAL", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text("OPTICAL + DIGITAL HYBRID", color = ZoomMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                }
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF09242C))
                        .border(1.dp, ZoomCyan.copy(alpha = .55f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text("LIVE", color = ZoomCyan, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
                    .background(Color(0xFF091321))
                    .border(1.dp, Color(0xFF1B3448), RoundedCornerShape(17.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text("CURRENT MAGNIFICATION", color = ZoomMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Canvas(Modifier.fillMaxWidth().height(112.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height - 8.dp.toPx()
                    val radius = minOf(size.width * .43f, size.height * .88f)
                    val stroke = 9.dp.toPx()
                    val colors = listOf(ZoomCyan, ZoomBlue, ZoomYellow, ZoomOrange)
                    val segmentSweep = 180f / colors.size
                    colors.forEachIndexed { index, color ->
                        drawArc(
                            color = color,
                            startAngle = 180f + index * segmentSweep,
                            sweepAngle = segmentSweep + 1.2f,
                            useCenter = false,
                            topLeft = Offset(cx - radius, cy - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    for (i in 0..20) {
                        val angle = (180.0 + i * 9.0) * PI / 180.0
                        val inner = radius - if (i % 5 == 0) 16.dp.toPx() else 11.dp.toPx()
                        val outer = radius - 3.dp.toPx()
                        drawLine(
                            color = if (i % 5 == 0) Color.White.copy(alpha = .9f) else ZoomMuted.copy(alpha = .65f),
                            start = Offset(cx + cos(angle).toFloat() * inner, cy + sin(angle).toFloat() * inner),
                            end = Offset(cx + cos(angle).toFloat() * outer, cy + sin(angle).toFloat() * outer),
                            strokeWidth = if (i % 5 == 0) 1.6.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    val needleAngle = (180.0 + progress * 180.0) * PI / 180.0
                    val needleEnd = Offset(
                        cx + cos(needleAngle).toFloat() * (radius - 20.dp.toPx()),
                        cy + sin(needleAngle).toFloat() * (radius - 20.dp.toPx())
                    )
                    drawLine(Color.White, Offset(cx, cy), needleEnd, strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(ZoomCyan, radius = 5.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(Color.White, radius = 2.dp.toPx(), center = Offset(cx, cy))
                }
                Text(
                    "%.1f×".format(Locale.US, safeZoom),
                    color = Color.White,
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    if (range > 0.001f) "ZOOM REAL-TIME" else "ZOOM RANGE UNAVAILABLE",
                    color = ZoomCyan,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("%.1f×".format(Locale.US, safeMin), color = ZoomMuted, fontSize = 8.sp)
                    Text("%.1f×".format(Locale.US, safeMax), color = ZoomMuted, fontSize = 8.sp)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                lensOptions.forEach { lens ->
                    val available = lens.factor in safeMin..safeMax
                    val selected = available && kotlin.math.abs(safeZoom - lens.factor) < 0.06f
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                            .background(if (selected) lens.color.copy(alpha = .14f) else Color(0xFF0B1422))
                            .border(1.dp, lens.color.copy(alpha = if (selected) .95f else .38f), RoundedCornerShape(11.dp))
                            .clickable(enabled = available) { onZoomChange(lens.factor) }
                            .padding(vertical = 9.dp, horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(if (available) lens.color else ZoomMuted.copy(alpha = .4f)))
                        Text(lens.name, color = if (available) lens.color else ZoomMuted, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Text("%.1f×".format(Locale.US, lens.factor), color = if (selected) Color.White else ZoomMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZoomStepButton("−", enabled = safeZoom > safeMin) {
                    onZoomChange((safeZoom - step).coerceAtLeast(safeMin))
                }
                if (range > 0.001f) {
                    Slider(
                        value = safeZoom,
                        onValueChange = onZoomChange,
                        valueRange = safeMin..safeMax,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                ZoomStepButton("+", enabled = safeZoom < safeMax) {
                    onZoomChange((safeZoom + step).coerceAtMost(safeMax))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("0.5×", "1.0×", "2×", "5×", "10×").forEach { label ->
                    Text(label, color = ZoomMuted, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFF091321))
                    .border(1.dp, Color(0xFF1B3448), RoundedCornerShape(11.dp))
                    .padding(vertical = 10.dp, horizontal = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZoomStatusItem("◈", "STABILISASI", ZoomCyan)
                ZoomStatusItem("◎", "FOKUS", ZoomYellow)
                ZoomStatusItem("▣", "PREVIEW", ZoomOrange)
            }
        }
    }
}

private data class ZoomLens(val name: String, val factor: Float, val color: Color)

@Composable
private fun ZoomStatusItem(symbol: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(symbol, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(label, color = ZoomMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ZoomStepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(width = 34.dp, height = 34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (enabled) ZoomCyan.copy(alpha = .12f) else Color(0xFF111B28))
            .border(1.dp, ZoomCyan.copy(alpha = if (enabled) .65f else .18f), RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (enabled) ZoomCyan else ZoomMuted, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}
