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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkit.compass.R
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.domain.LocationStatus
import com.zenkit.compass.domain.MagneticFieldMath
import com.zenkit.compass.ui.theme.CompassDesign
import com.zenkit.compass.ui.theme.CompassPillShape

/**
 * 传感器诊断弹层（次级位置）：展示方位来源、磁场强度与状态、传感器精度、
 * 自动磁偏角与定位状态，不提供任何专家参数输入，只读展示。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompassDiagnosticsSheet(
    state: CompassUiState,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = CompassDesign.palette
    val handleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
    val declinationText = if (state.location != null) {
        stringResource(
            R.string.diagnostics_declination_value,
            AzimuthMath.formatDeclination(state.declinationDegrees),
        )
    } else {
        stringResource(R.string.diagnostics_declination_pending)
    }
    val fieldStateText = when {
        state.fieldStrengthMicroTesla == null -> stringResource(R.string.diagnostics_field_state_unknown)
        state.magneticDisturbed -> stringResource(R.string.diagnostics_field_state_disturbed)
        else -> stringResource(R.string.diagnostics_field_state_normal)
    }
    val locationStatusText = when (state.locationStatus) {
        LocationStatus.IDLE -> stringResource(R.string.diagnostics_location_idle)
        LocationStatus.LOCATING -> stringResource(R.string.diagnostics_location_locating)
        LocationStatus.AVAILABLE -> stringResource(R.string.diagnostics_location_available)
        LocationStatus.UNAVAILABLE -> stringResource(R.string.diagnostics_location_unavailable)
    }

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
                text = stringResource(R.string.diagnostics_title),
                modifier = Modifier.staggeredAppear(index = 0, key = "diagnostics-title"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredAppear(index = 1, key = "diagnostics-sensor"),
            ) {
                SectionLabel(stringResource(R.string.diagnostics_sensor_section))
                CompassCard {
                    SettingsRow(
                        title = stringResource(R.string.diagnostics_heading_source),
                        value = state.headingSource.label,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.diagnostics_field_strength),
                        subtitle = stringResource(R.string.diagnostics_field_hint),
                        value = MagneticFieldMath.formatMicroTesla(state.fieldStrengthMicroTesla),
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.diagnostics_field_state),
                        value = fieldStateText,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.diagnostics_accuracy),
                        value = state.accuracy.label,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredAppear(index = 2, key = "diagnostics-location"),
            ) {
                SectionLabel(stringResource(R.string.diagnostics_location_section))
                CompassCard {
                    SettingsRow(
                        title = stringResource(R.string.diagnostics_declination),
                        value = declinationText,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.diagnostics_location_status),
                        value = locationStatusText,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredAppear(index = 3, key = "diagnostics-close"),
                contentAlignment = Alignment.CenterEnd,
            ) {
                PillButton(
                    text = stringResource(R.string.action_ok),
                    onClick = onDismiss,
                    filled = true,
                )
            }
        }
    }
}
