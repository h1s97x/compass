package com.zenkit.compass.domain

import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RotationVectorMathTest {

    private fun assertAzimuth(expected: Float, vector: FloatArray, tolerance: Float = 0.1f) {
        val actual = RotationVectorMath.azimuthDegrees(vector)
        assertNotNull(actual, "expected azimuth for ${vector.contentToString()}")
        assertEquals(expected, actual, tolerance, "azimuth mismatch for ${vector.contentToString()}")
    }

    private fun assertAzimuthNull(vector: FloatArray) {
        assertNull(RotationVectorMath.azimuthDegrees(vector), "expected null for ${vector.contentToString()}")
    }

    private fun quaternion(axisX: Float, axisY: Float, axisZ: Float, degrees: Float): FloatArray {
        val half = Math.toRadians(degrees.toDouble()) / 2.0
        val s = sin(half).toFloat()
        return floatArrayOf(axisX * s, axisY * s, axisZ * s, cos(half).toFloat())
    }

    @Test
    fun identityQuaternionPointsNorth() {
        assertAzimuth(0f, floatArrayOf(0f, 0f, 0f, 1f))
    }

    @Test
    fun flatYawRotationMatchesCompassHeading() {
        // 平放设备绕垂直轴旋转：朝向 = -绕 Z 轴角度。
        assertAzimuth(90f, quaternion(0f, 0f, 1f, -90f))
        assertAzimuth(180f, quaternion(0f, 0f, 1f, -180f))
        assertAzimuth(270f, quaternion(0f, 0f, 1f, -270f))
        assertAzimuth(45f, quaternion(0f, 0f, 1f, -45f))
    }

    @Test
    fun uprightDeviceUsesBackFacingDirection() {
        // 竖持面朝北：绕 X 轴 +90°。
        assertAzimuth(0f, quaternion(1f, 0f, 0f, 90f))
        // 竖持面朝东 / 面朝西：屏幕外法线（+Z）水平分量退化，改用背面法线（-Z）。
        assertAzimuth(90f, floatArrayOf(0.5f, -0.5f, -0.5f, 0.5f))
        assertAzimuth(270f, floatArrayOf(0.5f, 0.5f, 0.5f, 0.5f))
    }

    @Test
    fun mildForwardTiltKeepsTopAxisHeading() {
        // 绕 X 轴轻微后仰，顶部仍有较大水平投影，应沿用顶部方向。
        assertAzimuth(0f, quaternion(1f, 0f, 0f, 30f))
        assertAzimuth(120f, multiplyYaw(-120f, quaternion(1f, 0f, 0f, 25f)))
    }

    @Test
    fun steepTiltSwitchesToBackAxisWithoutHeadingJump() {
        // 绕 X 轴 60° 时顶部水平投影变小，自动切到背面投影，航向保持 0°。
        assertAzimuth(0f, quaternion(1f, 0f, 0f, 60f))
        assertAzimuth(0f, quaternion(1f, 0f, 0f, 88f))
    }

    @Test
    fun threeElementVectorDerivesQuaternionScalar() {
        // Android 12+ 部分设备只给 3 个元素，w 由 1 - x² - y² - z² 开方得到。
        val halfAngle = Math.toRadians(45.0)
        val s = sin(halfAngle).toFloat()
        assertAzimuth(90f, floatArrayOf(0f, 0f, -s))
        assertAzimuth(0f, floatArrayOf(0f, 0f, 0f))
    }

    @Test
    fun nonUnitQuaternionIsNormalized() {
        assertAzimuth(90f, floatArrayOf(0f, 0f, -2.1213f, 2.1213f))
        assertAzimuth(90f, floatArrayOf(0f, 0f, -0.35355f, 0.35355f))
    }

    @Test
    fun invalidInputsReturnNull() {
        assertAzimuthNull(floatArrayOf())
        assertAzimuthNull(floatArrayOf(0f, 0f))
        assertAzimuthNull(floatArrayOf(Float.NaN, 0f, 0f, 1f))
        assertAzimuthNull(floatArrayOf(0f, Float.POSITIVE_INFINITY, 0f, 1f))
        assertAzimuthNull(floatArrayOf(0f, 0f, 0f, Float.NaN))
        assertAzimuthNull(floatArrayOf(0f, 0f, 0f, 0f))
        // 3 元素向量模长超过 1 时 w² 为负，无法还原四元数。
        assertAzimuthNull(floatArrayOf(0.8f, 0.8f, 0.8f))
        // 3 元素向量模长恰好为 1 时 w = 0，无法提供完整旋转。
        assertAzimuthNull(floatArrayOf(1f, 0f, 0f))
        assertAzimuthNull(floatArrayOf(2f, 0f, 0f))
    }

    @Test
    fun extraElementsAreIgnoredAndScalarSignDoesNotChangeHeading() {
        assertAzimuth(0f, floatArrayOf(0f, 0f, 0f, 1f, 0.5f))
        assertAzimuth(90f, floatArrayOf(0f, 0f, -0.7071068f, 0.7071068f, -3f))
        // 四元数 q 与 -q 表示同一旋转。
        assertAzimuth(0f, floatArrayOf(0f, 0f, 0f, -1f))
        assertAzimuth(90f, floatArrayOf(0f, 0f, 0.7071068f, -0.7071068f))
    }

    /** 复合四元数 qYaw * qTilt：先做倾斜姿态，再整体绕世界 Z 轴旋转 yawDegrees。 */
    private fun multiplyYaw(yawDegrees: Float, q: FloatArray): FloatArray {
        val half = Math.toRadians(yawDegrees.toDouble()) / 2.0
        val yw = cos(half).toFloat()
        val yz = sin(half).toFloat()
        val x = q[0]
        val y = q[1]
        val z = q[2]
        val w = q[3]
        return floatArrayOf(
            -yz * y + yw * x,
            yz * x + yw * y,
            yw * z + yz * w,
            yw * w - yz * z,
        )
    }
}
