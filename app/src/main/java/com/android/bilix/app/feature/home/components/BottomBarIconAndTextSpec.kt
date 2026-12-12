package com.android.bilix.app.feature.home.components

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
 *
 * 2026-12-11：按用户要求把整条底栏压到原高度 70% 左右，图标由 28dp 收到 20dp，
 * 让描边图标与同步收小的标签保持视觉重量对齐。
 *
 * 2026-12-12：用户看真机后要求把图标与文字放大、同时收紧选中胶囊。
 * 图标由 20dp 放大回 24dp：24dp 图标 + 1dp 图文间距 + 10sp 标签行高 = 35dp，
 * 正好等于 40dp 壳内的 35dp 胶囊高度，壳高不动。
 *
 * 2026-12-13：用户要求图文再放大一档，外壳（40dp）不动。
 * 图标由 24dp 放大到 26dp；标签行盒仍按 10sp 走，字号放大到 11sp。
 * 图标 26dp + 图文间距 0dp + 标签墨迹 11sp = 37dp：选中胶囊因此由 35dp 抬到 37dp，
 * 否则胶囊圆角会切掉图标上沿与文字下沿。点击区由整条导航槽承担，未随图标缩小。
 */
internal fun resolveBottomBarIconAndTextIconSize(): Dp = 26.dp

/**
 * 「图标 + 文字」栈的图文间距：0dp。
 *
 * 26dp 图标加 10sp 标签行盒已经占满 37dp 的选中胶囊，再留 1dp 间距就把文字挤出胶囊。
 */
internal fun resolveBottomBarIconAndTextSpacing(): Dp = 0.dp

/**
 * 「图标 + 文字」栈的墨迹高度：图标 + 间距 + 标签字号。
 *
 * 字号比行盒大时字形会探出行盒，所以这里按字号算：选中胶囊按这个高度留，
 * 内容才不会被胶囊圆角切掉。
 *
 * 字号是 sp 值，实际墨迹高度要乘系统字体缩放：fontScale 超过 1.15 后字号被封顶，
 * 墨迹高度仍按封顶后的物理尺寸算（大字体下胶囊才不会切字）。
 */
internal fun resolveBottomBarIconAndTextContentHeight(fontScale: Float = 1f): Dp {
    val labelInkHeightDp = resolveBottomBarIconAndTextLabelFontSize(fontScale).value * fontScale
    return resolveBottomBarIconAndTextIconSize() +
        resolveBottomBarIconAndTextSpacing() +
        labelInkHeightDp.dp
}

/**
 * 「图标 + 文字」标签的字号：底栏专用的 11sp 基准，fontScale 超过 1.15 后封顶。
 *
 * 不再跟随主题 labelSmall，也不再复用浮动 dock 的共用函数：那个函数同时服务顶栏分栏与
 * 分区页的标签，压它会把那些入口的字号一起缩小；底栏要的是只压自己这一条。
 * 紧凑基准不随主题变化，因此不再接收 typography。
 */
internal fun resolveBottomBarIconAndTextLabelFontSize(
    fontScale: Float = 1f,
): TextUnit = resolveBottomBarDockIconAndTextLabelFontSize(fontScale = fontScale)

/** 与 [resolveBottomBarIconAndTextLabelFontSize] 配套的紧凑行高（10sp 基准），同样按 1.15 封顶。 */
internal fun resolveBottomBarIconAndTextLabelLineHeight(
    fontScale: Float = 1f,
): TextUnit = resolveBottomBarDockIconAndTextLabelLineHeight(fontScale = fontScale)

/**
 * 紧凑规格是否适用于当前导航项：只作用于普通「图标 + 文字」项。
 *
 * 皮肤底栏变体有独立规格（图标 32dp / 标签 12sp），判据与固定底栏路径一致：
 * 皮肤图标在位（skinIconPath != null）或标签带遮罩（labelScrimAlpha > 0）都不走紧凑规格。
 */
internal fun resolveBottomBarCompactIconAndTextEnabled(
    showIcon: Boolean,
    showText: Boolean,
    skinIconPath: String?,
    labelScrimAlpha: Float,
): Boolean = showIcon && showText && skinIconPath == null && labelScrimAlpha <= 0f

/** 选中态标签字重；未选中用 Regular，让未选中的一对图标和文字整体更轻。 */
internal fun resolveBottomBarIconAndTextLabelWeight(selected: Boolean): FontWeight =
    if (selected) FontWeight.SemiBold else FontWeight.Normal
