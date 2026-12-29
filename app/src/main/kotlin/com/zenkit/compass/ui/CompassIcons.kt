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

/** 小号罗盘指针徽标：用于加载 / 空状态主视觉中心，也可随父容器旋转。 */
@Composable
fun CompassGlyphIcon(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    neutral: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f),
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val half = r * 0.26f

        // 外圈细环
        drawCircle(
            color = accent.copy(alpha = 0.55f),
            radius = r * 0.92f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.dp.toPx()),
        )

        // 指针：北半强调色、南半中性色
        val north = Path().apply {
            moveTo(cx, cy - r * 0.72f)
            lineTo(cx + half, cy)
            lineTo(cx - half, cy)
            close()
        }
        val south = Path().apply {
            moveTo(cx, cy + r * 0.72f)
            lineTo(cx + half, cy)
            lineTo(cx - half, cy)
            close()
        }
        drawPath(path = south, color = neutral)
        drawPath(path = north, color = accent)
        drawCircle(color = accent, radius = r * 0.16f, center = Offset(cx, cy))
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

/** 警告三角形图标：用于磁干扰等环境异常提示。 */
@Composable
fun WarningIcon(
    modifier: Modifier = Modifier,
    tint: Color,
) {
    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.92f, h * 0.84f)
            lineTo(w * 0.08f, h * 0.84f)
            close()
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.40f),
            end = Offset(w * 0.50f, h * 0.60f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = tint,
            radius = stroke * 0.62f,
            center = Offset(w * 0.50f, h * 0.72f),
        )
    }
}
