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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.CameraFilterConfig
import com.emark.app.ExperimentalStudioFilterContent
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard
import java.util.Locale

private data class StudioPreset(
    val title: String,
    val key: String,
    val colors: List<Color>,
    val intensity: Float,
    val warmth: Float,
    val contrast: Float,
    val saturation: Float
)

private val studioPresets = listOf(
    StudioPreset("ORIGINAL", "ORIGINAL", listOf(Color(0xFF202630), Color(0xFF9299A5), Color(0xFFE8EBF0)), 1.0f, 0f, 1.0f, 1.0f),
    StudioPreset("VIVID NIGHT", "VIVID", listOf(Color(0xFF101B35), Color(0xFF4B347D), Color(0xFF00A88A)), 0.82f, 0.02f, 1.18f, 1.45f),
    StudioPreset("CINEMATIC", "FILM", listOf(Color(0xFF25202B), Color(0xFF8B654D), Color(0xFFC7A982)), 0.72f, 0.04f, 1.22f, 0.82f),
    StudioPreset("NEON POP", "VIVID", listOf(Color(0xFF27134C), Color(0xFFCA277D), Color(0xFF00C8E8)), 1.0f, -0.02f, 1.32f, 1.8f),
    StudioPreset("WARM FILM", "WARM", listOf(Color(0xFF3A241C), Color(0xFFB97848), Color(0xFFFFD39A)), 0.78f, 0.18f, 1.08f, 1.2f),
    StudioPreset("MONO X", "MONO", listOf(Color(0xFF17191D), Color(0xFF777D86), Color(0xFFE5E7EB)), 0.9f, 0f, 1.25f, 0f)
)

