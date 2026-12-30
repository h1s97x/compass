package com.zenkit.compass.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.compass.domain.ThemeMode

/** 与 ZenKit ColorOS 17 风格一致的大圆角形状：卡片 26dp、大卡片 / 弹层 30dp、小控件 16dp、胶囊形。 */
val CompassCardShape = RoundedCornerShape(26.dp)
val CompassLargeShape = RoundedCornerShape(30.dp)
val CompassSmallShape = RoundedCornerShape(16.dp)
val CompassPillShape = RoundedCornerShape(percent = 50)

/**
 * Material 3 [androidx.compose.material3.ColorScheme] 没有语义槽位的扩展色板：
 * 页面渐变背景、卡片描边 / 阴影、次级文字、分隔线、分段控件轨道、表盘底座层次等。
 */
@Immutable
data class CompassPalette(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val card: Color,
    val cardBorder: Color,
    val mutedText: Color,
    val divider: Color,
    val track: Color,
    val accentSoft: Color,
    val errorSoft: Color,
    val segmentTrack: Color,
    val segmentSelected: Color,
    val segmentOnSelected: Color,
    val dialFaceCenter: Color,
    val dialFaceEdge: Color,
    val dialRing: Color,
    val dialHalo: Color,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E6BE6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1EBFF),
    onPrimaryContainer = Color(0xFF0D2C6B),
    secondary = Color(0xFF4C82F0),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF2F3F6),
    onBackground = Color(0xFF121418),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121418),
    surfaceVariant = Color(0xFFF2F4F7),
    onSurfaceVariant = Color(0xFF6C7280),
    outline = Color(0xFFD9DCE3),
    outlineVariant = Color(0xFFEAECF0),
    error = Color(0xFFE5484D),
    onError = Color(0xFFFFFFFF),
    // 显式补齐全部中性 / 反色槽位，避免 Material 默认紫灰泄入弹层、分段控件与对话框。
    surfaceTint = Color(0xFF2E6BE6),
    inverseSurface = Color(0xFF2B2F37),
    inverseOnSurface = Color(0xFFF2F3F6),
    inversePrimary = Color(0xFF79A2FF),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE6E8EE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFBFC),
    surfaceContainer = Color(0xFFF5F6F9),
    surfaceContainerHigh = Color(0xFFEFF1F5),
    surfaceContainerHighest = Color(0xFFE9ECF1),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF79A2FF),
    onPrimary = Color(0xFF0A1B3F),
    primaryContainer = Color(0xFF1C3059),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFF8FB0FF),
    onSecondary = Color(0xFF0A1B3F),
    background = Color(0xFF0D0F13),
    onBackground = Color(0xFFF2F3F6),
    surface = Color(0xFF17191F),
    onSurface = Color(0xFFF2F3F6),
    surfaceVariant = Color(0xFF22252D),
    onSurfaceVariant = Color(0xFF9AA0AC),
    outline = Color(0xFF3A3F4B),
    outlineVariant = Color(0xFF262A33),
    error = Color(0xFFFF6B6F),
    onError = Color(0xFF2A0505),
    surfaceTint = Color(0xFF79A2FF),
    inverseSurface = Color(0xFFE6E8EE),
    inverseOnSurface = Color(0xFF17191F),
    inversePrimary = Color(0xFF2E6BE6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2A2E38),
    surfaceDim = Color(0xFF0B0D11),
    surfaceContainerLowest = Color(0xFF0A0C10),
    surfaceContainerLow = Color(0xFF14161B),
    surfaceContainer = Color(0xFF17191F),
    surfaceContainerHigh = Color(0xFF1E2128),
    surfaceContainerHighest = Color(0xFF262A33),
)

private val LightPalette = CompassPalette(
    isDark = false,
    backgroundTop = Color(0xFFF7F8FA),
    backgroundBottom = Color(0xFFEDEFF3),
    card = Color(0xFFFFFFFF),
    cardBorder = Color(0x00000000),
    mutedText = Color(0x99121418),
    divider = Color(0xFFEDEFF3),
    track = Color(0x14121418),
    accentSoft = Color(0x1F2E6BE6),
    errorSoft = Color(0x1AE5484D),
    segmentTrack = Color(0xFFF0F1F5),
    segmentSelected = Color(0xFF2E6BE6),
    segmentOnSelected = Color(0xFFFFFFFF),
    dialFaceCenter = Color(0xFFFFFFFF),
    dialFaceEdge = Color(0xFFE9F0FE),
    dialRing = Color(0xFFE1E6EF),
    dialHalo = Color(0x0F2E6BE6),
)

private val DarkPalette = CompassPalette(
    isDark = true,
    backgroundTop = Color(0xFF101217),
    backgroundBottom = Color(0xFF08090C),
    card = Color(0xFF17191F),
    cardBorder = Color(0xFF262A33),
    mutedText = Color(0x99A3A9B5),
    divider = Color(0xFF242831),
    track = Color(0x1FFFFFFF),
    accentSoft = Color(0x3379A2FF),
    errorSoft = Color(0x29FF6B6F),
    segmentTrack = Color(0xFF1E2128),
    segmentSelected = Color(0xFF79A2FF),
    segmentOnSelected = Color(0xFF0A1B3F),
    dialFaceCenter = Color(0xFF1B1E25),
    dialFaceEdge = Color(0xFF16223C),
    dialRing = Color(0xFF2A2E38),
    dialHalo = Color(0x1479A2FF),
)

/** 面向中文界面的字号层级：30sp 大标题到 11sp 标签，数字统一用等宽数字。 */
private val CompassTypography = Typography(
    headlineMedium = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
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

/** 应用级 Material 3 主题：浅灰蓝渐变画布 + 白色大圆角卡片 + 蓝色主色；深色使用对应深色色板与发丝描边。 */
@Composable
fun CompassTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalCompassPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            shapes = CompassShapes,
            typography = CompassTypography,
            content = content,
        )
    }
}

val LocalCompassPalette = staticCompositionLocalOf { LightPalette }

/** 扩展色板访问入口：`CompassDesign.palette.dialFaceEdge`。 */
object CompassDesign {
    val palette: CompassPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalCompassPalette.current
}

/**
 * 深色玻璃质感表盘 / 水平仪 / 底部胶囊 Tab 的固定配色（对齐系统指南针截图），
 * 不随浅色 / 深色主题切换，保证主视觉层次稳定。
 */
object CompassGlass {
    val FaceHighlight = Color(0xFF2B303A)
    val FaceCenter = Color(0xFF1D2129)
    val FaceEdge = Color(0xFF0D0F13)
    val Ring = Color(0x47FFFFFF)
    val RingSoft = Color(0x1FFFFFFF)
    val Halo = Color(0x14FFFFFF)
    val TickMinor = Color(0x59FFFFFF)
    val TickMajor = Color(0xD9FFFFFF)
    val Label = Color(0xFFF2F3F6)
    val Orange = Color(0xFFFF8A3D)
    val OrangeGlow = Color(0x4DFF8A3D)
    val TabTrack = Color(0xFF1B1E24)
    val TabSelected = Color(0xFF3D424D)
    val TabSelectedText = Color(0xFFFFFFFF)
    val TabIdleText = Color(0xB3FFFFFF)
    val GearContainer = Color(0xFF1E222A)
    val GearIcon = Color(0xFFF2F3F6)
    val LockTarget = Color(0xFF5AA9FF)
    val LockAligned = Color(0xFF4ADE80)
}
