package com.zenkit.compass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.compass.R
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.sensor.SensorAvailability
import com.zenkit.compass.ui.theme.CompassPillShape

private val CompassNumberStyle = TextStyle(
    fontSize = 64.sp,
    fontWeight = FontWeight.Light,
    fontFeatureSettings = "tnum",
    letterSpacing = (-1.5).sp,
)

/** 指南针主界面（单页）：顶部标题与模式、中央大罗盘、实时度数与方位、精度 / 校准 / 异常卡片。 */
@Composable
fun CompassScreen(
    viewModel: CompassViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCalibration by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            CompassHeader(
                state = state,
                onOpenSettings = { showSettings = true },
            )
            Spacer(Modifier.height(12.dp))
            when (state.availability) {
                SensorAvailability.NO_ACCELEROMETER,
                SensorAvailability.NO_MAGNETOMETER,
                SensorAvailability.NO_SENSORS,
                -> SensorErrorCard(
                    availability = state.availability,
                    onRetry = viewModel::retrySensors,
                )
                else -> CompassContent(
                    state = state,
                    onRetry = viewModel::retrySensors,
                    onOpenCalibration = { showCalibration = true },
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showSettings) {
        CompassSettingsSheet(
            state = state,
            onDismiss = { showSettings = false },
            onTrueNorthChange = viewModel::setTrueNorth,
            onAdjustDeclination = viewModel::adjustDeclination,
            onThemeModeChange = viewModel::setThemeMode,
            onOpenCalibration = {
                showSettings = false
                showCalibration = true
            },
        )
    }
    if (showCalibration) {
        CalibrationDialog(
            accuracy = state.accuracy,
            onDismiss = { showCalibration = false },
        )
    }
}

@Composable
private fun CompassHeader(state: CompassUiState, onOpenSettings: () -> Unit) {
    val subtitle = if (state.settings.trueNorthEnabled) {
        stringResource(
            R.string.compass_subtitle_true_north,
            AzimuthMath.formatDeclination(state.settings.declinationDegrees),
        )
    } else {
        stringResource(R.string.compass_subtitle_magnetic)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.compass_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = mutedContentColor(),
            )
        }
        Text(
            text = stringResource(R.string.compass_settings),
            modifier = Modifier
                .clip(CompassPillShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 18.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun CompassContent(
    state: CompassUiState,
    onRetry: () -> Unit,
    onOpenCalibration: () -> Unit,
) {
    val dialDescription = stringResource(
        R.string.compass_direction_desc,
        state.direction.label,
        state.headingDegrees,
    )
    Box(
        modifier = Modifier.size(308.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompassDial(
            headingDegrees = state.displayHeading,
            modifier = Modifier.fillMaxSize(),
            contentDescription = dialDescription,
        )
    }
    Spacer(Modifier.height(10.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.compass_degree_format, state.headingDegrees),
            style = CompassNumberStyle,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.width(14.dp))
        Box(
            modifier = Modifier
                .clip(CompassPillShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Text(
                text = state.direction.label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    Spacer(Modifier.height(4.dp))

    val modeText = if (state.settings.trueNorthEnabled) {
        stringResource(
            R.string.compass_mode_true_north,
            AzimuthMath.formatDeclination(state.settings.declinationDegrees),
        )
    } else {
        stringResource(R.string.compass_mode_magnetic)
    }
    Text(
        text = modeText,
        style = MaterialTheme.typography.bodySmall,
        color = mutedContentColor(),
    )
    Spacer(Modifier.height(14.dp))

    StatusArea(
        state = state,
        onRetry = onRetry,
        onOpenCalibration = onOpenCalibration,
    )
}

@Composable
private fun StatusArea(
    state: CompassUiState,
    onRetry: () -> Unit,
    onOpenCalibration: () -> Unit,
) {
    when {
        state.timedOut && !state.hasReading -> ErrorCard(
            title = stringResource(R.string.error_timeout_title),
            message = stringResource(R.string.error_timeout_message),
            actionText = stringResource(R.string.action_retry),
            onAction = onRetry,
        )
        state.dataAbnormal -> ErrorCard(
            title = stringResource(R.string.error_abnormal_title),
            message = stringResource(R.string.error_abnormal_message),
            actionText = stringResource(R.string.action_retry),
            onAction = onRetry,
        )
        state.needsCalibration -> CalibrationCard(
            accuracy = state.accuracy,
            onOpenCalibration = onOpenCalibration,
        )
        !state.hasReading -> InfoCard(text = stringResource(R.string.compass_waiting_reading))
        else -> AccuracySummaryCard(
            accuracy = state.accuracy,
            onOpenCalibration = onOpenCalibration,
        )
    }
}

@Composable
private fun CalibrationCard(accuracy: AccuracyLevel, onOpenCalibration: () -> Unit) {
    CompassCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FigureEightAnimation(modifier = Modifier.width(92.dp).height(70.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.calibration_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.calibration_card_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f),
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AccuracyDot(accuracy = accuracy)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.calibration_accuracy_value, accuracy.label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.calibration_view_guide),
                        modifier = Modifier
                            .clip(CompassPillShape)
                            .clickable(onClick = onOpenCalibration)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccuracySummaryCard(accuracy: AccuracyLevel, onOpenCalibration: () -> Unit) {
    val hint = when (accuracy) {
        AccuracyLevel.MEDIUM -> stringResource(R.string.compass_accuracy_hint_medium)
        AccuracyLevel.UNKNOWN -> stringResource(R.string.compass_accuracy_hint_unknown)
        else -> stringResource(R.string.compass_accuracy_hint_good)
    }
    CompassCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AccuracyDot(accuracy = accuracy)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.compass_accuracy_label, accuracy.label),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedContentColor(),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.compass_calibration_guide),
                modifier = Modifier
                    .clip(CompassPillShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .clickable(onClick = onOpenCalibration)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun AccuracyDot(accuracy: AccuracyLevel) {
    val color = when (accuracy) {
        AccuracyLevel.HIGH -> Color(0xFF2FB36D)
        AccuracyLevel.MEDIUM -> Color(0xFFE5A100)
        AccuracyLevel.LOW, AccuracyLevel.UNRELIABLE -> MaterialTheme.colorScheme.error
        AccuracyLevel.UNKNOWN -> mutedContentColor()
    }
    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun InfoCard(text: String) {
    CompassCard {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = mutedContentColor(),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SensorErrorCard(availability: SensorAvailability, onRetry: () -> Unit) {
    val titleRes: Int
    val messageRes: Int
    when (availability) {
        SensorAvailability.NO_ACCELEROMETER -> {
            titleRes = R.string.error_no_accelerometer_title
            messageRes = R.string.error_no_accelerometer_message
        }
        SensorAvailability.NO_MAGNETOMETER -> {
            titleRes = R.string.error_no_magnetometer_title
            messageRes = R.string.error_no_magnetometer_message
        }
        else -> {
            titleRes = R.string.error_no_sensors_title
            messageRes = R.string.error_no_sensors_message
        }
    }
    ErrorCard(
        title = stringResource(titleRes),
        message = stringResource(messageRes),
        actionText = stringResource(R.string.action_retry),
        onAction = onRetry,
    )
}

@Composable
private fun ErrorCard(
    title: String,
    message: String,
    actionText: String,
    onAction: () -> Unit,
) {
    CompassCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SensorOffBadge()
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = mutedContentColor(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryActionButton(text = actionText, onClick = onAction)
        }
    }
}

@Composable
private fun SensorOffBadge() {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.size(64.dp)) {
        val stroke = 4.dp.toPx()
        val radius = size.minDimension / 2f
        drawCircle(color = color.copy(alpha = 0.12f), radius = radius)
        drawCircle(
            color = color,
            radius = radius - stroke,
            style = Stroke(width = stroke),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.30f, size.height * 0.30f),
            end = Offset(size.width * 0.70f, size.height * 0.70f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
