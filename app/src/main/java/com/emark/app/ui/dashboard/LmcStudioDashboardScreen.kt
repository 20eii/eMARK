package com.emark.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.CameraFilterConfig
import com.emark.app.LmcImportResult
import com.emark.app.ui.theme.Neon

@Composable
internal fun LmcStudioDashboardScreen(
    cameraFilter: CameraFilterConfig,
    importMetrics: LmcImportResult?,
    importStatus: String,
    cameraDiagnostic: String,
    zoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onOpenStudioFilter: () -> Unit,
    onImportXml: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("LMC STUDIO", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                Text("FILTER  •  XML  •  CAMERA", color = Neon.Cyan.copy(alpha = 0.78f), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.15.sp)
            }
            Text(
                "EXPERIMENTAL",
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Neon.Purple.copy(alpha = 0.16f))
                    .border(1.dp, Neon.Purple.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                color = Neon.Purple, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp
            )
        }
        SectionStudioFilterCard(config = cameraFilter, onOpen = onOpenStudioFilter)
        SectionImportXmlCard(metrics = importMetrics, status = importStatus, onImport = onImportXml)
        SectionCameraDiagCard(diagnostic = cameraDiagnostic)
        SectionZoomDialCard(zoom = zoom, minZoom = minZoom, maxZoom = maxZoom)
    }
}
