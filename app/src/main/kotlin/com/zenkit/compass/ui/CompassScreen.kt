package com.zenkit.compass.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.compass.R
import com.zenkit.compass.domain.AltitudeKind
import com.zenkit.compass.domain.AzimuthLockMath
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.domain.GeoFormat
import com.zenkit.compass.domain.LocationPermissionStatus
import com.zenkit.compass.domain.LocationStatus
import com.zenkit.compass.domain.TiltMath
import com.zenkit.compass.sensor.SensorAvailability
import com.zenkit.compass.ui.theme.CompassDesign
import com.zenkit.compass.ui.theme.CompassGlass
import com.zenkit.compass.ui.theme.CompassPillShape
import kotlinx.coroutines.delay

/** 精度变化提示的自动收起时长。 */
private const val ACCURACY_NOTICE_DURATION_MILLIS = 3_200L

/** 底部主 Tab：指南针 / 水平仪。 */
private enum class HomeTab(val labelRes: Int) {
    COMPASS(R.string.tab_compass),
    LEVEL(R.string.tab_level),
}

/**
 * 主界面：顶部大标题（航向 / 水平角）与右上角设置齿轮，中间按底部 Tab 切换
 * 指南针页（深色玻璃表盘 + 经纬度 / 海拔三行）或水平仪页（同心圆盘 + 橙色气泡环 + 垂直读数），
 * 底部为深色胶囊分段 Tab。设置、8 字校准与传感器诊断分别以弹层 / 对话框承载。
 */
