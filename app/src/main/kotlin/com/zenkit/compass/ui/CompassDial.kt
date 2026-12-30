package com.zenkit.compass.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.ui.theme.CompassGlass
import kotlin.math.cos
import kotlin.math.sin

private const val DIAL_FOLLOW_MILLIS = 110

/** 用原生 Canvas 绘制文本的画笔（居中、抗锯齿）。 */
private fun textPaint(color: Color, sizePx: Float, bold: Boolean): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color.toArgb()
    textSize = sizePx
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
}

/**
 * 深色玻璃质感大罗盘表盘（对齐系统指南针）：
 * 外圈高光描边与光晕、径向渐变玻璃底座；随航向反向旋转的 1°/5°/10° 刻度环、
 * 0–330 外圈白色刻度数字、盘内靠近中心的「北(橙) 东 南 西」与正中细十字线；
 * 顶部固定橙色小三角指针指向当前朝向。
 *
 * [headingDegrees] 传入连续展开角度（可超过 0–360），跨过 0° 时表盘只继续转最小角度。
 * 传入 [lockedTargetDegrees] 时在表盘外圈绘制目标方位偏离带与蓝色 / 绿色菱形指针。
 * [aimMode] 为 true 时以橙色准星环突显中心，便于竖持瞄准。
 */
