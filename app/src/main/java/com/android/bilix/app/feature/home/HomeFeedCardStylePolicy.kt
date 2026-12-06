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
    // 网格采用应用的 4dp 间距刻度。原生 Miuix 的外边距和卡间距统一，
    // 其他样式保留既有紧凑网格。
    val gridSpacingDp = if (nativeMiuix) 8 else 6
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
 * 手机窄屏首页网格的默认卡片层级。
 *
 * 只改变窄屏首页推荐网格；用同一结果渲染占位和实际卡片。
 */
internal fun resolvePhoneHomeFeedCardLayout(
    category: HomeCategory,
    layout: HomeFeedCardLayout,
    gridColumns: Int,
    widthSizeClass: WindowWidthSizeClass,
    displayMode: Int,
    statsOnCoverPreference: Boolean? = null,
    showOnlineCount: Boolean = false,
): HomeFeedCardLayout {
    if (category != HomeCategory.RECOMMEND || !usesCompactRecommendGrid(gridColumns, widthSizeClass, displayMode)) {
        return layout
    }
    return layout.copy(
        density = resolvePhoneHomeFeedCardDensityPolicy(statsOnCoverPreference ?: !showOnlineCount),
    )
}

internal fun usesCompactRecommendGrid(
    gridColumns: Int,
    widthSizeClass: WindowWidthSizeClass,
    displayMode: Int,
): Boolean = widthSizeClass == WindowWidthSizeClass.Compact && displayMode != 1 && gridColumns >= 2