@Composable
internal fun SectionStudioFilterCard(config: CameraFilterConfig, onChange: (CameraFilterConfig) -> Unit) {
    val selectedPreset = studioPresets.firstOrNull {
        it.key == config.preset &&
            kotlin.math.abs(it.intensity - config.intensity) < 0.015f &&
            kotlin.math.abs(it.warmth - config.warmth) < 0.015f &&
            kotlin.math.abs(it.contrast - config.contrast) < 0.015f &&
            kotlin.math.abs(it.saturation - config.saturation) < 0.015f
    }
    NeonCard(glowColor = Neon.Pink, modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Neon.Pink))
                Text("01", color = Neon.Pink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text("STUDIO FILTER", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    "LIVE",
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Neon.Pink.copy(alpha = 0.20f))
                        .border(1.dp, Neon.Pink.copy(alpha = 0.72f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    color = Neon.Pink,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Canvas(Modifier.size(16.dp)) {
                    val stroke = 1.7.dp.toPx()
                    drawRoundRect(Color(0xFFCBD5E1), topLeft = androidx.compose.ui.geometry.Offset(size.width * .12f, size.height * .28f), size = androidx.compose.ui.geometry.Size(size.width * .76f, size.height * .62f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()), style = Stroke(stroke))
                    drawRoundRect(Color(0xFFCBD5E1), topLeft = androidx.compose.ui.geometry.Offset(size.width * .32f, size.height * .12f), size = androidx.compose.ui.geometry.Size(size.width * .30f, size.height * .18f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()), style = Stroke(stroke))
                    drawCircle(Color(0xFFCBD5E1), radius = size.minDimension * .16f, style = Stroke(stroke))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(178.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF18253B), Color(0xFF101827), Color(0xFF090F1C))))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(11.dp))
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val grid = Color.White.copy(alpha = 0.22f)
                        drawLine(grid, androidx.compose.ui.geometry.Offset(size.width / 3f, 0f), androidx.compose.ui.geometry.Offset(size.width / 3f, size.height), 0.7.dp.toPx())
                        drawLine(grid, androidx.compose.ui.geometry.Offset(size.width * 2f / 3f, 0f), androidx.compose.ui.geometry.Offset(size.width * 2f / 3f, size.height), 0.7.dp.toPx())
                        drawLine(grid, androidx.compose.ui.geometry.Offset(0f, size.height / 3f), androidx.compose.ui.geometry.Offset(size.width, size.height / 3f), 0.7.dp.toPx())
                        drawLine(grid, androidx.compose.ui.geometry.Offset(0f, size.height * 2f / 3f), androidx.compose.ui.geometry.Offset(size.width, size.height * 2f / 3f), 0.7.dp.toPx())
                        val accent = selectedPreset?.colors?.get(2) ?: Neon.Pink
                        drawCircle(accent.copy(alpha = 0.20f), radius = size.width * .36f, center = androidx.compose.ui.geometry.Offset(size.width * .73f, size.height * .38f))
                        drawCircle(selectedPreset?.colors?.get(1) ?: Neon.Purple, radius = size.width * .22f, center = androidx.compose.ui.geometry.Offset(size.width * .28f, size.height * .70f))
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val arm = 12.dp.toPx()
                        val gap = 5.dp.toPx()
                        val white = Color.White.copy(alpha = 0.92f)
                        val sw = 1.5.dp.toPx()
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx - gap - arm, cy - gap - arm), androidx.compose.ui.geometry.Offset(cx - gap, cy - gap - arm), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx - gap - arm, cy - gap - arm), androidx.compose.ui.geometry.Offset(cx - gap - arm, cy - gap), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx + gap, cy - gap - arm), androidx.compose.ui.geometry.Offset(cx + gap + arm, cy - gap - arm), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx + gap + arm, cy - gap - arm), androidx.compose.ui.geometry.Offset(cx + gap + arm, cy - gap), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx - gap - arm, cy + gap + arm), androidx.compose.ui.geometry.Offset(cx - gap, cy + gap + arm), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx - gap - arm, cy + gap), androidx.compose.ui.geometry.Offset(cx - gap - arm, cy + gap + arm), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx + gap, cy + gap + arm), androidx.compose.ui.geometry.Offset(cx + gap + arm, cy + gap + arm), sw)
                        drawLine(white, androidx.compose.ui.geometry.Offset(cx + gap + arm, cy + gap), androidx.compose.ui.geometry.Offset(cx + gap + arm, cy + gap + arm), sw)
                        drawLine(white.copy(alpha = .7f), androidx.compose.ui.geometry.Offset(cx - 4.dp.toPx(), cy), androidx.compose.ui.geometry.Offset(cx + 4.dp.toPx(), cy), 1.dp.toPx())
                        drawLine(white.copy(alpha = .7f), androidx.compose.ui.geometry.Offset(cx, cy - 4.dp.toPx()), androidx.compose.ui.geometry.Offset(cx, cy + 4.dp.toPx()), 1.dp.toPx())
                    }
                    Column(
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("STUDIO VIEWFINDER", color = Neon.Cyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text("DEMO VISUAL • BUKAN FEED KAMERA", color = Color.White.copy(alpha = .78f), fontSize = 6.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart)
                            .background(Color.Black.copy(alpha = .68f))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("LMC FILTER:", color = Color.White.copy(alpha = .8f), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            Text(selectedPreset?.title ?: config.preset, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                        Text("PREVIEW", color = Color.White.copy(alpha = .8f), fontSize = 7.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Column(
                    modifier = Modifier.width(74.dp).height(178.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF121B2A).copy(alpha = .9f))
                        .border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(9.dp))
                        .padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    studioPresets.forEach { preset ->
                        val selected = selectedPreset?.title == preset.title
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (selected) Neon.Cyan.copy(alpha = .10f) else Color.Transparent)
                                .border(if (selected) 1.dp else 0.5.dp, if (selected) Neon.Cyan else Color.White.copy(alpha = .10f), RoundedCornerShape(5.dp))
                                .clickable {
                                    onChange(config.copy(preset = preset.key, intensity = preset.intensity, warmth = preset.warmth, contrast = preset.contrast, saturation = preset.saturation))
                                },
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(Modifier.fillMaxWidth().height(20.dp).background(Brush.horizontalGradient(preset.colors)))
                            Text(preset.title, modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp), color = if (selected) Neon.Cyan else Color.White.copy(alpha = .82f), fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            StudioAdjustmentRow("FILTER", config.intensity, 0f..1f) { onChange(config.copy(intensity = it)) }
            StudioAdjustmentRow("WARMTH", config.warmth, -0.3f..0.3f) { onChange(config.copy(warmth = it)) }
            StudioAdjustmentRow("CONTRAST", config.contrast, 0.7f..1.4f) { onChange(config.copy(contrast = it)) }

            // Tiga kontrol utama tetap terlihat pertama; kontrol lainnya berlanjut
            // di bawahnya dan dapat dijangkau dengan scroll dashboard.
            StudioAdjustmentRow("TINT", config.tint, -0.3f..0.3f) { onChange(config.copy(tint = it)) }
            StudioAdjustmentRow("SATURATION", config.saturation, 0f..1.8f) { onChange(config.copy(saturation = it)) }
            StudioAdjustmentRow("RED GAIN", config.redGain, 0.5f..1.5f) { onChange(config.copy(redGain = it)) }
            StudioAdjustmentRow("GREEN GAIN", config.greenGain, 0.5f..1.5f) { onChange(config.copy(greenGain = it)) }
            StudioAdjustmentRow("BLUE GAIN", config.blueGain, 0.5f..1.5f) { onChange(config.copy(blueGain = it)) }
            Text("COLOR TRANSFORM 3×3", color = Neon.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .6.sp)
            StudioAdjustmentRow("RED → R", config.colorRr, -2f..2f) { onChange(config.copy(colorRr = it)) }
            StudioAdjustmentRow("RED → G", config.colorRg, -2f..2f) { onChange(config.copy(colorRg = it)) }
            StudioAdjustmentRow("RED → B", config.colorRb, -2f..2f) { onChange(config.copy(colorRb = it)) }
            StudioAdjustmentRow("GREEN → R", config.colorGr, -2f..2f) { onChange(config.copy(colorGr = it)) }
            StudioAdjustmentRow("GREEN → G", config.colorGg, -2f..2f) { onChange(config.copy(colorGg = it)) }
            StudioAdjustmentRow("GREEN → B", config.colorGb, -2f..2f) { onChange(config.copy(colorGb = it)) }
            StudioAdjustmentRow("BLUE → R", config.colorBr, -2f..2f) { onChange(config.copy(colorBr = it)) }
            StudioAdjustmentRow("BLUE → G", config.colorBg, -2f..2f) { onChange(config.copy(colorBg = it)) }
            StudioAdjustmentRow("BLUE → B", config.colorBb, -2f..2f) { onChange(config.copy(colorBb = it)) }
            androidx.compose.material3.TextButton(onClick = { onChange(CameraFilterConfig()) }, modifier = Modifier.fillMaxWidth()) {
                Text("RESET KE ASLI", color = Neon.Pink, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StudioAdjustmentRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF171B26).copy(alpha = .9f))
            .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(25.dp).clip(CircleShape).background(Neon.Pink.copy(alpha = .15f)).border(1.dp, Neon.Pink.copy(alpha = .38f), CircleShape), contentAlignment = Alignment.Center) {
            Text("◉", color = Neon.Pink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, modifier = Modifier.width(62.dp), color = Color.White.copy(alpha = .88f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f).height(28.dp),
            colors = SliderDefaults.colors(thumbColor = Neon.Pink, activeTrackColor = Neon.Pink, inactiveTrackColor = Color.White.copy(alpha = .18f))
        )
        Text(String.format(Locale.US, "%.2f", value), color = Neon.Pink, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}
