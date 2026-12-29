package com.zenkit.compass.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 加速度计倾角读数。
 *
 * @property pitchDegrees 前后倾角：设备顶部抬起为正。
 * @property rollDegrees 左右倾角：设备右侧偏低为正。
 */
data class TiltReading(
    val pitchDegrees: Float,
    val rollDegrees: Float,
) {
    /** 前后与左右倾角都在 ±1° 内视为水平。 */
    val isLevel: Boolean
        get() = abs(pitchDegrees) <= LEVEL_THRESHOLD_DEGREES && abs(rollDegrees) <= LEVEL_THRESHOLD_DEGREES

    companion object {
        const val LEVEL_THRESHOLD_DEGREES = 1.0f
    }
}

/** 加速度计倾角（水平仪）纯算法：不依赖 Android，可在 JVM 上直接单测。 */
object TiltMath {
    private const val MIN_NORM = 1e-3f

    /** 由加速度计读数求前后 / 左右倾角；长度不足、非有限值或零向量返回 null。 */
    fun fromAccelerometer(accelerometer: FloatArray): TiltReading? {
        if (accelerometer.size < 3) return null
        val ax = accelerometer[0]
        val ay = accelerometer[1]
        val az = accelerometer[2]
        if (!ax.isFinite() || !ay.isFinite() || !az.isFinite()) return null
        if (sqrt(ax * ax + ay * ay + az * az) < MIN_NORM) return null
        val pitch = Math.toDegrees(atan2(ay.toDouble(), az.toDouble())).toFloat()
        val roll = Math.toDegrees(atan2(-ax.toDouble(), az.toDouble())).toFloat()
        return TiltReading(pitchDegrees = pitch, rollDegrees = roll)
    }

    /** 带符号一位小数角度文本，如 "+12.3°"、"-0.5°"、"0.0°"；非有限值返回 "—"。 */
    fun formatSigned(degrees: Float): String {
        if (!degrees.isFinite()) return "—"
        val tenths = (degrees * 10f).roundToInt()
        if (tenths == 0) return "0.0°"
        val sign = if (tenths > 0) "+" else "-"
        val absTenths = if (tenths < 0) -tenths else tenths
        return "$sign${absTenths / 10}.${absTenths % 10}°"
    }
}
