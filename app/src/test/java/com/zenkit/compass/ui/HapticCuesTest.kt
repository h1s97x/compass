package com.zenkit.compass.ui

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HapticCuesTest {

    @Test
    fun triggersOnlyOnRisingEdgeOfAligned() {
        val tracker = AlignmentHapticTracker()
        assertFalse(tracker.onAligned(false))
        assertTrue(tracker.onAligned(true))
        assertFalse(tracker.onAligned(true))
        assertFalse(tracker.onAligned(false))
        assertTrue(tracker.onAligned(true))
    }

    @Test
    fun doesNotTriggerWhenStartingAligned() {
        val tracker = AlignmentHapticTracker()
        assertTrue(tracker.onAligned(true))
        assertFalse(tracker.onAligned(true))
        assertFalse(tracker.onAligned(false))
        assertTrue(tracker.onAligned(true))
    }

    @Test
    fun resetClearsAlignedState() {
        val tracker = AlignmentHapticTracker()
        assertTrue(tracker.onAligned(true))
        tracker.reset()
        assertTrue(tracker.onAligned(true))
    }
}
