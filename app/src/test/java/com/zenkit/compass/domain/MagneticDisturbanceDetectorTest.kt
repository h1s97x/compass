package com.zenkit.compass.domain

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MagneticDisturbanceDetectorTest {

    @Test
    fun sustainedAbnormalNeedsEnterStreak() {
        val detector = MagneticDisturbanceDetector(enterStreak = 3, exitStreak = 2)
        assertFalse(detector.update(10f))
        assertFalse(detector.update(10f))
        assertFalse(detector.disturbed)
        assertTrue(detector.update(10f))
        assertTrue(detector.disturbed)
    }

    @Test
    fun recoveryNeedsExitStreakWithHysteresis() {
        val detector = MagneticDisturbanceDetector(enterStreak = 2, exitStreak = 3)
        detector.update(100f)
        assertTrue(detector.update(100f))

        assertTrue(detector.update(40f))
        assertTrue(detector.update(40f))
        assertTrue(detector.disturbed)
        assertFalse(detector.update(40f))
        assertFalse(detector.disturbed)
    }

    @Test
    fun normalReadingResetsAbnormalStreak() {
        val detector = MagneticDisturbanceDetector(enterStreak = 2, exitStreak = 1)
        assertFalse(detector.update(100f))
        assertFalse(detector.update(40f))
        assertFalse(detector.update(100f))
        assertTrue(detector.update(100f))
    }

    @Test
    fun abnormalReadingResetsNormalStreak() {
        val detector = MagneticDisturbanceDetector(enterStreak = 1, exitStreak = 2)
        assertTrue(detector.update(100f))
        assertTrue(detector.update(40f))
        assertTrue(detector.update(100f))
        assertTrue(detector.update(40f))
        assertTrue(detector.disturbed)
        assertFalse(detector.update(40f))
        assertFalse(detector.disturbed)
    }

    @Test
    fun invalidReadingsPreserveStateAndStreaks() {
        val detector = MagneticDisturbanceDetector(enterStreak = 2, exitStreak = 2)
        assertFalse(detector.update(10f))
        assertFalse(detector.update(null))
        assertFalse(detector.update(Float.NaN))
        assertTrue(detector.update(10f))

        assertTrue(detector.update(null))
        assertTrue(detector.update(Float.POSITIVE_INFINITY))
        assertTrue(detector.update(40f))
        assertTrue(detector.update(null))
        assertFalse(detector.update(40f))
    }

    @Test
    fun rangeBoundariesAreNormalAndOutsideIsAbnormal() {
        val atMinimum = MagneticDisturbanceDetector(enterStreak = 1)
        assertFalse(atMinimum.update(MagneticFieldMath.EARTH_MIN_MICROTESLA))
        val belowMinimum = MagneticDisturbanceDetector(enterStreak = 1)
        assertTrue(belowMinimum.update(MagneticFieldMath.EARTH_MIN_MICROTESLA - 0.01f))

        val atMaximum = MagneticDisturbanceDetector(enterStreak = 1)
        assertFalse(atMaximum.update(MagneticFieldMath.EARTH_MAX_MICROTESLA))
        val aboveMaximum = MagneticDisturbanceDetector(enterStreak = 1)
        assertTrue(aboveMaximum.update(MagneticFieldMath.EARTH_MAX_MICROTESLA + 0.01f))
    }

    @Test
    fun resetClearsDisturbedStateAndStreaks() {
        val detector = MagneticDisturbanceDetector(enterStreak = 2, exitStreak = 2)
        detector.update(10f)
        assertTrue(detector.update(10f))

        detector.reset()
        assertFalse(detector.disturbed)
        assertFalse(detector.update(10f))
        assertTrue(detector.update(10f))
    }

    @Test
    fun invalidConfigurationIsRejected() {
        assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(minMicroTesla = 80f, maxMicroTesla = 20f)
        }
        assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(minMicroTesla = Float.NaN)
        }
        assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(minMicroTesla = 20f, maxMicroTesla = 20f)
        }
        assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(enterStreak = 0)
        }
        assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(exitStreak = 0)
        }
    }
}
