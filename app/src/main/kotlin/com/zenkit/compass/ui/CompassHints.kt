package com.zenkit.compass.ui

/**
 * 主界面状态提示类型，按 [CompassHintResolver] 定义的优先级互斥展示：
 * 数据异常 > 等待数据超时 > 磁干扰告警 > 低精度校准提示 > 等待读数。
 */
enum class CompassHint {
    DATA_ABNORMAL,
    TIMED_OUT,
    MAGNETIC_DISTURBED,
    NEEDS_CALIBRATION,
    WAITING,
    NONE,
}

/** 主界面提示优先级纯逻辑：只消费 [CompassUiState] 已有字段，不依赖 Android / Compose。 */
object CompassHintResolver {
    fun resolve(state: CompassUiState): CompassHint = when {
        state.availability.isError -> CompassHint.NONE
        state.dataAbnormal -> CompassHint.DATA_ABNORMAL
        state.timedOut && !state.hasReading -> CompassHint.TIMED_OUT
        state.magneticDisturbed -> CompassHint.MAGNETIC_DISTURBED
        state.needsCalibration -> CompassHint.NEEDS_CALIBRATION
        !state.hasReading -> CompassHint.WAITING
        else -> CompassHint.NONE
    }
}
