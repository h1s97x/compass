package com.zenkit.compass.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zenkit.compass.ui.theme.CompassCardShape
import com.zenkit.compass.ui.theme.CompassDesign
import com.zenkit.compass.ui.theme.CompassPillShape

val TabularNumbers: TextStyle = TextStyle(fontFeatureSettings = "tnum")

@Composable
fun mutedContentColor(): Color = CompassDesign.palette.mutedText

/** ZenKit 统一大圆角卡片：浅色 1dp 柔阴影、深色 1dp 发丝描边且无阴影。 */
@Composable
fun CompassCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = CompassDesign.palette
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CompassCardShape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (palette.isDark) 0.dp else 1.dp),
        border = if (palette.isDark) BorderStroke(1.dp, palette.cardBorder) else null,
        content = content,
    )
}

/** 实心胶囊主按钮：按压缩放 0.96 + 水波纹 + 点击触感，文本变化时交叉淡入。 */
@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressedScale(interaction, enabled, pressedScale = 0.96f)
    val haptics = rememberCompassHaptics()
    Button(
        onClick = {
            haptics(CompassHaptic.CLICK)
            onClick()
        },
        modifier = modifier
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        enabled = enabled,
        shape = CompassPillShape,
        contentPadding = PaddingValues(horizontal = 28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
        ),
        interactionSource = interaction,
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (fadeIn(tween(CompassMotion.FAST_MS)) +
                    scaleIn(tween(CompassMotion.FAST_MS), initialScale = 0.9f)) togetherWith
                    fadeOut(tween(90))
            },
            label = "primary-action-text",
        ) { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 小号胶囊按钮：`filled = true` 为主色实心，否则为强调色浅底（用于「设置」「校准指引」「知道了」等）。 */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    val palette = CompassDesign.palette
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressedScale(interaction, enabled, pressedScale = 0.93f)
    val haptics = rememberCompassHaptics()
    val containerColor = when {
        !enabled -> colors.onSurface.copy(alpha = 0.06f)
        filled -> colors.primary
        else -> palette.accentSoft
    }
    val contentColor = when {
        !enabled -> colors.onSurface.copy(alpha = 0.35f)
        filled -> colors.onPrimary
        else -> colors.primary
    }
    Box(
        modifier = modifier
            .height(38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CompassPillShape)
            .background(containerColor)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = colors.primary.copy(alpha = 0.22f)),
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics(CompassHaptic.CLICK)
                    onClick()
                },
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (fadeIn(tween(CompassMotion.FAST_MS)) +
                    scaleIn(tween(CompassMotion.FAST_MS), initialScale = 0.9f)) togetherWith
                    fadeOut(tween(90))
            },
            label = "pill-text",
        ) { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * 胶囊分段控件：选中指示块以弹簧动画滑动到目标选项，文字颜色平滑过渡，
 * 每项带单选语义（[Role.RadioButton]）与选择触感。主题切换与磁北 / 真北切换共用。
 */
@Composable
fun CompassSegmentedSwitch(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
) {
    val palette = CompassDesign.palette
    val colors = MaterialTheme.colorScheme
    val haptics = rememberCompassHaptics()
    val count = options.size.coerceAtLeast(1)
    val index = selectedIndex.coerceIn(0, count - 1)
    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(CompassPillShape)
            .background(palette.segmentTrack)
            .padding(3.dp),
    ) {
        val itemWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = itemWidth * index,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
            label = "segmentIndicator",
        )
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(itemWidth)
                .fillMaxHeight()
                .clip(CompassPillShape)
                .background(palette.segmentSelected),
        )
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { optionIndex, label ->
                val selected = optionIndex == index
                val interaction = remember(optionIndex) { MutableInteractionSource() }
                val scale = rememberPressedScale(interaction, pressedScale = 0.94f)
                val contentColor by animateColorAsState(
                    targetValue = if (selected) {
                        palette.segmentOnSelected
                    } else {
                        colors.onSurface.copy(alpha = 0.62f)
                    },
                    animationSpec = tween(CompassMotion.MEDIUM_MS),
                    label = "segmentContent",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CompassPillShape)
                        .selectable(
                            selected = selected,
                            interactionSource = interaction,
                            indication = ripple(bounded = true, color = colors.primary.copy(alpha = 0.2f)),
                            role = Role.RadioButton,
                            onClick = {
                                if (!selected) {
                                    haptics(CompassHaptic.TICK)
                                    onSelect(optionIndex)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(start = 6.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = mutedContentColor(),
    )
}

/**
 * 设置行：标题（+ 可选副标题）、右侧值文本和 / 或尾部组件；可点击时自动显示箭头。
 * 传入 [toggleState] 时整行以开关语义（[Role.Switch]）朗读并切换，尾部开关仅作视觉指示。
 */
@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    toggleState: Boolean? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val haptics = rememberCompassHaptics()
    val clickModifier = when {
        onClick == null -> Modifier
        toggleState != null -> Modifier.toggleable(
            value = toggleState,
            interactionSource = interaction,
            indication = ripple(),
            role = Role.Switch,
            onValueChange = {
                haptics(CompassHaptic.CONFIRM)
                onClick()
            },
        )
        else -> Modifier.clickable(
            interactionSource = interaction,
            indication = ripple(),
            role = Role.Button,
            onClick = {
                haptics(CompassHaptic.CLICK)
                onClick()
            },
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(clickModifier)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedContentColor(),
                )
            }
        }
        if (value != null) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.merge(TabularNumbers),
                color = mutedContentColor(),
                maxLines = 1,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        } else if (onClick != null) {
            Spacer(Modifier.width(6.dp))
            ChevronRightIcon(modifier = Modifier.width(16.dp).height(16.dp))
        }
    }
}

/** 开关：带勾选触感与可选读屏描述；[onCheckedChange] 为 null 时仅作视觉状态展示。 */
@Composable
fun CompassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val haptics = rememberCompassHaptics()
    val label = contentDescription
    // 仅作视觉展示时清空语义，避免与整行开关形成重复的读屏节点。
    val semanticsModifier = when {
        onCheckedChange == null -> Modifier.clearAndSetSemantics { }
        label != null -> Modifier.semantics { this.contentDescription = label }
        else -> Modifier
    }
    Switch(
        checked = checked,
        onCheckedChange = { next ->
            onCheckedChange?.let {
                haptics(CompassHaptic.TICK)
                it(next)
            }
        },
        modifier = modifier.then(semanticsModifier),
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

/** 卡片内分隔线：随浅色 / 深色色板变化，左右留出与正文一致的 18dp 边距。 */
@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(1.dp)
            .background(CompassDesign.palette.divider),
    )
}

/** 展开 / 收起一组行的动画容器（磁偏角区域等），带淡入淡出。 */
@Composable
fun AnimatedExpand(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(CompassMotion.MEDIUM_MS)) + fadeIn(tween(200, delayMillis = 40)),
        exit = shrinkVertically(tween(200)) + fadeOut(tween(120)),
    ) {
        content()
    }
}

/** 双层同心圆徽标：加载态、空态与异常提示的主视觉底座。 */
@Composable
fun StateBadge(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.62f)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
                content = content,
            )
        }
    }
}
