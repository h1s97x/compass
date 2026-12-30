package com.zenkit.compass.domain

/** 应用外观主题模式（跟随系统 / 浅色 / 深色）。 */
enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
    ;

    companion object {
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/**
 * 指南针设置：仅保留普通用户可理解的主题与触感偏好。
 * 磁偏角由离线 WMM2025 根据本机定位自动计算，不再暴露手动开关或输入。
 */
data class CompassSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hapticsEnabled: Boolean = true,
) {
    fun withTheme(mode: ThemeMode): CompassSettings = copy(themeMode = mode)

    fun withHaptics(enabled: Boolean): CompassSettings = copy(hapticsEnabled = enabled)
}
