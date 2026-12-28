package com.zenkit.compass.domain

import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 方位角相关纯数学工具：不依赖 Android，可在 JVM 上直接单测。
 */
object AzimuthMath {
    private const val MIN_NORM = 1e-3f
    private const val MIN_HORIZONTAL = 1e-3f

    /** 将任意角度归一化到 [0, 360)。非有限值（NaN / Infinity）按 0 处理。 */
    fun normalize360(degrees: Float): Float {
        if (!degrees.isFinite()) return 0f
        val mod = degrees % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    /** 从 [fromDegrees] 转到 [toDegrees] 的最短有符号角度差，范围 [-180, 180]。 */
    fun shortestDelta(fromDegrees: Float, toDegrees: Float): Float {
        val from = normalize360(fromDegrees)
        val to = normalize360(toDegrees)
        var delta = to - from
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    /**
     * 融合加速度计与磁力计读数求方位角（0° = 磁北，顺时针增大）。
     *
     * 采用与 Android `SensorManager.getRotationMatrix` 相同的叉积约定：
     *  - 东向 H = 磁场 E × 重力 A
     *  - 北向 M = 重力 A × 东向 H
     *  - 方位角 = atan2(H.y, M.y)
     * 这样在手机竖握、平放或前后倾斜时都能得到倾斜补偿后的航向。
     *
     * 任一向量退化（零向量、NaN、磁场与重力几乎平行导致水平分量过小）时返回 null，
     * 由调用方判定为无效读数。
     */
    fun computeAzimuth(accelerometer: FloatArray, magnetometer: FloatArray): Float? {
        if (accelerometer.size < 3 || magnetometer.size < 3) return null
        val ax = accelerometer[0]
        val ay = accelerometer[1]
        val az = accelerometer[2]
        val ex = magnetometer[0]
        val ey = magnetometer[1]
        val ez = magnetometer[2]
        if (!ax.isFinite() || !ay.isFinite() || !az.isFinite()) return null
        if (!ex.isFinite() || !ey.isFinite() || !ez.isFinite()) return null

        val normA = sqrt(ax * ax + ay * ay + az * az)
        val normE = sqrt(ex * ex + ey * ey + ez * ez)
        if (normA < MIN_NORM || normE < MIN_NORM) return null

        // H = E × A：设备坐标系下的东向单位向量。
        var hx = ey * az - ez * ay
        var hy = ez * ax - ex * az
        var hz = ex * ay - ey * ax
        val normH = sqrt(hx * hx + hy * hy + hz * hz)
        if (normH < MIN_HORIZONTAL) return null
        hx /= normH
        hy /= normH
        hz /= normH

        // M = A × H：设备坐标系下的北向单位向量。
        val anx = ax / normA
        val any = ay / normA
        val anz = az / normA
        val my = anz * hx - anx * hz

        val azimuth = Math.toDegrees(atan2(hy.toDouble(), my.toDouble())).toFloat()
        return normalize360(azimuth)
    }

    /** 四舍五入到整数度数；359.6° 进位后回到 0°，不会显示 360°。 */
    fun headingDegreesInt(degrees: Float): Int = (normalize360(degrees) + 0.5f).toInt() % 360

    /** 实时度数文本，如 "123°"。 */
    fun formatDegrees(degrees: Float): String = "${headingDegreesInt(degrees)}°"

    /** 磁偏角文本，保留一位小数并带符号，如 "+6.0°"、"-5.5°"、"0.0°"。 */
    fun formatDeclination(degrees: Float): String {
        if (!degrees.isFinite()) return "0.0°"
        val tenths = (degrees * 10f).roundToInt()
        if (tenths == 0) return "0.0°"
        val sign = if (tenths > 0) "+" else "-"
        val absTenths = if (tenths < 0) -tenths else tenths
        return "$sign${absTenths / 10}.${absTenths % 10}°"
    }
}
