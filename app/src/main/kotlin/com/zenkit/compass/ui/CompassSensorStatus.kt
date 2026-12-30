package com.zenkit.compass.ui

import com.zenkit.compass.sensor.AccuracyLevel

/** 顶部传感器状态指示类型，优先级与主界面提示卡保持一致。 */
enum class SensorStatus {
    UNAVAILABLE,
    DATA_ABNORMAL,
    TIMED_OUT,
    DISTURBED,
    NEEDS_CALIBRATION,
    WAITING,
    NORMAL,
}

/** 顶部传感器状态解析纯逻辑：只消费 [CompassUiState] 已有字段，不依赖 Android / Compose。 */
object SensorStatusResolver {
    fun resolve(state: CompassUiState): SensorStatus = when {
        state.availability.isError -> SensorStatus.UNAVAILABLE
        state.dataAbnormal -> SensorStatus.DATA_ABNORMAL
        state.timedOut && !state.hasReading -> SensorStatus.TIMED_OUT
        state.magneticDisturbed -> SensorStatus.DISTURBED
        state.needsCalibration -> SensorStatus.NEEDS_CALIBRATION
        !state.hasReading -> SensorStatus.WAITING
        else -> SensorStatus.NORMAL
    }
}

/** 精度变化提示类型：仅在「需要校准 / 恢复正常」边界变化时触发，避免健康等级间来回抖动刷屏。 */
enum class AccuracyNoticeKind {
    DEGRADED,
    RECOVERED,
}

data class AccuracyNotice(
    val kind: AccuracyNoticeKind,
    val accuracy: AccuracyLevel,
)

/**
 * 精度变化提示去重状态机：
 * - 首个有效精度只记录基线，不弹提示（低精度已有常驻校准入口）；
 * - 之后仅在低精度边界变化时各提示一次，相同或同类精度重复回调不重复提示；
 * - 无读数、传感器不可用或精度未知时清空基线，重新拿到首个有效精度后再开始比较。
 */
class AccuracyNoticeTracker {
    private var lastValidAccuracy: AccuracyLevel? = null

    fun reset() {
        lastValidAccuracy = null
    }

    fun onState(
        accuracy: AccuracyLevel,
        hasReading: Boolean,
        sensorAvailable: Boolean = true,
    ): AccuracyNotice? {
        if (!sensorAvailable || !hasReading || accuracy == AccuracyLevel.UNKNOWN) {
            lastValidAccuracy = null
            return null
        }
        val previous = lastValidAccuracy
        lastValidAccuracy = accuracy
        if (previous == null || previous == accuracy) return null
        val wasLow = previous.needsCalibration
        val isLow = accuracy.needsCalibration
        return when {
            isLow && !wasLow -> AccuracyNotice(AccuracyNoticeKind.DEGRADED, accuracy)
            !isLow && wasLow -> AccuracyNotice(AccuracyNoticeKind.RECOVERED, accuracy)
            else -> null
        }
    }
}
