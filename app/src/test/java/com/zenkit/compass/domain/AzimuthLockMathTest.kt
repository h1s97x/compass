package com.zenkit.compass.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AzimuthLockMathTest {

    @Test
    fun lockNormalizesHeadingAndKeepsDirection() {
        val lock = AzimuthLockMath.lock(370f)
        assertEquals(10f, lock.targetDegrees)
        assertEquals(CompassDirection.NORTH, lock.targetDirection)
        assertFalse(lock.aligned)

        assertEquals(270f, AzimuthLockMath.lock(-90f).targetDegrees)
        assertEquals(0f, AzimuthLockMath.lock(Float.NaN).targetDegrees)
        assertEquals(0f, AzimuthLockMath.lock(Float.NEGATIVE_INFINITY).targetDegrees)
    }

    @Test
    fun deviationUsesShortestArcAcrossNorth() {
        assertEquals(10f, AzimuthLockMath.deviationDegrees(350f, 0f))
        assertEquals(-10f, AzimuthLockMath.deviationDegrees(0f, 350f))
        assertEquals(20f, AzimuthLockMath.deviationDegrees(350f, 10f))
        assertEquals(-20f, AzimuthLockMath.deviationDegrees(10f, 350f))
        assertEquals(180f, AzimuthLockMath.deviationDegrees(0f, 180f))
    }

    @Test
    fun alignmentEntersAtTwoDegreesAndExitsAfterFourDegrees() {
        val lock = AzimuthLockMath.lock(100f)
        assertFalse(AzimuthLockMath.updateAlignment(lock, 97.9f).aligned)
        assertTrue(AzimuthLockMath.updateAlignment(lock, 98f).aligned)
        assertTrue(AzimuthLockMath.updateAlignment(lock, 102f).aligned)

        val aligned = lock.copy(aligned = true)
        assertTrue(AzimuthLockMath.updateAlignment(aligned, 104f).aligned)
        assertFalse(AzimuthLockMath.updateAlignment(aligned, 104.1f).aligned)
        assertTrue(AzimuthLockMath.updateAlignment(aligned, 97.9f).aligned)
    }

    @Test
    fun alignmentHysteresisWorksAcrossZeroDegrees() {
        val lock = AzimuthLockMath.lock(359f)
        assertTrue(AzimuthLockMath.updateAlignment(lock, 0.5f).aligned)
        val aligned = lock.copy(aligned = true)
        assertTrue(AzimuthLockMath.updateAlignment(aligned, 2.5f).aligned)
        assertFalse(AzimuthLockMath.updateAlignment(aligned, 4.5f).aligned)
    }

    @Test
    fun deviationLabelFormatsDirectionAndRounds() {
        assertEquals("已对准", AzimuthLockMath.deviationLabel(0f))
        assertEquals("已对准", AzimuthLockMath.deviationLabel(0.4f))
        assertEquals("已对准", AzimuthLockMath.deviationLabel(-0.4f))
        assertEquals("偏右 1°", AzimuthLockMath.deviationLabel(0.6f))
        assertEquals("偏左 1°", AzimuthLockMath.deviationLabel(-0.6f))
        assertEquals("偏右 12°", AzimuthLockMath.deviationLabel(12.4f))
        assertEquals("偏左 180°", AzimuthLockMath.deviationLabel(-180f))
        assertEquals("已对准", AzimuthLockMath.deviationLabel(Float.NaN))
        assertEquals("已对准", AzimuthLockMath.deviationLabel(Float.POSITIVE_INFINITY))
    }
}
