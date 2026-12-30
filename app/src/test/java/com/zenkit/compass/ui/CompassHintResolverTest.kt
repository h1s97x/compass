package com.zenkit.compass.ui

import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.sensor.SensorAvailability
import kotlin.test.Test
import kotlin.test.assertEquals

class CompassHintResolverTest {

    private fun state(
        hasReading: Boolean = true,
        accuracy: AccuracyLevel = AccuracyLevel.HIGH,
        magneticDisturbed: Boolean = false,
        dataAbnormal: Boolean = false,
        timedOut: Boolean = false,
        availability: SensorAvailability = SensorAvailability.READY,
    ) = CompassUiState(
        availability = availability,
        hasReading = hasReading,
        accuracy = accuracy,
        magneticDisturbed = magneticDisturbed,
        dataAbnormal = dataAbnormal,
        timedOut = timedOut,
    )

    @Test
    fun disturbanceShowsAlertInsteadOfCalibrationPrompt() {
        assertEquals(
            CompassHint.MAGNETIC_DISTURBED,
            CompassHintResolver.resolve(state(magneticDisturbed = true)),
        )
    }

    @Test
    fun disturbanceOutranksLowAccuracyCalibration() {
        val state = state(
            magneticDisturbed = true,
            accuracy = AccuracyLevel.LOW,
        )
        assertEquals(CompassHint.MAGNETIC_DISTURBED, CompassHintResolver.resolve(state))
    }

    @Test
    fun lowAccuracyStillShowsCalibrationWhenFieldIsNormal() {
        assertEquals(
            CompassHint.NEEDS_CALIBRATION,
            CompassHintResolver.resolve(state(accuracy = AccuracyLevel.LOW)),
        )
        assertEquals(
            CompassHint.NEEDS_CALIBRATION,
            CompassHintResolver.resolve(state(accuracy = AccuracyLevel.UNRELIABLE)),
        )
    }

    @Test
    fun abnormalDataOutranksEveryOtherHint() {
        val state = state(
            hasReading = false,
            dataAbnormal = true,
            timedOut = true,
            magneticDisturbed = true,
            accuracy = AccuracyLevel.LOW,
        )
        assertEquals(CompassHint.DATA_ABNORMAL, CompassHintResolver.resolve(state))
    }

    @Test
    fun timeoutOnlyAppliesBeforeFirstReading() {
        val timedOutWithoutReading = state(
            hasReading = false,
            timedOut = true,
            magneticDisturbed = true,
        )
        assertEquals(CompassHint.TIMED_OUT, CompassHintResolver.resolve(timedOutWithoutReading))

        val timedOutWithReading = state(hasReading = true, timedOut = true)
        assertEquals(CompassHint.NONE, CompassHintResolver.resolve(timedOutWithReading))
    }

    @Test
    fun waitingShownOnlyWhenNoHintOrReading() {
        assertEquals(
            CompassHint.WAITING,
            CompassHintResolver.resolve(state(hasReading = false, availability = SensorAvailability.CHECKING)),
        )
        // 尚无读数时即便残留低精度状态也不显示校准提示。
        assertEquals(
            CompassHint.WAITING,
            CompassHintResolver.resolve(
                state(hasReading = false, accuracy = AccuracyLevel.LOW, availability = SensorAvailability.CHECKING),
            ),
        )
    }

    @Test
    fun sensorErrorSuppressesAllMainScreenHints() {
        val state = state(
            availability = SensorAvailability.NO_MAGNETOMETER,
            hasReading = false,
            dataAbnormal = true,
            timedOut = true,
            magneticDisturbed = true,
            accuracy = AccuracyLevel.LOW,
        )
        assertEquals(CompassHint.NONE, CompassHintResolver.resolve(state))
    }

    @Test
    fun healthyReadingHasNoHint() {
        assertEquals(CompassHint.NONE, CompassHintResolver.resolve(state()))
        assertEquals(
            CompassHint.NONE,
            CompassHintResolver.resolve(state(accuracy = AccuracyLevel.MEDIUM)),
        )
        assertEquals(
            CompassHint.NONE,
            CompassHintResolver.resolve(state(accuracy = AccuracyLevel.UNKNOWN)),
        )
    }
}
