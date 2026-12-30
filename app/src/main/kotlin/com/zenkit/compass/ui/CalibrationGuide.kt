package com.zenkit.compass.ui

import com.zenkit.compass.sensor.AccuracyLevel

/** 校准引导的三个阶段：远离干扰 → 画 8 字 → 确认精度恢复。 */
enum class CalibrationStep(val index: Int) {
    PREPARE(0),
    FIGURE_EIGHT(1),
    VERIFY(2),
}

/** 一次校准会话的实时进度快照。 */
data class CalibrationProgress(
    val startAccuracy: AccuracyLevel,
    val currentAccuracy: AccuracyLevel,
    val bestAccuracy: AccuracyLevel,
    val magneticDisturbed: Boolean,
    val improved: Boolean,
    val completed: Boolean,
    val accuracyHistory: List<AccuracyLevel>,
) {
    /** 当前应高亮的步骤：有磁干扰先准备，精度仍偏低则画 8 字，达到中 / 高后确认。 */
    val activeStep: CalibrationStep
        get() = when {
            magneticDisturbed -> CalibrationStep.PREPARE
            !CalibrationTracker.isReliableAccuracy(currentAccuracy) -> CalibrationStep.FIGURE_EIGHT
            else -> CalibrationStep.VERIFY
        }

    val isReliable: Boolean
        get() = CalibrationTracker.isReliableAccuracy(currentAccuracy)

    fun stateOf(step: CalibrationStep): CalibrationStepState = when {
        completed -> CalibrationStepState.DONE
        step.index < activeStep.index -> CalibrationStepState.DONE
        step == activeStep -> CalibrationStepState.ACTIVE
        else -> CalibrationStepState.PENDING
    }
}

/**
 * 合并 ViewModel 记录的精度历史与本次弹层会话历史，仅去掉相邻重复项，
 * 供校准弹层展示「精度记录：低 → 中 → 高」。
 */
fun mergeAccuracyHistory(vararg histories: List<AccuracyLevel>): List<AccuracyLevel> {
    val merged = mutableListOf<AccuracyLevel>()
    for (history in histories) {
        for (level in history) {
            if (merged.lastOrNull() != level) merged += level
        }
    }
    return merged
}

enum class CalibrationStepState {
    PENDING,
    ACTIVE,
    DONE,
}

/**
 * 校准会话进度状态机：从打开校准弹层时的初始精度起记录变化，
 * 精度由低 / 不可靠 / 未知恢复为中或高时标记完成，供弹层实时高亮步骤与展示恢复反馈。
 */
class CalibrationTracker(
    initialAccuracy: AccuracyLevel,
    initialDisturbed: Boolean = false,
) {
    private val history = mutableListOf(initialAccuracy)
    private val startAccuracy = initialAccuracy

    var progress: CalibrationProgress = snapshot(initialDisturbed)
        private set

    fun update(accuracy: AccuracyLevel, magneticDisturbed: Boolean): CalibrationProgress {
        if (history.lastOrNull() != accuracy) {
            history += accuracy
            while (history.size > HISTORY_LIMIT) history.removeAt(0)
        }
        progress = snapshot(magneticDisturbed)
        return progress
    }

    private fun snapshot(disturbed: Boolean): CalibrationProgress {
        val current = history.last()
        val best = history.maxByOrNull(::accuracyRank) ?: startAccuracy
        return CalibrationProgress(
            startAccuracy = startAccuracy,
            currentAccuracy = current,
            bestAccuracy = best,
            magneticDisturbed = disturbed,
            improved = accuracyRank(current) > accuracyRank(startAccuracy),
            completed = !isReliableAccuracy(startAccuracy) && isReliableAccuracy(current),
            accuracyHistory = history.toList(),
        )
    }

    companion object {
        const val HISTORY_LIMIT = 12

        fun isReliableAccuracy(level: AccuracyLevel): Boolean =
            level == AccuracyLevel.MEDIUM || level == AccuracyLevel.HIGH

        fun accuracyRank(level: AccuracyLevel): Int = when (level) {
            AccuracyLevel.UNKNOWN -> 0
            AccuracyLevel.UNRELIABLE -> 1
            AccuracyLevel.LOW -> 2
            AccuracyLevel.MEDIUM -> 3
            AccuracyLevel.HIGH -> 4
        }
    }
}
