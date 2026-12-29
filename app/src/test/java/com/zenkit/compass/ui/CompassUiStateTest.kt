package com.zenkit.compass.ui

import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.HeadingSource
import com.zenkit.compass.domain.LocationPermissionStatus
import com.zenkit.compass.domain.LocationStatus
import com.zenkit.compass.domain.ThemeMode
import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.sensor.SensorAvailability
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CompassUiStateTest {

    @Test
    fun defaultStateIsSafeEmptyState() {
        val state = CompassUiState()
        assertEquals(SensorAvailability.CHECKING, state.availability)
        assertFalse(state.hasReading)
        assertFalse(state.timedOut)
        assertFalse(state.dataAbnormal)
        assertEquals(0f, state.displayHeading)
        assertEquals(0f, state.normalizedHeading)
        assertEquals(0, state.headingDegrees)
        assertEquals("北", state.direction.label)
        assertEquals(AccuracyLevel.UNKNOWN, state.accuracy)
        assertEquals(HeadingSource.ACCELEROMETER_MAGNETOMETER, state.headingSource)
        assertEquals(null, state.fieldStrengthMicroTesla)
        assertFalse(state.magneticDisturbed)
        assertEquals(null, state.tilt)
        assertEquals(CompassSettings(themeMode = ThemeMode.SYSTEM), state.settings)
        assertEquals(0f, state.declinationDegrees)
        assertEquals(null, state.location)
        assertEquals(LocationStatus.IDLE, state.locationStatus)
        assertEquals(LocationPermissionStatus.NOT_GRANTED, state.locationPermission)
        assertFalse(state.needsCalibration)
        assertFalse(state.locationGranted)
    }

    @Test
    fun displayHeadingAddsDeclinationAndWrapsAcrossNorth() {
        val east = CompassUiState(
            hasReading = true,
            unwrappedMagneticHeading = 355f,
            declinationDegrees = 10f,
        )
        assertEquals(365f, east.displayHeading)
        assertEquals(5f, east.normalizedHeading)
        assertEquals(5, east.headingDegrees)
        assertEquals("北", east.direction.label)

        val west = CompassUiState(
            hasReading = true,
            unwrappedMagneticHeading = 0f,
            declinationDegrees = -12.5f,
        )
        assertEquals(-12.5f, west.displayHeading)
        assertEquals(347.5f, west.normalizedHeading)
        assertEquals(348, west.headingDegrees)
        assertEquals("北", west.direction.label)
    }

    @Test
    fun continuousHeadingCanExceedOneTurnForDialRotation() {
        val state = CompassUiState(
            hasReading = true,
            unwrappedMagneticHeading = 725f,
            declinationDegrees = -5f,
        )
        assertEquals(720f, state.displayHeading)
        assertEquals(0f, state.normalizedHeading)
        assertEquals(0, state.headingDegrees)
        assertEquals("北", state.direction.label)
    }

    @Test
    fun directionAndRoundingFollowDisplayHeading() {
        val cases = listOf(
            0f to ("北" to 0),
            44.6f to ("东北" to 45),
            90f to ("东" to 90),
            135f to ("东南" to 135),
            180f to ("南" to 180),
            225f to ("西南" to 225),
            270f to ("西" to 270),
            315f to ("西北" to 315),
            359.6f to ("北" to 0),
        )
        for ((heading, expected) in cases) {
            val state = CompassUiState(hasReading = true, unwrappedMagneticHeading = heading)
            assertEquals(expected.second, state.headingDegrees, "heading=$heading")
            assertEquals(expected.first, state.direction.label, "heading=$heading")
        }
    }

    @Test
    fun needsCalibrationRequiresReadingAndLowAccuracy() {
        assertTrue(CompassUiState(hasReading = true, accuracy = AccuracyLevel.LOW).needsCalibration)
        assertTrue(CompassUiState(hasReading = true, accuracy = AccuracyLevel.UNRELIABLE).needsCalibration)
        assertFalse(CompassUiState(hasReading = true, accuracy = AccuracyLevel.MEDIUM).needsCalibration)
        assertFalse(CompassUiState(hasReading = true, accuracy = AccuracyLevel.HIGH).needsCalibration)
        assertFalse(CompassUiState(hasReading = true, accuracy = AccuracyLevel.UNKNOWN).needsCalibration)
        // 尚未拿到有效读数前不提示校准。
        assertFalse(CompassUiState(hasReading = false, accuracy = AccuracyLevel.LOW).needsCalibration)
        assertFalse(CompassUiState(hasReading = false, accuracy = AccuracyLevel.UNRELIABLE).needsCalibration)
    }

    @Test
    fun locationGrantedFollowsPermissionStatus() {
        assertTrue(CompassUiState(locationPermission = LocationPermissionStatus.GRANTED_FINE).locationGranted)
        assertTrue(CompassUiState(locationPermission = LocationPermissionStatus.GRANTED_COARSE).locationGranted)
        assertFalse(CompassUiState(locationPermission = LocationPermissionStatus.NOT_GRANTED).locationGranted)
        assertFalse(CompassUiState(locationPermission = LocationPermissionStatus.PERMANENTLY_DENIED).locationGranted)
    }
}
