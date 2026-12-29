package com.zenkit.compass.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** 全应用统一的动效节奏：交互反馈轻快、状态切换从容、入场不过冲。 */
object CompassMotion {
    const val FAST_MS = 150
    const val MEDIUM_MS = 260
    const val SLOW_MS = 420
    const val EMPHASIZED_MS = 520

    /** 列表 / 分区错峰入场：每项延迟步进与单段落位时长。 */
    const val STAGGER_STEP_MS = 30L
    const val STAGGER_ITEM_MS = 320

    fun <T> spatialSpring(dampingRatio: Float = 0.78f, stiffness: Float = 420f) =
        spring<T>(dampingRatio = dampingRatio, stiffness = stiffness)

    val bouncySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

enum class CompassHaptic { NONE, TICK, CLICK, CONFIRM }

/** 轻量触感反馈：TICK 用于选择切换、CLICK 用于普通点击、CONFIRM 用于开关类状态变化。 */
@Composable
fun rememberCompassHaptics(): (CompassHaptic) -> Unit {
    val view = LocalView.current
    return remember(view) { { kind -> view.performCompassHaptic(kind) } }
}

private fun View.performCompassHaptic(kind: CompassHaptic) {
    val constant = when (kind) {
        CompassHaptic.NONE -> return
        CompassHaptic.TICK -> HapticFeedbackConstants.CLOCK_TICK
        CompassHaptic.CLICK -> HapticFeedbackConstants.CONTEXT_CLICK
        CompassHaptic.CONFIRM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
    }
    runCatching { performHapticFeedback(constant) }
}

/** 按压回弹缩放：由 [MutableInteractionSource] 驱动，松手后以紧致弹簧回到原尺寸。 */
@Composable
fun rememberPressedScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 760f),
        label = "pressedScale",
    )
    return scale
}

/**
 * 带水波纹 + 按压缩放 + 触感的点击修饰符。
 * 组合顺序应为 `.clip(shape)` 之后、`.background(...)` 之前，保证缩放与水波纹都作用在整块圆角容器上。
 */
fun Modifier.clickableWithFeedback(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    haptic: CompassHaptic = CompassHaptic.CLICK,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val scale = rememberPressedScale(interactionSource, enabled, pressedScale)
    val haptics = rememberCompassHaptics()
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            enabled = enabled,
            role = role,
            onClick = {
                haptics(haptic)
                onClick()
            },
        )
}

/**
 * 首屏错峰入场：按 [index] 依次淡入并上移，只播放一次；超过 [maxAnimated] 的项直接显示，
 * 避免长列表滚动时出现延迟感。
 */
@Composable
fun Modifier.staggeredAppear(
    index: Int,
    key: Any? = index,
    maxAnimated: Int = 8,
): Modifier {
    val progress = remember(key) { Animatable(if (index >= maxAnimated) 1f else 0f) }
    LaunchedEffect(key) {
        if (index < maxAnimated && progress.value < 1f) {
            delay(index.coerceAtLeast(0) * CompassMotion.STAGGER_STEP_MS)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = CompassMotion.STAGGER_ITEM_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }
    return graphicsLayer {
        val value = progress.value
        alpha = value
        translationY = (1f - value) * 22.dp.toPx()
    }
}

/** 状态卡片切换转场：淡入 + 轻微上浮，退出快速淡出，避免内容硬切。 */
fun compassStateTransition(): ContentTransform =
    (
        fadeIn(tween(CompassMotion.MEDIUM_MS, easing = FastOutSlowInEasing)) +
            slideInVertically(
                animationSpec = tween(CompassMotion.MEDIUM_MS, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 12 },
            )
        ) togetherWith fadeOut(tween(CompassMotion.FAST_MS, easing = FastOutLinearInEasing))
