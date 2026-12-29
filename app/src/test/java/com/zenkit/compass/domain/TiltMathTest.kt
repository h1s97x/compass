package com.zenkit.compass.domain

import com.zenkit.compass.simulatedReadings
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TiltMathTest {

    private fun assertTilt(reading: TiltReading?, pitch: Float, roll: Float, tolerance: Float = 0.05f) {
        assertNotNull(reading)
        assertEquals(pitch, reading.pitchDegrees, tolerance)
        assertEquals(roll, reading.rollDegrees, tolerance)
    }

    @Test
    fun flatDeviceIsLevel() {
        val tilt = TiltMath.fromAccelerometer(floatArrayOf(0f, 0f, 9.81f))
        assertTilt(tilt, 0f, 0f)
        assertTrue(tilt!!.isLevel)
    }

    @Test
    fun pitchedDeviceMatchesSimulatedReadings() {
        val (accel, _) = simulatedReadings(37f, pitchDegrees = 30f)
        val tilt = TiltMath.fromAccelerometer(accel)
        assertTilt(tilt, 30f, 0f)
        assertFalse(tilt!!.isLevel)
    }

    @Test
    fun negativePitchLowersTopSide() {
        val (accel, _) = simulatedReadings(0f, pitchDegrees = -25f)
        val tilt = TiltMath.fromAccelerometer(accel)
        assertTilt(tilt, -25f, 0f)
    }

    @Test
    fun rollIsPositiveWhenRightSideIsLower() {
        val g = 9.81f
        val roll = Math.toRadians(20.0).toFloat()
        // 右侧偏低：重力在设备 -X 方向有分量，ax < 0。
        val tilt = TiltMath.fromAccelerometer(floatArrayOf(-g * sin(roll), 0f, g * cos(roll)))
        assertTilt(tilt, 0f, 20f)
        assertTrue(tilt!!.rollDegrees > 0f)
    }

    @Test
    fun combinedPitchAndRollAreIndependent() {
        val g = 9.81f
        val pitchRad = Math.toRadians(15.0)
        val rollRad = Math.toRadians(-10.0)
        val ax = (-g * sin(rollRad)).toFloat()
        val ay = (g * sin(pitchRad)).toFloat()
        val tilt = TiltMath.fromAccelerometer(floatArrayOf(ax, ay, g))
        assertTilt(tilt, pitch = 14.52f, roll = -9.85f, tolerance = 0.1f)
    }

    @Test
    fun levelThresholdIsOneDegreeBothAxes() {
        assertTrue(TiltReading(1.0f, -1.0f).isLevel)
        assertTrue(TiltReading(-1.0f, 1.0f).isLevel)
        assertTrue(TiltReading(0f, 0.9f).isLevel)
        assertFalse(TiltReading(1.01f, 0f).isLevel)
        assertFalse(TiltReading(0f, -1.2f).isLevel)
        assertFalse(TiltReading(Float.NaN, 0f).isLevel)
    }

    @Test
    fun invalidInputsReturnNull() {
        assertNull(TiltMath.fromAccelerometer(floatArrayOf()))
        assertNull(TiltMath.fromAccelerometer(floatArrayOf(0f, 0f)))
        assertNull(TiltMath.fromAccelerometer(FloatArray(3)))
        assertNull(TiltMath.fromAccelerometer(floatArrayOf(0f, 0f, 1e-4f)))
        assertNull(TiltMath.fromAccelerometer(floatArrayOf(Float.NaN, 0f, 9.8f)))
        assertNull(TiltMath.fromAccelerometer(floatArrayOf(0f, Float.POSITIVE_INFINITY, 9.8f)))
        assertNull(TiltMath.fromAccelerometer(floatArrayOf(0f, 0f, Float.NEGATIVE_INFINITY)))
    }

    @Test
    fun extraAxesAreIgnoredAndInvertedDeviceReportsRightAngle() {
        val flat = TiltMath.fromAccelerometer(floatArrayOf(0f, 0f, 9.81f, 123f))
        assertTilt(flat, 0f, 0f)
        assertTrue(flat!!.isLevel)

        val inverted = TiltMath.fromAccelerometer(floatArrayOf(0f, 0f, -9.81f))
        assertNotNull(inverted)
        assertEquals(180f, kotlin.math.abs(inverted.pitchDegrees), 0.05f)
        assertEquals(180f, kotlin.math.abs(inverted.rollDegrees), 0.05f)
        assertFalse(inverted.isLevel)
    }

    @Test
    fun unsignedAngleFormattingRoundsAndHidesSign() {
        assertEquals("30°", TiltMath.formatUnsigned(30f))
        assertEquals("30°", TiltMath.formatUnsigned(-30.2f))
        assertEquals("12°", TiltMath.formatUnsigned(12.34f))
        assertEquals("1°", TiltMath.formatUnsigned(-0.5f))
        assertEquals("0°", TiltMath.formatUnsigned(0f))
        assertEquals("0°", TiltMath.formatUnsigned(-0.0f))
        assertEquals("0°", TiltMath.formatUnsigned(-0.04f))
        assertEquals("90°", TiltMath.formatUnsigned(-90f))
        assertEquals("--", TiltMath.formatUnsigned(null))
        assertEquals("--", TiltMath.formatUnsigned(Float.NaN))
        assertEquals("--", TiltMath.formatUnsigned(Float.POSITIVE_INFINITY))
        assertEquals("--", TiltMath.formatUnsigned(Float.NEGATIVE_INFINITY))
    }
}
