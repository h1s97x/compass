package com.zenkit.compass.domain

import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 地磁场强度与磁干扰判定纯算法。
 *
 * 地球表面地磁场总强度约 25–65 µT，这里放宽到 20–80 µT 作为正常范围；
 * 超出范围通常意味着附近有磁铁、磁吸配件、音响、金属桌面或磁力计本身异常。
 */
object MagneticFieldMath {
    const val EARTH_MIN_MICROTESLA = 20f
    const val EARTH_MAX_MICROTESLA = 80f

    /** 磁场强度（µT）；长度不足、非有限值或零向量返回 null。 */
    fun magnitudeMicroTesla(magnetometer: FloatArray): Float? {
        if (magnetometer.size < 3) return null
        val x = magnetometer[0]
        val y = magnetometer[1]
        val z = magnetometer[2]
        if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return null
        val magnitude = sqrt(x * x + y * y + z * z)
        if (!magnitude.isFinite() || magnitude <= 0f) return null
        return magnitude
    }

    /** 强度是否超出正常地磁范围；非有限值不判定为干扰。 */
    fun isDisturbed(magnitudeMicroTesla: Float): Boolean =
        magnitudeMicroTesla.isFinite() &&
            (magnitudeMicroTesla < EARTH_MIN_MICROTESLA || magnitudeMicroTesla > EARTH_MAX_MICROTESLA)

    /** 磁场强度文本，如 "44.7 µT"；无有效读数时为 "—"。 */
    fun formatMicroTesla(magnitudeMicroTesla: Float?): String {
        if (magnitudeMicroTesla == null || !magnitudeMicroTesla.isFinite() || magnitudeMicroTesla < 0f) return "—"
        if (magnitudeMicroTesla > MAX_TENTHS_FORMATTABLE) {
            // 超大数值（异常传感器或注入数据）改用浮点格式化，避免乘 10 后转 Int 溢出。
            return String.format(Locale.US, "%.1f µT", magnitudeMicroTesla)
        }
        val tenths = (magnitudeMicroTesla * 10f).roundToInt()
        return "${tenths / 10}.${tenths % 10} µT"
    }

    private const val MAX_TENTHS_FORMATTABLE = Int.MAX_VALUE / 10f
}
