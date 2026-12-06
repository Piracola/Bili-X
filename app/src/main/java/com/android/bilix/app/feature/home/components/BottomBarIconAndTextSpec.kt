package com.android.bilix.app.feature.home.components

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 「图标 + 文字」模式（bottomBarLabelMode == 0）下导航项的图标尺寸、标签字号与标签字重。
 *
 * 导航图标换成 Phosphor 之后需要重新配比：Regular 描边比原先的 Lucide 细，
 * 在 miuix 原生的 26dp 下会显得比标签轻，所以放大到 28dp 让描边图标与标签的视觉重量对齐；
 * 选中态图标是实心 Fill，标签改用 SemiBold 而不是 Bold，避免图标和文字同时过重。
 * 标签字号沿用 miuix 原生导航项的 12sp，避免改走自定义渲染后标签变小。
 * 仅图标（模式 1）与仅文字（模式 2）沿用各自的既有规格。
 */
internal fun resolveBottomBarIconAndTextIconSize(): Dp = 28.dp

/** miuix 原生导航项的标签字号（NavigationBarDefaults.LabelFontSize），自定义项沿用以免标签变小。 */
internal fun resolveBottomBarIconAndTextLabelFontSize(): TextUnit = 12.sp

/** 选中态标签字重；未选中用 Regular，让未选中的一对图标和文字整体更轻。 */
internal fun resolveBottomBarIconAndTextLabelWeight(selected: Boolean): FontWeight =
    if (selected) FontWeight.SemiBold else FontWeight.Normal
