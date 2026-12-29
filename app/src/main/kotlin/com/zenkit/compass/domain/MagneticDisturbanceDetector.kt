package com.zenkit.compass.domain

/**
 * 带迟滞的磁干扰检测器：连续 [enterStreak] 次超出正常地磁范围才判定为受干扰，
 * 连续 [exitStreak] 次回到正常范围才解除，避免读数抖动导致提示卡片闪烁。
 */
class MagneticDisturbanceDetector(
    private val minMicroTesla: Float = MagneticFieldMath.EARTH_MIN_MICROTESLA,
    private val maxMicroTesla: Float = MagneticFieldMath.EARTH_MAX_MICROTESLA,
    private val enterStreak: Int = DEFAULT_ENTER_STREAK,
    private val exitStreak: Int = DEFAULT_EXIT_STREAK,
) {
    var disturbed: Boolean = false
        private set

    private var abnormalStreak = 0
    private var normalStreak = 0

    init {
        require(minMicroTesla.isFinite() && maxMicroTesla.isFinite() && minMicroTesla < maxMicroTesla) {
            "磁场阈值范围无效"
        }
        require(enterStreak >= 1 && exitStreak >= 1) { "连续次数必须为正数" }
    }

    fun reset() {
        disturbed = false
        abnormalStreak = 0
        normalStreak = 0
    }

    /** 输入一次磁场强度读数（null 表示本次读数无效，不改变当前状态），返回是否处于干扰状态。 */
    fun update(magnitudeMicroTesla: Float?): Boolean {
        if (magnitudeMicroTesla == null || !magnitudeMicroTesla.isFinite()) return disturbed
        val abnormal = magnitudeMicroTesla < minMicroTesla || magnitudeMicroTesla > maxMicroTesla
        if (abnormal) {
            normalStreak = 0
            abnormalStreak += 1
            if (abnormalStreak >= enterStreak) disturbed = true
        } else {
            abnormalStreak = 0
            normalStreak += 1
            if (normalStreak >= exitStreak) disturbed = false
        }
        return disturbed
    }

    companion object {
        const val DEFAULT_ENTER_STREAK = 8
        const val DEFAULT_EXIT_STREAK = 4
    }
}
