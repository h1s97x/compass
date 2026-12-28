package com.zenkit.compass.domain

import kotlin.math.roundToInt

/** 应用外观主题模式（跟随系统 / 浅色 / 深色）。 */
enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色");

    companion object {
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/**
 * 指南针设置。磁偏角采用手动设置（简化方案）：
 * 真北 = 磁北 + 磁偏角，东偏为正、西偏为负，按 0.5° 步进并限制在 ±30°。
 */
data class CompassSettings(
    val trueNorthEnabled: Boolean = false,
    val declinationDegrees: Float = 0f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
) {
    /** 叠加到磁北航向得到显示航向的偏移量；仅真北模式生效。 */
    val headingOffsetDegrees: Float
        get() = if (trueNorthEnabled) declinationDegrees else 0f

    fun withTrueNorth(enabled: Boolean): CompassSettings = copy(trueNorthEnabled = enabled)

    fun withDeclination(degrees: Float): CompassSettings = copy(declinationDegrees = clampDeclination(degrees))

    fun adjustDeclination(deltaDegrees: Float): CompassSettings = withDeclination(declinationDegrees + deltaDegrees)

    fun withTheme(mode: ThemeMode): CompassSettings = copy(themeMode = mode)

    companion object {
        const val MIN_DECLINATION = -30f
        const val MAX_DECLINATION = 30f
        const val DECLINATION_STEP = 0.5f

        /** 非有限值按 0 处理；四舍五入到 0.5° 步进并限制在 [-30, 30]。 */
        fun clampDeclination(degrees: Float): Float {
            if (!degrees.isFinite()) return 0f
            val stepped = (degrees / DECLINATION_STEP).roundToInt() * DECLINATION_STEP
            return stepped.coerceIn(MIN_DECLINATION, MAX_DECLINATION)
        }
    }
}
