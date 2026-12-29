package com.zenkit.compass.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CompassSettingsTest {

    @Test
    fun defaultsUseSystemThemeOnly() {
        val settings = CompassSettings()
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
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
