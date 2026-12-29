package com.zenkit.compass.domain

import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MagneticFieldMathTest {

    @Test
    fun magnitudeMatchesSimulatedEarthField() {
        // simulatedReadings 的磁场为 (0, 20, -40)，模长 sqrt(2000) ≈ 44.72 µT。
        val magnitude = MagneticFieldMath.magnitudeMicroTesla(floatArrayOf(0f, 20f, -40f))
        assertNotNull(magnitude)
        assertEquals(sqrt(2000f), magnitude, 0.001f)
        assertEquals("44.7 µT", MagneticFieldMath.formatMicroTesla(magnitude))
        assertFalse(MagneticFieldMath.isDisturbed(magnitude))
    }

    @Test
    fun magnitudeHandlesAxisAlignedAndArbitraryVectors() {
        assertEquals(50f, MagneticFieldMath.magnitudeMicroTesla(floatArrayOf(0f, 0f, -50f))!!, 0.001f)
        assertEquals(9.81f, MagneticFieldMath.magnitudeMicroTesla(floatArrayOf(9.81f, 0f, 0f))!!, 0.001f)
        assertEquals(5f, MagneticFieldMath.magnitudeMicroTesla(floatArrayOf(3f, 0f, 4f))!!, 0.001f)
    }

    @Test
    fun magnitudeRejectsInvalidInput() {
        assertNull(MagneticFieldMath.magnitudeMicroTesla(floatArrayOf()))
        assertNull(MagneticFieldMath.magnitudeMicroTesla(floatArrayOf(1f, 2f)))
        assertNull(MagneticFieldMath.magnitudeMicroTesla(floatArrayOf(0f, 0f, 0f)))
        assertNull(MagneticFieldMath.magnitudeMicroTesla(floatArrayOf(Float.NaN, 0f, 40f)))
        assertNull(MagneticFieldMath.magnitudeMicroTesla(floatArrayOf(0f, Float.POSITIVE_INFINITY, 40f)))
    }

    @Test
    fun disturbanceRangeIsTwentyToEightyMicroTesla() {
        assertTrue(MagneticFieldMath.isDisturbed(19.9f))
        assertTrue(MagneticFieldMath.isDisturbed(80.1f))
        assertTrue(MagneticFieldMath.isDisturbed(150f))
        assertFalse(MagneticFieldMath.isDisturbed(20f))
        assertFalse(MagneticFieldMath.isDisturbed(44.7f))
        assertFalse(MagneticFieldMath.isDisturbed(80f))
        assertFalse(MagneticFieldMath.isDisturbed(Float.NaN))
    }

    @Test
    fun formattingUsesDotDecimalAndPlaceholder() {
        assertEquals("44.7 µT", MagneticFieldMath.formatMicroTesla(44.7f))
        assertEquals("0.0 µT", MagneticFieldMath.formatMicroTesla(0f))
        assertEquals("0.0 µT", MagneticFieldMath.formatMicroTesla(-0.0f))
        assertEquals("12.0 µT", MagneticFieldMath.formatMicroTesla(12.04f))
        assertEquals("12.1 µT", MagneticFieldMath.formatMicroTesla(12.05f))
        assertEquals("—", MagneticFieldMath.formatMicroTesla(null))
        assertEquals("—", MagneticFieldMath.formatMicroTesla(Float.NaN))
        assertEquals("—", MagneticFieldMath.formatMicroTesla(Float.POSITIVE_INFINITY))
        assertEquals("—", MagneticFieldMath.formatMicroTesla(-1f))
    }

    @Test
    fun formattingDoesNotOverflowForExtremeFiniteValues() {
        assertEquals("1000000000.0 µT", MagneticFieldMath.formatMicroTesla(1e9f))
        val maxText = MagneticFieldMath.formatMicroTesla(Float.MAX_VALUE)
        assertTrue(maxText.endsWith(" µT"), "maxText=$maxText")
        assertFalse(maxText.startsWith("-"), "maxText=$maxText")
    }

    @Test
    fun detectorRequiresSustainedAbnormalReadingsBeforeFlagging() {
        val detector = MagneticDisturbanceDetector()
        repeat(MagneticDisturbanceDetector.DEFAULT_ENTER_STREAK - 1) {
            assertFalse(detector.update(150f))
        }
        assertTrue(detector.update(150f))
        assertTrue(detector.disturbed)
    }

    @Test
    fun detectorRequiresSustainedNormalReadingsBeforeClearing() {
        val detector = MagneticDisturbanceDetector()
        repeat(MagneticDisturbanceDetector.DEFAULT_ENTER_STREAK) { detector.update(5f) }
        assertTrue(detector.disturbed)

        repeat(MagneticDisturbanceDetector.DEFAULT_EXIT_STREAK - 1) {
            assertTrue(detector.update(45f))
        }
        assertFalse(detector.update(45f))
        assertFalse(detector.disturbed)
    }

    @Test
    fun briefSpikeOrBriefRecoveryDoesNotToggleState() {
        val detector = MagneticDisturbanceDetector(enterStreak = 3, exitStreak = 2)
        repeat(2) { detector.update(150f) }
        assertFalse(detector.update(45f), "短暂回到正常应打断进入计数")
        repeat(2) { detector.update(150f) }
        assertFalse(detector.disturbed)
        assertTrue(detector.update(150f))

        detector.update(45f)
        assertTrue(detector.update(150f), "单次正常读数不足以解除干扰")
        assertTrue(detector.disturbed)
    }

    @Test
    fun invalidReadingsDoNotChangeState() {
        val detector = MagneticDisturbanceDetector(enterStreak = 2, exitStreak = 2)
        assertFalse(detector.update(null))
        assertFalse(detector.update(Float.NaN))
        detector.update(150f)
        assertFalse(detector.update(null), "无效读数不应打断连续计数")
        assertTrue(detector.update(150f))
        assertTrue(detector.update(Float.NaN))
    }

    @Test
    fun resetClearsStateAndCounters() {
        val detector = MagneticDisturbanceDetector(enterStreak = 2, exitStreak = 2)
        detector.update(150f)
        detector.update(150f)
        assertTrue(detector.disturbed)

        detector.reset()
        assertFalse(detector.disturbed)
        assertFalse(detector.update(150f), "重置后应重新累计进入次数")
        assertTrue(detector.update(150f))
    }

    @Test
    fun customRangeIsValidated() {
        val detector = MagneticDisturbanceDetector(minMicroTesla = 10f, maxMicroTesla = 30f, enterStreak = 1, exitStreak = 1)
        assertTrue(detector.update(40f))
        assertFalse(detector.update(20f))
    }

    @Test
    fun detectorRejectsInvalidConfiguration() {
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(minMicroTesla = 80f, maxMicroTesla = 20f)
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(minMicroTesla = 40f, maxMicroTesla = 40f)
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(minMicroTesla = Float.NaN)
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(maxMicroTesla = Float.POSITIVE_INFINITY)
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(enterStreak = 0)
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            MagneticDisturbanceDetector(exitStreak = 0)
        }
    }

    @Test
    fun detectorBoundariesAreInclusiveAndResetDuringDisturbanceNeedsExitStreak() {
        val detector = MagneticDisturbanceDetector(enterStreak = 2, exitStreak = 2)
        assertFalse(detector.update(20f))
        assertFalse(detector.update(80f))
        assertFalse(detector.update(19.99f))
        assertTrue(detector.update(80.01f))
        assertTrue(detector.disturbed)

        assertTrue(detector.update(45f))
        detector.reset()
        assertFalse(detector.disturbed)
        assertFalse(detector.update(45f), "重置后解除计数清零，不应立刻误判")
        assertFalse(detector.update(45f))
    }
}
