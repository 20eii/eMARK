package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.CameraFilterConfig
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

@Composable
internal fun SectionStudioFilterCard(config: CameraFilterConfig, onOpen: () -> Unit) {
    NeonCard(glowColor = Neon.Pink, modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Neon.Pink))
                Text("01", color = Neon.Pink, fontSize = 12.sp, fontWeight = FontWeight.Black)
                Text("STUDIO FILTER", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.35.sp)
                Text(
                    "CONFIG AKTIF",
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Neon.Pink.copy(alpha = 0.14f))
                        .border(1.dp, Neon.Pink.copy(alpha = 0.58f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    color = Neon.Pink,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(178.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Neon.SurfaceDark)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(11.dp))
                ) {
                    Canvas(Modifier.fillMaxWidth().height(178.dp)) {
                        val grid = Color.White.copy(alpha = 0.18f)
                        drawLine(grid, androidx.compose.ui.geometry.Offset(size.width / 3f, 0f), androidx.compose.ui.geometry.Offset(size.width / 3f, size.height), 1.dp.toPx())
                        drawLine(grid, androidx.compose.ui.geometry.Offset(size.width * 2f / 3f, 0f), androidx.compose.ui.geometry.Offset(size.width * 2f / 3f, size.height), 1.dp.toPx())
                        drawLine(grid, androidx.compose.ui.geometry.Offset(0f, size.height / 3f), androidx.compose.ui.geometry.Offset(size.width, size.height / 3f), 1.dp.toPx())
                        drawLine(grid, androidx.compose.ui.geometry.Offset(0f, size.height * 2f / 3f), androidx.compose.ui.geometry.Offset(size.width, size.height * 2f / 3f), 1.dp.toPx())
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val arm = 13.dp.toPx()
                        val gap = 5.dp.toPx()
                        val sw = 1.6.dp.toPx()
                        val white = Color.White.copy(alpha = 0.88f)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx - gap - arm, cy - gap - arm), androidx.compose.ui.geometry.Offset(cx - gap, cy - gap - arm), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx - gap - arm, cy - gap - arm), androidx.compose.ui.geometry.Offset(cx - gap - arm, cy - gap), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx + gap, cy - gap - arm), androidx.compose.ui.geometry.Offset(cx + gap + arm, cy - gap - arm), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx + gap + arm, cy - gap - arm), androidx.compose.ui.geometry.Offset(cx + gap + arm, cy - gap), sw)
                        drawCircle(Neon.Pink.copy(alpha = 0.75f), radius = 3.dp.toPx(), center = androidx.compose.ui.geometry.Offset(cx, cy), style = Stroke(1.dp.toPx()))
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopStart).padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("FILTER VIEW", color = Neon.Pink, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                        Text("Pratinjau visual konfigurasi", color = Color.White.copy(alpha = 0.72f), fontSize = 8.sp)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("PRESET AKTIF", color = Neon.Pink, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        Text(config.preset, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }

                Column(
                    modifier = Modifier
                        .size(width = 74.dp, height = 178.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Neon.CardBg2.copy(alpha = 0.72f))
                        .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(9.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FilterValue("INT", config.intensity)
                    FilterValue("TEMP", config.warmth)
                    FilterValue("CON", config.contrast)
                    FilterValue("SAT", config.saturation)
                }
            }

            Text("PENYESUAIAN FILTER", color = Neon.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterValueTile("INTENSITY", config.intensity, Modifier.weight(1f))
                FilterValueTile("WARMTH", config.warmth, Modifier.weight(1f))
                FilterValueTile("CONTRAST", config.contrast, Modifier.weight(1f))
                FilterValueTile("SATURATION", config.saturation, Modifier.weight(1f))
            }

            Button(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Neon.Pink.copy(alpha = 0.16f), contentColor = Neon.Pink)
            ) {
                Text("BUKA STUDIO FILTER", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
            }
        }
    }
}

@Composable
private fun FilterValue(label: String, value: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
        Text("%.2f".format(java.util.Locale.US, value), color = Neon.Pink, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
private fun FilterValueTile(label: String, value: Float, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Neon.CardBg2.copy(alpha = 0.62f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(8.dp))
            .padding(horizontal = 5.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, color = Neon.TextMuted, fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text("%.2f".format(java.util.Locale.US, value), color = Neon.Pink, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
