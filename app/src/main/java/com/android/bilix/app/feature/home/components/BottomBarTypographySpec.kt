package com.android.bilix.app.feature.home.components

import androidx.compose.material3.Typography
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * Dock 标签的行盒策略：行盒贴近字形，等宽槽位的测量不随所选字体漂移。
 * Tight 模式下，行高小于字体度量时行盒仍按行高收紧（沿用既有槽位测量），
 * 行高大于度量时首末行不再保留行高带来的额外留白。
 *
 * 注意：Compose 官方对 Mode.Tight 的说明是「请求的行高小于字体度量时该行会被裁切」，
 * 所以用这套行盒策略的标签必须让行高不小于字号，否则字形会被削顶削底。
 */
internal val DockLabelLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
    mode = LineHeightStyle.Mode.Tight,
)

/**
 * Dock 槽宽由容器宽度均分,不随系统字体缩放放宽;sp 字号却会随 fontScale 放大,
 * 因此标签渲染尺寸在 fontScale 超过 [DOCK_LABEL_FONT_SCALE_CAP] 后封顶
 * (与 TopBar 的 resolveMd3TopTabLayoutVisibleSlots 采用同一 1.15 阈值策略)。
 */
internal const val DOCK_LABEL_FONT_SCALE_CAP = 1.15f

/** 返回 Dock 标签的 TextUnit:fontScale ≤ cap 时等于基准值,超过后按反比抵消放大。 */
private fun dockLabelSp(baseSp: Float, fontScale: Float): TextUnit {
    val safeFontScale = fontScale.coerceAtLeast(0.01f)
    val cappedScale = safeFontScale.coerceAtMost(DOCK_LABEL_FONT_SCALE_CAP)
    return (baseSp * cappedScale / safeFontScale).sp
}

/**
 * 固定物理上限的 sp 值：系统字体缩放只在下限时生效，超过上限按上限给值（物理尺寸不再变大）。
 *
 * 底栏是固定高度布局：图标 25dp + 行盒 11dp = 36dp，选中胶囊仍是基线的 35dp。
 * 文字物理尺寸若继续跟着系统大字体涨，内容就会被挤出胶囊，所以这里用绝对上限而不是比例上限。
 */
private fun dockLabelSpWithPhysicalCap(baseDp: Float, fontScale: Float): TextUnit {
    val safeFontScale = fontScale.coerceAtLeast(0.01f)
    val physicalDp = (baseDp * safeFontScale).coerceAtMost(baseDp)
    return (physicalDp / safeFontScale).sp
}

private fun resolveThemeSp(unit: TextUnit?, fallbackSp: Float): Float =
    if (unit != null && unit.isSpecified && unit.isSp) unit.value else fallbackSp

internal fun resolveBottomBarSkinDockLabelFontSize(
    fontScale: Float = 1f,
    typography: Typography? = null,
): TextUnit = dockLabelSp(
    baseSp = resolveThemeSp(typography?.labelMedium?.fontSize, fallbackSp = 12f),
    fontScale = fontScale,
)

internal fun resolveBottomBarSkinDockLabelLineHeight(
    fontScale: Float = 1f,
    typography: Typography? = null,
): TextUnit = dockLabelSp(
    baseSp = resolveThemeSp(typography?.labelMedium?.lineHeight, fallbackSp = 18f),
    fontScale = fontScale,
)

/** 图标+文字：胶囊内当 caption，跟随当前主题 labelSmall（两套主题同为 11sp）。 */
internal fun resolveFloatingDockIconAndTextLabelFontSize(
    fontScale: Float = 1f,
    typography: Typography? = null,
): TextUnit = dockLabelSp(
    baseSp = resolveThemeSp(typography?.labelSmall?.fontSize, fallbackSp = 11f),
    fontScale = fontScale,
)

/**
 * 底栏「图标 + 文字」标签的字号：2026-12-12 用户看真机后要求放大，取 10sp 基准，
 * 同样按 1.15 封顶系统大字号。
 *
 * 2026-12-11 那轮曾按「压到原高度 70%」收到 8sp；那次把图标压到 20dp 才勉强塞进 40dp 壳，
 * 真机看下来图标与文字都偏小，这一轮把图标放回 24dp、字号放回 10sp，行高维持 10sp：
 * 24dp 图标 + 1dp 图文间距 + 10sp 行高 = 35dp，正好填满 40dp 壳内的 35dp 胶囊。
 *
 * 2026-12-13：用户要求图文再放大一档，外壳与选中背景板都不放大。
 * 字号由 10sp 放大到 11sp；行盒跟着字号一起放大到 11sp（行高小于字体度量时 Compose 会裁字，
 * 行高必须跟字号同步），图文间距收到 0dp。于是 25dp 图标 + 0dp 间距 + 11sp 行盒 = 36dp，
 * 选中胶囊仍是基线的 35dp，多出的 1dp 是行盒下方的字形留白。
 * 字号的物理尺寸改用绝对上限 11dp，系统大字体不再把内容顶出胶囊。
 *
 * 不复用 [resolveFloatingDockIconAndTextLabelFontSize]：那个共用函数同时服务顶栏分栏与
 * 分区页的标签，动它会把那些入口的字号一起改；底栏要的是只动自己这一条。
 */
internal fun resolveBottomBarDockIconAndTextLabelFontSize(
    fontScale: Float = 1f,
): TextUnit = dockLabelSpWithPhysicalCap(baseDp = 11f, fontScale = fontScale)

/**
 * 与 [resolveBottomBarDockIconAndTextLabelFontSize] 配套的紧凑行高（11sp 基准，物理上限 11dp）。
 *
 * 行高与字号同值：Compose 的 Mode.Tight 在行高小于字体度量时会裁掉超出部分，行高跟字号
 * 一起放大时字形才不会被削。基线是 10sp 字号配 10sp 行高，这里按同一比例放大到 11sp。
 */
internal fun resolveBottomBarDockIconAndTextLabelLineHeight(
    fontScale: Float = 1f,
): TextUnit = dockLabelSpWithPhysicalCap(baseDp = 11f, fontScale = fontScale)

/**
 * 仅文字标签：传入主题字阶时跟随当前主题 titleSmall（两套主题同为 14sp），
 * 未传入时保留 15sp 默认基准。
 */
internal fun resolveFloatingDockTextOnlyLabelFontSize(
    fontScale: Float = 1f,
    typography: Typography? = null,
): TextUnit = dockLabelSp(
    baseSp = resolveThemeSp(typography?.titleSmall?.fontSize, fallbackSp = 15f),
    fontScale = fontScale,
)

/** Keep top-dock line boxes close to their rendered glyphs so icon+label content fits its slot. */
internal fun resolveFloatingDockLabelLineHeight(
    showIcon: Boolean,
    fontScale: Float = 1f,
    typography: Typography? = null,
): TextUnit = dockLabelSp(
    baseSp = if (showIcon) {
        resolveThemeSp(typography?.labelSmall?.lineHeight, fallbackSp = 14f)
    } else {
        resolveThemeSp(typography?.titleSmall?.lineHeight, fallbackSp = 19f)
    },
    fontScale = fontScale,
)

internal fun resolveFloatingDockLabelFontSize(
    showIcon: Boolean,
    showText: Boolean,
    fontScale: Float = 1f,
    typography: Typography? = null,
): TextUnit {
    if (!showText) return 0.sp
    return if (showIcon) {
        resolveFloatingDockIconAndTextLabelFontSize(fontScale = fontScale, typography = typography)
    } else {
        resolveFloatingDockTextOnlyLabelFontSize(fontScale = fontScale, typography = typography)
    }
}
