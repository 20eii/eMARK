package com.emark.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Neon {
    val Pink = Color(0xFFFF2E63)
    val Cyan = Color(0xFF00E5FF)
    val Green = Color(0xFF00E676)
    val Yellow = Color(0xFFFFC300)
    val Purple = Color(0xFF7C4DFF)
    val BgBlack = Color(0xFF050508)
    val CardBg = Color(0xFF0A0F24)
    val CardBg2 = Color(0xFF101733)
    val SurfaceDark = Color(0xFF070B19)
    val BorderMuted = Color(0xFF1F2B52)
    val TextMuted = Color(0xFF8C98BA)
}

fun Modifier.neonCard(
    glowColor: Color,
    corner: Dp = 18.dp
): Modifier = this.then(
    Modifier
        .shadow(
            elevation = 16.dp,
            shape = RoundedCornerShape(corner),
            ambientColor = glowColor,
            spotColor = glowColor
        )
        .border(
            width = 1.5.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    glowColor.copy(alpha = 0.9f),
                    glowColor.copy(alpha = 0.25f),
                    glowColor.copy(alpha = 0.85f)
                )
            ),
            shape = RoundedCornerShape(corner)
        )
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(Neon.CardBg, Neon.BgBlack)
            ),
            shape = RoundedCornerShape(corner)
        )
)

@Composable
fun NeonText(
    text: String,
    color: Color,
    size: TextUnit = 18.sp,
    weight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = color,
        fontSize = size,
        fontWeight = weight,
        modifier = modifier,
        style = TextStyle(
            shadow = Shadow(
                color = color.copy(alpha = 0.75f),
                offset = Offset(0f, 0f),
                blurRadius = 16f
            )
        )
    )
}

@Composable
fun NeonCard(
    glowColor: Color,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .neonCard(glowColor)
            .padding(contentPadding),
        content = content
    )
}
