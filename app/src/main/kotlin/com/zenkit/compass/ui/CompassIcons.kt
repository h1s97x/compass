package com.zenkit.compass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.zenkit.compass.ui.theme.CompassGlass

/** 自绘线性图标集合：不引入 material-icons-extended，保持与 ZenKit 其它应用一致的轻量描边。 */

/** 右向箭头（设置行尾标）。 */
@Composable
fun ChevronRightIcon(
    modifier: Modifier = Modifier,
    tint: Color = mutedContentColor(),
) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.36f, size.height * 0.20f)
            lineTo(size.width * 0.68f, size.height * 0.50f)
            lineTo(size.width * 0.36f, size.height * 0.80f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

/** 设置齿轮线框图标：外圈 + 八齿 + 中心孔，用于右上角圆形按钮。 */
@Composable
fun SettingsGearIcon(
    modifier: Modifier = Modifier,
    tint: Color = CompassGlass.GearIcon,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val stroke = 1.7.dp.toPx()
        drawCircle(
            color = tint,
            radius = r * 0.42f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        drawCircle(
            color = tint,
            radius = r * 0.14f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        for (index in 0 until 8) {
            val angle = Math.toRadians(index * 45.0)
            val dirX = kotlin.math.cos(angle).toFloat()
            val dirY = kotlin.math.sin(angle).toFloat()
            drawLine(
                color = tint,
                start = Offset(cx + dirX * r * 0.50f, cy + dirY * r * 0.50f),
                end = Offset(cx + dirX * r * 0.78f, cy + dirY * r * 0.78f),
                strokeWidth = stroke * 1.15f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** 底部 Tab「指南针」图标：圆环 + 菱形指针。 */
@Composable
fun CompassTabIcon(
    modifier: Modifier = Modifier,
    tint: Color,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val stroke = 1.6.dp.toPx()
        drawCircle(
            color = tint,
            radius = r * 0.78f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        val needle = Path().apply {
            moveTo(cx, cy - r * 0.52f)
            lineTo(cx + r * 0.26f, cy)
            lineTo(cx, cy + r * 0.52f)
            lineTo(cx - r * 0.26f, cy)
            close()
        }
        drawPath(path = needle, color = tint)
    }
}

/** 底部 Tab「水平仪」图标：圆环 + 水平线 + 居中气泡。 */
@Composable
fun LevelTabIcon(
    modifier: Modifier = Modifier,
    tint: Color,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val stroke = 1.6.dp.toPx()
        drawCircle(
            color = tint,
            radius = r * 0.78f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        drawLine(
            color = tint,
            start = Offset(cx - r * 0.48f, cy),
            end = Offset(cx + r * 0.48f, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawCircle(color = tint, radius = r * 0.17f, center = Offset(cx, cy))
    }
}

/** 磁干扰 / 注意提示图标：圆角警示三角 + 感叹号。 */
@Composable
fun WarningTriangleIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.error,
) {
    Canvas(modifier = modifier) {
        val stroke = 1.7.dp.toPx()
        val triangle = Path().apply {
            moveTo(size.width * 0.50f, size.height * 0.14f)
            lineTo(size.width * 0.92f, size.height * 0.84f)
            lineTo(size.width * 0.08f, size.height * 0.84f)
            close()
        }
        drawPath(
            path = triangle,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.50f, size.height * 0.38f),
            end = Offset(size.width * 0.50f, size.height * 0.58f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = tint,
            radius = stroke * 0.55f,
            center = Offset(size.width * 0.50f, size.height * 0.70f),
        )
    }
}

/** 方向锁定目标图标：外圈瞄准环 + 中心圆点。 */
@Composable
fun TargetIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Canvas(modifier = modifier) {
        val stroke = 1.7.dp.toPx()
        val radius = size.minDimension / 2f
        drawCircle(
            color = tint,
            radius = radius * 0.72f,
            style = Stroke(width = stroke),
        )
        drawCircle(
            color = tint,
            radius = radius * 0.24f,
        )
    }
}

/** 传感器不可用 / 数据异常图标：圆环 + 斜杠。 */
@Composable
fun SensorOffIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Canvas(modifier = modifier) {
        val stroke = 3.dp.toPx()
        val radius = size.minDimension / 2f
        drawCircle(color = tint.copy(alpha = 0.10f), radius = radius)
        drawCircle(
            color = tint,
            radius = radius - stroke * 0.5f,
            style = Stroke(width = stroke),
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.30f, size.height * 0.30f),
            end = Offset(size.width * 0.70f, size.height * 0.70f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
