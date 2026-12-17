package com.emark.app.ui.dashboard

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.CameraFilterConfig
import com.emark.app.LmcImportResult
import com.emark.app.ui.theme.Neon

private data class StudioTab(val label: String, val symbol: String)

@Composable
internal fun LmcStudioDashboardScreen(
    modifier: Modifier = Modifier,
    cameraFilter: CameraFilterConfig,
    livePreview: Bitmap?,
    presetPreviews: Map<String, Bitmap>,
    onCapture: () -> Unit,
    importMetrics: LmcImportResult?,
    importStatus: String,
    cameraDiagnostic: String,
    zoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChange: (Float) -> Unit,
    onCameraFilterChange: (CameraFilterConfig) -> Unit,
    onImportXml: () -> Unit
) {
    val tabs = remember {
        listOf(
            StudioTab("Overview", "⌂"),
            StudioTab("Filter", "◈"),
            StudioTab("XML", "⇧"),
            StudioTab("Camera", "◎"),
            StudioTab("Zoom", "⌕")
        )
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Brush.sweepGradient(listOf(Neon.Pink, Neon.Purple, Neon.Cyan, Neon.Pink)))
                    .padding(2.dp)
                    .background(Neon.SurfaceDark, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("◎", color = Neon.Cyan, fontSize = 25.sp, fontWeight = FontWeight.Black)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("LMC STUDIO", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
                Text("FILTER  •  XML  •  CAMERA", color = Neon.Cyan.copy(alpha = 0.86f), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.15.sp)
            }
            Row(
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF1A1608))
                    .border(1.dp, Neon.Yellow.copy(alpha = 0.75f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("♛", color = Neon.Yellow, fontSize = 10.sp, fontWeight = FontWeight.Black)
                Text("v2.4.1 PRO", color = Neon.Yellow, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        OverviewMetric("FILTER ENGINE", if (livePreview != null) "LIVE PREVIEW READY" else "WAITING FOR CAMERA PREVIEW")
                        OverviewMetric("XML IMPORT", importMetrics?.let { "${it.recognized} / ${it.totalParameters} PARAMETERS RECOGNIZED" } ?: "NO XML IMPORT YET")
                        OverviewMetric("CAMERA", cameraDiagnostic)
                        OverviewMetric("ZOOM", "${"%.2f".format(zoom)}×  •  RANGE ${"%.2f".format(minZoom)}–${"%.2f".format(maxZoom)}×")
                    }
                    1 -> SectionStudioFilterCard(
                        config = cameraFilter, livePreview = livePreview, presetPreviews = presetPreviews,
                        onChange = onCameraFilterChange, onCapture = onCapture
                    )
                    2 -> SectionImportXmlCard(metrics = importMetrics, status = importStatus, onImport = onImportXml)
                    3 -> SectionCameraDiagCard(diagnostic = cameraDiagnostic)
                    4 -> SectionZoomDialCard(zoom = zoom, minZoom = minZoom, maxZoom = maxZoom, onZoomChange = onZoomChange)
                }
                Spacer(Modifier.size(4.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0B1120))
                .border(1.dp, Color(0xFF1F2B52), RoundedCornerShape(18.dp))
                .padding(horizontal = 3.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = selectedTab == index
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                        .background(if (selected) Neon.Cyan.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { selectedTab = index }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(tab.symbol, color = if (selected) Neon.Cyan else Color.White.copy(alpha = 0.62f), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(tab.label, color = if (selected) Neon.Cyan else Color.White.copy(alpha = 0.62f), fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun OverviewMetric(label: String, value: String) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0B1120))
            .border(1.dp, Color(0xFF1F2B52), RoundedCornerShape(16.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(label, color = Neon.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
