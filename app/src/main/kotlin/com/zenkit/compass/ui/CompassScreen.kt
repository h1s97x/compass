package com.zenkit.compass.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.compass.R
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.domain.MagneticFieldMath
import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.sensor.SensorAvailability
import com.zenkit.compass.ui.theme.CompassDesign
import com.zenkit.compass.ui.theme.CompassPillShape

private val CompassNumberStyle = TextStyle(
    fontSize = 64.sp,
    fontWeight = FontWeight.Light,
    fontFeatureSettings = "tnum",
    letterSpacing = (-1.5).sp,
)

/** 主界面状态卡片类型：用于 AnimatedContent 在加载 / 精度 / 校准 / 异常 / 干扰之间平滑切换。 */
private enum class StatusKind { TIMEOUT, ABNORMAL, INTERFERENCE, CALIBRATION, WAITING, ACCURACY }

/**
 * 指南针主界面（单页）：渐变画布上依次为顶部标题与设置入口、中央大罗盘、
 * 实时度数与方位、磁北 / 真北快捷切换、精度 / 校准 / 异常状态卡片与水平仪卡片。
 * 宽度达到 600dp 时切换为左右双栏，窄屏自动收窄表盘。
 */
@Composable
fun CompassScreen(
    viewModel: CompassViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCalibration by rememberSaveable { mutableStateOf(false) }
    val palette = CompassDesign.palette

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom))),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = CompassLayout.isWide(maxWidth.value)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                CompassHeader(
                    state = state,
                    onOpenSettings = { showSettings = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredAppear(index = 0, key = "header")
                        .padding(horizontal = if (wide) 28.dp else 20.dp),
                )
                when (state.availability) {
                    SensorAvailability.NO_ACCELEROMETER,
                    SensorAvailability.NO_MAGNETOMETER,
                    SensorAvailability.NO_SENSORS,
                    -> Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(24.dp))
                        SensorErrorCard(
                            availability = state.availability,
                            onRetry = viewModel::retrySensors,
                            modifier = Modifier.staggeredAppear(index = 1, key = "sensor-error"),
                        )
                        Spacer(Modifier.height(28.dp))
                    }
                    else -> BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        if (wide) {
                            val dialSize = CompassLayout.wideDialDp(maxWidth.value, maxHeight.value).dp
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 28.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    DialBlock(
                                        state = state,
                                        dialSize = dialSize,
                                        modifier = Modifier.staggeredAppear(index = 1, key = "dial"),
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    ReadoutBlock(
                                        state = state,
                                        onTrueNorthChange = viewModel::setTrueNorth,
                                        modifier = Modifier.staggeredAppear(index = 2, key = "readout"),
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    StatusArea(
                                        state = state,
                                        onRetry = viewModel::retrySensors,
                                        onOpenCalibration = { showCalibration = true },
                                        modifier = Modifier.staggeredAppear(index = 3, key = "status"),
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    LevelCard(
                                        tilt = state.tilt,
                                        modifier = Modifier.staggeredAppear(index = 4, key = "level"),
                                    )
                                }
                            }
                        } else {
                            val dialSize = CompassLayout.portraitDialDp(maxWidth.value).dp
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Spacer(Modifier.height(12.dp))
                                DialBlock(
                                    state = state,
                                    dialSize = dialSize,
                                    modifier = Modifier.staggeredAppear(index = 1, key = "dial"),
                                )
                                Spacer(Modifier.height(10.dp))
                                ReadoutBlock(
                                    state = state,
                                    onTrueNorthChange = viewModel::setTrueNorth,
                                    modifier = Modifier.staggeredAppear(index = 2, key = "readout"),
                                )
                                Spacer(Modifier.height(14.dp))
                                StatusArea(
                                    state = state,
                                    onRetry = viewModel::retrySensors,
                                    onOpenCalibration = { showCalibration = true },
                                    modifier = Modifier.staggeredAppear(index = 3, key = "status"),
                                )
                                Spacer(Modifier.height(14.dp))
                                LevelCard(
                                    tilt = state.tilt,
                                    modifier = Modifier.staggeredAppear(index = 4, key = "level"),
                                )
                                Spacer(Modifier.height(28.dp))
                            }
                        }
                    }
                }
            }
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
private fun CompassHeader(
    state: CompassUiState,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtitle = if (state.settings.trueNorthEnabled) {
        stringResource(
            R.string.compass_subtitle_true_north,
            AzimuthMath.formatDeclination(state.settings.declinationDegrees),
        )
    } else {
        stringResource(R.string.compass_subtitle_magnetic)
    }
    Row(
        modifier = modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.compass_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = mutedContentColor(),
            )
        }
        Spacer(Modifier.width(12.dp))
        PillButton(
            text = stringResource(R.string.compass_settings),
            onClick = onOpenSettings,
        )
    }
}

