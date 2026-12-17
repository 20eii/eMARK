package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.LmcImportResult
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard
import java.util.Locale
import kotlin.math.max

private data class XmlCategory(val label: String, val count: Int, val color: Color)
private data class CurveRange(val label: String, val min: Float, val max: Float, val samples: Int)

@Composable
internal fun SectionImportXmlCard(metrics: LmcImportResult?, status: String, onImport: () -> Unit) {
    val categories = parseXmlCategories(metrics?.categorySummary.orEmpty())
    val curveRanges = parseCurveRanges(metrics?.encodingDiagnostics.orEmpty())
    val saturation = metrics?.config?.saturation?.coerceIn(0f, 1.8f)

    NeonCard(
        glowColor = Neon.Cyan,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF073341))
                        .border(1.dp, Neon.Cyan.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("02", color = Neon.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Black)
                }
                Text(
                    "IMPORT XML LMC",
                    modifier = Modifier.weight(1f),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.25.sp
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background((if (metrics != null) Neon.Green else Neon.Yellow).copy(alpha = 0.12f))
                        .border(1.dp, (if (metrics != null) Neon.Green else Neon.Yellow).copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        if (metrics != null) "↓ IMPORTED" else "WAITING",
                        color = if (metrics != null) Neon.Green else Neon.Yellow,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Text(
                metrics?.originalFile?.substringAfterLast('/')?.let { "File: $it" }
                    ?: "File: Belum ada XML dipilih",
                color = Neon.TextMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                XmlSummaryPanel(metrics, Modifier.weight(1f))
                XmlCategoryPanel(categories, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                XmlSaturationPanel(saturation, Modifier.weight(1f))
                XmlToneCurvePanel(curveRanges, Modifier.weight(1f))
            }

            if (status.startsWith("Import gagal:", ignoreCase = true)) {
                Text(status, color = Neon.Pink, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            } else if (metrics != null) {
                Text(
                    "ARSIP ASLI AMAN  •  ${metrics.archiveFile.substringAfterLast('/')}",
                    color = Neon.Green.copy(alpha = 0.9f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (status.isNotBlank()) {
                Text(status, color = Neon.TextMuted, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            Button(
                onClick = onImport,
                modifier = Modifier.fillMaxWidth().height(38.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Neon.Cyan.copy(alpha = 0.13f),
                    contentColor = Neon.Cyan
                )
            ) {
                Text("PILIH FILE XML", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
            }
        }
    }
}

@Composable
private fun XmlSummaryPanel(metrics: LmcImportResult?, modifier: Modifier = Modifier) {
    XmlMiniPanel(modifier) {
        Text("RINGKASAN XML", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(78.dp)) {
                    val stroke = 9.dp.toPx()
                    val total = (metrics?.totalParameters ?: 0).coerceAtLeast(0)
                    val applied = (metrics?.recognized ?: 0).coerceIn(0, total)
                    val skipped = (metrics?.skipped ?: 0).coerceIn(0, total - applied)
                    drawArc(Color(0xFF344158), -90f, 360f, false, style = Stroke(stroke))
                    if (total > 0 && skipped > 0) {
                        drawArc(Color(0xFFEC4899), -90f, 360f * skipped / total, false, style = Stroke(stroke, cap = StrokeCap.Butt))
                    }
                    if (total > 0 && applied > 0) {
                        drawArc(Color(0xFF08D9F5), -90f + 360f * skipped / total, 360f * applied / total, false, style = Stroke(stroke, cap = StrokeCap.Butt))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(metrics?.totalParameters?.toString() ?: "—", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    Text("TOTAL", color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                XmlLegend("Tersimpan", metrics?.totalParameters?.toString() ?: "—", Color(0xFFEC4899))
                XmlLegend("Diterapkan", metrics?.recognized?.toString() ?: "—", Color(0xFF08D9F5))
                XmlLegend("Belum", metrics?.skipped?.toString() ?: "—", Color(0xFF718096))
            }
        }
        Text(
            if (metrics != null && metrics.totalParameters > 0) "${(metrics.recognized * 100 / metrics.totalParameters)}% parameter dikenali" else "Menunggu hasil parsing",
            color = Neon.TextMuted,
            fontSize = 8.sp
        )
    }
}

@Composable
private fun XmlCategoryPanel(categories: List<XmlCategory>, modifier: Modifier = Modifier) {
    XmlMiniPanel(modifier) {
        Text("Kategori Elemen", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        if (categories.isEmpty()) {
            Text("Data kategori tampil setelah XML diimpor.", color = Neon.TextMuted, fontSize = 8.sp)
        } else {
            val maxCount = categories.maxOf { it.count }.coerceAtLeast(1)
            Row(
                modifier = Modifier.fillMaxWidth().height(102.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                categories.forEach { category ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(category.count.toString(), color = category.color, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((10f + 55f * category.count / maxCount).dp)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(Brush.verticalGradient(listOf(category.color, category.color.copy(alpha = 0.38f))))
                        )
                        Text(category.label, color = Neon.TextMuted, fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun XmlSaturationPanel(value: Float?, modifier: Modifier = Modifier) {
    XmlMiniPanel(modifier) {
        Text("●  Saturation", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        if (value == null) {
            Text("Belum ada konfigurasi XML.", color = Neon.TextMuted, fontSize = 8.sp)
        } else {
            Text(
                String.format(Locale.US, "%.2f×", value),
                color = Neon.Cyan,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )
            Text("NILAI EFEKTIF eMARK", color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier.fillMaxWidth().height(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF334155), Color(0xFF06B6D4), Color(0xFF22C55E), Color(0xFFFACC15), Color(0xFFEC4899))
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = (value / 1.8f * 100).coerceIn(0f, 100f).let { (it / 100f * 180f).dp })
                        .size(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .border(2.dp, Color(0xFF0B1120), RoundedCornerShape(50))
                )
            }
            Text("Skala 0.00× — 1.80×", color = Neon.TextMuted, fontSize = 7.sp)
        }
    }
}

@Composable
private fun XmlToneCurvePanel(ranges: List<CurveRange>, modifier: Modifier = Modifier) {
    XmlMiniPanel(modifier) {
        Text("∿  Tone Curve", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        if (ranges.isEmpty()) {
            Text("Titik kurva belum tersedia atau belum tervalidasi.", color = Neon.TextMuted, fontSize = 8.sp)
            Text("Data mentah XML tetap tersimpan di arsip.", color = Neon.Cyan.copy(alpha = 0.8f), fontSize = 7.sp)
        } else {
            val globalMin = ranges.minOf { it.min }
            val globalMax = ranges.maxOf { it.max }
            val span = (globalMax - globalMin).takeIf { it > 0f } ?: 1f
            ranges.forEach { range ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(range.label, color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        Text(String.format(Locale.US, "%.2f..%.2f", range.min, range.max), color = Color.White, fontSize = 7.sp)
                    }
                    Canvas(Modifier.fillMaxWidth().height(7.dp)) {
                        val y = size.height / 2f
                        drawLine(Color(0xFF26334B), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 3.dp.toPx(), cap = StrokeCap.Round)
                        val left = ((range.min - globalMin) / span) * size.width
                        val right = ((range.max - globalMin) / span) * size.width
                        drawLine(Neon.Cyan, androidx.compose.ui.geometry.Offset(left, y), androidx.compose.ui.geometry.Offset(max(left + 3.dp.toPx(), right), y), 3.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }
            Text("Rentang nilai XML • bukan kurva hasil render", color = Neon.TextMuted, fontSize = 7.sp)
        }
    }
}

@Composable
private fun XmlMiniPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0xFF0C1426))
            .border(1.dp, Color(0xFF202B43), RoundedCornerShape(15.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun XmlLegend(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(color))
        Text(label, color = Neon.TextMuted, fontSize = 8.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

private fun parseXmlCategories(summary: String): List<XmlCategory> {
    val colors = listOf(Color(0xFFEC4899), Color(0xFF06D6F0), Color(0xFF8B5CF6), Color(0xFFF59E0B), Color(0xFFF97316), Color(0xFF22C55E), Color(0xFF3B82F6), Color(0xFF64748B), Color(0xFFA78BFA))
    val labels = listOf("Warna & tonal", "Detail & noise", "HDR & multi-frame", "RAW & format", "Video & stabilisasi", "Kontrol kamera", "Pemrosesan LMC", "Setelan aplikasi", "Lainnya")
    return labels.mapIndexedNotNull { index, label ->
        val match = Regex(Regex.escape(label) + """\s+(\d+)""", RegexOption.IGNORE_CASE).find(summary)
        match?.groupValues?.get(1)?.toIntOrNull()?.let { XmlCategory(label.substringBefore(' '), it, colors[index]) }
    }
}

private fun parseCurveRanges(diagnostics: String): List<CurveRange> {
    val section = diagnostics.substringAfter("Tone curve:", "").substringBefore("·").trim()
    if (section.isBlank()) return emptyList()
    val regex = Regex("""(darks|whites|pdarks|pwhites)\s+(-?\d+(?:\.\d+)?)\.\.(-?\d+(?:\.\d+)?)\s*\((\d+)\)""", RegexOption.IGNORE_CASE)
    return regex.findAll(section).mapNotNull { match ->
        val min = match.groupValues[2].toFloatOrNull() ?: return@mapNotNull null
        val max = match.groupValues[3].toFloatOrNull() ?: return@mapNotNull null
        CurveRange(match.groupValues[1].uppercase(Locale.ROOT), min, max, match.groupValues[4].toIntOrNull() ?: 0)
    }.toList()
}