@Composable
fun CompassScreen(
    viewModel: CompassViewModel,
    onLocationPermissionAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCalibration by rememberSaveable { mutableStateOf(false) }
    var showDiagnostics by rememberSaveable { mutableStateOf(false) }
    var activeTabName by rememberSaveable { mutableStateOf(HomeTab.COMPASS.name) }
    val activeTab = HomeTab.entries.firstOrNull { it.name == activeTabName } ?: HomeTab.COMPASS
    val palette = CompassDesign.palette
    val accuracyNoticeTracker = remember { AccuracyNoticeTracker() }
    var accuracyNotice by remember { mutableStateOf<AccuracyNotice?>(null) }

    LaunchedEffect(state.accuracy, state.hasReading, state.availability) {
        accuracyNoticeTracker.onState(
            accuracy = state.accuracy,
            hasReading = state.hasReading,
            sensorAvailable = !state.availability.isError,
        )?.let { accuracyNotice = it }
    }
    LaunchedEffect(accuracyNotice) {
        val current = accuracyNotice ?: return@LaunchedEffect
        delay(ACCURACY_NOTICE_DURATION_MILLIS)
        if (accuracyNotice == current) accuracyNotice = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            HomeHeader(
                state = state,
                activeTab = activeTab,
                onOpenSettings = { showSettings = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (activeTab) {
                    HomeTab.COMPASS -> CompassPage(
                        state = state,
                        onRetrySensors = viewModel::retrySensors,
                        onRetryLocation = viewModel::retryLocation,
                        onLocationPermissionAction = onLocationPermissionAction,
                        onOpenCalibration = { showCalibration = true },
                        onToggleLock = viewModel::toggleAzimuthLock,
                        onClearLock = viewModel::clearAzimuthLock,
                        modifier = Modifier.fillMaxSize(),
                    )
                    HomeTab.LEVEL -> LevelPage(
                        state = state,
                        onRetrySensors = viewModel::retrySensors,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            HomeTabBar(
                selected = activeTab,
                onSelect = { activeTabName = it.name },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 12.dp),
            )
        }
        AnimatedContent(
            targetState = accuracyNotice,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 86.dp, start = 20.dp, end = 20.dp),
            transitionSpec = {
                fadeIn(tween(CompassMotion.MEDIUM_MS)) togetherWith fadeOut(tween(CompassMotion.FAST_MS))
            },
            label = "accuracyNotice",
        ) { notice ->
            if (notice != null) {
                AccuracyNoticeBanner(notice = notice)
            }
        }
    }

    if (showSettings) {
        CompassSettingsSheet(
            state = state,
            onDismiss = { showSettings = false },
            onLocationPermissionAction = onLocationPermissionAction,
            onThemeModeChange = viewModel::setThemeMode,
            onHapticsEnabledChange = viewModel::setHapticsEnabled,
            onOpenCalibration = {
                showSettings = false
                showCalibration = true
            },
            onOpenDiagnostics = {
                showSettings = false
                showDiagnostics = true
            },
        )
    }
    if (showDiagnostics) {
        CompassDiagnosticsSheet(
            state = state,
            onDismiss = { showDiagnostics = false },
        )
    }
    if (showCalibration) {
        CalibrationDialog(
            accuracy = state.accuracy,
            magneticDisturbed = state.magneticDisturbed,
            accuracyHistory = state.accuracyHistory,
            onDismiss = { showCalibration = false },
        )
    }
}

@Composable
private fun HomeHeader(
    state: CompassUiState,
    activeTab: HomeTab,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = when (activeTab) {
        HomeTab.COMPASS -> if (state.hasReading) {
            stringResource(
                R.string.compass_heading_title,
                state.direction.label,
                AzimuthMath.formatDegrees(state.displayHeading),
            )
        } else {
            stringResource(R.string.app_name)
        }
        HomeTab.LEVEL -> stringResource(
            R.string.level_horizontal_format,
            TiltMath.formatUnsigned(state.tilt?.rollDegrees),
        )
    }
    val sensorStatus = SensorStatusResolver.resolve(state)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title,
                modifier = Modifier
                    .padding(horizontal = 58.dp),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 32.sp,
                    letterSpacing = 0.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            GearButton(
                onClick = onOpenSettings,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
        SensorStatusPill(status = sensorStatus)
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun SensorStatusPill(
    status: SensorStatus,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val palette = CompassDesign.palette
    val warningColor = if (palette.isDark) CompassGlass.Orange else Color(0xFFB45309)
    val labelRes: Int
    val accent: Color
    val container: Color
    when (status) {
        SensorStatus.NORMAL -> {
            labelRes = R.string.sensor_status_normal
            accent = colors.primary
            container = palette.accentSoft
        }
        SensorStatus.WAITING -> {
            labelRes = R.string.sensor_status_waiting
            accent = mutedContentColor()
            container = palette.track
        }
        SensorStatus.NEEDS_CALIBRATION -> {
            labelRes = R.string.sensor_status_calibration
            accent = warningColor
            container = warningColor.copy(alpha = 0.14f)
        }
        SensorStatus.DISTURBED -> {
            labelRes = R.string.sensor_status_disturbed
            accent = colors.error
            container = palette.errorSoft
        }
        SensorStatus.DATA_ABNORMAL -> {
            labelRes = R.string.sensor_status_data_abnormal
            accent = colors.error
            container = palette.errorSoft
        }
        SensorStatus.TIMED_OUT -> {
            labelRes = R.string.sensor_status_timed_out
            accent = colors.error
            container = palette.errorSoft
        }
        SensorStatus.UNAVAILABLE -> {
            labelRes = R.string.sensor_status_unavailable
            accent = colors.error
            container = palette.errorSoft
        }
    }
    Row(
        modifier = modifier
            .clip(CompassPillShape)
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun AccuracyNoticeBanner(
    notice: AccuracyNotice,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val palette = CompassDesign.palette
    val degraded = notice.kind == AccuracyNoticeKind.DEGRADED
    val accent = if (degraded) {
        if (palette.isDark) CompassGlass.Orange else Color(0xFFB45309)
    } else {
        colors.primary
    }
    val titleRes = if (degraded) {
        R.string.accuracy_notice_degraded_title
    } else {
        R.string.accuracy_notice_recovered_title
    }
    val messageRes = if (degraded) {
        R.string.accuracy_notice_degraded_message
    } else {
        R.string.accuracy_notice_recovered_message
    }
    CompassCard(modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(messageRes, notice.accuracy.label),
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedContentColor(),
                )
            }
        }
    }
}

@Composable
private fun GearButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressedScale(interaction, pressedScale = 0.92f)
    val haptics = rememberCompassHaptics()
    val description = stringResource(R.string.compass_settings)
    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(CompassGlass.GearContainer)
            .border(1.dp, CompassGlass.RingSoft, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.18f)),
                role = Role.Button,
                onClick = {
                    haptics(CompassHaptic.CLICK)
                    onClick()
                },
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        SettingsGearIcon(modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun CompassPage(
    state: CompassUiState,
    onRetrySensors: () -> Unit,
    onRetryLocation: () -> Unit,
    onLocationPermissionAction: () -> Unit,
    onOpenCalibration: () -> Unit,
    onToggleLock: () -> Unit,
    onClearLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state.availability) {
        SensorAvailability.NO_ACCELEROMETER,
        SensorAvailability.NO_MAGNETOMETER,
        SensorAvailability.NO_SENSORS,
        -> Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            SensorErrorCard(
                availability = state.availability,
                onRetry = onRetrySensors,
            )
            Spacer(Modifier.height(28.dp))
        }
        else -> BoxWithConstraints(modifier = modifier) {
            val wide = CompassLayout.isWide(maxWidth.value)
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
                        CompassDialBlock(
                            state = state,
                            dialSize = dialSize,
                            onToggleLock = onToggleLock,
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
                        if (state.aimModeUpright) {
                            AimModeBadge(modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(14.dp))
                        }
                        if (state.lockState != null) {
                            AzimuthLockCard(
                                state = state,
                                onClearLock = onClearLock,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(14.dp))
                        }
                        CompassStatusHints(
                            state = state,
                            onRetrySensors = onRetrySensors,
                            onOpenCalibration = onOpenCalibration,
                        )
                        Spacer(Modifier.height(14.dp))
                        LocationPanel(
                            state = state,
                            onLocationPermissionAction = onLocationPermissionAction,
                            onRetryLocation = onRetryLocation,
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
                    Spacer(Modifier.height(10.dp))
                    CompassDialBlock(
                        state = state,
                        dialSize = dialSize,
                        onToggleLock = onToggleLock,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (state.aimModeUpright) {
                        AimModeBadge(modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                    }
                    if (state.lockState != null) {
                        AzimuthLockCard(
                            state = state,
                            onClearLock = onClearLock,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    CompassStatusHints(
                        state = state,
                        onRetrySensors = onRetrySensors,
                        onOpenCalibration = onOpenCalibration,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    LocationPanel(
                        state = state,
                        onLocationPermissionAction = onLocationPermissionAction,
                        onRetryLocation = onRetryLocation,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CompassDialBlock(
    state: CompassUiState,
    dialSize: Dp,
    onToggleLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lock = state.lockState
    val dialDescription = if (lock != null) {
        stringResource(
            R.string.compass_lock_dial_desc,
            state.direction.label,
            state.headingDegrees,
            lock.targetDirection.label,
            AzimuthMath.formatDegrees(lock.targetDegrees),
            AzimuthLockMath.deviationLabel(state.lockDeviationDegrees ?: 0f),
        )
    } else {
        stringResource(
            R.string.compass_direction_desc,
            state.direction.label,
            state.headingDegrees,
        )
    }
    val onClickLabel = stringResource(
        if (lock == null) R.string.lock_dial_lock else R.string.lock_dial_unlock,
    )
    val aimSuffix = if (state.aimModeUpright) stringResource(R.string.aim_mode_desc_suffix) else ""
    val interaction = remember { MutableInteractionSource() }
    val haptics = rememberCompassHaptics()
    val aligned = lock?.aligned == true
    val alignmentTracker = remember(lock != null) {
        AlignmentHapticTracker().also { it.onAligned(lock?.aligned == true) }
    }
    LaunchedEffect(aligned) {
        if (alignmentTracker.onAligned(aligned)) haptics(CompassHaptic.CLICK)
    }
    Box(
        modifier = modifier
            .size(dialSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.12f)),
                enabled = state.hasReading || lock != null,
                onClickLabel = onClickLabel,
                role = Role.Button,
                onClick = {
                    haptics(CompassHaptic.TICK)
                    onToggleLock()
                },
            )
            .semantics { contentDescription = dialDescription + aimSuffix },
        contentAlignment = Alignment.Center,
    ) {
        CompassDial(
            headingDegrees = state.displayHeading,
            modifier = Modifier.fillMaxSize(),
            lockedTargetDegrees = lock?.targetDegrees,
            lockAligned = lock?.aligned == true,
            aimMode = state.aimModeUpright,
        )
    }
}

/** 竖持瞄准模式提示条：说明无需相机、按顶部指针读数。 */
@Composable
private fun AimModeBadge(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val palette = CompassDesign.palette
    Row(
        modifier = modifier
            .clip(CompassPillShape)
            .background(palette.accentSoft)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.primary),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.aim_mode_badge),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = colors.primary,
            maxLines = 1,
        )
    }
}

/** 方向锁定状态卡：目标方位、当前偏差与「解除锁定」按钮。 */
@Composable
private fun AzimuthLockCard(
    state: CompassUiState,
    onClearLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lock = state.lockState ?: return
    val colors = MaterialTheme.colorScheme
    val palette = CompassDesign.palette
    val accent = if (lock.aligned) {
        if (palette.isDark) CompassGlass.LockAligned else Color(0xFF12805C)
    } else {
        colors.primary
    }
    val deviation = state.lockDeviationDegrees ?: 0f
    CompassCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                TargetIcon(
                    modifier = Modifier.size(18.dp),
                    tint = accent,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.lock_target_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.lock_target_detail,
                        lock.targetDirection.label,
                        AzimuthMath.formatDegrees(lock.targetDegrees),
                        AzimuthLockMath.deviationLabel(deviation),
                    ),
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                    color = if (lock.aligned) accent else mutedContentColor(),
                )
            }
            Spacer(Modifier.width(8.dp))
            PillButton(
                text = stringResource(R.string.lock_target_unlock),
                onClick = onClearLock,
            )
        }
    }
}

@Composable
private fun CompassStatusHints(
    state: CompassUiState,
    onRetrySensors: () -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (CompassHintResolver.resolve(state)) {
        CompassHint.DATA_ABNORMAL -> ErrorCard(
            title = stringResource(R.string.error_abnormal_title),
            message = stringResource(R.string.error_abnormal_message),
            actionText = stringResource(R.string.action_retry),
            onAction = onRetrySensors,
            modifier = modifier,
        )
        CompassHint.TIMED_OUT -> ErrorCard(
            title = stringResource(R.string.error_timeout_title),
            message = stringResource(R.string.error_timeout_message),
            actionText = stringResource(R.string.action_retry),
            onAction = onRetrySensors,
            modifier = modifier,
        )
        CompassHint.MAGNETIC_DISTURBED -> MagneticDisturbanceCard(
            onOpenCalibration = onOpenCalibration,
            modifier = modifier,
        )
        CompassHint.NEEDS_CALIBRATION -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            CalibrationPrompt(onClick = onOpenCalibration)
        }
        CompassHint.WAITING -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.compass_waiting_reading),
                modifier = Modifier.padding(vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = mutedContentColor(),
                textAlign = TextAlign.Center,
            )
        }
        CompassHint.NONE -> Unit
    }
}

