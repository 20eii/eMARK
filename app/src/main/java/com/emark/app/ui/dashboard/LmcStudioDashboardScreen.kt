package com.emark.app.ui.dashboard

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
    onImportXml: () -> Unit,
    savedPresets: Map<String, CameraFilterConfig>,
    onApplyPreset: (CameraFilterConfig) -> Unit,
    onExtractPreset: () -> String?,
    onSavePreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onDeleteImportedXml: () -> Unit,
    hasImportedXml: Boolean
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Header follows the reference preview: compact lens mark, title and PRO badge.
        Row(
            modifier = Modifier.fillMaxWidth()
                .background(Color(0xF2050508))
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Neon.Pink, Neon.Purple, Neon.Cyan)))
                    .padding(2.dp).background(Color(0xFF090D1A), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("◎", color = Neon.Cyan, fontSize = 22.sp, fontWeight = FontWeight.Black)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("LMC STUDIO", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
                Text("FILTER XML CAMERA", color = Color(0xFFB9C8E8).copy(alpha = .85f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp)
            }
            Row(
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF1A1608))
                    .border(1.dp, Color(0xBFFFC300), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("eMARK", color = Color(0xFFFFC300), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF151020), Color(0xFF08080D), Color(0xFF020204)),
                        radius = 1100f
                    )
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            SectionStudioFilterCard(
                config = cameraFilter,
                livePreview = livePreview,
                presetPreviews = presetPreviews,
                onChange = onCameraFilterChange,
                onCapture = onCapture,
                onImportXml = onImportXml,
                savedPresets = savedPresets,
                onApplyPreset = onApplyPreset,
                onExtractPreset = onExtractPreset,
                onSavePreset = onSavePreset,
                onDeletePreset = onDeletePreset,
                onDeleteImportedXml = onDeleteImportedXml,
                hasImportedXml = hasImportedXml
            )
            SectionImportXmlCard(metrics = importMetrics, status = importStatus, onImport = onImportXml)
            SectionCameraDiagCard(diagnostic = cameraDiagnostic)
            SectionZoomDialCard(
                zoom = zoom,
                minZoom = minZoom,
                maxZoom = maxZoom,
                onZoomChange = onZoomChange
            )
            Spacer(Modifier.size(8.dp))
        }
    }
}
