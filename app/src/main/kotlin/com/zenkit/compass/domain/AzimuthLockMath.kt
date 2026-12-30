package com.zenkit.compass.domain

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 方向锁定状态：记录锁定时的目标真北方位与当前是否已对准。
 *
 * @property targetDegrees 锁定时的显示航向（真北，[0, 360)）。
 * @property aligned 当前是否处于对准状态；进入与退出使用不同阈值形成回差。
 */
data class AzimuthLockState(
    val targetDegrees: Float,
    val aligned: Boolean = false,
) {
    val targetDirection: CompassDirection
        get() = CompassDirection.fromAzimuth(targetDegrees)
}

/**
 * 方向锁定纯逻辑：锁定目标归一化、最短夹角与对准回差（进入 ±2°、退出 ±4°），
 * 跨 0°/360° 使用 [AzimuthMath.shortestDelta]，不依赖 Android。
 */
object AzimuthLockMath {
    const val ALIGN_ENTER_DEGREES = 2f
    const val ALIGN_EXIT_DEGREES = 4f

    /** 以当前航向创建锁定目标；非法角度按 0° 处理。 */
    fun lock(headingDegrees: Float): AzimuthLockState =
        AzimuthLockState(targetDegrees = AzimuthMath.normalize360(headingDegrees))

    /** 当前航向相对目标方位的偏离角，正值表示目标在右侧（需顺时针转），范围 [-180, 180]。 */
    fun deviationDegrees(currentHeadingDegrees: Float, targetDegrees: Float): Float =
        AzimuthMath.shortestDelta(currentHeadingDegrees, targetDegrees)

    /** 根据当前航向更新对准状态：未对准时进入 ±2° 才算对准，已对准时超过 ±4° 才退出。 */
    fun updateAlignment(state: AzimuthLockState, currentHeadingDegrees: Float): AzimuthLockState {
        val deviation = abs(deviationDegrees(currentHeadingDegrees, state.targetDegrees))
        val threshold = if (state.aligned) ALIGN_EXIT_DEGREES else ALIGN_ENTER_DEGREES
        return state.copy(aligned = deviation <= threshold)
    }

    /** 偏离文本：已对准 / 偏右 x° / 偏左 x°。 */
    fun deviationLabel(deviationDegrees: Float): String {
        if (!deviationDegrees.isFinite()) return "已对准"
        val degrees = abs(deviationDegrees).roundToInt()
        if (degrees == 0) return "已对准"
        return if (deviationDegrees > 0f) "偏右 $degrees°" else "偏左 $degrees°"
    }
}
