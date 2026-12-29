package com.zenkit.compass.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import com.zenkit.compass.ui.theme.CompassDesign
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
 * 大罗盘表盘：刻度盘整体随航向平滑反向旋转，顶部固定索引三角与指针指向手机朝向。
 * 表盘带径向渐变底座、外圈光晕与发丝描边，浅色 / 深色各取色板层次。
 *
 * [headingDegrees] 传入连续的展开角度（可超过 0–360），这样从 359° 到 1° 时表盘
 * 只会继续转过 2°，不会反向转一整圈。
 */
@Composable
fun CompassDial(
    headingDegrees: Float,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val animatedHeading by animateFloatAsState(
        targetValue = headingDegrees,
        animationSpec = tween(durationMillis = DIAL_FOLLOW_MILLIS, easing = LinearEasing),
        label = "dialHeading",
    )
    val palette = CompassDesign.palette
    val colors = MaterialTheme.colorScheme
    val onSurface = colors.onSurface
    val muted = palette.mutedText
    val faint = onSurface.copy(alpha = 0.26f)
    val north = colors.error
    val accent = colors.primary
    val ring = palette.dialRing

    val density = LocalDensity.current
    val cardinalPaint = remember(onSurface, density) {
        textPaint(onSurface, with(density) { 27.sp.toPx() }, bold = true)
    }
    val cardinalNorthPaint = remember(north, density) {
        textPaint(north, with(density) { 27.sp.toPx() }, bold = true)
    }
    val ordinalPaint = remember(muted, density) {
        textPaint(muted, with(density) { 13.sp.toPx() }, bold = true)
    }
    val degreePaint = remember(muted, density) {
        textPaint(muted, with(density) { 11.sp.toPx() }, bold = false)
    }

    val dialModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = dialModifier.fillMaxSize()) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val faceRadius = radius - 1.dp.toPx()

        // 外圈柔和光晕
        drawCircle(color = palette.dialHalo, radius = radius, center = center)

        // 表盘底座：中心亮、边缘略深的径向渐变 + 发丝描边
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.dialFaceCenter, palette.dialFaceEdge),
                center = center,
                radius = faceRadius,
            ),
            radius = faceRadius,
            center = center,
        )
        drawCircle(
            color = ring,
            radius = faceRadius,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )

        // 随航向反向旋转的刻度盘
        rotate(degrees = -animatedHeading, pivot = center) {
            val tickOuter = radius - 22.dp.toPx()
            for (degree in 0 until 360 step 2) {
                val angleRad = Math.toRadians(degree.toDouble())
                val dirX = sin(angleRad).toFloat()
                val dirY = -cos(angleRad).toFloat()
                val tickLength = when {
                    degree % 30 == 0 -> 16.dp.toPx()
                    degree % 10 == 0 -> 11.dp.toPx()
                    else -> 5.dp.toPx()
                }
                val tickColor = when {
                    degree == 0 -> north
                    degree % 90 == 0 -> onSurface
                    degree % 10 == 0 -> onSurface.copy(alpha = 0.55f)
                    else -> faint
                }
                val tickWidth = when {
                    degree % 30 == 0 -> 2.2.dp.toPx()
                    degree % 10 == 0 -> 1.6.dp.toPx()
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

            // 内侧装饰细环
            drawCircle(
                color = ring.copy(alpha = 0.8f),
                radius = radius * 0.47f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            val canvas = drawContext.canvas.nativeCanvas

            // 每 30° 的度数数字（90° 整数倍由四向标签代替）
            val numberRadius = radius * 0.80f
            for (degree in 0 until 360 step 30) {
                if (degree % 90 == 0) continue
                val angleRad = Math.toRadians(degree.toDouble())
                val x = center.x + sin(angleRad).toFloat() * numberRadius
                val y = center.y - cos(angleRad).toFloat() * numberRadius
                canvas.drawText(degree.toString(), x, y + degreePaint.textSize * 0.36f, degreePaint)
            }

            // 四向（北 / 东 / 南 / 西）大标签
            val cardinalLabels = listOf(0 to "北", 90 to "东", 180 to "南", 270 to "西")
            val cardinalRadius = radius * 0.63f
            for ((degree, label) in cardinalLabels) {
                val angleRad = Math.toRadians(degree.toDouble())
                val x = center.x + sin(angleRad).toFloat() * cardinalRadius
                val y = center.y - cos(angleRad).toFloat() * cardinalRadius
                val paint = if (degree == 0) cardinalNorthPaint else cardinalPaint
                canvas.drawText(label, x, y + paint.textSize * 0.36f, paint)
            }

            // 四隅（东北 / 东南 / 西南 / 西北）小标签
            val ordinalLabels = listOf(45 to "东北", 135 to "东南", 225 to "西南", 315 to "西北")
            val ordinalRadius = radius * 0.63f
            for ((degree, label) in ordinalLabels) {
                val angleRad = Math.toRadians(degree.toDouble())
                val x = center.x + sin(angleRad).toFloat() * ordinalRadius
                val y = center.y - cos(angleRad).toFloat() * ordinalRadius
                canvas.drawText(label, x, y + ordinalPaint.textSize * 0.36f, ordinalPaint)
            }
        }

        // 顶部固定索引三角与柔光底
        val markerTop = center.y - radius + 6.dp.toPx()
        drawCircle(
            color = accent.copy(alpha = 0.12f),
            radius = 13.dp.toPx(),
            center = Offset(center.x, markerTop + 3.dp.toPx()),
        )
        val markerPath = Path().apply {
            moveTo(center.x, markerTop + 9.dp.toPx())
            lineTo(center.x - 6.dp.toPx(), markerTop)
            lineTo(center.x + 6.dp.toPx(), markerTop)
            close()
        }
        drawPath(markerPath, color = accent)

        // 固定在中央的指针：上半红色指向手机朝向，下半中性色
        val needleHalfWidth = 8.dp.toPx()
        val needleTop = center.y - radius * 0.36f
        val needleBottom = center.y + radius * 0.30f
        val needleNorth = Path().apply {
            moveTo(center.x, needleTop)
            lineTo(center.x + needleHalfWidth, center.y)
            lineTo(center.x - needleHalfWidth, center.y)
            close()
        }
        val needleSouth = Path().apply {
            moveTo(center.x, needleBottom)
            lineTo(center.x + needleHalfWidth, center.y)
            lineTo(center.x - needleHalfWidth, center.y)
            close()
        }
        drawPath(needleSouth, color = onSurface.copy(alpha = 0.16f))
        drawPath(needleNorth, color = north)

        // 中心轴帽
        drawCircle(color = palette.dialFaceCenter, radius = 7.dp.toPx(), center = center)
        drawCircle(
            color = ring,
            radius = 7.dp.toPx(),
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        drawCircle(color = accent, radius = 3.dp.toPx(), center = center)
    }
}
