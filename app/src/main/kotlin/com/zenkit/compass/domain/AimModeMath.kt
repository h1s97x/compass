package com.zenkit.compass.domain

/**
 * 竖持瞄准模式（无相机实景）的纯姿态判定：
 * 当设备顶部明显抬起、屏幕接近竖直朝向用户时进入瞄准模式，绘制准星并以顶部指针为准；
 * 带 10° 回差避免在临界角度附近来回抖动。
 */
object AimModeMath {
    /** 进入竖持瞄准所需的最小前后倾角（度）。 */
    const val UPRIGHT_ENTER_PITCH_DEGREES = 60f

    /** 退出竖持瞄准的前后倾角阈值（度）。 */
    const val UPRIGHT_EXIT_PITCH_DEGREES = 50f

    /** 单次倾角读数是否满足进入竖持瞄准条件；读数缺失、非有限或顶部未抬起时为 false。 */
    fun isUpright(tilt: TiltReading?): Boolean {
        val pitch = tilt?.pitchDegrees ?: return false
        return pitch.isFinite() && pitch >= UPRIGHT_ENTER_PITCH_DEGREES
    }

    /** 结合当前状态按回差更新竖持瞄准标志；读数缺失或非法时直接退出。 */
    fun updateUpright(currentlyUpright: Boolean, tilt: TiltReading?): Boolean {
        val pitch = tilt?.pitchDegrees ?: return false
        if (!pitch.isFinite()) return false
        val threshold = if (currentlyUpright) UPRIGHT_EXIT_PITCH_DEGREES else UPRIGHT_ENTER_PITCH_DEGREES
        return pitch >= threshold
    }
}
