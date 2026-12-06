package com.android.bilix.app.feature.home

import com.android.bilix.app.core.store.HomeFeedCardStyle
import com.android.bilix.app.core.util.WindowWidthSizeClass

/** Information-density decisions kept separate from the selected visual card style. */
internal data class HomeFeedCardDensityPolicy(
    val compactMetadata: Boolean,
    val titleMinLines: Int,
    val titleMaxLines: Int,
    val compactStatsOnCover: Boolean,
    /** 发布时间并入作者行，信息区不再为时间单独占一行。 */
    val inlinePublishTime: Boolean = false,
)

internal fun resolveHomeFeedCardDensityPolicy(
    style: HomeFeedCardStyle,
    gridColumns: Int,
    widthSizeClass: WindowWidthSizeClass,
): HomeFeedCardDensityPolicy {
    val denseLargeGrid = widthSizeClass >= WindowWidthSizeClass.Expanded && gridColumns >= 6
    val styleUsesCompactMetadata = style != HomeFeedCardStyle.CURRENT

    return HomeFeedCardDensityPolicy(
        compactMetadata = styleUsesCompactMetadata || denseLargeGrid,
        // Do not reserve a blank second line for short titles on dense tablet grids.
        titleMinLines = if (denseLargeGrid) 1 else 2,
        titleMaxLines = 2,
        // Counts remain available on the cover while the redundant metadata row is removed.
        compactStatsOnCover = denseLargeGrid,
    )
}

/**
 * 手机窄屏首页网格的默认信息层级：封面承载播放/弹幕与时长，标题两行，
 * 作者/必要标签/菜单收成一行，发布时间并入作者行。
 *
 * 与封面比例（[HomeFeedCardStyle]）无关——同一块屏幕上的基础风格共用同一层级；
 * 只由首页分页网格显式调用，搜索、分区、相关推荐、故事卡维持各自密度。
 */
internal fun resolvePhoneHomeFeedCardDensityPolicy(
    statsOnCover: Boolean = true,
): HomeFeedCardDensityPolicy =
    HomeFeedCardDensityPolicy(
        compactMetadata = true,
        // 标题固定两行高度：同一行卡片等高，也不改用更重的字重抢封面层级。
        titleMinLines = 2,
        titleMaxLines = 2,
        compactStatsOnCover = statsOnCover,
        inlinePublishTime = true,
    )
