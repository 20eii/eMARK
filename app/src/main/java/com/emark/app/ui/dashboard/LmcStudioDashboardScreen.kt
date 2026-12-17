package com.emark.app.ui.dashboard

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

@Composable
internal fun LmcStudioDashboardScreen(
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
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(11.dp)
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
                    .background(
                        Brush.sweepGradient(
                            listOf(Neon.Pink, Neon.Purple, Neon.Cyan, Neon.Pink)
                        )
                    )
                    .padding(2.dp)
                    .background(Neon.SurfaceDark, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("◎", color = Neon.Cyan, fontSize = 25.sp, fontWeight = FontWeight.Black)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "LMC STUDIO",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.1.sp
                )
                Text(
                    "FILTER  •  XML  •  CAMERA",
                    color = Neon.Cyan.copy(alpha = 0.86f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.15.sp
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF1A1608))
                    .border(1.dp, Neon.Yellow.copy(alpha = 0.75f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("♛", color = Neon.Yellow, fontSize = 10.sp, fontWeight = FontWeight.Black)
                Text(
                    "v2.4.1 PRO",
                    color = Neon.Yellow,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.2.sp
                )
            }
        }

        SectionStudioFilterCard(
            config = cameraFilter,
            livePreview = livePreview,
            presetPreviews = presetPreviews,
            onChange = onCameraFilterChange,
            onCapture = onCapture
        )
        SectionImportXmlCard(metrics = importMetrics, status = importStatus, onImport = onImportXml)
        SectionCameraDiagCard(diagnostic = cameraDiagnostic)
        SectionZoomDialCard(zoom = zoom, minZoom = minZoom, maxZoom = maxZoom, onZoomChange = onZoomChange)

        Spacer(Modifier.size(2.dp))
    }
}
