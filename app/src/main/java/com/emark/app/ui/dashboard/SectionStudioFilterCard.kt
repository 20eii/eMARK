package com.emark.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.CameraFilterConfig
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

@Composable
internal fun SectionStudioFilterCard(config: CameraFilterConfig, onOpen: () -> Unit) {
    NeonCard(glowColor = Neon.Purple, modifier = Modifier.fillMaxWidth(), contentPadding = 15.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("01 / STUDIO FILTER", color = Neon.Purple, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
            Row {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Studio Filter Live", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Preset aktif: ${config.preset}", color = Neon.TextMuted, fontSize = 10.sp)
                }
                TextButton(onClick = onOpen) { Text("BUKA", color = Neon.Purple, fontWeight = FontWeight.ExtraBold) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("INT" to config.intensity, "TEMP" to config.warmth, "CON" to config.contrast, "SAT" to config.saturation).forEach { (label, value) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = 0.055f)).padding(horizontal = 8.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(label, color = Neon.TextMuted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        Text("%.2f".format(java.util.Locale.US, value), color = Neon.Purple, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
            }
        }
    }
}
