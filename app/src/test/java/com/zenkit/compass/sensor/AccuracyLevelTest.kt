package com.zenkit.compass.sensor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AccuracyLevelTest {

    @Test
    fun mapsAndroidSensorStatusConstants() {
        assertEquals(AccuracyLevel.HIGH, AccuracyLevel.fromSensorStatus(3))
        assertEquals(AccuracyLevel.MEDIUM, AccuracyLevel.fromSensorStatus(2))
        assertEquals(AccuracyLevel.LOW, AccuracyLevel.fromSensorStatus(1))
        assertEquals(AccuracyLevel.UNRELIABLE, AccuracyLevel.fromSensorStatus(0))
    }

    @Test
    fun noContactAndUnknownStatusesAreUnreliable() {
        assertEquals(AccuracyLevel.UNRELIABLE, AccuracyLevel.fromSensorStatus(-1))
        assertEquals(AccuracyLevel.UNRELIABLE, AccuracyLevel.fromSensorStatus(42))
    }

    @Test
    fun onlyLowAndUnreliableRequireCalibration() {
        assertTrue(AccuracyLevel.LOW.needsCalibration)
        assertTrue(AccuracyLevel.UNRELIABLE.needsCalibration)
        assertFalse(AccuracyLevel.MEDIUM.needsCalibration)
        assertFalse(AccuracyLevel.HIGH.needsCalibration)
        assertFalse(AccuracyLevel.UNKNOWN.needsCalibration)
    }

    @Test
    fun labelsAreChinese() {
        assertEquals("未知", AccuracyLevel.UNKNOWN.label)
        assertEquals("不可靠", AccuracyLevel.UNRELIABLE.label)
        assertEquals("低", AccuracyLevel.LOW.label)
        assertEquals("中", AccuracyLevel.MEDIUM.label)
        assertEquals("高", AccuracyLevel.HIGH.label)
    }

    @Test
    fun sensorAvailabilityMarksErrorStates() {
        assertTrue(SensorAvailability.NO_ACCELEROMETER.isError)
        assertTrue(SensorAvailability.NO_MAGNETOMETER.isError)
        assertTrue(SensorAvailability.NO_SENSORS.isError)
        assertFalse(SensorAvailability.READY.isError)
        assertFalse(SensorAvailability.CHECKING.isError)
    }
}
