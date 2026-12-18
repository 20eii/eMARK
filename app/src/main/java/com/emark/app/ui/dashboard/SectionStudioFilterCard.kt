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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.CameraFilterConfig
import com.emark.app.R
import com.emark.app.studioPreviewPresetConfigs
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard
import java.util.Locale
import kotlinx.coroutines.launch

// Six fixed display slots. They remain empty until the XML importer can
// provide a real, independently selectable preset configuration.
private val studioPresetSlots = listOf(
    "XML IMPORT",
    "VIVID NIGHT",
    "CINEMATIC",
    "NEON POP",
    "WARM FILM",
    "MONO X",
    "ORIGINAL"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SectionStudioFilterCard(
    config: CameraFilterConfig,
    livePreview: Bitmap?,
    presetPreviews: Map<String, Bitmap>,
    onChange: (CameraFilterConfig) -> Unit,
    onCapture: () -> Unit,
    onImportXml: () -> Unit,
    savedPresets: Map<String, CameraFilterConfig>,
    onApplyPreset: (CameraFilterConfig) -> Unit,
    onExtractPreset: () -> String?,
    onSavePreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onDeleteImportedXml: () -> Unit,
    hasImportedXml: Boolean
) {
    val previewRequester = remember { BringIntoViewRequester() }
    val adjustmentRequester = remember { BringIntoViewRequester() }
    val adjustmentScrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val hasLivePreview = livePreview != null && !livePreview.isRecycled
    var overlayVisible by remember { mutableStateOf(false) }
    var presetMenuExpanded by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var showSavePicker by remember { mutableStateOf(false) }
    var menuMessage by remember { mutableStateOf<String?>(null) }

    NeonCard(glowColor = Neon.Pink, modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 1.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    Modifier.size(25.dp).clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF100B1B))
                        .border(1.dp, Neon.Pink.copy(alpha = .8f), RoundedCornerShape(5.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("01", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Text("STUDIO FILTER", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Text("LIVE", color = Neon.Pink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Box(Modifier.size(7.dp).clip(CircleShape).background(Neon.Pink))
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onImportXml)
                        .padding(horizontal = 7.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_studio_xml),
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Text("XML", color = Neon.Pink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Viewfinder utama di kiri, lima preset vertikal di kanan seperti referensi dashboard.
            Row(
                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(previewRequester),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(422.dp)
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
                        val grid = Color.White.copy(alpha = if (overlayVisible) 0.08f else 0.04f)
                        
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
                        Text("${when (config.preset) { "FILM" -> "CINEMATIC"; "WARM" -> "WARM FILM"; "MONO" -> "MONO X"; "VIVID" -> "VIVID NIGHT"; else -> "ORIGINAL" }}", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(Color.Black.copy(alpha = .35f)).padding(horizontal = 6.dp, vertical = 3.dp))
                    }
                    Text(
                        "LIVE PREVIEW",
                        modifier = Modifier.align(Alignment.BottomEnd)
                            .background(Color.Black.copy(alpha = .55f), RoundedCornerShape(topStart = 6.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        color = Color.White.copy(alpha = .88f),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            StudioActionButton(R.drawable.ic_studio_overlay, "Menu Preset") {
                                presetMenuExpanded = true
                            }
                            DropdownMenu(expanded = presetMenuExpanded, onDismissRequest = { presetMenuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Ekstrak preset dari XML") }, onClick = {
                                    presetMenuExpanded = false
                                    val extractedSlot = onExtractPreset()
                                    menuMessage = if (extractedSlot != null) {
                                        "Konfigurasi XML berhasil disimpan ke slot $extractedSlot."
                                    } else {
                                        "Tidak ada parameter XML yang dikenali atau semua slot preset sudah terisi. Tidak ada data yang ditimpa."
                                    }
                                })
                                DropdownMenuItem(text = { Text("Simpan preset aktif") }, onClick = {
                                    presetMenuExpanded = false
                                    showSavePicker = true
                                })
                                DropdownMenuItem(text = { Text("Hapus preset tersimpan") }, onClick = {
                                    presetMenuExpanded = false
                                    pendingDelete = "preset_picker"
                                })
                                DropdownMenuItem(text = { Text("Hapus data import XML") }, enabled = hasImportedXml, onClick = {
                                    presetMenuExpanded = false
                                    pendingDelete = "xml"
                                })
                            }
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            StudioActionButton(R.drawable.ic_studio_capture, "Capture", onCapture)
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            StudioActionButton(R.drawable.ic_studio_reset, "Reset") {
                                onChange(CameraFilterConfig())
                                overlayVisible = false
                            }
                        }
                    }


                }

                Column(
                    modifier = Modifier.width(110.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    studioPresetSlots.forEach { presetName ->
                        val savedConfig = savedPresets[presetName]
                        val builtInConfig = when (presetName) {
                            "ORIGINAL" -> CameraFilterConfig()
                            else -> studioPreviewPresetConfigs.firstOrNull { it.first == presetName }?.second
                        }
                        val selectableConfig = savedConfig ?: builtInConfig
                        val isSelected = selectableConfig != null && selectableConfig == config
                        val isAvailable = selectableConfig != null
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0A0F1F))
                                .border(
                                    1.dp,
                                    if (isSelected) Neon.Cyan else if (isAvailable) Neon.Pink.copy(alpha = .75f) else Color.White.copy(alpha = .10f),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable(enabled = isAvailable) {
                                    selectableConfig?.let(onApplyPreset)
                                }
                                .padding(1.dp)
                        ) {
                            val previewBitmap = presetPreviews[presetName]
                            Box(
                                Modifier.fillMaxWidth().height(34.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        when {
                                            isSelected -> Color(0xFF12313A)
                                            isAvailable -> Color(0xFF24142B)
                                            else -> Color(0xFF111827)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewBitmap != null && !previewBitmap.isRecycled) {
                                    Image(
                                        bitmap = previewBitmap.asImageBitmap(),
                                        contentDescription = "$presetName GPU filter preview",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                } else if (!isAvailable) {
                                    Text(
                                        "EMPTY",
                                        color = Color.White.copy(alpha = 0.35f),
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                presetName,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 2.dp),
                                color = if (isAvailable) Color.White else Color.White.copy(alpha = 0.45f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (hasImportedXml) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF080D1B))
                        .border(1.dp, Color(0xFF26304A), RoundedCornerShape(11.dp))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .background(Color(0xFF101629))
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ADJUSTMENT", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Box(Modifier.padding(start = 8.dp).width(20.dp).height(2.dp).background(Neon.Pink))
                        Spacer(Modifier.weight(1f))
                        Text("17 CONTROLS", color = Neon.Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Image(
                            painter = painterResource(R.drawable.ic_studio_adjust),
                            contentDescription = "17 kontrol penyesuaian",
                            modifier = Modifier.padding(start = 7.dp).size(17.dp),
                            colorFilter = ColorFilter.tint(Neon.Pink)
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .height(224.dp)
                            .verticalScroll(adjustmentScrollState)
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StudioPrimaryAdjustmentCard(
                            title = "FILTER SLIDER",
                            valueLabel = String.format(Locale.US, "%.2f×", config.saturation.coerceIn(0f, 1.8f)),
                            value = config.saturation,
                            range = 0f..1.8f,
                            accent = Color(0xFFE34BCE),
                        ) { onChange(config.copy(saturation = it)) }
                        StudioPrimaryAdjustmentCard(
                            title = "FILTER INTENSITY",
                            valueLabel = "${(config.intensity.coerceIn(0f, 1f) * 100).toInt()}%",
                            value = config.intensity,
                            range = 0f..1f,
                            accent = Neon.Cyan,
                        ) { onChange(config.copy(intensity = it)) }
                        StudioPrimaryAdjustmentCard(
                            title = "WARMTH",
                            valueLabel = "${(((config.warmth + 0.3f) / 0.6f).coerceIn(0f, 1f) * 100).toInt()}%",
                            value = config.warmth,
                            range = -0.3f..0.3f,
                            accent = Color(0xFFFFA34A),
                        ) { onChange(config.copy(warmth = it)) }

                        StudioAdjustmentRow("CONTRAST", config.contrast, 0.7f..1.4f) { onChange(config.copy(contrast = it)) }
                        StudioAdjustmentRow("TINT", config.tint, -0.3f..0.3f) { onChange(config.copy(tint = it)) }
                        StudioAdjustmentRow("RED GAIN", config.redGain, 0.5f..1.5f) { onChange(config.copy(redGain = it)) }
                        StudioAdjustmentRow("GREEN GAIN", config.greenGain, 0.5f..1.5f) { onChange(config.copy(greenGain = it)) }
                        StudioAdjustmentRow("BLUE GAIN", config.blueGain, 0.5f..1.5f) { onChange(config.copy(blueGain = it)) }
                        Text("COLOR TRANSFORM 3×3", color = Neon.TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        StudioAdjustmentRow("RED → R", config.colorRr, -2f..2f) { onChange(config.copy(colorRr = it)) }
                        StudioAdjustmentRow("RED → G", config.colorRg, -2f..2f) { onChange(config.copy(colorRg = it)) }
                        StudioAdjustmentRow("RED → B", config.colorRb, -2f..2f) { onChange(config.copy(colorRb = it)) }
                        StudioAdjustmentRow("GREEN → R", config.colorGr, -2f..2f) { onChange(config.copy(colorGr = it)) }
                        StudioAdjustmentRow("GREEN → G", config.colorGg, -2f..2f) { onChange(config.copy(colorGg = it)) }
                        StudioAdjustmentRow("GREEN → B", config.colorGb, -2f..2f) { onChange(config.copy(colorGb = it)) }
                        StudioAdjustmentRow("BLUE → R", config.colorBr, -2f..2f) { onChange(config.copy(colorBr = it)) }
                        StudioAdjustmentRow("BLUE → G", config.colorBg, -2f..2f) { onChange(config.copy(colorBg = it)) }
                        StudioAdjustmentRow("BLUE → B", config.colorBb, -2f..2f) { onChange(config.copy(colorBb = it)) }
                    }
                }
            }
        }
    }
    if (showSavePicker) {
        val emptySlots = studioPresetSlots.filter { it !in savedPresets }
        AlertDialog(
            onDismissRequest = { showSavePicker = false },
            title = { Text("Simpan preset aktif") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (emptySlots.isEmpty()) "Semua slot sudah terisi. Hapus salah satu preset sebelum menyimpan." else "Pilih slot kosong untuk menyimpan seluruh konfigurasi filter aktif.")
                    emptySlots.forEach { slot ->
                        TextButton(onClick = {
                            onSavePreset(slot)
                            showSavePicker = false
                            menuMessage = "Preset aktif disimpan ke slot $slot."
                        }) { Text(slot) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSavePicker = false }) { Text("Tutup") }
            }
        )
    }
    pendingDelete?.let { target ->
        if (target == "preset_picker") {
            val occupied = studioPresetSlots.filter { it in savedPresets }
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text("Pilih preset untuk dihapus") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (occupied.isEmpty()) "Belum ada preset tersimpan." else "Pilih slot yang akan dihapus.")
                        occupied.forEach { slot ->
                            TextButton(onClick = { pendingDelete = slot }) { Text(slot) }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { pendingDelete = null }) { Text("Tutup") } }
            )
        } else {
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text(if (target == "xml") "Hapus data import XML?" else "Hapus preset $target?") },
                text = { Text(if (target == "xml") "Arsip XML dan snapshot impor eMARK akan dihapus. File asli perangkat tidak disentuh." else "Preset pada slot $target akan dihapus dari penyimpanan lokal.") },
                confirmButton = {
                    TextButton(onClick = {
                        if (target == "xml") {
                            onDeleteImportedXml()
                            menuMessage = "Data import XML eMARK dihapus."
                        } else {
                            onDeletePreset(target)
                            menuMessage = "Preset $target dihapus."
                        }
                        pendingDelete = null
                    }) { Text("Hapus") }
                },
                dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Batal") } }
            )
        }
    }
    menuMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { menuMessage = null },
            title = { Text("Menu preset") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { menuMessage = null }) { Text("OK") } }
        )
    }
}

