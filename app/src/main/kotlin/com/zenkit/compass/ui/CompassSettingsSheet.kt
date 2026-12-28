package com.zenkit.compass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zenkit.compass.BuildConfig
import com.zenkit.compass.R
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.ThemeMode
import com.zenkit.compass.ui.theme.CompassPillShape

/**
 * 设置面板（底部弹层）：真北开关与磁偏角步进、主题（跟随系统 / 浅色 / 深色）、
 * 当前精度与 8 字校准入口、关于说明。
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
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
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))

            SectionLabel(stringResource(R.string.settings_direction_section))
            CompassCard {
                SettingsRow(
                    title = stringResource(R.string.settings_true_north_title),
                    subtitle = stringResource(R.string.settings_true_north_subtitle),
                    onClick = { onTrueNorthChange(!settings.trueNorthEnabled) },
                    trailing = {
                        CompassSwitch(
                            checked = settings.trueNorthEnabled,
                            onCheckedChange = onTrueNorthChange,
                        )
                    },
                )
                if (settings.trueNorthEnabled) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DeclinationControl(
                        declination = settings.declinationDegrees,
                        onAdjust = onAdjustDeclination,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            SectionLabel(stringResource(R.string.settings_appearance_section))
            CompassCard {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text(
                        text = stringResource(R.string.settings_theme_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            ThemeOption(
                                mode = mode,
                                selected = mode == settings.themeMode,
                                onClick = { onThemeModeChange(mode) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            SectionLabel(stringResource(R.string.settings_calibration_section))
            CompassCard {
                SettingsRow(
                    title = stringResource(R.string.settings_accuracy_title),
                    value = state.accuracy.label,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    title = stringResource(R.string.settings_calibration_guide_title),
                    subtitle = stringResource(R.string.settings_calibration_guide_subtitle),
                    onClick = onOpenCalibration,
                )
            }
            Spacer(Modifier.height(18.dp))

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
                modifier = Modifier.width(104.dp),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = "tnum",
                ),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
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
    val background = if (enabled) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
    }
    val content = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f)
    }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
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

@Composable
private fun ThemeOption(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    }
    val content = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .clip(CompassPillShape)
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = mode.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = content,
            maxLines = 1,
        )
    }
}
