package com.zenkit.compass.data

import android.content.Context
import android.content.SharedPreferences
import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.ThemeMode

/** 设置持久化抽象，便于 ViewModel 在 JVM 单测中使用内存实现。 */
interface SettingsStore {
    fun load(): CompassSettings
    fun save(settings: CompassSettings)
}

/** 基于 SharedPreferences 的本地设置存储（纯离线，不上传）。 */
class SharedPreferencesSettingsStore(context: Context) : SettingsStore {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): CompassSettings = CompassSettings(
        themeMode = ThemeMode.fromName(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
    )

    override fun save(settings: CompassSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "zenkit_compass"
        const val KEY_THEME = "theme_mode"
        const val KEY_HAPTICS = "haptics_enabled"
    }
}
