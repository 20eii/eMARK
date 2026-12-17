package com.emark.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emark.app.ui.theme.Neon
import com.emark.app.ui.theme.NeonCard

private data class RuntimeCameraItem(
    val id: String,
    val facing: String,
    val focalLengths: String,
    val active: Boolean
)

@Composable
internal fun SectionCameraDiagCard(
    diagnostic: String,
    modifier: Modifier = Modifier
) {
    val activeId = remember(diagnostic) {
        Regex("""Aktif:\s*ID\s*([^\s(]+)""", RegexOption.IGNORE_CASE)
            .find(diagnostic)?.groupValues?.getOrNull(1)
    }
    val cameras = remember(diagnostic, activeId) {
        val detected = diagnostic.substringAfter("Terdeteksi:", "")
            .split(',')
            .mapNotNull { entry ->
                val match = Regex(
                    """^\s*ID\s+(\S+)\s+([^•]+?)(?:\s*•\s*(.*))?\s*$""",
                    RegexOption.IGNORE_CASE
                ).matchEntire(entry) ?: return@mapNotNull null
                RuntimeCameraItem(
                    id = match.groupValues[1],
                    facing = match.groupValues[2].trim(),
                    focalLengths = match.groupValues[3].trim(),
                    active = match.groupValues[1].equals(activeId, ignoreCase = true)
                )
            }
        detected.distinctBy { it.id }
    }

    NeonCard(
        glowColor = Neon.Cyan,
        modifier = modifier.fillMaxWidth(),
        contentPadding = 10.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "03",
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Neon.Cyan.copy(alpha = 0.16f))
                        .border(1.dp, Neon.Cyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    color = Neon.Cyan,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "DIAGNOSTIK KAMERA2",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        "Camera ID dari runtime CameraX / Camera2",
                        color = Neon.TextMuted,
                        fontSize = 9.sp
                    )
                }
                Text(
                    text = activeId?.let { "AKTIF $it" } ?: "MENUNGGU",
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Neon.Green.copy(alpha = 0.12f))
                        .border(1.dp, Neon.Green.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    color = Neon.Green,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Neon.CardBg2.copy(alpha = 0.60f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (cameras.isEmpty()) {
                    Text(
                        diagnostic.ifBlank { "Belum ada informasi diagnostik kamera." },
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Daftar ID kamera akan muncul setelah kamera berhasil di-bind.",
                        color = Neon.TextMuted,
                        fontSize = 9.sp
                    )
                } else {
                    cameras.forEach { camera ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (camera.active) Neon.Green.copy(alpha = 0.10f)
                                    else Color.White.copy(alpha = 0.035f)
                                )
                                .border(
                                    1.dp,
                                    if (camera.active) Neon.Green.copy(alpha = 0.45f)
                                    else Neon.BorderMuted,
                                    RoundedCornerShape(7.dp)
                                )
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(
                                Modifier.size(7.dp).clip(CircleShape)
                                    .background(if (camera.active) Neon.Green else Neon.TextMuted)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "CAMERA ID ${camera.id}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    buildString {
                                        append(camera.facing)
                                        if (camera.focalLengths.isNotBlank()) {
                                            append(" • ")
                                            append(camera.focalLengths)
                                        }
                                    },
                                    color = Neon.TextMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (camera.active) {
                                Text(
                                    "ACTIVE",
                                    color = Neon.Green,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
            Text(
                "Hanya kamera yang dilaporkan runtime perangkat yang ditampilkan; tidak ada ID contoh.",
                color = Neon.TextMuted,
                fontSize = 8.sp
            )
        }
    }
}
