package com.zenkit.compass.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CompassSettingsTest {

    @Test
    fun defaultsUseSystemThemeAndHapticsEnabled() {
        val settings = CompassSettings()
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(true, settings.hapticsEnabled)
    }

    @Test
    fun withHapticsTogglesWithoutChangingTheme() {
        val updated = CompassSettings(themeMode = ThemeMode.DARK).withHaptics(false)
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertEquals(false, updated.hapticsEnabled)
        assertEquals(true, updated.withHaptics(true).hapticsEnabled)
    }

    @Test
    fun themeModeParsesByNameWithSystemFallback() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("unknown"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromName("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromName("DARK"))
        assertEquals("跟随系统", ThemeMode.SYSTEM.label)
        assertEquals("浅色", ThemeMode.LIGHT.label)
        assertEquals("深色", ThemeMode.DARK.label)

        val updated = CompassSettings().withTheme(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertEquals(ThemeMode.SYSTEM, CompassSettings().withTheme(ThemeMode.SYSTEM).themeMode)
    }
}
