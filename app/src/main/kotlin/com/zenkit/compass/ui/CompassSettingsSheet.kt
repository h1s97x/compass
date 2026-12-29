package com.zenkit.compass.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zenkit.compass.BuildConfig
import com.zenkit.compass.R
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.MagneticFieldMath
import com.zenkit.compass.domain.ThemeMode
import com.zenkit.compass.ui.theme.CompassDesign
import com.zenkit.compass.ui.theme.CompassPillShape

/**
 * 设置面板（底部弹层，30dp 大圆角）：真北开关与可展开的磁偏角步进、三段式主题选择、
 * 方位来源 / 磁场强度 / 当前精度与 8 字校准入口、关于说明。各分区首次打开时错峰淡入上移。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompassSettingsSheet(
    state: CompassUiState,
    onDismiss: () -> Unit,
    onTrueNorthChange: (Boolean) -> Unit,
    onAdjustDeclination: (Float) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOpenCalibration: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settings = state.settings
    val palette = CompassDesign.palette
    val handleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CompassPillShape)
                    .background(handleColor),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                modifier = Modifier.staggeredAppear(index = 0, key = "settings-title"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredAppear(index = 1, key = "settings-direction"),
            ) {
                SectionLabel(stringResource(R.string.settings_direction_section))
                CompassCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_true_north_title),
                        subtitle = stringResource(R.string.settings_true_north_subtitle),
                        onClick = { onTrueNorthChange(!settings.trueNorthEnabled) },
                        toggleState = settings.trueNorthEnabled,
                        trailing = {
                            CompassSwitch(
                                checked = settings.trueNorthEnabled,
                                onCheckedChange = null,
                            )
                        },
                    )
                    AnimatedExpand(visible = settings.trueNorthEnabled) {
                        Column {
                            RowDivider()
                            DeclinationControl(
                                declination = settings.declinationDegrees,
                                onAdjust = onAdjustDeclination,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredAppear(index = 2, key = "settings-appearance"),
            ) {
                SectionLabel(stringResource(R.string.settings_appearance_section))
                CompassCard {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text(
                            text = stringResource(R.string.settings_theme_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(10.dp))
                        CompassSegmentedSwitch(
                            options = ThemeMode.entries.map { it.label },
                            selectedIndex = ThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                            onSelect = { index -> onThemeModeChange(ThemeMode.entries[index]) },
                            modifier = Modifier.fillMaxWidth(),
                            height = 42.dp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredAppear(index = 3, key = "settings-calibration"),
            ) {
                SectionLabel(stringResource(R.string.settings_calibration_section))
                CompassCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_heading_source_title),
                        value = state.headingSource.label,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_field_strength_title),
                        subtitle = stringResource(R.string.settings_field_strength_hint),
                        value = MagneticFieldMath.formatMicroTesla(state.fieldStrengthMicroTesla),
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_accuracy_title),
                        value = state.accuracy.label,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_calibration_guide_title),
                        subtitle = stringResource(R.string.settings_calibration_guide_subtitle),
                        onClick = onOpenCalibration,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredAppear(index = 4, key = "settings-about"),
            ) {
                SectionLabel(stringResource(R.string.settings_about_section))
                CompassCard {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text(
                            text = stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.settings_about_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedContentColor(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeclinationControl(declination: Float, onAdjust: (Float) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_declination_title),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.settings_declination_hint),
            style = MaterialTheme.typography.bodySmall,
            color = mutedContentColor(),
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            StepperButton(
                symbol = "-",
                enabled = declination > CompassSettings.MIN_DECLINATION,
                onClick = { onAdjust(-CompassSettings.DECLINATION_STEP) },
                description = stringResource(R.string.settings_declination_decrease),
            )
            Text(
                text = AzimuthMath.formatDeclination(declination),
                modifier = Modifier
                    .widthIn(min = 104.dp)
                    .padding(horizontal = 8.dp),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = "tnum",
                ),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            StepperButton(
                symbol = "+",
                enabled = declination < CompassSettings.MAX_DECLINATION,
                onClick = { onAdjust(CompassSettings.DECLINATION_STEP) },
                description = stringResource(R.string.settings_declination_increase),
            )
        }
    }
}

@Composable
private fun StepperButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit,
    description: String,
) {
    val colors = MaterialTheme.colorScheme
    val palette = CompassDesign.palette
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressedScale(interaction, enabled, pressedScale = 0.86f)
    val haptics = rememberCompassHaptics()
    val background by animateColorAsState(
        targetValue = if (enabled) palette.segmentTrack else colors.onSurface.copy(alpha = 0.03f),
        animationSpec = tween(CompassMotion.FAST_MS),
        label = "stepper-bg",
    )
    val content by animateColorAsState(
        targetValue = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.28f),
        animationSpec = tween(CompassMotion.FAST_MS),
        label = "stepper-fg",
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = colors.primary.copy(alpha = 0.2f)),
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics(CompassHaptic.TICK)
                    onClick()
                },
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium,
            color = content,
        )
    }
}
