package com.android.bilix.app.feature.home

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.AppSpacingTokens
import com.android.bilix.app.core.ui.AppTopTabPresentation
import com.android.bilix.app.feature.home.components.resolveHomeTopDockIconSizeDp
import com.android.bilix.app.feature.home.components.resolveMd3TopTabVisualSpec
import com.android.bilix.app.feature.home.components.resolveTopTabIconTextSpacingDp
import com.android.bilix.app.feature.home.components.shouldShowTopTabIcon
import com.android.bilix.app.feature.home.components.shouldShowTopTabText
import com.android.bilix.app.feature.home.components.resolveHomeTopTabLabelLineHeightSp

internal data class HomeTopSearchRowMetrics(
    val height: Dp,
    val tabsSpacing: Dp,
)

/** Resolve reserved search-row space from the same visibility rules used by HomeHeader. */
internal fun resolveHomeTopSearchRowMetrics(
    configuredHeight: Dp,
    configuredTabsSpacing: Dp,
    bottomBarSearchEnabled: Boolean,
    hideTopTabs: Boolean,
    keepTopSearch: Boolean = false,
): HomeTopSearchRowMetrics {
    // Hiding the search pill must not remove avatar/settings when there is no tab row
    // to host them. Both native and glass chrome reserve the same controls-only row.
    val searchLivesInTopChrome = !bottomBarSearchEnabled || keepTopSearch
    return if (searchLivesInTopChrome) {
        HomeTopSearchRowMetrics(configuredHeight, configuredTabsSpacing)
    } else if (hideTopTabs) {
        HomeTopSearchRowMetrics(configuredHeight, 0.dp)
    } else {
        // 搜索移到底栏后顶栏没有搜索行，这段间距落在分栏行上方，
        // 与默认档共用同一份间距值，不额外加空白。
        HomeTopSearchRowMetrics(0.dp, configuredTabsSpacing)
    }
}

/** 首页与顶栏共用实际搜索行的收起距离，隐藏分类或迁移到底栏后不预留不存在的间距。 */
internal fun resolveHomeTopSearchScrollDistance(
    searchBarHeight: Dp,
    searchToTabsSpacing: Dp,
    extraSpacing: Dp,
    hideTopTabs: Boolean,
): Dp = if (searchBarHeight > 0.dp) {
    searchBarHeight + (if (hideTopTabs) 0.dp else searchToTabsSpacing) + extraSpacing
} else {
    0.dp
}

/**
 * 平面分类行是否由下划线轻量渲染器绘制，并按可见行高预留。
 *
 * 该渲染器的可见行高（纯文字 30dp）低于底栏 Dock 壳高；只有这一条路径需要按可见行高
 * 预留，玻璃 Dock、悬浮底栏与插画顶栏仍沿用各自的 Dock 壳高。平面顶栏要求搜索入口
 * 不是液态玻璃或皮肤胶囊，因为收紧会用自绘胶囊替换原生 Miuix 搜索框。
 */
internal fun shouldReserveUnderlineHomeTopTabRowHeight(
    liquidGlassEnabled: Boolean,
    bottomBarFloating: Boolean,
    illustratedHeader: Boolean = false,
    compactWindow: Boolean = true,
    searchLiquidGlassEnabled: Boolean = false,
    skinSearchCapsule: Boolean = false,
): Boolean = compactWindow &&
    !liquidGlassEnabled &&
    !bottomBarFloating &&
    // 插画皮肤使用自己的分类行高，不能套用平面下划线行。
    !illustratedHeader &&
    !searchLiquidGlassEnabled &&
    !skinSearchCapsule

/**
 * 平面下划线分类行的预留行高：与 [resolveMd3TopTabVisualSpec] 的实际绘制高度同源，
 * 并随系统字体放大抬升，避免大字体下文字被固定行高裁切。
 */
internal fun resolveHomeTopUnderlineTabRowHeight(
    labelMode: Int,
    fontScale: Float,
    typography: Typography? = null,
): Dp {
    val visualHeight = resolveMd3TopTabVisualSpec(
        isFloatingStyle = false,
        presentation = AppTopTabPresentation.MATERIAL_UNDERLINE,
        labelMode = labelMode,
    ).rowHeight
    if (!shouldShowTopTabText(labelMode)) return visualHeight
    val labelHeight = (resolveHomeTopTabLabelLineHeightSp(labelMode, typography) * fontScale.coerceAtLeast(1f)).dp
    val contentHeight = if (shouldShowTopTabIcon(labelMode)) {
        labelHeight + resolveHomeTopDockIconSizeDp(labelMode, liquidGlassEnabled = false).dp +
            resolveTopTabIconTextSpacingDp(labelMode).dp + 2.dp
    } else {
        labelHeight + AppSpacingTokens.ExtraSmall * 2
    }
    // 纯文字档：行高直接由「文字行盒 + 上下各 4dp」决定（用户 2026-12-12：分栏往上提、文字放大）。
    // 图文档继续沿用渲染器的 48dp 行高，不动其它档位。
    return if (shouldShowTopTabIcon(labelMode)) {
        maxOf(visualHeight, contentHeight)
    } else {
        contentHeight
    }
}

/**
 * 控件可见图形之间的实际间距：点击框大于可见图形时，两侧留白自行补足，
 * 避免缩小图形反而把可见间距撑大。
 */
internal fun resolveHomeTopEdgeControlVisualGapDp(
    configuredGap: Dp,
    touchSize: Dp,
    visualSize: Dp,
): Dp = (configuredGap - (touchSize - visualSize) / 2f)
    .coerceAtLeast(AppSpacingTokens.None)
/**
 * 搜索移到底栏后，头像/设置与分类共用同一行。
 *
 * 默认平面档（[compactPlainRow]）不再为 48dp 点击区下限让位（用户 2026-12-12 拍板：
 * 这一档也要压紧、分栏上提），头像/设置的点击范围改由按钮自身的点击框决定，可以小于 48dp。
 * 玻璃/胶囊等有自己 Dock 壳高的档位仍保留下限。
 */
internal fun resolveHomeTopTabRowHeightHostingActions(
    tabRowHeight: Dp,
    topActionsBesideTabs: Boolean,
    compactPlainRow: Boolean = false,
): Dp = if (topActionsBesideTabs && !compactPlainRow) {
    maxOf(tabRowHeight, AppSpacingTokens.TripleExtraLarge)
} else {
    tabRowHeight
}

/**
 * 分栏行同时承载头像/设置时，这两个按钮的可见尺寸：塞进 30dp 行高并留 1dp 余量。
 *
 * 点击框与行高同尺寸（不越出行）：这一档上方就是状态栏、下方就是列表，
 * 往哪边多给都会碰到系统下拉手势或列表项的点击区。
 */
internal fun resolveHomeTopEdgeControlBesideTabsVisualSize(): Dp =
    AppSpacingTokens.ExtraLarge + AppSpacingTokens.ExtraSmall
internal fun resolveHomeTopPanelInnerPadding(configuredPadding: Dp, compactPlainHeader: Boolean): Dp =
    // 紧凑平面顶栏按 2dp 收紧：分栏行上下的可见空白各少一半。
    if (compactPlainHeader) 2.dp else configuredPadding
