package com.zenkit.compass.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zenkit.compass.domain.TiltReading
import com.zenkit.compass.ui.theme.CompassGlass

/** 气泡随倾角偏移的最大角度：超过 ±45° 时气泡贴边停靠。 */
private const val MAX_BUBBLE_TILT_DEGREES = 45f

/**
 * 深色玻璃质感水平仪大圆盘（对齐系统指南针）：
 * 同心圆环底座 + 中央细十字线，橙色发光圆环作为偏移气泡——
 * 左右倾角（水平）驱动气泡横向偏移、前后倾角（垂直）驱动纵向偏移。
 */
@Composable
fun LevelDial(
    tilt: TiltReading?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val targetRoll = tilt?.rollDegrees ?: 0f
    val targetPitch = tilt?.pitchDegrees ?: 0f
    val roll by animateFloatAsState(
        targetValue = targetRoll,
        animationSpec = tween(durationMillis = 220, easing = LinearEasing),
        label = "levelRoll",
    )
    val pitch by animateFloatAsState(
        targetValue = targetPitch,
        animationSpec = tween(durationMillis = 220, easing = LinearEasing),
        label = "levelPitch",
    )
    val bubbleAlpha by animateFloatAsState(
        targetValue = if (tilt != null) 1f else 0.22f,
        animationSpec = tween(durationMillis = 260),
        label = "levelBubbleAlpha",
    )

    val dialModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = dialModifier.fillMaxSize()) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val faceRadius = radius - 2.dp.toPx()

        // 外圈柔和光晕与深色玻璃底座
        drawCircle(color = CompassGlass.Halo, radius = radius, center = center)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CompassGlass.FaceHighlight, CompassGlass.FaceCenter, CompassGlass.FaceEdge),
                center = Offset(center.x - faceRadius * 0.28f, center.y - faceRadius * 0.34f),
                radius = faceRadius * 1.45f,
            ),
            radius = faceRadius,
            center = center,
        )
        drawCircle(
            color = CompassGlass.Ring,
            radius = faceRadius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        drawCircle(
            color = CompassGlass.RingSoft,
            radius = faceRadius - 3.5.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )

        // 同心圆环
        val ringFractions = listOf(0.84f, 0.66f, 0.48f, 0.30f, 0.14f)
        ringFractions.forEachIndexed { index, fraction ->
            drawCircle(
                color = CompassGlass.Label.copy(alpha = if (index % 2 == 0) 0.26f else 0.16f),
                radius = faceRadius * fraction,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // 中央细十字线
        val crossHalf = faceRadius * 0.92f
        val crossColor = CompassGlass.Label.copy(alpha = 0.12f)
        val hairline = 1.dp.toPx()
        drawLine(
            color = crossColor,
            start = Offset(center.x - crossHalf, center.y),
            end = Offset(center.x + crossHalf, center.y),
            strokeWidth = hairline,
        )
        drawLine(
            color = crossColor,
            start = Offset(center.x, center.y - crossHalf),
            end = Offset(center.x, center.y + crossHalf),
            strokeWidth = hairline,
        )

        // 橙色发光气泡环：右侧偏低（roll 为正）向左移动，顶部抬起（pitch 为正）向下移动
        val bubbleRadius = faceRadius * 0.20f
        val maxOffset = (faceRadius * 0.84f - bubbleRadius).coerceAtLeast(0f)
        val dx = (-roll / MAX_BUBBLE_TILT_DEGREES).coerceIn(-1f, 1f) * maxOffset
        val dy = (-pitch / MAX_BUBBLE_TILT_DEGREES).coerceIn(-1f, 1f) * maxOffset
        val bubbleCenter = Offset(center.x + dx, center.y + dy)

        drawCircle(
            color = CompassGlass.Orange.copy(alpha = 0.30f * bubbleAlpha),
            radius = bubbleRadius * 1.38f,
            center = bubbleCenter,
        )
        drawCircle(
            color = CompassGlass.Orange.copy(alpha = 0.16f * bubbleAlpha),
            radius = bubbleRadius * 1.18f,
            center = bubbleCenter,
        )
        drawCircle(
            color = CompassGlass.Orange.copy(alpha = bubbleAlpha),
            radius = bubbleRadius,
            center = bubbleCenter,
            style = Stroke(width = 4.5.dp.toPx()),
        )
        drawCircle(
            color = CompassGlass.Orange.copy(alpha = 0.45f * bubbleAlpha),
            radius = bubbleRadius - 4.5.dp.toPx(),
            center = bubbleCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}
