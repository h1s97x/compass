package com.zenkit.compass.ui

/**
 * 主界面响应式布局规则：只做尺寸计算，不依赖 Android，便于 JVM 单测。
 * 宽度达到 [WIDE_WIDTH_DP] 时（横屏手机、折叠屏展开、平板）切换为左右双栏，否则为纵向单列。
 */
object CompassLayout {
    const val WIDE_WIDTH_DP = 600f
    const val PORTRAIT_MAX_DIAL_DP = 308f
    const val WIDE_MAX_DIAL_DP = 360f
    const val MIN_DIAL_DP = 160f
    const val PORTRAIT_SIDE_PADDING_DP = 40f
    const val WIDE_HEIGHT_RESERVE_DP = 24f

    /** 可用宽度达到 600dp 即启用双栏布局。 */
    fun isWide(widthDp: Float): Boolean = widthDp >= WIDE_WIDTH_DP

    /** 竖屏表盘边长：不超过 308dp，并给左右各留 20dp 边距，避免 320dp 窄屏溢出。 */
    fun portraitDialDp(widthDp: Float): Float {
        val available = widthDp - PORTRAIT_SIDE_PADDING_DP
        return minOf(PORTRAIT_MAX_DIAL_DP, available).coerceAtLeast(MIN_DIAL_DP)
    }

    /**
     * 双栏表盘边长：同时受左栏宽度（可用宽度 × 0.42）与内容区高度约束，
     * 横屏手机高度较矮时自动缩小，保证读数与状态卡片无需滚动即可见。
     */
    fun wideDialDp(widthDp: Float, heightDp: Float): Float {
        val byWidth = widthDp * 0.42f
        val byHeight = heightDp - WIDE_HEIGHT_RESERVE_DP
        return minOf(WIDE_MAX_DIAL_DP, byWidth, byHeight).coerceAtLeast(MIN_DIAL_DP)
    }
}