@Composable
private fun StudioActionButton(
    iconRes: Int,
    label: String,
    onClick: () -> Unit
) {
    val isCapture = label == "Capture"
    val outlineColor = when (label) {
        "Menu Preset" -> Color.White.copy(alpha = 0.78f)
        "Reset" -> Neon.Cyan
        else -> Neon.Pink
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(36.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (isCapture) Color(0xFFE51D4D) else Color.Transparent)
            .border(1.dp, if (isCapture) Neon.Pink else outlineColor, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            modifier = Modifier.size(17.dp)
        )
        Text(label, color = if (isCapture) Color.White else Neon.Cyan,
            fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun StudioControlIcon(title: String, accent: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.7.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val left = 3.dp.toPx()
        val right = size.width - left
        val top = 3.dp.toPx()
        val bottom = size.height - top
        when (title) {
            "FILTER SLIDER" -> {
                drawCircle(accent, radius = size.minDimension * .34f, style = Stroke(stroke))
                listOf(
                    androidx.compose.ui.geometry.Offset(cx - 6.dp.toPx(), cy - 6.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(cx + 6.dp.toPx(), cy - 6.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(cx - 6.dp.toPx(), cy + 6.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(cx + 6.dp.toPx(), cy + 6.dp.toPx())
                ).forEach { drawCircle(accent, radius = 1.8.dp.toPx(), center = it) }
            }
            "FILTER INTENSITY" -> {
                val path = Path().apply {
                    moveTo(cx, top)
                    cubicTo(cx - 2.dp.toPx(), 7.dp.toPx(), left, 10.dp.toPx(), left, cy)
                    cubicTo(left, bottom, right, bottom, right, cy)
                    cubicTo(right, 10.dp.toPx(), cx + 2.dp.toPx(), 7.dp.toPx(), cx, top)
                    close()
                }
                drawPath(path, accent, style = Stroke(stroke))
            }
            "WARMTH" -> {
                drawCircle(accent, radius = 5.dp.toPx(), center = androidx.compose.ui.geometry.Offset(cx, cy))
                for (i in 0 until 8) {
                    val angle = i * Math.PI / 4.0
                    val x1 = cx + kotlin.math.cos(angle).toFloat() * 7.dp.toPx()
                    val y1 = cy + kotlin.math.sin(angle).toFloat() * 7.dp.toPx()
                    val x2 = cx + kotlin.math.cos(angle).toFloat() * 9.dp.toPx()
                    val y2 = cy + kotlin.math.sin(angle).toFloat() * 9.dp.toPx()
                    drawLine(accent, androidx.compose.ui.geometry.Offset(x1, y1), androidx.compose.ui.geometry.Offset(x2, y2), stroke)
                }
            }
            "CONTRAST" -> {
                drawCircle(accent, radius = 8.dp.toPx(), style = Stroke(stroke))
                drawLine(accent, androidx.compose.ui.geometry.Offset(cx, top), androidx.compose.ui.geometry.Offset(cx, bottom), stroke)
                drawLine(accent, androidx.compose.ui.geometry.Offset(cx, cy), androidx.compose.ui.geometry.Offset(right, cy), stroke)
            }
            "TINT" -> {
                val path = Path().apply {
                    moveTo(cx, top)
                    cubicTo(left, 10.dp.toPx(), left, 13.dp.toPx(), cx, bottom)
                    cubicTo(right, 13.dp.toPx(), right, 10.dp.toPx(), cx, top)
                    close()
                }
                drawPath(path, accent, style = Stroke(stroke))
                drawCircle(accent, radius = 2.dp.toPx(), center = androidx.compose.ui.geometry.Offset(cx, cy + 3.dp.toPx()))
            }
            "RED GAIN", "GREEN GAIN", "BLUE GAIN" -> {
                val heights = listOf(5.dp.toPx(), 10.dp.toPx(), 15.dp.toPx())
                listOf(6.dp.toPx(), 11.dp.toPx(), 16.dp.toPx()).forEachIndexed { index, x ->
                    drawLine(accent, androidx.compose.ui.geometry.Offset(x, bottom),
                        androidx.compose.ui.geometry.Offset(x, bottom - heights[index]), 2.2.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            else -> {
                val parts = title.split(" → ")
                val row = when (parts.firstOrNull()) { "RED" -> 0; "GREEN" -> 1; else -> 2 }
                val col = when (parts.getOrNull(1)) { "R" -> 0; "G" -> 1; else -> 2 }
                val cell = 4.dp.toPx()
                val gap = 2.dp.toPx()
                val startX = cx - (cell * 3f + gap * 2f) / 2f
                val startY = cy - (cell * 3f + gap * 2f) / 2f
                for (r in 0..2) for (column in 0..2) {
                    val x = startX + column * (cell + gap)
                    val y = startY + r * (cell + gap)
                    drawRoundRect(
                        color = if (r == row && column == col) accent else accent.copy(alpha = .28f),
                        topLeft = androidx.compose.ui.geometry.Offset(x, y),
                        size = androidx.compose.ui.geometry.Size(cell, cell),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioPrimaryAdjustmentCard(
    title: String, valueLabel: String, value: Float,
    range: ClosedFloatingPointRange<Float>, accent: Color,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF171B26).copy(alpha = .9f))
            .border(1.dp, accent.copy(alpha = .22f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StudioControlIcon(title = title, accent = accent)
        Text(title, modifier = Modifier.width(90.dp), color = Color.White.copy(alpha = .88f),
            fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        StudioAdjustmentSlider(value, range, accent, Modifier.weight(1f), onValueChange)
        Text(valueLabel, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StudioAdjustmentSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    modifier: Modifier,
    onValueChange: (Float) -> Unit
) {
    Slider(
        value = value.coerceIn(range.start, range.endInclusive),
        onValueChange = onValueChange,
        valueRange = range,
        modifier = modifier.height(28.dp),
        colors = SliderDefaults.colors(
            thumbColor = accent,
            activeTrackColor = accent,
            inactiveTrackColor = Color.White.copy(alpha = .18f)
        )
    )
}

@Composable
private fun StudioAdjustmentRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
    val accent = when (label) {
        "CONTRAST" -> Color(0xFFB38CFF)
        "TINT" -> Color(0xFFFF72B6)
        "RED GAIN" -> Color(0xFFFF6262)
        "GREEN GAIN" -> Color(0xFF5EDB91)
        "BLUE GAIN" -> Color(0xFF62A8FF)
        "RED → R" -> Color(0xFFFF7777)
        "RED → G" -> Color(0xFFFFA45E)
        "RED → B" -> Color(0xFFFFD166)
        "GREEN → R" -> Color(0xFF9BD66A)
        "GREEN → G" -> Color(0xFF53D6A0)
        "GREEN → B" -> Color(0xFF55C7D9)
        "BLUE → R" -> Color(0xFF6CA6FF)
        "BLUE → G" -> Color(0xFF7D8CFF)
        else -> Color(0xFFB18CFF)
    }
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF171B26).copy(alpha = .9f))
            .border(1.dp, accent.copy(alpha = .22f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StudioControlIcon(title = label, accent = accent)
        Text(label, modifier = Modifier.width(68.dp), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        StudioAdjustmentSlider(value, range, accent, Modifier.weight(1f), onValueChange)
        Text(String.format(Locale.US, "%.2f", value), color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
    }
}
