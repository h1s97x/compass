package com.zenkit.compass.domain

import kotlin.math.abs

/**
 * 圆周航向平滑器。
 *
 * 维护一个「展开」的连续角度（可超过 0–360），每次把新读数按最短弧方向向目标靠拢，
 * 因此从 359° 转到 1° 时不会反向转一整圈；大角度转动（如快速转身）时自动加快跟随。
 */
class HeadingSmoother(
    private val alpha: Float = DEFAULT_ALPHA,
    private val snapThresholdDegrees: Float = DEFAULT_SNAP_THRESHOLD,
    private val snapAlpha: Float = DEFAULT_SNAP_ALPHA,
) {
    /** 最近一次输出的连续角度（未归一化），首帧为 [0, 360)。 */
    var unwrappedDegrees: Float? = null
        private set

    fun reset() {
        unwrappedDegrees = null
    }

    /** 输入原始方位角（任意实数角度），返回平滑后的连续角度。 */
    fun update(rawAzimuthDegrees: Float): Float {
        val raw = AzimuthMath.normalize360(rawAzimuthDegrees)
        val previous = unwrappedDegrees
        if (previous == null) {
            unwrappedDegrees = raw
            return raw
        }
        val delta = AzimuthMath.shortestDelta(previous, raw)
        val factor = if (abs(delta) >= snapThresholdDegrees) snapAlpha else alpha
        val next = previous + delta.coerceIn(-180f, 180f) * factor
        unwrappedDegrees = next
        return next
    }

    companion object {
        const val DEFAULT_ALPHA = 0.2f
        const val DEFAULT_SNAP_THRESHOLD = 60f
        const val DEFAULT_SNAP_ALPHA = 0.6f
    }
}
