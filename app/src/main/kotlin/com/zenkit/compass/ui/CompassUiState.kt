package com.zenkit.compass.ui

import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.domain.CompassDirection
import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.HeadingSource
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
    /** 当前航向解算来源：系统旋转矢量融合优先，缺失时回退加速度计 + 磁力计。 */
    val headingSource: HeadingSource = HeadingSource.ACCELEROMETER_MAGNETOMETER,
    /** 最近一次有效磁场强度（µT），用于磁干扰提示与设置展示。 */
    val fieldStrengthMicroTesla: Float? = null,
    /** 磁场强度持续超出正常地磁范围（20–80 µT）时为 true。 */
    val magneticDisturbed: Boolean = false,
    /** 最近一次由加速度计解算的前后 / 左右倾角，用于水平仪卡片。 */
    val tilt: TiltReading? = null,
    val settings: CompassSettings = CompassSettings(),
) {
    /** 显示航向的连续角度 = 平滑后的磁北航向 + 真北修正偏移。 */
    val displayHeading: Float
        get() = unwrappedMagneticHeading + settings.headingOffsetDegrees

    val normalizedHeading: Float
        get() = AzimuthMath.normalize360(displayHeading)

    val headingDegrees: Int
        get() = AzimuthMath.headingDegreesInt(displayHeading)

    val direction: CompassDirection
        get() = CompassDirection.fromAzimuth(displayHeading)

    val needsCalibration: Boolean
        get() = hasReading && accuracy.needsCalibration
}
