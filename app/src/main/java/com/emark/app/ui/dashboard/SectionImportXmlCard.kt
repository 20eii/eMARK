package com.emark.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.LmcImportResult
import java.io.File
import java.util.Locale

private data class XmlCategory(val label: String, val count: Int, val color: Color)
private val panelBg = Color(0xFF0B1020)
private val panelBorder = Color(0xFF1D293D)
private val muted = Color(0xFF8792A8)
private val cyan = Color(0xFF00DDF5)
private val pink = Color(0xFFEF3D91)
private val purple = Color(0xFF8248F5)
private val blue = Color(0xFF2788F4)
private val green = Color(0xFF00D991)
private val orange = Color(0xFFFF8500)
private val yellow = Color(0xFFFFCF00)

@Composable
internal fun SectionImportXmlCard(metrics: LmcImportResult?, status: String, onImport: () -> Unit) {
    val categories = parseXmlCategories(metrics?.categorySummary.orEmpty())
    val fileName = metrics?.originalFile?.substringAfterLast('/')?.substringAfterLast('\\') ?: "Belum ada file XML dipilih"
    val fileSize = metrics?.originalFile?.let { runCatching { File(it).length() }.getOrNull()?.takeIf { n -> n > 0L } }
    val sizeLabel = fileSize?.let { String.format(Locale.US, "%.1f MB", it / 1_048_576f) }
    val fileLine = "File: " + fileName + (sizeLabel?.let { " • $it" } ?: "")

    Box(
        Modifier.fillMaxWidth()
            .shadow(13.dp, RoundedCornerShape(22.dp), ambientColor = cyan.copy(alpha = .18f), spotColor = cyan.copy(alpha = .22f))
            .clip(RoundedCornerShape(22.dp)).background(Color(0xFF070D18))
            .border(1.5.dp, cyan.copy(alpha = .9f), RoundedCornerShape(22.dp)).padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF063344))
                    .border(1.dp, cyan.copy(alpha = .75f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("02", color = cyan, fontSize = 13.sp, fontWeight = FontWeight.Black)
                }
                Text("IMPORT XML LMC", Modifier.weight(1f), color = Color(0xFFF4F6FC), fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = .15.sp, maxLines = 1)
                Box(Modifier.clip(RoundedCornerShape(50)).background((if (metrics != null) green else muted).copy(alpha = .13f))
                    .border(1.dp, (if (metrics != null) green else muted).copy(alpha = .65f), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 5.dp)) {
                    Text(if (metrics != null) "↓ Imported" else "Waiting", color = if (metrics != null) green else muted,
                        fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).clickable(onClick = onImport).padding(vertical = 1.dp)) {
                Text(fileLine, color = Color(0xFF929BAD), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                XmlSummaryPanel(metrics, Modifier.weight(1f))
                XmlCategoryPanel(categories, metrics != null && categories.any { it.count > 0 }, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                XmlSaturationPanel(Modifier.weight(1f))
                XmlToneCurvePanel(Modifier.weight(1f))
            }
            if (status.startsWith("Import gagal:", true)) Text(status, color = pink, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun XmlPanelSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.height(120.dp).clip(RoundedCornerShape(19.dp)).background(panelBg)
        .border(1.dp, panelBorder, RoundedCornerShape(19.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp), content = content)
}

@Composable
private fun XmlSummaryPanel(metrics: LmcImportResult?, modifier: Modifier = Modifier) {
    val total = (metrics?.totalParameters ?: 0).coerceAtLeast(0)
    val applied = (metrics?.recognized ?: 0).coerceIn(0, total)
    val skipped = (metrics?.skipped ?: 0).coerceIn(0, total)
    XmlPanelSurface(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.size(70.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(70.dp)) {
                    val sw = 9.dp.toPx()
                    drawArc(Color(0xFF354158), -90f, 360f, false, style = Stroke(sw))
                    if (total > 0) {
                        val appliedSweep = 360f * applied / total
                        drawArc(pink, -90f, 144f, false, style = Stroke(sw))
                        drawArc(blue, 54f, 76f, false, style = Stroke(sw))
                        drawArc(purple, 130f, 140f, false, style = Stroke(sw))
                        if (appliedSweep > 0f) drawArc(cyan, 270f, appliedSweep.coerceAtMost(90f), false, style = Stroke(sw))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (metrics != null) total.toString() else "—", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Text("TOTAL GRAFIK", color = muted, fontSize = 6.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                XmlLegend("Disimpan", if (metrics != null) total.toString() else "—", pink)
                XmlLegend("Diterapkan", if (metrics != null) applied.toString() else "—", cyan)
                XmlLegend("Belum", if (metrics != null) skipped.toString() else "—", Color(0xFF68778F))
            }
        }
        Spacer(Modifier.weight(1f))
        Text(if (metrics != null) "$applied / $total diterapkan" else "Menunggu hasil import",
            Modifier.fillMaxWidth(), color = muted, fontSize = 9.sp, textAlign = TextAlign.End)
    }
}

@Composable
private fun XmlCategoryPanel(categories: List<XmlCategory>, hasData: Boolean, modifier: Modifier = Modifier) {
    val maxCount = categories.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    // Scale the chart to the largest imported category; empty state keeps a 0–30 axis.
    val axisMax = if (hasData) (((maxCount + 9) / 10) * 10).coerceAtLeast(10) else 10
    XmlPanelSurface(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                Modifier.size(width = 12.dp, height = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(1.dp)).background(cyan))
                Box(Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(1.dp)).background(cyan))
            }
            Text("Kategori Elemen", color = Color(0xFFE8EDF7), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        }
        Row(
            Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                Modifier.width(13.dp).height(72.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                val ticks = if (hasData) listOf(axisMax, axisMax * 2 / 3, axisMax / 3, 0) else listOf(30, 20, 10, 0)
                ticks.forEach { tick ->
                    Text(if (!hasData && tick == 0) "—" else tick.toString(),
                        color = Color(0xFF66748C), fontSize = 6.sp, maxLines = 1)
                }
            }
            categories.forEach { category ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (hasData) {
                        Text(
                            category.count.toString(),
                            color = category.color,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                    }
                    val barHeight = if (hasData) {
                        (46f * category.count.coerceAtLeast(0) / axisMax.coerceAtLeast(1)).coerceAtLeast(0f)
                    } else 5f
                    Box(
                        Modifier.fillMaxWidth()
                            .height(barHeight.dp)
                            .clip(if (hasData) RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                                else RoundedCornerShape(5.dp))
                            .background(Brush.verticalGradient(listOf(category.color, category.color.copy(alpha = .5f))))
                    )
                    Text(
                        category.label,
                        color = Color(0xFFB3BED0),
                        fontSize = 6.sp,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
@Composable
private fun XmlSaturationPanel(modifier: Modifier = Modifier) {
    val swatches = listOf(Color(0xFFFF2D8B), Color(0xFFFF8500), Color(0xFFFFD000), Color(0xFF00D985),
        Color(0xFF00D8F0), Color(0xFF287BFF), Color(0xFF9A00F5), Color(0xFFFF3E83), Color(0xFF403A56))
    XmlPanelSurface(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("●", color = orange, fontSize = 16.sp)
            Text("Saturation", color = Color(0xFFE8EDF7), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            swatches.forEach { color -> Box(Modifier.weight(1f).height(22.dp).clip(RoundedCornerShape(5.dp)).background(color)) }
        }
                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(swatches)))
    }
}

@Composable
private fun XmlToneCurvePanel(modifier: Modifier = Modifier) {
    val curveMotion = rememberInfiniteTransition(label = "xml-tone-curve")
    val curvePhase by curveMotion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tone-curve-phase"
    )
    XmlPanelSurface(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("∿", color = cyan, fontSize = 17.sp, fontWeight = FontWeight.Black)
            Text("Tone Curve", color = Color(0xFFE8EDF7), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
        Canvas(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 5.dp, vertical = 1.dp)) {
            val l = 3.dp.toPx(); val r = size.width - 3.dp.toPx()
            val t = 4.dp.toPx(); val b = size.height - 4.dp.toPx()
            for (i in 1..3) {
                val y = t + (b - t) * i / 4f
                drawLine(Color(0xFF1B263A), Offset(l, y), Offset(r, y), 1.dp.toPx())
            }
            for (i in 1..3) {
                val x = l + (r - l) * i / 4f
                drawLine(Color(0xFF1B263A), Offset(x, t), Offset(x, b), 1.dp.toPx())
            }
            val p1 = Path().apply {
                moveTo(l, b)
                val control1Y = size.height * (.72f - .12f * curvePhase)
                val control2Y = size.height * (.22f + .10f * curvePhase)
                cubicTo(size.width * .20f, control1Y, size.width * .45f, control2Y, r, t)
            }
            val p2 = Path().apply { moveTo(l, b); cubicTo(size.width * .25f, size.height * .84f, size.width * .62f, size.height * .10f, r, t) }
            drawPath(p1, cyan, style = Stroke(2.1.dp.toPx(), cap = StrokeCap.Round))
            drawPath(p2, Color(0xFFB6A5E8), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(Color.White, 3.dp.toPx(), Offset(l, b))
            drawCircle(Color.White, 3.dp.toPx(), Offset(size.width * .50f, size.height * .46f))
            drawCircle(pink, 3.dp.toPx(), Offset(r, t))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Shadows", color = Color(0xFF8994A8), fontSize = 7.sp)
            Text("Midtones", color = Color(0xFF8994A8), fontSize = 7.sp)
            Text("Highlights", color = Color(0xFF8994A8), fontSize = 7.sp)
        }
    }
}

@Composable
private fun XmlLegend(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(color))
        Text(label, color = Color(0xFF9BA5B8), fontSize = 8.sp, maxLines = 1)
        Spacer(Modifier.weight(1f))
        Text(value, color = Color(0xFFE8EDF7), fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

private fun parseXmlCategories(summary: String): List<XmlCategory> {
    val counts = Regex("""([^·]+?)\s+(\d+)""").findAll(summary).associate {
        it.groupValues[1].trim() to (it.groupValues[2].toIntOrNull() ?: 0)
    }
    fun count(label: String) = counts.entries.firstOrNull { it.key.equals(label, true) }?.value ?: 0
    // Keep the chart aligned one-to-one with the nine groups produced by LmcParameterMapper.
    return listOf(
        XmlCategory("Warna", count("Warna & tonal"), pink),
        XmlCategory("Detail", count("Detail & noise"), cyan),
        XmlCategory("HDR", count("HDR & multi-frame"), purple),
        XmlCategory("RAW", count("RAW & format"), blue),
        XmlCategory("Video", count("Video & stabilisasi"), green),
        XmlCategory("Kamera", count("Kontrol kamera"), yellow),
        XmlCategory("LMC", count("Pemrosesan LMC"), orange),
        XmlCategory("App", count("Setelan aplikasi"), cyan),
        XmlCategory("Lain", count("Lainnya"), pink)
    )
}
