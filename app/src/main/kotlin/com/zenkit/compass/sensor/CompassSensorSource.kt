package com.zenkit.compass.sensor

/** 传感器可用性状态。 */
enum class SensorAvailability {
    CHECKING,
    READY,
    NO_ACCELEROMETER,
    NO_MAGNETOMETER,
    NO_SENSORS,
    ;

    val isError: Boolean
        get() = this == NO_ACCELEROMETER || this == NO_MAGNETOMETER || this == NO_SENSORS
}

/** 磁力计精度等级（映射自 SensorManager.SENSOR_STATUS_*）。 */
enum class AccuracyLevel(val label: String) {
    UNKNOWN("未知"),
    UNRELIABLE("不可靠"),
    LOW("低"),
    MEDIUM("中"),
    HIGH("高"),
    ;

    /** 需要提示用户做「8」字校准的精度等级。 */
    val needsCalibration: Boolean
        get() = this == UNRELIABLE || this == LOW

    companion object {
        // 与 android.hardware.SensorManager 常量保持一致，放在这里以便纯 JVM 单测。
        private const val STATUS_HIGH = 3
        private const val STATUS_MEDIUM = 2
        private const val STATUS_LOW = 1

        /** 0（不可靠）、-1（无接触）及其他未知值都按「不可靠」处理。 */
        fun fromSensorStatus(status: Int): AccuracyLevel = when (status) {
            STATUS_HIGH -> HIGH
            STATUS_MEDIUM -> MEDIUM
            STATUS_LOW -> LOW
            else -> UNRELIABLE
        }
    }
}

/**
 * 指南针传感器数据源抽象：对外只暴露可用性、融合前的原始读数和超时事件，
 * 具体方位角计算由 ViewModel 调用纯 Kotlin 算法完成。
 */
interface CompassSensorSource {
    interface Listener {
        fun onAvailabilityChanged(availability: SensorAvailability)

        /** [accelerometer] 与 [magnetometer] 均为长度 3 的副本数组（x, y, z）。 */
        fun onSensorData(accelerometer: FloatArray, magnetometer: FloatArray, accuracy: AccuracyLevel)

        /** 系统旋转矢量读数（x, y, z[, w]）；设备没有该传感器时不会触发。 */
        fun onRotationVector(rotationVector: FloatArray)

        /** 已注册传感器但在超时时间内没有收到任何有效数据组合。 */
        fun onDataTimeout()
    }

    var listener: Listener?

    fun start()
    fun stop()
    fun retry()
}
