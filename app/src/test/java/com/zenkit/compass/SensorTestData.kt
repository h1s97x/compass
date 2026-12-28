package com.zenkit.compass

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 测试用传感器读数生成器：按给定航向（相对磁北顺时针）与俯仰角，计算理想设备上
 * 加速度计与磁力计应输出的三轴读数。
 *
 * 世界坐标系：X = 东，Y = 北，Z = 天；磁场取水平分量 20、垂直向下分量 40，重力 9.81。
 */
fun simulatedReadings(headingDegrees: Float, pitchDegrees: Float = 0f): Pair<FloatArray, FloatArray> {
    val horizontalField = 20.0
    val verticalField = 40.0
    val gravity = 9.81
    val yaw = headingDegrees.toDouble() * PI / 180.0
    val pitch = pitchDegrees.toDouble() * PI / 180.0

    // 设备右 / 上 / 屏幕外三轴在世界坐标中的方向（未俯仰前）。
    val right = doubleArrayOf(cos(yaw), -sin(yaw), 0.0)
    val top = doubleArrayOf(sin(yaw), cos(yaw), 0.0)
    val up = doubleArrayOf(0.0, 0.0, 1.0)

    // 绕设备右轴抬头 pitch：上轴与屏幕外轴在「上 / 天」平面内旋转。
    val topPitched = DoubleArray(3) { cos(pitch) * top[it] + sin(pitch) * up[it] }
    val zPitched = DoubleArray(3) { -sin(pitch) * top[it] + cos(pitch) * up[it] }
    val axes = listOf(right, topPitched, zPitched)

    val worldAccel = doubleArrayOf(0.0, 0.0, gravity)
    val worldMag = doubleArrayOf(0.0, horizontalField, -verticalField)

    fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]

    val accel = FloatArray(3) { dot(worldAccel, axes[it]).toFloat() }
    val mag = FloatArray(3) { dot(worldMag, axes[it]).toFloat() }
    return accel to mag
}
