package com.zenkit.compass.ui

import com.zenkit.compass.domain.AzimuthLockMath
import com.zenkit.compass.domain.AzimuthLockState
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.domain.CompassDirection
import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.GeoPoint
import com.zenkit.compass.domain.HeadingSource
import com.zenkit.compass.domain.LocationPermissionStatus
import com.zenkit.compass.domain.LocationStatus
import com.zenkit.compass.domain.TiltReading
import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.sensor.SensorAvailability

/** 指南针单页界面的完整状态，由 [CompassViewModel] 唯一持有。 */
data class CompassUiState(
    val availability: SensorAvailability = SensorAvailability.CHECKING,
    val hasReading: Boolean = false,
    val timedOut: Boolean = false,
    val dataAbnormal: Boolean = false,
    /** 磁北原始航向经平滑后的连续角度（可能超出 0–360，用于表盘平滑旋转）。 */
    val unwrappedMagneticHeading: Float = 0f,
    val accuracy: AccuracyLevel = AccuracyLevel.UNKNOWN,
    /** 最近若干次磁力计精度变化记录（按变化顺序，用于校准弹层进度与诊断）。 */
    val accuracyHistory: List<AccuracyLevel> = emptyList(),
    /** 当前航向解算来源：系统旋转矢量融合优先，缺失时回退加速度计 + 磁力计。 */
    val headingSource: HeadingSource = HeadingSource.ACCELEROMETER_MAGNETOMETER,
    /** 最近一次有效磁场强度（µT），用于诊断与磁干扰判定。 */
    val fieldStrengthMicroTesla: Float? = null,
    /** 磁场强度持续超出正常地磁范围（20–80 µT）时为 true。 */
    val magneticDisturbed: Boolean = false,
    /** 最近一次由加速度计解算的前后 / 左右倾角，用于水平仪页面。 */
    val tilt: TiltReading? = null,
    /** 是否处于竖持瞄准模式（由倾角回差判定，不涉及相机权限）。 */
    val aimModeUpright: Boolean = false,
    val settings: CompassSettings = CompassSettings(),
    /** 自动磁偏角（东偏为正，度）：由离线 WMM2025 按当前定位计算，无定位时为 0。 */
    val declinationDegrees: Float = 0f,
    /** 本机定位坐标；未授权或尚未定位时为 null。 */
    val location: GeoPoint? = null,
    val locationStatus: LocationStatus = LocationStatus.IDLE,
    val locationPermission: LocationPermissionStatus = LocationPermissionStatus.NOT_GRANTED,
    /** 方向锁定状态；未锁定时为 null。 */
    val lockState: AzimuthLockState? = null,
) {
    /** 显示航向的连续角度 = 平滑后的磁北航向 + 自动磁偏角。 */
    val displayHeading: Float
        get() = unwrappedMagneticHeading + declinationDegrees

    val normalizedHeading: Float
        get() = AzimuthMath.normalize360(displayHeading)

    val headingDegrees: Int
        get() = AzimuthMath.headingDegreesInt(displayHeading)

    val direction: CompassDirection
        get() = CompassDirection.fromAzimuth(displayHeading)

    val needsCalibration: Boolean
        get() = hasReading && accuracy.needsCalibration

    val locationGranted: Boolean
        get() = locationPermission.canLocate

    /** 当前显示航向相对锁定目标的偏离角；未锁定时为 null。 */
    val lockDeviationDegrees: Float?
        get() = lockState?.let { AzimuthLockMath.deviationDegrees(displayHeading, it.targetDegrees) }
}