@Composable
fun CompassDial(
    headingDegrees: Float,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    lockedTargetDegrees: Float? = null,
    lockAligned: Boolean = false,
    aimMode: Boolean = false,
) {
    val animatedHeading by animateFloatAsState(
        targetValue = headingDegrees,
        animationSpec = tween(durationMillis = DIAL_FOLLOW_MILLIS, easing = LinearEasing),
        label = "dialHeading",
    )
    val density = LocalDensity.current
    val degreePaint = remember(density) {
        textPaint(CompassGlass.Label, with(density) { 11.sp.toPx() }, bold = true)
    }
    val cardinalPaint = remember(density) {
        textPaint(CompassGlass.Label, with(density) { 25.sp.toPx() }, bold = true)
    }
    val northPaint = remember(density) {
        textPaint(CompassGlass.Orange, with(density) { 25.sp.toPx() }, bold = true)
    }

    val dialModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = dialModifier.fillMaxSize()) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val faceRadius = radius - 2.dp.toPx()

        // 外圈柔和光晕
        drawCircle(color = CompassGlass.Halo, radius = radius, center = center)

        // 玻璃底座：左上高光向边缘渐暗的径向渐变
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CompassGlass.FaceHighlight, CompassGlass.FaceCenter, CompassGlass.FaceEdge),
                center = Offset(center.x - faceRadius * 0.28f, center.y - faceRadius * 0.34f),
                radius = faceRadius * 1.45f,
            ),
            radius = faceRadius,
            center = center,
        )

        // 外圈高光描边与内侧细环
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

        // 随航向反向旋转的刻度盘
        rotate(degrees = -animatedHeading, pivot = center) {
            val tickOuter = faceRadius * 0.90f
            for (degree in 0 until 360) {
                val angleRad = Math.toRadians(degree.toDouble())
                val dirX = sin(angleRad).toFloat()
                val dirY = -cos(angleRad).toFloat()
                val tickLength = when {
                    degree % 10 == 0 -> faceRadius * 0.055f
                    degree % 5 == 0 -> faceRadius * 0.038f
                    else -> faceRadius * 0.026f
                }
                val tickColor = when {
                    degree % 10 == 0 -> CompassGlass.TickMajor
                    degree % 5 == 0 -> CompassGlass.TickMajor.copy(alpha = 0.78f)
                    else -> CompassGlass.TickMinor
                }
                val tickWidth = when {
                    degree % 10 == 0 -> 1.6.dp.toPx()
                    degree % 5 == 0 -> 1.3.dp.toPx()
                    else -> 1.dp.toPx()
                }
                drawLine(
                    color = tickColor,
                    start = Offset(center.x + dirX * tickOuter, center.y + dirY * tickOuter),
                    end = Offset(
                        center.x + dirX * (tickOuter - tickLength),
                        center.y + dirY * (tickOuter - tickLength),
                    ),
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Round,
                )
            }

            val canvas = drawContext.canvas.nativeCanvas

            // 外圈 0 / 30 / 60 … 330 白色刻度数字
            val numberRadius = faceRadius * 0.79f
            for (degree in 0 until 360 step 30) {
                val angleRad = Math.toRadians(degree.toDouble())
                val x = center.x + sin(angleRad).toFloat() * numberRadius
                val y = center.y - cos(angleRad).toFloat() * numberRadius
                canvas.drawText(degree.toString(), x, y + degreePaint.textSize * 0.36f, degreePaint)
            }

            // 盘内靠近中心按十字排布的四向汉字：北为橙色，其余白色
            val cardinalLabels = listOf(0 to "北", 90 to "东", 180 to "南", 270 to "西")
            val cardinalRadius = faceRadius * 0.42f
            for ((degree, label) in cardinalLabels) {
                val angleRad = Math.toRadians(degree.toDouble())
                val x = center.x + sin(angleRad).toFloat() * cardinalRadius
                val y = center.y - cos(angleRad).toFloat() * cardinalRadius
                val paint = if (degree == 0) northPaint else cardinalPaint
                canvas.drawText(label, x, y + paint.textSize * 0.36f, paint)
            }
        }

        // 方向锁定：目标方位偏离带与菱形指针（随表盘动画同步转动）
        if (lockedTargetDegrees != null) {
            val targetDelta = AzimuthMath.shortestDelta(animatedHeading, lockedTargetDegrees)
            val accent = if (lockAligned) CompassGlass.LockAligned else CompassGlass.LockTarget
            val bandRadius = faceRadius * 0.955f
            val bandHalf = 8f
            drawArc(
                color = accent.copy(alpha = 0.92f),
                startAngle = targetDelta - 90f - bandHalf,
                sweepAngle = bandHalf * 2f,
                useCenter = false,
                topLeft = Offset(center.x - bandRadius, center.y - bandRadius),
                size = Size(bandRadius * 2f, bandRadius * 2f),
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
            )
            val angleRad = Math.toRadians(targetDelta.toDouble())
            val markerRadius = faceRadius * 0.885f
            val markerCenter = Offset(
                center.x + sin(angleRad).toFloat() * markerRadius,
                center.y - cos(angleRad).toFloat() * markerRadius,
            )
            drawCircle(
                color = accent.copy(alpha = 0.24f),
                radius = 10.dp.toPx(),
                center = markerCenter,
            )
            val half = 4.5.dp.toPx()
            val markerPath = Path().apply {
                moveTo(markerCenter.x, markerCenter.y - half)
                lineTo(markerCenter.x + half, markerCenter.y)
                lineTo(markerCenter.x, markerCenter.y + half)
                lineTo(markerCenter.x - half, markerCenter.y)
                close()
            }
            drawPath(markerPath, color = accent)
        }

        // 正中固定的细十字线；竖持瞄准模式下替换为橙色准星环与四向刻度
        if (aimMode) {
            val reticleColor = CompassGlass.Orange
            val reticleRadius = faceRadius * 0.17f
            drawCircle(
                color = reticleColor.copy(alpha = 0.9f),
                radius = reticleRadius,
                center = center,
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawCircle(
                color = reticleColor,
                radius = 2.4.dp.toPx(),
                center = center,
            )
            val gap = reticleRadius + 4.dp.toPx()
            val tip = faceRadius * 0.27f
            val stroke = 1.6.dp.toPx()
            drawLine(
                color = reticleColor,
                start = Offset(center.x - tip, center.y),
                end = Offset(center.x - gap, center.y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = reticleColor,
                start = Offset(center.x + gap, center.y),
                end = Offset(center.x + tip, center.y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = reticleColor,
                start = Offset(center.x, center.y - tip),
                end = Offset(center.x, center.y - gap),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = reticleColor,
                start = Offset(center.x, center.y + gap),
                end = Offset(center.x, center.y + tip),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        } else {
            val cross = faceRadius * 0.09f
            val crossWidth = 1.dp.toPx()
            val crossColor = CompassGlass.Label.copy(alpha = 0.38f)
            drawLine(
                color = crossColor,
                start = Offset(center.x - cross, center.y),
                end = Offset(center.x + cross, center.y),
                strokeWidth = crossWidth,
            )
            drawLine(
                color = crossColor,
                start = Offset(center.x, center.y - cross),
                end = Offset(center.x, center.y + cross),
                strokeWidth = crossWidth,
            )
        }

        // 顶部固定橙色小三角指针，指向刻度环
        val markerHalfWidth = 5.dp.toPx()
        val markerBaseY = center.y - faceRadius * 0.985f
        val markerApexY = center.y - faceRadius * 0.915f
        val markerPath = Path().apply {
            moveTo(center.x, markerApexY)
            lineTo(center.x - markerHalfWidth, markerBaseY)
            lineTo(center.x + markerHalfWidth, markerBaseY)
            close()
        }
        drawPath(markerPath, color = CompassGlass.Orange)
    }
}
