package com.android.bilix.app.feature.home

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.theme.AppUiStyle
import com.android.bilix.app.core.ui.AppSpacingTokens
import com.android.bilix.app.core.ui.AppTopTabPresentation
import com.android.bilix.app.feature.home.components.resolveHomeTopDockIconSizeDp
import com.android.bilix.app.feature.home.components.resolveMd3TopTabVisualSpec
import com.android.bilix.app.feature.home.components.resolveTopTabIconTextSpacingDp
import com.android.bilix.app.feature.home.components.shouldShowTopTabIcon
import com.android.bilix.app.feature.home.components.shouldShowTopTabText
import com.android.bilix.app.feature.home.components.resolveTopTabLabelLineHeightSp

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
        HomeTopSearchRowMetrics(0.dp, 0.dp)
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
 * 该渲染器的可见行高（纯文字 32dp）低于底栏 Dock 壳高；只有这一条路径需要按可见行高
 * 预留，玻璃 Dock、悬浮底栏与插画顶栏仍沿用各自的 Dock 壳高。Material 3 与 Miuix 平面
 * 顶栏共用这条路径；Miuix 额外要求搜索入口不是液态玻璃或皮肤胶囊，因为收紧会用自绘
 * 胶囊替换原生 Miuix 搜索框。
 */
internal fun shouldReserveUnderlineHomeTopTabRowHeight(
    uiStyle: AppUiStyle,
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
    when (uiStyle) {
        AppUiStyle.MATERIAL3 -> true
        AppUiStyle.MIUIX -> !searchLiquidGlassEnabled && !skinSearchCapsule
    }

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
    val labelHeight = (resolveTopTabLabelLineHeightSp(labelMode, typography) * fontScale.coerceAtLeast(1f)).dp
    val contentHeight = if (shouldShowTopTabIcon(labelMode)) {
        labelHeight + resolveHomeTopDockIconSizeDp(labelMode, liquidGlassEnabled = false).dp +
            resolveTopTabIconTextSpacingDp(labelMode).dp + 2.dp
    } else {
        labelHeight + AppSpacingTokens.ExtraSmall * 2
    }
    return maxOf(visualHeight, contentHeight)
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
 * 搜索移到底栏后，头像/设置与分类共用同一行；该行至少要容得下 48dp 点击区。
 */
internal fun resolveHomeTopTabRowHeightHostingActions(
    tabRowHeight: Dp,
    topActionsBesideTabs: Boolean,
): Dp = if (topActionsBesideTabs) {
    maxOf(tabRowHeight, AppSpacingTokens.TripleExtraLarge)
} else {
    tabRowHeight
}
internal fun resolveHomeTopPanelInnerPadding(configuredPadding: Dp, compactPlainHeader: Boolean): Dp =
    if (compactPlainHeader) 6.dp else configuredPadding

internal fun resolveHomeTabsToContentTighteningDp(
    uiStyle: AppUiStyle,
    liquidGlassEnabled: Boolean,
    compactPlainHeader: Boolean = false,
): Dp = if (uiStyle == AppUiStyle.MATERIAL3 && !liquidGlassEnabled && !compactPlainHeader) 12.dp else 0.dp
