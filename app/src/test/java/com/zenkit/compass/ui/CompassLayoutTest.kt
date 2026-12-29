package com.zenkit.compass.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CompassLayoutTest {

    @Test
    fun wideLayoutStartsAt600dp() {
        assertFalse(CompassLayout.isWide(599f))
        assertTrue(CompassLayout.isWide(600f))
        assertFalse(CompassLayout.isWide(411f))
        assertTrue(CompassLayout.isWide(914f))
    }

    @Test
    fun portraitDialCapsAtDesignSizeOnRegularPhones() {
        assertEquals(308f, CompassLayout.portraitDialDp(411f))
        assertEquals(308f, CompassLayout.portraitDialDp(360f))
    }

    @Test
    fun portraitDialShrinksToFitNarrowScreens() {
        assertEquals(280f, CompassLayout.portraitDialDp(320f))
        assertEquals(240f, CompassLayout.portraitDialDp(280f))
    }

    @Test
    fun portraitDialNeverDropsBelowMinimum() {
        assertEquals(160f, CompassLayout.portraitDialDp(120f))
    }

    @Test
    fun wideDialRespectsHeightOnLandscapePhones() {
        // 横屏手机：914 × 411，内容区约 800 × 320，高度是主要约束。
        assertEquals(296f, CompassLayout.wideDialDp(800f, 320f))
        assertEquals(360f, CompassLayout.wideDialDp(1400f, 900f))
    }

    @Test
    fun wideDialClampsToMinimumOnTinyContainers() {
        assertEquals(160f, CompassLayout.wideDialDp(300f, 60f))
    }
}
