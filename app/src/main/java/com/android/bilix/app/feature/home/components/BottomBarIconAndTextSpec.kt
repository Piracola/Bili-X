package com.android.bilix.app.feature.home.components

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

/**
 * 「图标 + 文字」模式（bottomBarLabelMode == 0）下导航项的图标尺寸与标签字重。
 *
 * 导航图标换成 Phosphor 之后需要重新配比：Regular 描边比原先的 Lucide 细，
 * 在 miuix 原生的 26dp 下会显得比标签轻，所以放大到 28dp 让描边图标与标签的视觉重量对齐；
 * 选中态图标是实心 Fill，标签改用 SemiBold 而不是 Bold，避免图标和文字同时过重。
 * 仅图标（模式 1）与仅文字（模式 2）沿用各自的既有规格。
 */
internal fun resolveBottomBarIconAndTextIconSize(): Dp = 28.dp

/**
 * 「图标 + 文字」标签的字号：与浮动 dock 共用同一组函数（当前主题 labelSmall +
 * fontScale 超过 1.15 后封顶）。旧实现写死 12sp 且不封顶，系统大字号下 docked 底栏
 * 会明显大于浮动 dock；改走共享函数后两条底栏一起封顶。
 */
internal fun resolveBottomBarIconAndTextLabelFontSize(
    fontScale: Float = 1f,
    typography: Typography? = null,
): TextUnit = resolveFloatingDockIconAndTextLabelFontSize(
    fontScale = fontScale,
    typography = typography
)

/** 与 [resolveBottomBarIconAndTextLabelFontSize] 配套的行高，同样按 1.15 封顶。 */
internal fun resolveBottomBarIconAndTextLabelLineHeight(
    fontScale: Float = 1f,
    typography: Typography? = null,
): TextUnit = resolveFloatingDockLabelLineHeight(
    showIcon = true,
    fontScale = fontScale,
    typography = typography
)

/** 选中态标签字重；未选中用 Regular，让未选中的一对图标和文字整体更轻。 */
internal fun resolveBottomBarIconAndTextLabelWeight(selected: Boolean): FontWeight =
    if (selected) FontWeight.SemiBold else FontWeight.Normal