/** 主界面磁干扰告警：紧凑提示卡 + 一键进入 8 字校准指引。 */
@Composable
private fun MagneticDisturbanceCard(
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val palette = CompassDesign.palette
    CompassCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.errorSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    WarningTriangleIcon(
                        modifier = Modifier.size(18.dp),
                        tint = colors.error,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.magnetic_disturbance_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.magnetic_disturbance_message),
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedContentColor(),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd,
            ) {
                PillButton(
                    text = stringResource(R.string.magnetic_disturbance_action),
                    onClick = onOpenCalibration,
                    filled = true,
                )
            }
        }
    }
}

@Composable
private fun CalibrationPrompt(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val palette = CompassDesign.palette
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressedScale(interaction, pressedScale = 0.95f)
    val haptics = rememberCompassHaptics()
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CompassPillShape)
            .background(palette.accentSoft)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = colors.primary.copy(alpha = 0.2f)),
                role = Role.Button,
                onClick = {
                    haptics(CompassHaptic.CLICK)
                    onClick()
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.compass_calibration_prompt),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = colors.primary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LocationPanel(
    state: CompassUiState,
    onLocationPermissionAction: () -> Unit,
    onRetryLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val location = state.location
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LocationRow(
            label = GeoFormat.latitudeLabel(location?.latitude),
            value = GeoFormat.formatLatitude(location?.latitude),
        )
        LocationDivider()
        LocationRow(
            label = GeoFormat.longitudeLabel(location?.longitude),
            value = GeoFormat.formatLongitude(location?.longitude),
        )
        LocationDivider()
        LocationRow(
            label = stringResource(
                if (location != null && location.hasAltitude && location.altitudeKind == AltitudeKind.ELLIPSOID) {
                    R.string.location_ellipsoid_altitude_label
                } else {
                    R.string.location_altitude_label
                },
            ),
            value = GeoFormat.formatAltitude(location?.altitudeMeters),
        )
        LocationHint(
            state = state,
            onLocationPermissionAction = onLocationPermissionAction,
            onRetryLocation = onRetryLocation,
        )
    }
}

