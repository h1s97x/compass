package com.zenkit.compass.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private const val TWO_PI = PI.toFloat() * 2f

/**
 * 「8」字校准示意动画：竖向 8 字形轨迹（Gerono 双纽线）上有一个圆点循环移动，
 * 提示用户手持手机沿同样轨迹缓慢画 8 字。
 */
@Composable
fun FigureEightAnimation(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "figure8")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "figure8Progress",
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val ampX = size.width * 0.12f
        val ampY = size.height * 0.33f

        val path = Path()
        val steps = 96
        for (i in 0..steps) {
            val t = (i.toFloat() / steps) * TWO_PI
            val x = cx + ampX * sin(2f * t)
            val y = cy - ampY * sin(t)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.35f),
            style = Stroke(
                width = 3.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        val t = progress * TWO_PI
        val dot = Offset(cx + ampX * sin(2f * t), cy - ampY * sin(t))
        drawCircle(color = color.copy(alpha = 0.18f), radius = 10.dp.toPx(), center = dot)
        drawCircle(color = color, radius = 5.dp.toPx(), center = dot)
    }
}
