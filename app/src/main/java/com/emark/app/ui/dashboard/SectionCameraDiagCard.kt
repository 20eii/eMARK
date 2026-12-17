package com.emark.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

@Composable
internal fun SectionCameraDiagCard(diagnostic: String) {
    NeonCard(glowColor = Neon.Cyan, modifier = Modifier.fillMaxWidth(), contentPadding = 15.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("03 / CAMERA2 RUNTIME", color = Neon.Cyan, fontSize = 10.sp, letterSpacing = 1.1.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Neon.Cyan))
                Spacer(Modifier.size(8.dp))
                Text("STATUS DIAGNOSTIK", color = Neon.Cyan, fontSize = 9.sp)
            }
            Text(diagnostic, color = Color.White, fontSize = 11.sp)
            Text("Hanya menampilkan informasi runtime yang benar-benar tersedia.", color = Neon.TextMuted, fontSize = 9.sp)
        }
    }
}
