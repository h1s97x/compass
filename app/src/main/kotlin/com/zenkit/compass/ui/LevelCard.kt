package com.zenkit.compass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkit.compass.R
import com.zenkit.compass.domain.TiltMath
import com.zenkit.compass.domain.TiltReading
import com.zenkit.compass.ui.theme.CompassDesign
import com.zenkit.compass.ui.theme.CompassPillShape

/** 气泡随倾角偏移的最大角度：超过 ±45° 时气泡贴边停靠。 */
private const val MAX_BUBBLE_TILT_DEGREES = 45f
private val LevelOkColor = Color(0xFF2FB36D)

/**
 * 水平仪卡片：圆形气泡管 + 前后 / 左右倾角读数 + 水平状态胶囊。
 * 前后 +1° 内且左右 ±1° 内判定为「已水平」，气泡与状态胶囊变为绿色。
 */
@Composable
fun LevelCard(
    tilt: TiltReading?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val level = tilt?.isLevel == true
    val bubbleColor = if (level) LevelOkColor else colors.primary
    val pitchText = tilt?.let { TiltMath.formatSigned(it.pitchDegrees) } ?: "—"
    val rollText = tilt?.let { TiltMath.formatSigned(it.rollDegrees) } ?: "—"
    val statusText = when {
        tilt == null -> stringResource(R.string.level_status_waiting)
        level -> stringResource(R.string.level_status_level)
        else -> stringResource(R.string.level_status_tilted)
    }
    val description = stringResource(R.string.level_desc, pitchText, rollText, statusText)

    CompassCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.level_card_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.level_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedContentColor(),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CompassPillShape)
                        .background(bubbleColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = bubbleColor,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { contentDescription = description },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LevelBubble(
                    tilt = tilt,
                    bubbleColor = bubbleColor,
                    modifier = Modifier.size(72.dp),
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    LevelAxisRow(
                        label = stringResource(R.string.level_pitch_label),
                        value = pitchText,
                    )
                    Spacer(Modifier.height(8.dp))
                    LevelAxisRow(
                        label = stringResource(R.string.level_roll_label),
                        value = rollText,
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelBubble(
    tilt: TiltReading?,
    bubbleColor: Color,
    modifier: Modifier = Modifier,
) {
    val palette = CompassDesign.palette
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        val hairline = 1.dp.toPx()
        drawCircle(color = palette.dialFaceCenter, radius = radius, center = center)
        drawCircle(
            color = palette.dialRing,
            radius = radius - hairline * 0.5f,
            center = center,
            style = Stroke(width = hairline),
        )
        // 中心目标环与十字参考线
        drawCircle(
            color = palette.track,
            radius = radius * 0.42f,
            center = center,
            style = Stroke(width = hairline),
        )
        drawLine(
            color = palette.dialRing,
            start = Offset(center.x - radius * 0.9f, center.y),
            end = Offset(center.x + radius * 0.9f, center.y),
            strokeWidth = hairline,
        )
        drawLine(
            color = palette.dialRing,
            start = Offset(center.x, center.y - radius * 0.9f),
            end = Offset(center.x, center.y + radius * 0.9f),
            strokeWidth = hairline,
        )

        val bubbleRadius = 7.dp.toPx()
        val maxOffset = (radius - bubbleRadius - 3.dp.toPx()).coerceAtLeast(0f)
        val pitch = tilt?.pitchDegrees ?: 0f
        val roll = tilt?.rollDegrees ?: 0f
        // 顶部抬起（pitch 为正）时气泡向屏幕下方（+Y）移动；右侧偏低（roll 为正）时气泡向屏幕左侧（-X）移动。
        val dx = (-roll / MAX_BUBBLE_TILT_DEGREES).coerceIn(-1f, 1f) * maxOffset
        val dy = (-pitch / MAX_BUBBLE_TILT_DEGREES).coerceIn(-1f, 1f) * maxOffset
        val bubbleCenter = Offset(center.x + dx, center.y + dy)
        drawCircle(
            color = bubbleColor.copy(alpha = 0.18f),
            radius = bubbleRadius * 1.7f,
            center = bubbleCenter,
        )
        drawCircle(color = bubbleColor, radius = bubbleRadius, center = bubbleCenter)
    }
}

@Composable
private fun LevelAxisRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = mutedContentColor(),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.merge(TabularNumbers),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}
