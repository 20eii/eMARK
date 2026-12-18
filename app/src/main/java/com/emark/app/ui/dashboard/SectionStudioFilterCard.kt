package com.emark.app.ui.dashboard

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.CameraFilterConfig
import com.emark.app.R
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard
import java.util.Locale
import kotlinx.coroutines.launch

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
    StudioPreset("VIVID NIGHT", "VIVID", listOf(Color(0xFF101B35), Color(0xFF4B347D), Color(0xFF00A88A)), 0.82f, 0.02f, 1.18f, 1.45f),
    StudioPreset("CINEMATIC", "FILM", listOf(Color(0xFF25202B), Color(0xFF8B654D), Color(0xFFC7A982)), 0.72f, 0.04f, 1.22f, 0.82f),
    StudioPreset("NEON POP", "VIVID", listOf(Color(0xFF27134C), Color(0xFFCA277D), Color(0xFF00C8E8)), 1.0f, -0.02f, 1.32f, 1.8f),
    StudioPreset("WARM FILM", "WARM", listOf(Color(0xFF3A241C), Color(0xFFB97848), Color(0xFFFFD39A)), 0.78f, 0.18f, 1.08f, 1.2f),
    StudioPreset("MONO X", "MONO", listOf(Color(0xFF17191D), Color(0xFF777D86), Color(0xFFE5E7EB)), 0.9f, 0f, 1.25f, 0f)
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SectionStudioFilterCard(
    config: CameraFilterConfig,
    livePreview: Bitmap?,
    presetPreviews: Map<String, Bitmap>,
    onChange: (CameraFilterConfig) -> Unit,
    onCapture: () -> Unit
) {
    val selectedPreset = studioPresets.firstOrNull {
        it.key == config.preset &&
            kotlin.math.abs(it.intensity - config.intensity) < 0.015f &&
            kotlin.math.abs(it.warmth - config.warmth) < 0.015f &&
            kotlin.math.abs(it.contrast - config.contrast) < 0.015f &&
            kotlin.math.abs(it.saturation - config.saturation) < 0.015f
    }
    val previewRequester = remember { BringIntoViewRequester() }
    val adjustmentRequester = remember { BringIntoViewRequester() }
    val adjustmentScrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val hasLivePreview = livePreview != null && !livePreview.isRecycled
    var overlayVisible by remember { mutableStateOf(false) }
    var advancedAdjustmentsVisible by remember { mutableStateOf(false) }

    NeonCard(glowColor = Neon.Pink, modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Neon.Pink))
                Text("01", color = Neon.Pink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text("STUDIO FILTER", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (hasLivePreview) "LIVE" else "WAIT",
                    modifier = Modifier.clip(RoundedCornerShape(3.dp))
                        .background((if (hasLivePreview) Neon.Green else Neon.Yellow).copy(alpha = 0.16f))
                        .border(1.dp, (if (hasLivePreview) Neon.Green else Neon.Yellow).copy(alpha = 0.65f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    color = if (hasLivePreview) Neon.Green else Neon.Yellow,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Image(
                    painter = painterResource(R.drawable.ic_studio_capture),
                    contentDescription = "Kamera",
                    modifier = Modifier.size(17.dp),
                    colorFilter = ColorFilter.tint(Color(0xFFCBD5E1))
                )
            }

            // Viewfinder utama di kiri, lima preset vertikal di kanan seperti referensi dashboard.
            Row(
                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(previewRequester),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier.weight(1f).height(178.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF18253B), Color(0xFF101827), Color(0xFF090F1C))))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(11.dp))
                ) {
                    if (hasLivePreview) {
                        Image(
                            bitmap = livePreview.asImageBitmap(),
                            contentDescription = "Live preview kamera dengan filter aktif",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_studio_capture),
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                                colorFilter = ColorFilter.tint(Neon.Cyan.copy(alpha = .8f))
                            )
                            Text("MENUNGGU PREVIEW KAMERA", color = Color.White.copy(alpha = .7f), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        val grid = Color.White.copy(alpha = if (overlayVisible) 0.42f else 0.22f)
                        drawLine(grid, androidx.compose.ui.geometry.Offset(size.width / 3f, 0f), androidx.compose.ui.geometry.Offset(size.width / 3f, size.height), 0.8.dp.toPx())
                        drawLine(grid, androidx.compose.ui.geometry.Offset(size.width * 2f / 3f, 0f), androidx.compose.ui.geometry.Offset(size.width * 2f / 3f, size.height), 0.8.dp.toPx())
                        drawLine(grid, androidx.compose.ui.geometry.Offset(0f, size.height / 3f), androidx.compose.ui.geometry.Offset(size.width, size.height / 3f), 0.8.dp.toPx())
                        drawLine(grid, androidx.compose.ui.geometry.Offset(0f, size.height * 2f / 3f), androidx.compose.ui.geometry.Offset(size.width, size.height * 2f / 3f), 0.8.dp.toPx())
                        val bracket = Color.White.copy(alpha = 0.9f)
                        val corner = 8.dp.toPx()
                        val arm = 12.dp.toPx()
                        val stroke = 1.8.dp.toPx()
                        // Four viewfinder corner brackets.
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(corner, corner + arm), androidx.compose.ui.geometry.Offset(corner, corner), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(corner, corner), androidx.compose.ui.geometry.Offset(corner + arm, corner), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(size.width - corner - arm, corner), androidx.compose.ui.geometry.Offset(size.width - corner, corner), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(size.width - corner, corner), androidx.compose.ui.geometry.Offset(size.width - corner, corner + arm), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(corner, size.height - corner - arm), androidx.compose.ui.geometry.Offset(corner, size.height - corner), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(corner, size.height - corner), androidx.compose.ui.geometry.Offset(corner + arm, size.height - corner), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(size.width - corner - arm, size.height - corner), androidx.compose.ui.geometry.Offset(size.width - corner, size.height - corner), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(size.width - corner, size.height - corner - arm), androidx.compose.ui.geometry.Offset(size.width - corner, size.height - corner), stroke)
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val reticle = 7.dp.toPx()
                        val gap = 3.dp.toPx()
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(cx - reticle, cy - reticle), androidx.compose.ui.geometry.Offset(cx - gap, cy - reticle), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(cx - reticle, cy - reticle), androidx.compose.ui.geometry.Offset(cx - reticle, cy - gap), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(cx + gap, cy - reticle), androidx.compose.ui.geometry.Offset(cx + reticle, cy - reticle), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(cx + reticle, cy - reticle), androidx.compose.ui.geometry.Offset(cx + reticle, cy - gap), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(cx + reticle, cy + gap), androidx.compose.ui.geometry.Offset(cx + reticle, cy + reticle), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(cx + gap, cy + reticle), androidx.compose.ui.geometry.Offset(cx + reticle, cy + reticle), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(cx - reticle, cy + gap), androidx.compose.ui.geometry.Offset(cx - reticle, cy + reticle), stroke)
                        drawLine(bracket, androidx.compose.ui.geometry.Offset(cx - reticle, cy + reticle), androidx.compose.ui.geometry.Offset(cx - gap, cy + reticle), stroke)
                        drawLine(bracket.copy(alpha = 0.75f), androidx.compose.ui.geometry.Offset(cx - 4.dp.toPx(), cy), androidx.compose.ui.geometry.Offset(cx + 4.dp.toPx(), cy), 1.dp.toPx())
                        drawLine(bracket.copy(alpha = 0.75f), androidx.compose.ui.geometry.Offset(cx, cy - 4.dp.toPx()), androidx.compose.ui.geometry.Offset(cx, cy + 4.dp.toPx()), 1.dp.toPx())
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopStart)
                            .background(Color.Black.copy(alpha = .48f))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(if (hasLivePreview) Neon.Green else Neon.Yellow))
                        Text(
                            if (hasLivePreview) "CAMERA LIVE" else "PREVIEW WAIT",
                            modifier = Modifier.padding(start = 4.dp),
                            color = Color.White,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(selectedPreset?.title ?: config.preset, color = Neon.Cyan, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        if (overlayVisible) "OVERLAY ON" else "LIVE PREVIEW",
                        modifier = Modifier.align(Alignment.BottomEnd)
                            .background(Color.Black.copy(alpha = .55f), RoundedCornerShape(topStart = 6.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        color = Color.White.copy(alpha = .88f),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier.width(74.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    studioPresets.forEach { preset ->
                        val selected = selectedPreset?.title == preset.title
                        val thumbnail = presetPreviews[preset.title]
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0A0F1F))
                                .border(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) Neon.Cyan else Color.White.copy(alpha = .10f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    onChange(
                                        config.copy(
                                            preset = preset.key,
                                            intensity = preset.intensity,
                                            warmth = preset.warmth,
                                            contrast = preset.contrast,
                                            saturation = preset.saturation
                                        )
                                    )
                                }
                                .padding(1.dp)
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(26.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Brush.horizontalGradient(preset.colors))
                            ) {
                                if (thumbnail != null && !thumbnail.isRecycled) {
                                    Image(
                                        bitmap = thumbnail.asImageBitmap(),
                                        contentDescription = "Preview preset ${preset.title}",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                }
                            }
                            Text(
                                preset.title,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 2.dp),
                                color = if (selected) Neon.Cyan else Color.White.copy(alpha = 0.8f),
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (advancedAdjustmentsVisible) {
                // Nested scroll: adjustment panel consumes vertical gestures first;
                // remaining scroll is naturally handed to the dashboard parent.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .bringIntoViewRequester(adjustmentRequester)
                        .verticalScroll(adjustmentScrollState),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        "BASIC • 8 SLIDER",
                        color = Neon.TextMuted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = .6.sp
                    )
                    StudioAdjustmentRow("FILTER", config.intensity, 0f..1f) { onChange(config.copy(intensity = it)) }
                    StudioAdjustmentRow("WARMTH", config.warmth, -0.3f..0.3f) { onChange(config.copy(warmth = it)) }
                    StudioAdjustmentRow("CONTRAST", config.contrast, 0.7f..1.4f) { onChange(config.copy(contrast = it)) }
                    StudioAdjustmentRow("TINT", config.tint, -0.3f..0.3f) { onChange(config.copy(tint = it)) }
                    StudioAdjustmentRow("SATURATION", config.saturation, 0f..1.8f) { onChange(config.copy(saturation = it)) }
                    StudioAdjustmentRow("RED GAIN", config.redGain, 0.5f..1.5f) { onChange(config.copy(redGain = it)) }
                    StudioAdjustmentRow("GREEN GAIN", config.greenGain, 0.5f..1.5f) { onChange(config.copy(greenGain = it)) }
                    StudioAdjustmentRow("BLUE GAIN", config.blueGain, 0.5f..1.5f) { onChange(config.copy(blueGain = it)) }

                    Text(
                        "COLOR TRANSFORM 3×3 • 9 SLIDER",
                        color = Neon.TextMuted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = .6.sp
                    )
                    StudioAdjustmentRow("RED → R", config.colorRr, -2f..2f) { onChange(config.copy(colorRr = it)) }
                    StudioAdjustmentRow("RED → G", config.colorRg, -2f..2f) { onChange(config.copy(colorRg = it)) }
                    StudioAdjustmentRow("RED → B", config.colorRb, -2f..2f) { onChange(config.copy(colorRb = it)) }
                    StudioAdjustmentRow("GREEN → R", config.colorGr, -2f..2f) { onChange(config.copy(colorGr = it)) }
                    StudioAdjustmentRow("GREEN → G", config.colorGg, -2f..2f) { onChange(config.copy(colorGg = it)) }
                    StudioAdjustmentRow("GREEN → B", config.colorGb, -2f..2f) { onChange(config.copy(colorGb = it)) }
                    StudioAdjustmentRow("BLUE → R", config.colorBr, -2f..2f) { onChange(config.copy(colorBr = it)) }
                    StudioAdjustmentRow("BLUE → G", config.colorBg, -2f..2f) { onChange(config.copy(colorBg = it)) }
                    StudioAdjustmentRow("BLUE → B", config.colorBb, -2f..2f) { onChange(config.copy(colorBb = it)) }

                    Text(
                        "17 / 17 SLIDER",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        color = Neon.TextMuted,
                        fontSize = 8.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioActionButton(
                    if (advancedAdjustmentsVisible) "CLOSE" else "ADJUST",
                    R.drawable.ic_studio_adjust,
                    Modifier.weight(1f)
                ) {
                    advancedAdjustmentsVisible = !advancedAdjustmentsVisible
                    if (advancedAdjustmentsVisible) {
                        scope.launch { adjustmentRequester.bringIntoView() }
                    }
                }
                StudioActionButton("PRESET", R.drawable.ic_studio_preset, Modifier.weight(1f)) {
                    scope.launch { previewRequester.bringIntoView() }
                }
                StudioActionButton("OVERLAY", R.drawable.ic_studio_overlay, Modifier.weight(1f)) {
                    overlayVisible = !overlayVisible
                }
                StudioActionButton("CAPTURE", R.drawable.ic_studio_capture, Modifier.weight(1f), onClick = onCapture)
                StudioActionButton("RESET", R.drawable.ic_studio_reset, Modifier.weight(1f)) {
                    onChange(CameraFilterConfig())
                }
            }
        }
    }
}

@Composable
private fun StudioActionButton(
    label: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF171B26).copy(alpha = .92f))
            .border(1.dp, Color.White.copy(alpha = .09f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            modifier = Modifier.size(15.dp),
            colorFilter = ColorFilter.tint(Neon.Pink)
        )
        Text(label, color = Color.White.copy(alpha = .9f), fontSize = 6.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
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
        Image(
            painter = painterResource(R.drawable.ic_studio_adjust),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            colorFilter = ColorFilter.tint(Neon.Pink)
        )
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