@Composable
private fun LocationRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 11.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = mutedContentColor(),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.merge(TabularNumbers),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

@Composable
private fun LocationDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .height(1.dp)
            .background(CompassDesign.palette.divider),
    )
}

@Composable
private fun LocationHint(
    state: CompassUiState,
    onLocationPermissionAction: () -> Unit,
    onRetryLocation: () -> Unit,
) {
    val location = state.location
    when (state.locationPermission) {
        LocationPermissionStatus.NOT_GRANTED -> HintBlock(
            message = stringResource(R.string.location_permission_hint),
            buttonText = stringResource(R.string.location_permission_button),
            onButtonClick = onLocationPermissionAction,
        )
        LocationPermissionStatus.PERMANENTLY_DENIED -> HintBlock(
            message = stringResource(R.string.location_permission_denied_hint),
            buttonText = stringResource(R.string.location_permission_button),
            onButtonClick = onLocationPermissionAction,
        )
        LocationPermissionStatus.GRANTED_FINE,
        LocationPermissionStatus.GRANTED_COARSE,
        -> when {
            location != null && !location.hasAltitude -> HintBlock(
                message = stringResource(R.string.location_altitude_missing_hint),
            )
            location != null && location.altitudeKind == AltitudeKind.ELLIPSOID -> HintBlock(
                message = stringResource(R.string.location_altitude_ellipsoid_hint),
            )
            location != null -> HintBlock(
                message = stringResource(R.string.location_altitude_orthometric_hint),
            )
            state.locationStatus == LocationStatus.LOCATING -> HintBlock(
                message = stringResource(R.string.location_locating_hint),
            )
            state.locationStatus == LocationStatus.UNAVAILABLE -> HintBlock(
                message = stringResource(R.string.location_unavailable_hint),
                buttonText = stringResource(R.string.location_retry_button),
                onButtonClick = onRetryLocation,
            )
            else -> Unit
        }
    }
}