@Composable
private fun DialBlock(
    state: CompassUiState,
    dialSize: Dp,
    modifier: Modifier = Modifier,
) {
    val dialDescription = stringResource(
        R.string.compass_direction_desc,
        state.direction.label,
        state.headingDegrees,
    )
    Box(
        modifier = modifier.size(dialSize),
        contentAlignment = Alignment.Center,
    ) {
        CompassDial(
            headingDegrees = state.displayHeading,
            modifier = Modifier.fillMaxSize(),
            contentDescription = dialDescription,
        )
    }
}

@Composable
private fun ReadoutBlock(
    state: CompassUiState,
    onTrueNorthChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.compass_degree_format, state.headingDegrees),
                style = CompassNumberStyle,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(14.dp))
            AnimatedContent(
                targetState = state.direction,
                transitionSpec = {
                    (
                        fadeIn(tween(CompassMotion.FAST_MS)) +
                            scaleIn(tween(CompassMotion.MEDIUM_MS), initialScale = 0.78f)
                        ) togetherWith (
                        fadeOut(tween(120)) +
                            scaleOut(tween(120), targetScale = 0.9f)
                        )
                },
                contentAlignment = Alignment.Center,
                label = "direction-pill",
            ) { direction ->
                Box(
                    modifier = Modifier
                        .clip(CompassPillShape)
                        .background(CompassDesign.palette.accentSoft)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = direction.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        NorthModeSwitch(
            trueNorthEnabled = state.settings.trueNorthEnabled,
            onTrueNorthChange = onTrueNorthChange,
        )
        Spacer(Modifier.height(8.dp))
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
            textAlign = TextAlign.Center,
        )
    }
}

/** 主界面磁北 / 真北快捷切换：无需进入设置即可一键切换。 */
@Composable
private fun NorthModeSwitch(
    trueNorthEnabled: Boolean,
    onTrueNorthChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        stringResource(R.string.compass_mode_magnetic_short),
        stringResource(R.string.compass_mode_true_north_short),
    )
    CompassSegmentedSwitch(
        options = options,
        selectedIndex = if (trueNorthEnabled) 1 else 0,
        onSelect = { index -> onTrueNorthChange(index == 1) },
        modifier = modifier.width(176.dp),
    )
}

@Composable
private fun StatusArea(
    state: CompassUiState,
    onRetry: () -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kind = when {
        state.timedOut && !state.hasReading -> StatusKind.TIMEOUT
        state.dataAbnormal -> StatusKind.ABNORMAL
        state.magneticDisturbed -> StatusKind.INTERFERENCE
        state.needsCalibration -> StatusKind.CALIBRATION
        !state.hasReading -> StatusKind.WAITING
        else -> StatusKind.ACCURACY
    }
    AnimatedContent(
        targetState = kind,
        modifier = modifier.fillMaxWidth(),
        transitionSpec = { compassStateTransition() },
        label = "status-card",
    ) { target ->
        when (target) {
            StatusKind.TIMEOUT -> ErrorCard(
                title = stringResource(R.string.error_timeout_title),
                message = stringResource(R.string.error_timeout_message),
                actionText = stringResource(R.string.action_retry),
                onAction = onRetry,
            )
            StatusKind.ABNORMAL -> ErrorCard(
                title = stringResource(R.string.error_abnormal_title),
                message = stringResource(R.string.error_abnormal_message),
                actionText = stringResource(R.string.action_retry),
                onAction = onRetry,
            )
            StatusKind.INTERFERENCE -> MagneticDisturbanceCard(
                fieldStrengthMicroTesla = state.fieldStrengthMicroTesla,
            )
            StatusKind.CALIBRATION -> CalibrationCard(
                accuracy = state.accuracy,
                onOpenCalibration = onOpenCalibration,
            )
            StatusKind.WAITING -> LoadingCard()
            StatusKind.ACCURACY -> AccuracySummaryCard(
                accuracy = state.accuracy,
                onOpenCalibration = onOpenCalibration,
            )
        }
    }
}

