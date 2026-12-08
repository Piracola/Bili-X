package com.android.bilix.app.feature.home

import androidx.compose.ui.layout.ContentScale
import com.android.bilix.app.core.store.HomeFeedCardStyle
import com.android.bilix.app.core.util.WindowWidthSizeClass

internal data class HomeFeedCardLayout(
    val coverAspectRatio: Float,
    val outerPaddingDp: Int,
    val itemSpacingDp: Int,
    val verticalItemSpacingDp: Int = itemSpacingDp,
    val storyCardHorizontalPaddingDp: Int,
    val density: HomeFeedCardDensityPolicy,
) {
    val compactMetadata: Boolean get() = density.compactMetadata
    val titleMinLines: Int get() = density.titleMinLines
    val titleMaxLines: Int get() = density.titleMaxLines
    val compactStatsOnCover: Boolean get() = density.compactStatsOnCover
    val inlinePublishTime: Boolean get() = density.inlinePublishTime
}

/** 4:3 列表框，等比铺满封面。 */
internal const val HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO = 4f / 3f

/** 16:10，介于 16:9 与 4:3 之间。 */
internal const val HOME_FEED_BILIPAI_COVER_ASPECT_RATIO = 16f / 10f

/** 完整显示档的封面框比例。 */
internal const val HOME_FEED_FULL_COVER_ASPECT_RATIO = 16f / 9f

/** @deprecated 使用 [HOME_FEED_FULL_COVER_ASPECT_RATIO] */
internal const val HOME_FEED_CURRENT_COVER_ASPECT_RATIO = HOME_FEED_FULL_COVER_ASPECT_RATIO

/** 官方 B 站 App 首页推荐流封面框，实测约 1.47:1，这里取 3:2 对齐。 */
internal const val HOME_FEED_OFFICIAL_FEED_COVER_ASPECT_RATIO = 3f / 2f

/** 官方 B 站 App 首页的网格外边距与卡间距，实测约 3.6dp。 */
internal const val HOME_FEED_FEED_GRID_SPACING_DP = 4

internal fun resolveHomeFeedCoverContentScale(coverAspectRatio: Float): ContentScale =
    if (coverAspectRatio == HOME_FEED_FULL_COVER_ASPECT_RATIO) ContentScale.Fit else ContentScale.Crop

/**
 * 解析首页/相关推荐等视频卡封面框比例。
 */
@Suppress("UNUSED_PARAMETER") // Column count and window size affect layout, never the selected cover ratio.
internal fun resolveHomeFeedCoverAspectRatio(
    style: HomeFeedCardStyle,
    gridColumns: Int = 2,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
): Float {
    return when (style) {
        HomeFeedCardStyle.CURRENT -> HOME_FEED_FULL_COVER_ASPECT_RATIO
        HomeFeedCardStyle.OFFICIAL -> HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO
        HomeFeedCardStyle.BILIPAI -> HOME_FEED_BILIPAI_COVER_ASPECT_RATIO
    }
}

internal fun resolveHomeFeedCardLayout(
    style: HomeFeedCardStyle,
    gridColumns: Int = 2,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    nativeMiuix: Boolean = false,
    gridSpacingDpOverride: Int? = null,
): HomeFeedCardLayout {
    val coverAspectRatio = resolveHomeFeedCoverAspectRatio(
        style = style,
        gridColumns = gridColumns,
        widthSizeClass = widthSizeClass,
    )
    val density = resolveHomeFeedCardDensityPolicy(
        style = style,
        gridColumns = gridColumns,
        widthSizeClass = widthSizeClass,
    )
    // 首页网格按官方 B 站收紧间距时传 [gridSpacingDpOverride]，
    // 其余页面保留既有紧凑网格；原生 Miuix 的外边距和卡间距统一。
    val gridSpacingDp = gridSpacingDpOverride ?: if (nativeMiuix) 8 else 6
    return HomeFeedCardLayout(
        coverAspectRatio = coverAspectRatio,
        outerPaddingDp = gridSpacingDp,
        itemSpacingDp = gridSpacingDp,
        storyCardHorizontalPaddingDp = when (style) {
            HomeFeedCardStyle.CURRENT -> 16
            HomeFeedCardStyle.OFFICIAL -> 0
            HomeFeedCardStyle.BILIPAI -> 8
        },
        density = density,
    )
}

/**
 * 首页推荐网格的几何与层级：对齐官方 B 站 App 的封面框比例（3:2）与网格间距（4dp）。
 *
 * 占位骨架和实际卡片共用同一结果；单列故事流不经过这里。
 */
@Suppress("UNUSED_PARAMETER") // Width class no longer gates the official feed layout.
internal fun resolvePhoneHomeFeedCardLayout(
    category: HomeCategory,
    layout: HomeFeedCardLayout,
    gridColumns: Int,
    widthSizeClass: WindowWidthSizeClass,
    displayMode: Int,
    statsOnCoverPreference: Boolean? = null,
    showOnlineCount: Boolean = false,
): HomeFeedCardLayout {
    if (category != HomeCategory.RECOMMEND || displayMode == 1 || gridColumns < 2) {
        return layout
    }
    return layout.copy(
        coverAspectRatio = HOME_FEED_OFFICIAL_FEED_COVER_ASPECT_RATIO,
        outerPaddingDp = HOME_FEED_FEED_GRID_SPACING_DP,
        itemSpacingDp = HOME_FEED_FEED_GRID_SPACING_DP,
        verticalItemSpacingDp = HOME_FEED_FEED_GRID_SPACING_DP,
        density = resolvePhoneHomeFeedCardDensityPolicy(statsOnCoverPreference ?: !showOnlineCount),
    )
}

internal fun usesCompactRecommendGrid(
    gridColumns: Int,
    widthSizeClass: WindowWidthSizeClass,
    displayMode: Int,
): Boolean = widthSizeClass == WindowWidthSizeClass.Compact && displayMode != 1 && gridColumns >= 2
