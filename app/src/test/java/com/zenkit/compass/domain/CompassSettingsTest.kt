package com.zenkit.compass.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CompassSettingsTest {

    @Test
    fun defaultsUseMagneticNorthAndSystemTheme() {
        val settings = CompassSettings()
        assertEquals(false, settings.trueNorthEnabled)
        assertEquals(0f, settings.declinationDegrees)
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(0f, settings.headingOffsetDegrees)
    }

    @Test
    fun declinationIsClampedAndSteppedToHalfDegrees() {
        assertEquals(-30f, CompassSettings.clampDeclination(-99f))
        assertEquals(30f, CompassSettings.clampDeclination(99f))
        assertEquals(6.5f, CompassSettings.clampDeclination(6.3f))
        assertEquals(6f, CompassSettings.clampDeclination(6.2f))
        assertEquals(-5.5f, CompassSettings.clampDeclination(-5.4f))
        assertEquals(0f, CompassSettings.clampDeclination(Float.NaN))
        assertEquals(0f, CompassSettings.clampDeclination(Float.POSITIVE_INFINITY))
        assertEquals(29.5f, CompassSettings(trueNorthEnabled = true).adjustDeclination(29.7f).declinationDegrees)
    }

    @Test
    fun adjustDeclinationWalksInHalfDegreeSteps() {
        var settings = CompassSettings()
        repeat(3) { settings = settings.adjustDeclination(CompassSettings.DECLINATION_STEP) }
        assertEquals(1.5f, settings.declinationDegrees)
        settings = settings.adjustDeclination(-CompassSettings.DECLINATION_STEP)
        assertEquals(1f, settings.declinationDegrees)
    }

    @Test
    fun headingOffsetOnlyAppliesInTrueNorthMode() {
        val declination = 6.5f
        val magnetic = CompassSettings(trueNorthEnabled = false, declinationDegrees = declination)
        assertEquals(0f, magnetic.headingOffsetDegrees)

        val trueNorth = magnetic.withTrueNorth(true)
        assertEquals(declination, trueNorth.headingOffsetDegrees)

        val offAgain = trueNorth.withTrueNorth(false)
        assertEquals(0f, offAgain.headingOffsetDegrees)
        assertEquals(declination, offAgain.declinationDegrees)
    }

    @Test
    fun themeModeParsesByNameWithSystemFallback() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("unknown"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromName("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromName("DARK"))
        assertEquals("跟随系统", ThemeMode.SYSTEM.label)
        assertEquals("浅色", ThemeMode.LIGHT.label)
        assertEquals("深色", ThemeMode.DARK.label)

        val updated = CompassSettings().withTheme(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, updated.themeMode)
    }
}