@Composable
private fun MagneticDisturbanceCard(fieldStrengthMicroTesla: Float?) {
    val colors = MaterialTheme.colorScheme
    val palette = CompassDesign.palette
    val strengthText = MagneticFieldMath.formatMicroTesla(fieldStrengthMicroTesla)
    CompassCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(palette.errorSoft),
                contentAlignment = Alignment.Center,
            ) {
                WarningIcon(
                    modifier = Modifier.size(22.dp),
                    tint = colors.error,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.interference_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.error,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.interference_card_message, strengthText),
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedContentColor(),
                )
            }
        }
    }
}

@Composable
private fun LoadingCard() {
    val accent = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "loading")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loadingPulse",
    )
    val rock by transition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loadingRock",
    )
    CompassCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = 0.88f + 0.12f * pulse
                            scaleX = scale
                            scaleY = scale
                            alpha = 0.05f + 0.09f * (1f - pulse)
                        }
                        .clip(CircleShape)
                        .background(accent),
                )
                StateBadge(modifier = Modifier.size(92.dp)) {
                    CompassGlyphIcon(
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer { rotationZ = rock },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.compass_waiting_reading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.compass_waiting_hint),
                style = MaterialTheme.typography.bodySmall,
                color = mutedContentColor(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CalibrationCard(accuracy: AccuracyLevel, onOpenCalibration: () -> Unit) {
    val container = MaterialTheme.colorScheme.primaryContainer
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    CompassCard(containerColor = container) {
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
                    color = content,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.calibration_card_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.80f),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AccuracyDot(accuracy = accuracy)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.calibration_accuracy_value, accuracy.label),
                        style = MaterialTheme.typography.labelMedium,
                        color = content,
                    )
                    Spacer(Modifier.width(10.dp))
                    PillButton(
                        text = stringResource(R.string.calibration_view_guide),
                        onClick = onOpenCalibration,
                        filled = true,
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
            PillButton(
                text = stringResource(R.string.compass_calibration_guide),
                onClick = onOpenCalibration,
            )
        }
    }
}

@Composable
private fun AccuracyDot(accuracy: AccuracyLevel, modifier: Modifier = Modifier) {
    val color = when (accuracy) {
        AccuracyLevel.HIGH -> Color(0xFF2FB36D)
        AccuracyLevel.MEDIUM -> Color(0xFFE5A100)
        AccuracyLevel.LOW, AccuracyLevel.UNRELIABLE -> MaterialTheme.colorScheme.error
        AccuracyLevel.UNKNOWN -> mutedContentColor()
    }
    Box(
        modifier = modifier.size(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(color.copy(alpha = 0.18f)),
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
    }
}

@Composable
private fun SensorErrorCard(
    availability: SensorAvailability,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        modifier = modifier,
    )
}

@Composable
private fun ErrorCard(
    title: String,
    message: String,
    actionText: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CompassCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StateBadge(modifier = Modifier.size(92.dp)) {
                SensorOffIcon(modifier = Modifier.size(38.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = mutedContentColor(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            PrimaryActionButton(text = actionText, onClick = onAction)
        }
    }
}
