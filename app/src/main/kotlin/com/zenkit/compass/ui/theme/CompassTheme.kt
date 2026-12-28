package com.zenkit.compass.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zenkit.compass.domain.ThemeMode

/** 与 ZenKit 时钟一致的 ColorOS 风格大圆角形状。 */
val CompassCardShape = RoundedCornerShape(24.dp)
val CompassLargeShape = RoundedCornerShape(28.dp)
val CompassSmallShape = RoundedCornerShape(16.dp)
val CompassPillShape = RoundedCornerShape(percent = 50)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E6BE6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF0D2C6B),
    secondary = Color(0xFF3E7BF0),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF2F3F5),
    onBackground = Color(0xFF14161A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14161A),
    surfaceVariant = Color(0xFFF4F5F7),
    onSurfaceVariant = Color(0xFF6E737C),
    outline = Color(0xFFD8DBE0),
    outlineVariant = Color(0xFFE9EBEF),
    error = Color(0xFFE5484D),
    onError = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6E9BFF),
    onPrimary = Color(0xFF0A1B3F),
    primaryContainer = Color(0xFF1D3159),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFF7FA6FF),
    onSecondary = Color(0xFF0A1B3F),
    background = Color(0xFF0E0F12),
    onBackground = Color(0xFFF1F2F5),
    surface = Color(0xFF1A1C21),
    onSurface = Color(0xFFF1F2F5),
    surfaceVariant = Color(0xFF23262C),
    onSurfaceVariant = Color(0xFF9EA3AD),
    outline = Color(0xFF3A3E47),
    outlineVariant = Color(0xFF2A2D34),
    error = Color(0xFFFF6B6F),
    onError = Color(0xFF2A0505),
)

private val CompassShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = CompassCardShape,
    extraLarge = CompassLargeShape,
)

/** 按设置解析最终是否使用深色主题。 */
@Composable
fun resolveDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** 应用级 Material 3 主题：浅灰画布 + 白色大圆角卡片 + 蓝色主色；深色模式使用对应深色配色。 */
@Composable
fun CompassTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = CompassShapes,
        content = content,
    )
}
