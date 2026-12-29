package com.zenkit.compass.domain

import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * 系统旋转矢量（`Sensor.TYPE_ROTATION_VECTOR`）航向解算，纯 Kotlin 便于 JVM 单测。
 *
 * 旋转矢量四元数 q = (x, y, z, w) 表示设备坐标系到世界坐标系（东-北-天）的旋转，
 * 对应 Android `SensorManager.getRotationMatrixFromVector` 的矩阵元素：
 *  - R[1] = 2(xy - zw)、R[4] = 1 - 2(x² + z²)：设备 +Y（顶部）的东向 / 北向分量
 *  - R[2] = 2(xz + yw)、R[5] = 2(yz - xw)：设备 +Z（屏幕外法线）的东向 / 北向分量
 *  - R[7] = 2(yz + xw)、R[8] = 1 - 2(x² + y²)：设备 +Y / +Z 的天向分量
 *
 * 平放或轻度倾斜时取顶部方向投影；竖持时顶部接近垂直，改取背面（-Z，即用户面向）的投影，
 * 避免 `atan2(0, 0)` 退化。两个候选方向在切换阈值附近指向同一水平方位，读数保持连续。
 */
object RotationVectorMath {
    private const val MIN_NORM = 1e-4f
    private const val MIN_HORIZONTAL = 1e-4f

    /** 输入 3 或 4 个元素的旋转矢量，返回 [0, 360) 的磁北航向；非法输入返回 null。 */
    fun azimuthDegrees(rotationVector: FloatArray): Float? {
        if (rotationVector.size < 3) return null
        val x = rotationVector[0]
        val y = rotationVector[1]
        val z = rotationVector[2]
        if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return null
        val rawW = if (rotationVector.size >= 4) {
            rotationVector[3]
        } else {
            val w2 = 1f - x * x - y * y - z * z
            if (w2 <= 0f) return null
            sqrt(w2)
        }
        if (!rawW.isFinite()) return null
        val norm = sqrt(x * x + y * y + z * z + rawW * rawW)
        if (!norm.isFinite() || norm < MIN_NORM) return null
        val nx = x / norm
        val ny = y / norm
        val nz = z / norm
        val nw = rawW / norm

        val r1 = 2f * (nx * ny - nz * nw)
        val r4 = 1f - 2f * (nx * nx + nz * nz)
        val r2 = 2f * (nx * nz + ny * nw)
        val r5 = 2f * (ny * nz - nx * nw)
        val r7 = 2f * (ny * nz + nx * nw)
        val r8 = 1f - 2f * (nx * nx + ny * ny)

        val topHorizontal = 1f - r7 * r7
        val backHorizontal = 1f - r8 * r8
        return when {
            topHorizontal >= backHorizontal && topHorizontal > MIN_HORIZONTAL -> {
                AzimuthMath.normalize360(Math.toDegrees(atan2(r1, r4).toDouble()).toFloat())
            }
            backHorizontal > MIN_HORIZONTAL -> {
                AzimuthMath.normalize360(Math.toDegrees(atan2(-r2, -r5).toDouble()).toFloat())
            }
            else -> null
        }
    }
}
