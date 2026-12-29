package com.zenkit.compass.domain

import com.zenkit.compass.simulatedReadings
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AzimuthMathTest {

    private fun assertHeadingEquals(expected: Float, actual: Float?, tolerance: Float = 0.05f) {
        assertTrue(actual != null, "azimuth should not be null")
        val diff = abs(AzimuthMath.shortestDelta(expected, actual))
        assertTrue(diff <= tolerance, "expected=$expected actual=$actual diff=$diff")
    }

    @Test
    fun flatCardinalHeadingsMatchMagneticNorth() {
        val cases = listOf(
            0f to 0f,
            45f to 45f,
            90f to 90f,
            135f to 135f,
            180f to 180f,
            225f to 225f,
            270f to 270f,
            315f to 315f,
            359f to 359f,
        )
        for ((heading, expected) in cases) {
            val (accel, mag) = simulatedReadings(heading)
            assertHeadingEquals(expected, AzimuthMath.computeAzimuth(accel, mag))
        }
    }

    @Test
    fun tiltCompensationKeepsHeadingWhilePitched() {
        for (heading in listOf(0f, 30f, 45f, 90f, 180f, 270f, 330f)) {
            for (pitch in listOf(-45f, -20f, 20f, 45f)) {
                val (accel, mag) = simulatedReadings(heading, pitch)
                assertHeadingEquals(heading, AzimuthMath.computeAzimuth(accel, mag))
            }
        }
    }

    @Test
    fun degenerateInputsReturnNull() {
        val (validAccel, validMag) = simulatedReadings(30f)
        assertNull(AzimuthMath.computeAzimuth(FloatArray(3), validMag))
        assertNull(AzimuthMath.computeAzimuth(validAccel, FloatArray(3)))
        assertNull(AzimuthMath.computeAzimuth(validAccel, FloatArray(2)))
        assertNull(AzimuthMath.computeAzimuth(FloatArray(2), validMag))
        // 磁场与重力平行：没有水平分量，无法确定北向。
        assertNull(AzimuthMath.computeAzimuth(floatArrayOf(0f, 0f, 9.8f), floatArrayOf(0f, 0f, 20f)))
        // 非有限值。
        assertNull(AzimuthMath.computeAzimuth(floatArrayOf(Float.NaN, 0f, 9.8f), validMag))
        assertNull(AzimuthMath.computeAzimuth(validAccel, floatArrayOf(0f, Float.POSITIVE_INFINITY, 20f)))
    }

    @Test
    fun normalize360HandlesNegativeAndLargeAngles() {
        assertEquals(0f, AzimuthMath.normalize360(0f))
        assertEquals(270f, AzimuthMath.normalize360(-90f))
        assertEquals(350f, AzimuthMath.normalize360(-370f))
        assertEquals(10f, AzimuthMath.normalize360(370f))
        assertEquals(45f, AzimuthMath.normalize360(45f + 720f))
        assertEquals(0f, AzimuthMath.normalize360(Float.NaN))
        assertEquals(0f, AzimuthMath.normalize360(Float.NEGATIVE_INFINITY))
    }

    @Test
    fun shortestDeltaTakesShortestArc() {
        assertEquals(2f, AzimuthMath.shortestDelta(359f, 1f))
        assertEquals(-2f, AzimuthMath.shortestDelta(1f, 359f))
        assertEquals(10f, AzimuthMath.shortestDelta(350f, 0f))
        assertEquals(-10f, AzimuthMath.shortestDelta(0f, 350f))
        assertEquals(180f, abs(AzimuthMath.shortestDelta(0f, 180f)))
        assertEquals(90f, AzimuthMath.shortestDelta(0f, 90f))
        assertEquals(-90f, AzimuthMath.shortestDelta(90f, 0f))
    }

    @Test
    fun degreeFormattingRoundsAndWraps() {
        assertEquals(0, AzimuthMath.headingDegreesInt(359.6f))
        assertEquals(0, AzimuthMath.headingDegreesInt(0.4f))
        assertEquals(1, AzimuthMath.headingDegreesInt(0.6f))
        assertEquals(359, AzimuthMath.headingDegreesInt(358.6f))
        assertEquals(0, AzimuthMath.headingDegreesInt(-0.2f))
        assertEquals("0°", AzimuthMath.formatDegrees(359.7f))
        assertEquals("123°", AzimuthMath.formatDegrees(123.2f))
    }

    @Test
    fun declinationFormattingUsesSignedOneDecimal() {
        assertEquals("+6.0°", AzimuthMath.formatDeclination(6f))
        assertEquals("-5.5°", AzimuthMath.formatDeclination(-5.5f))
        assertEquals("0.0°", AzimuthMath.formatDeclination(0f))
        assertEquals("0.0°", AzimuthMath.formatDeclination(-0.0f))
        assertEquals("0.0°", AzimuthMath.formatDeclination(-0.04f))
        assertEquals("+0.1°", AzimuthMath.formatDeclination(0.06f))
        assertEquals("-0.1°", AzimuthMath.formatDeclination(-0.06f))
        assertEquals("0.0°", AzimuthMath.formatDeclination(Float.NaN))
        assertEquals("0.0°", AzimuthMath.formatDeclination(Float.POSITIVE_INFINITY))
    }

    @Test
    fun headingDegreesHandlesFullTurnsAndNonFiniteInput() {
        assertEquals(0, AzimuthMath.headingDegreesInt(360f))
        assertEquals(0, AzimuthMath.headingDegreesInt(-360f))
        assertEquals(270, AzimuthMath.headingDegreesInt(-90f))
        assertEquals(0, AzimuthMath.headingDegreesInt(Float.NaN))
        assertEquals(0, AzimuthMath.headingDegreesInt(Float.POSITIVE_INFINITY))
        assertEquals("0°", AzimuthMath.formatDegrees(Float.NaN))
    }

    @Test
    fun computeAzimuthIgnoresExtraVectorElements() {
        val (accel, mag) = simulatedReadings(135f)
        val accelExtra = accel + 99f
        val magExtra = mag + -99f
        val heading = AzimuthMath.computeAzimuth(accelExtra, magExtra)
        assertHeadingEquals(135f, heading)
    }
}
