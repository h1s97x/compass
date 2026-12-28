package com.zenkit.compass.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkit.compass.R
import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.ui.theme.CompassCardShape

/** 8 字校准指引对话框：示意动画 + 步骤说明 + 当前传感器精度。 */
@Composable
fun CalibrationDialog(
    accuracy: AccuracyLevel,
    onDismiss: () -> Unit,
) {
    val animationDescription = stringResource(R.string.calibration_anim_desc)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = CompassCardShape,
        title = {
            Text(
                text = stringResource(R.string.calibration_title),
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                FigureEightAnimation(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .semantics { contentDescription = animationDescription },
                )
                Spacer(Modifier.height(10.dp))
                CalibrationStep(text = stringResource(R.string.calibration_step_1))
                CalibrationStep(text = stringResource(R.string.calibration_step_2))
                CalibrationStep(text = stringResource(R.string.calibration_step_3))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.calibration_current_accuracy, accuracy.label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (accuracy.needsCalibration) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_ok))
            }
        },
    )
}

@Composable
private fun CalibrationStep(text: String) {
    Row(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(
            text = "·",
            modifier = Modifier.width(14.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