@Composable
private fun HintBlock(
    message: String,
    modifier: Modifier = Modifier,
    buttonText: String? = null,
    onButtonClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = mutedContentColor(),
            textAlign = TextAlign.Center,
        )
        if (buttonText != null && onButtonClick != null) {
            Spacer(Modifier.height(10.dp))
            PillButton(
                text = buttonText,
                onClick = onButtonClick,
            )
        }
    }
}

@Composable
private fun LevelPage(
    state: CompassUiState,
    onRetrySensors: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state.availability) {
        SensorAvailability.NO_ACCELEROMETER,
        SensorAvailability.NO_MAGNETOMETER,
        SensorAvailability.NO_SENSORS,
        -> Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            SensorErrorCard(
                availability = state.availability,
                onRetry = onRetrySensors,
            )
            Spacer(Modifier.height(28.dp))
        }
        else -> BoxWithConstraints(modifier = modifier) {
            val wide = CompassLayout.isWide(maxWidth.value)
            val verticalText = TiltMath.formatUnsigned(state.tilt?.pitchDegrees)
            val verticalReadout = stringResource(R.string.level_vertical_format, verticalText)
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
                        LevelDialBlock(state = state, dialSize = dialSize)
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
                        LevelReadout(
                            verticalReadout = verticalReadout,
                            showWaitingHint = state.tilt == null,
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
                    Spacer(Modifier.height(10.dp))
                    LevelDialBlock(state = state, dialSize = dialSize)
                    Spacer(Modifier.height(16.dp))
                    LevelReadout(
                        verticalReadout = verticalReadout,
                        showWaitingHint = state.tilt == null,
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun LevelDialBlock(
    state: CompassUiState,
    dialSize: Dp,
    modifier: Modifier = Modifier,
) {
    val horizontalText = TiltMath.formatUnsigned(state.tilt?.rollDegrees)
    val verticalText = TiltMath.formatUnsigned(state.tilt?.pitchDegrees)
    val description = stringResource(R.string.level_desc, horizontalText, verticalText)
    val haptics = rememberCompassHaptics()
    val aligned = state.tilt?.isLevel == true
    val alignmentTracker = remember { AlignmentHapticTracker() }
    LaunchedEffect(aligned) {
        if (alignmentTracker.onAligned(aligned)) haptics(CompassHaptic.CLICK)
    }
    Box(
        modifier = modifier.size(dialSize),
        contentAlignment = Alignment.Center,
    ) {
        LevelDial(
            tilt = state.tilt,
            modifier = Modifier.fillMaxSize(),
            contentDescription = description,
        )
    }
}

@Composable
private fun LevelReadout(
    verticalReadout: String,
    showWaitingHint: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = verticalReadout,
            style = MaterialTheme.typography.headlineMedium.merge(TabularNumbers),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
        )
        if (showWaitingHint) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.level_waiting_hint),
                style = MaterialTheme.typography.bodySmall,
                color = mutedContentColor(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HomeTabBar(
    selected: HomeTab,
    onSelect: (HomeTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = HomeTab.entries
    val count = tabs.size
    val selectedIndex = tabs.indexOf(selected).coerceIn(0, count - 1)
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .width(248.dp)
                .height(58.dp)
                .clip(CompassPillShape)
                .background(CompassGlass.TabTrack)
                .padding(4.dp),
        ) {
            val itemWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
                label = "homeTabIndicator",
            )
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(CompassPillShape)
                    .background(CompassGlass.TabSelected),
            )
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val isSelected = tab == selected
                    val interaction = remember(tab) { MutableInteractionSource() }
                    val scale = rememberPressedScale(interaction, pressedScale = 0.95f)
                    val haptics = rememberCompassHaptics()
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) CompassGlass.TabSelectedText else CompassGlass.TabIdleText,
                        animationSpec = tween(CompassMotion.MEDIUM_MS),
                        label = "homeTabContent",
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(CompassPillShape)
                            .selectable(
                                selected = isSelected,
                                interactionSource = interaction,
                                indication = ripple(
                                    bounded = true,
                                    color = Color.White.copy(alpha = 0.16f),
                                ),
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) {
                                        haptics(CompassHaptic.TICK)
                                        onSelect(tab)
                                    }
                                },
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (tab) {
                            HomeTab.COMPASS -> CompassTabIcon(
                                modifier = Modifier.size(19.dp),
                                tint = contentColor,
                            )
                            HomeTab.LEVEL -> LevelTabIcon(
                                modifier = Modifier.size(19.dp),
                                tint = contentColor,
                            )
                        }
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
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
