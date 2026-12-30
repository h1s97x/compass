package com.zenkit.compass.ui

import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.sensor.SensorAvailability
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CompassSensorStatusTest {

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
    fun normalReadingShowsNormalStatus() {
        assertEquals(SensorStatus.NORMAL, SensorStatusResolver.resolve(state()))
        assertEquals(
            SensorStatus.NORMAL,
            SensorStatusResolver.resolve(state(accuracy = AccuracyLevel.MEDIUM)),
        )
    }

    @Test
    fun readingStatesFollowHintPriority() {
        assertEquals(
            SensorStatus.DISTURBED,
            SensorStatusResolver.resolve(state(magneticDisturbed = true, accuracy = AccuracyLevel.LOW)),
        )
        assertEquals(
            SensorStatus.NEEDS_CALIBRATION,
            SensorStatusResolver.resolve(state(accuracy = AccuracyLevel.LOW)),
        )
        assertEquals(
            SensorStatus.NEEDS_CALIBRATION,
            SensorStatusResolver.resolve(state(accuracy = AccuracyLevel.UNRELIABLE)),
        )
    }

    @Test
    fun startupAndTimeoutStatesAreDistinguished() {
        assertEquals(
            SensorStatus.WAITING,
            SensorStatusResolver.resolve(state(hasReading = false, availability = SensorAvailability.CHECKING)),
        )
        assertEquals(
            SensorStatus.TIMED_OUT,
            SensorStatusResolver.resolve(
                state(hasReading = false, timedOut = true, availability = SensorAvailability.READY),
            ),
        )
        // 已有读数后的超时标记不再影响顶部状态。
        assertEquals(
            SensorStatus.NORMAL,
            SensorStatusResolver.resolve(state(hasReading = true, timedOut = true)),
        )
    }

    @Test
    fun abnormalAndUnavailableStatesOutrankEverything() {
        assertEquals(
            SensorStatus.DATA_ABNORMAL,
            SensorStatusResolver.resolve(
                state(dataAbnormal = true, magneticDisturbed = true, accuracy = AccuracyLevel.LOW),
            ),
        )
        assertEquals(
            SensorStatus.UNAVAILABLE,
            SensorStatusResolver.resolve(
                state(
                    availability = SensorAvailability.NO_SENSORS,
                    hasReading = false,
                    dataAbnormal = true,
                    timedOut = true,
                    magneticDisturbed = true,
                ),
            ),
        )
    }

    @Test
    fun statusTransitionsFromWaitingToLowToNormal() {
        val waiting = state(hasReading = false, accuracy = AccuracyLevel.UNKNOWN, availability = SensorAvailability.CHECKING)
        val low = state(hasReading = true, accuracy = AccuracyLevel.LOW)
        val normal = state(hasReading = true, accuracy = AccuracyLevel.HIGH)
        assertEquals(SensorStatus.WAITING, SensorStatusResolver.resolve(waiting))
        assertEquals(SensorStatus.NEEDS_CALIBRATION, SensorStatusResolver.resolve(low))
        assertEquals(SensorStatus.NORMAL, SensorStatusResolver.resolve(normal))
    }

    @Test
    fun firstValidAccuracyOnlySetsBaselineWithoutNotice() {
        val tracker = AccuracyNoticeTracker()
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
        assertNull(tracker.onState(AccuracyLevel.MEDIUM, hasReading = true))
    }

    @Test
    fun firstReadingAlreadyLowSuppressesNoticeButKeepsBaseline() {
        val tracker = AccuracyNoticeTracker()
        assertNull(tracker.onState(AccuracyLevel.LOW, hasReading = true))
        assertEquals(
            AccuracyNotice(AccuracyNoticeKind.RECOVERED, AccuracyLevel.HIGH),
            tracker.onState(AccuracyLevel.HIGH, hasReading = true),
        )
    }

    @Test
    fun degradationEmitsOnceAndDeduplicatesWhileStillLow() {
        val tracker = AccuracyNoticeTracker()
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
        assertEquals(
            AccuracyNotice(AccuracyNoticeKind.DEGRADED, AccuracyLevel.LOW),
            tracker.onState(AccuracyLevel.LOW, hasReading = true),
        )
        assertNull(tracker.onState(AccuracyLevel.LOW, hasReading = true))
        assertNull(tracker.onState(AccuracyLevel.UNRELIABLE, hasReading = true))
        assertNull(tracker.onState(AccuracyLevel.UNRELIABLE, hasReading = true))
    }

    @Test
    fun recoveryEmitsOnceWhenLeavingLowAccuracy() {
        val tracker = AccuracyNoticeTracker()
        assertNull(tracker.onState(AccuracyLevel.MEDIUM, hasReading = true))
        assertEquals(
            AccuracyNotice(AccuracyNoticeKind.DEGRADED, AccuracyLevel.LOW),
            tracker.onState(AccuracyLevel.LOW, hasReading = true),
        )
        assertEquals(
            AccuracyNotice(AccuracyNoticeKind.RECOVERED, AccuracyLevel.MEDIUM),
            tracker.onState(AccuracyLevel.MEDIUM, hasReading = true),
        )
        assertNull(tracker.onState(AccuracyLevel.MEDIUM, hasReading = true))
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
    }

    @Test
    fun noReadingAndUnknownAccuracyResetBaseline() {
        val tracker = AccuracyNoticeTracker()
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
        assertNull(tracker.onState(AccuracyLevel.LOW, hasReading = false))
        // 重新拿到首个有效读数不提示；同时基线已刷新，后续再降级会重新提示。
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
        assertEquals(
            AccuracyNotice(AccuracyNoticeKind.DEGRADED, AccuracyLevel.LOW),
            tracker.onState(AccuracyLevel.LOW, hasReading = true),
        )

        tracker.reset()
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
        assertNull(tracker.onState(AccuracyLevel.UNKNOWN, hasReading = true))
        assertNull(tracker.onState(AccuracyLevel.LOW, hasReading = true))
    }

    @Test
    fun sensorUnavailableResetsBaseline() {
        val tracker = AccuracyNoticeTracker()
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true, sensorAvailable = false))
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
        // 不可用后重新开始：首个低精度读数不提示，恢复时才提示。
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true, sensorAvailable = false))
        assertNull(tracker.onState(AccuracyLevel.LOW, hasReading = true))
        assertEquals(
            AccuracyNotice(AccuracyNoticeKind.RECOVERED, AccuracyLevel.HIGH),
            tracker.onState(AccuracyLevel.HIGH, hasReading = true),
        )
    }

    @Test
    fun resetClearsBaseline() {
        val tracker = AccuracyNoticeTracker()
        assertNull(tracker.onState(AccuracyLevel.HIGH, hasReading = true))
        tracker.reset()
        assertNull(tracker.onState(AccuracyLevel.LOW, hasReading = true))
        assertEquals(
            AccuracyNotice(AccuracyNoticeKind.RECOVERED, AccuracyLevel.HIGH),
            tracker.onState(AccuracyLevel.HIGH, hasReading = true),
        )
    }
}
