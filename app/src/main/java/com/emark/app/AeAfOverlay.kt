package com.emark.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.drawLine
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text

/**
 * Visual-only AE/AF overlay for one camera preview.
 *
 * Pointer collection, gesture arbitration, coordinate conversion and CameraX
 * requests intentionally remain outside this composable. Bounds are reported
 * in root coordinates so the existing hit-testing contract stays unchanged.
 */
@Composable
internal fun AeAfOverlay(
    showUi: Boolean,
    tapPosition: Offset,
    focusSuccess: Boolean?,
    exposurePoint: Offset?,
    exposureIndex: Int,
    exposureLower: Int?,
    exposureUpper: Int?,
    onExposureBoundsChanged: (Rect?) -> Unit,
    onExposurePointBoundsChanged: (Rect?) -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedScale by animateFloatAsState(
        targetValue = if (showUi) 1f else 1.45f,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 260f),
        label = "tap_focus_scale"
    )

    BoxWithConstraints(modifier = modifier) {
        if (showUi) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val boxSizePx = with(density) { 80.dp.toPx() }
            val sliderGapPx = with(density) { 8.dp.toPx() }
            val sliderWidthPx = with(density) { 28.dp.toPx() }
            val maxLeft = (constraints.maxWidth.toFloat() - boxSizePx).coerceAtLeast(0f)
            val maxTop = (constraints.maxHeight.toFloat() - boxSizePx).coerceAtLeast(0f)
            val focusLeft = (tapPosition.x - boxSizePx / 2f).coerceIn(0f, maxLeft)
            val focusTop = (tapPosition.y - boxSizePx / 2f).coerceIn(0f, maxTop)

            // Keep EV outside the focus brackets: left when possible, otherwise right.
            val canPlaceSliderLeft = focusLeft >= sliderWidthPx + sliderGapPx
            val sliderLeft = if (canPlaceSliderLeft) {
                focusLeft - sliderWidthPx - sliderGapPx
            } else {
                (focusLeft + boxSizePx + sliderGapPx)
                    .coerceAtMost((constraints.maxWidth.toFloat() - sliderWidthPx).coerceAtLeast(0f))
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(focusLeft.toInt(), focusTop.toInt()) }
                    .size(80.dp)
            ) {
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                        }
                ) {
                    val arm = 17.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val color = when (focusSuccess) {
                        true -> Color.Yellow
                        false -> Color.Red
                        null -> Color.White
                    }
                    drawLine(color, Offset(0f, 0f), Offset(arm, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(color, Offset(0f, 0f), Offset(0f, arm), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(color, Offset(size.width, 0f), Offset(size.width - arm, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(color, Offset(size.width, 0f), Offset(size.width, arm), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(color, Offset(0f, size.height), Offset(arm, size.height), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(color, Offset(0f, size.height), Offset(0f, size.height - arm), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(color, Offset(size.width, size.height), Offset(size.width - arm, size.height), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawLine(color, Offset(size.width, size.height), Offset(size.width, size.height - arm), strokeWidth = stroke, cap = StrokeCap.Round)
                }
            }

            exposurePoint?.let { point ->
                val markerSize = 20.dp
                val markerSizePx = with(density) { markerSize.toPx() }
                val markerLeft = (point.x - markerSizePx / 2f)
                    .coerceIn(0f, (constraints.maxWidth.toFloat() - markerSizePx).coerceAtLeast(0f))
                val markerTop = (point.y - markerSizePx / 2f)
                    .coerceIn(0f, (constraints.maxHeight.toFloat() - markerSizePx).coerceAtLeast(0f))
                Box(
                    modifier = Modifier
                        .offset { IntOffset(markerLeft.toInt(), markerTop.toInt()) }
                        .size(markerSize)
                        .onGloballyPositioned { onExposurePointBoundsChanged(it.boundsInRoot()) }
                        .background(Color.Black.copy(alpha = 0.78f), CircleShape)
                        .border(1.dp, AccentYellow, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("AE", color = AccentYellow, fontSize = 7.sp, fontWeight = FontWeight.Black)
                }
            }

            if (exposureLower != null && exposureUpper != null && exposureUpper > exposureLower) {
                val progress = (
                    (exposureIndex - exposureLower).toFloat() /
                        (exposureUpper - exposureLower).toFloat()
                    ).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(sliderLeft.toInt(), focusTop.toInt()) }
                        .size(width = 28.dp, height = 80.dp)
                        .onGloballyPositioned { onExposureBoundsChanged(it.boundsInRoot()) }
                        .background(Color.Black.copy(alpha = 0.48f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxHeight().padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .background(Color.White.copy(alpha = 0.35f), CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset {
                                        val trackHeight = with(density) { 44.dp.toPx() }
                                        IntOffset(0, ((1f - progress) * trackHeight).toInt())
                                    }
                                    .size(14.dp)
                                    .background(Color.White, CircleShape)
                            )
                        }
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
    }
}
