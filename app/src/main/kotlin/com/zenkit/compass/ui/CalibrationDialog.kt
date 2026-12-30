package com.zenkit.compass.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkit.compass.R
import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.ui.theme.CompassDesign
import com.zenkit.compass.ui.theme.CompassLargeShape
import com.zenkit.compass.ui.theme.CompassPillShape
import com.zenkit.compass.ui.theme.CompassSmallShape

/** 8 字校准指引对话框：示意动画 + 编号步骤 + 当前传感器精度胶囊 + 胶囊确认按钮。 */
@Composable
fun CalibrationDialog(
    accuracy: AccuracyLevel,
    onDismiss: () -> Unit,
    magneticDisturbed: Boolean = false,
) {
    val palette = CompassDesign.palette
    val colors = MaterialTheme.colorScheme
    val animationDescription = stringResource(R.string.calibration_anim_desc)
    val needsCalibration = accuracy.needsCalibration
    val pillContainer = if (needsCalibration) palette.errorSoft else palette.accentSoft
    val pillContent = if (needsCalibration) colors.error else colors.primary
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = CompassLargeShape,
        title = {
            Text(
                text = stringResource(R.string.calibration_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(CompassSmallShape)
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    FigureEightAnimation(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .padding(horizontal = 8.dp)
                            .semantics { contentDescription = animationDescription },
                    )
                }
                Spacer(Modifier.height(16.dp))
                if (magneticDisturbed) {
                    Text(
                        text = stringResource(R.string.calibration_disturbed_hint),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CompassSmallShape)
                            .background(palette.errorSoft)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                CalibrationStep(index = 1, text = stringResource(R.string.calibration_step_1))
                CalibrationStep(index = 2, text = stringResource(R.string.calibration_step_2))
                CalibrationStep(index = 3, text = stringResource(R.string.calibration_step_3))
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .clip(CompassPillShape)
                        .background(pillContainer)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(pillContent),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = stringResource(R.string.calibration_current_accuracy, accuracy.label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = pillContent,
                    )
                }
            }
        },
        confirmButton = {
            PillButton(
                text = stringResource(R.string.action_ok),
                onClick = onDismiss,
                filled = true,
            )
        },
    )
}

@Composable
private fun CalibrationStep(index: Int, text: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = index.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface,
        )
    }
}
