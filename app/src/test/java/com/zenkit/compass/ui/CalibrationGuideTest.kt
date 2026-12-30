package com.zenkit.compass.ui

import com.zenkit.compass.sensor.AccuracyLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalibrationGuideTest {

    @Test
    fun stepsAdvanceFromPrepareToFigureEightToVerify() {
        val tracker = CalibrationTracker(AccuracyLevel.LOW)
        assertEquals(CalibrationStep.FIGURE_EIGHT, tracker.progress.activeStep)

        var progress = tracker.update(AccuracyLevel.LOW, magneticDisturbed = true)
        assertEquals(CalibrationStep.PREPARE, progress.activeStep)
        assertEquals(CalibrationStepState.ACTIVE, progress.stateOf(CalibrationStep.PREPARE))
        assertEquals(CalibrationStepState.PENDING, progress.stateOf(CalibrationStep.FIGURE_EIGHT))

        progress = tracker.update(AccuracyLevel.LOW, magneticDisturbed = false)
        assertEquals(CalibrationStep.FIGURE_EIGHT, progress.activeStep)
        assertEquals(CalibrationStepState.DONE, progress.stateOf(CalibrationStep.PREPARE))
        assertEquals(CalibrationStepState.ACTIVE, progress.stateOf(CalibrationStep.FIGURE_EIGHT))

        progress = tracker.update(AccuracyLevel.MEDIUM, magneticDisturbed = false)
        assertEquals(CalibrationStep.VERIFY, progress.activeStep)
        assertTrue(progress.completed)
        assertTrue(progress.improved)
        assertEquals(AccuracyLevel.LOW, progress.startAccuracy)
        assertEquals(AccuracyLevel.MEDIUM, progress.currentAccuracy)
        assertEquals(AccuracyLevel.MEDIUM, progress.bestAccuracy)
        assertEquals(CalibrationStepState.DONE, progress.stateOf(CalibrationStep.PREPARE))
        assertEquals(CalibrationStepState.DONE, progress.stateOf(CalibrationStep.FIGURE_EIGHT))
        assertEquals(CalibrationStepState.DONE, progress.stateOf(CalibrationStep.VERIFY))
    }

    @Test
    fun completionRequiresStartingUnreliableAndEndingMediumOrHigh() {
        val fromHigh = CalibrationTracker(AccuracyLevel.HIGH, initialDisturbed = false)
        assertFalse(fromHigh.progress.completed)
        assertFalse(fromHigh.update(AccuracyLevel.MEDIUM, false).completed)
        assertEquals(CalibrationStep.VERIFY, fromHigh.progress.activeStep)

        val fromUnknown = CalibrationTracker(AccuracyLevel.UNKNOWN)
        assertEquals(CalibrationStep.FIGURE_EIGHT, fromUnknown.progress.activeStep)
        assertFalse(fromUnknown.update(AccuracyLevel.UNKNOWN, false).completed)
        val recovered = fromUnknown.update(AccuracyLevel.HIGH, false)
        assertTrue(recovered.completed)
        assertTrue(recovered.improved)
        assertEquals(AccuracyLevel.UNKNOWN, recovered.startAccuracy)
    }

    @Test
    fun historyDeduplicatesAndTracksBestAccuracy() {
        val tracker = CalibrationTracker(AccuracyLevel.LOW)
        tracker.update(AccuracyLevel.LOW, false)
        tracker.update(AccuracyLevel.MEDIUM, false)
        tracker.update(AccuracyLevel.MEDIUM, false)
        tracker.update(AccuracyLevel.HIGH, false)
        val progress = tracker.update(AccuracyLevel.LOW, false)
        assertEquals(
            listOf(AccuracyLevel.LOW, AccuracyLevel.MEDIUM, AccuracyLevel.HIGH, AccuracyLevel.LOW),
            progress.accuracyHistory,
        )
        assertEquals(AccuracyLevel.HIGH, progress.bestAccuracy)
        assertFalse(progress.completed)
        assertFalse(progress.improved)
        assertEquals(CalibrationStep.FIGURE_EIGHT, progress.activeStep)
    }

    @Test
    fun historyIsCappedAtLimit() {
        val tracker = CalibrationTracker(AccuracyLevel.LOW)
        repeat(20) { index ->
            tracker.update(
                if (index % 2 == 0) AccuracyLevel.MEDIUM else AccuracyLevel.LOW,
                magneticDisturbed = false,
            )
        }
        assertEquals(CalibrationTracker.HISTORY_LIMIT, tracker.progress.accuracyHistory.size)
    }

    @Test
    fun mergeAccuracyHistoryDedupesAdjacentAcrossLists() {
        assertEquals(
            listOf(
                AccuracyLevel.UNKNOWN,
                AccuracyLevel.LOW,
                AccuracyLevel.MEDIUM,
                AccuracyLevel.HIGH,
            ),
            mergeAccuracyHistory(
                listOf(AccuracyLevel.UNKNOWN, AccuracyLevel.LOW, AccuracyLevel.MEDIUM),
                listOf(AccuracyLevel.MEDIUM, AccuracyLevel.MEDIUM, AccuracyLevel.HIGH),
            ),
        )
        assertEquals(emptyList(), mergeAccuracyHistory())
        assertEquals(emptyList(), mergeAccuracyHistory(emptyList(), emptyList()))
        assertEquals(
            listOf(AccuracyLevel.HIGH),
            mergeAccuracyHistory(emptyList(), listOf(AccuracyLevel.HIGH), emptyList()),
        )
    }

    @Test
    fun accuracyRankOrdersLevels() {
        assertTrue(
            CalibrationTracker.accuracyRank(AccuracyLevel.UNKNOWN) <
                CalibrationTracker.accuracyRank(AccuracyLevel.UNRELIABLE),
        )
        assertTrue(
            CalibrationTracker.accuracyRank(AccuracyLevel.UNRELIABLE) <
                CalibrationTracker.accuracyRank(AccuracyLevel.LOW),
        )
        assertTrue(
            CalibrationTracker.accuracyRank(AccuracyLevel.LOW) <
                CalibrationTracker.accuracyRank(AccuracyLevel.MEDIUM),
        )
        assertTrue(
            CalibrationTracker.accuracyRank(AccuracyLevel.MEDIUM) <
                CalibrationTracker.accuracyRank(AccuracyLevel.HIGH),
        )
        assertTrue(CalibrationTracker.isReliableAccuracy(AccuracyLevel.MEDIUM))
        assertTrue(CalibrationTracker.isReliableAccuracy(AccuracyLevel.HIGH))
        assertFalse(CalibrationTracker.isReliableAccuracy(AccuracyLevel.LOW))
    }
}
