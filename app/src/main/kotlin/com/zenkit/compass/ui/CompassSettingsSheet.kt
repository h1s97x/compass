package com.zenkit.compass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkit.compass.BuildConfig
import com.zenkit.compass.R
import com.zenkit.compass.domain.LocationPermissionStatus
import com.zenkit.compass.domain.ThemeMode
import com.zenkit.compass.ui.theme.CompassDesign
import com.zenkit.compass.ui.theme.CompassPillShape

/**
 * 设置面板（底部弹层，30dp 大圆角）：只保留普通用户可理解的少量项目——
 * 定位权限状态与隐私说明、主题、8 字校准指引、传感器诊断入口与关于。
 * 磁偏角由离线 WMM2025 自动计算，不再提供手动磁偏角、方位来源 / 磁场强度等专家参数输入。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompassSettingsSheet(
    state: CompassUiState,
    onDismiss: () -> Unit,
    onLocationPermissionAction: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenDiagnostics: () -> Unit,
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
                    .staggeredAppear(index = 1, key = "settings-location"),
            ) {
                SectionLabel(stringResource(R.string.settings_location_section))
                CompassCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_location_permission_title),
                        subtitle = stringResource(R.string.settings_location_permission_subtitle),
                        value = permissionStatusLabel(state.locationPermission),
                        onClick = onLocationPermissionAction,
                    )
                    RowDivider()
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text(
                            text = stringResource(R.string.settings_privacy_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.settings_privacy_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedContentColor(),
                        )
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
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_haptics_title),
                        subtitle = stringResource(R.string.settings_haptics_subtitle),
                        toggleState = settings.hapticsEnabled,
                        onToggleChange = onHapticsEnabledChange,
                        trailing = {
                            Switch(
                                checked = settings.hapticsEnabled,
                                onCheckedChange = null,
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredAppear(index = 3, key = "settings-support"),
            ) {
                SectionLabel(stringResource(R.string.settings_support_section))
                CompassCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_calibration_guide_title),
                        subtitle = stringResource(R.string.settings_calibration_guide_subtitle),
                        onClick = onOpenCalibration,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_diagnostics_title),
                        subtitle = stringResource(R.string.settings_diagnostics_subtitle),
                        onClick = onOpenDiagnostics,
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
private fun permissionStatusLabel(status: LocationPermissionStatus): String = when (status) {
    LocationPermissionStatus.GRANTED_FINE -> stringResource(R.string.settings_location_permission_fine)
    LocationPermissionStatus.GRANTED_COARSE -> stringResource(R.string.settings_location_permission_coarse)
    LocationPermissionStatus.NOT_GRANTED -> stringResource(R.string.settings_location_permission_not_granted)
    LocationPermissionStatus.PERMANENTLY_DENIED -> stringResource(R.string.settings_location_permission_denied)
}
