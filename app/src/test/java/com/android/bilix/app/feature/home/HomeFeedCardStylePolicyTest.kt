package com.android.bilix.app.feature.home

import androidx.compose.ui.layout.ContentScale
import com.android.bilix.app.core.store.HomeFeedCardStyle
import com.android.bilix.app.core.util.WindowWidthSizeClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeFeedCardStylePolicyTest {

    @Test
    fun currentStyle_usesSixteenByNineFullCover() {
        val layout = resolveHomeFeedCardLayout(HomeFeedCardStyle.CURRENT)

        assertEquals(ContentScale.Fit, resolveHomeFeedCoverContentScale(layout.coverAspectRatio))

        assertEquals(HOME_FEED_FULL_COVER_ASPECT_RATIO, layout.coverAspectRatio, 0.0001f)
        assertEquals(16f / 9f, resolveHomeFeedCoverAspectRatio(HomeFeedCardStyle.CURRENT), 0.0001f)
        assertEquals(6, layout.outerPaddingDp)
        assertEquals(6, layout.itemSpacingDp)
        assertEquals(6, layout.verticalItemSpacingDp)
        assertEquals(16, layout.storyCardHorizontalPaddingDp)
        assertEquals(false, layout.compactMetadata)
        assertEquals("16:9", HomeFeedCardStyle.CURRENT.label)
    }

    @Test
    fun officialStyle_fillsFourByThreeFrame() {
        val layout = resolveHomeFeedCardLayout(HomeFeedCardStyle.OFFICIAL)

        assertEquals(ContentScale.Crop, resolveHomeFeedCoverContentScale(layout.coverAspectRatio))

        assertEquals(HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO, layout.coverAspectRatio, 0.0001f)
        assertEquals(4f / 3f, resolveHomeFeedCoverAspectRatio(HomeFeedCardStyle.OFFICIAL), 0.0001f)
        assertEquals(6, layout.outerPaddingDp)
        assertEquals(6, layout.itemSpacingDp)
        assertEquals(6, layout.verticalItemSpacingDp)
        assertEquals(0, layout.storyCardHorizontalPaddingDp)
        assertEquals(true, layout.compactMetadata)
        assertEquals("4:3", HomeFeedCardStyle.OFFICIAL.label)
    }

    @Test
    fun biliPaiStyle_usesSixteenByTenBetweenFullAndTall() {
        val layout = resolveHomeFeedCardLayout(HomeFeedCardStyle.BILIPAI)

        assertEquals(ContentScale.Crop, resolveHomeFeedCoverContentScale(layout.coverAspectRatio))

        assertEquals(HOME_FEED_BILIPAI_COVER_ASPECT_RATIO, layout.coverAspectRatio, 0.0001f)
        assertEquals(16f / 10f, resolveHomeFeedCoverAspectRatio(HomeFeedCardStyle.BILIPAI), 0.0001f)
        assertEquals(6, layout.outerPaddingDp)
        assertEquals(6, layout.itemSpacingDp)
        assertEquals(6, layout.verticalItemSpacingDp)
        assertEquals(8, layout.storyCardHorizontalPaddingDp)
        assertEquals(true, layout.compactMetadata)
        assertEquals("16:10", HomeFeedCardStyle.BILIPAI.label)
        assertTrue(HomeFeedCardStyle.BILIPAI.subtitle.contains("封面"))
        assertEquals(2, HomeFeedCardStyle.BILIPAI.value)
        assertEquals(HomeFeedCardStyle.BILIPAI, HomeFeedCardStyle.fromValue(2))
    }

    @Test
    fun selectedCoverRatio_isPreservedAcrossColumnsAndWindowSizes() {
        val cases = listOf(
            HomeFeedCardStyle.CURRENT to 16f / 9f,
            HomeFeedCardStyle.OFFICIAL to 4f / 3f,
            HomeFeedCardStyle.BILIPAI to 16f / 10f,
        )
        cases.forEach { (style, ratio) ->
            com.android.bilix.app.core.util.WindowWidthSizeClass.entries.forEach { width ->
                (1..6).forEach { columns ->
                    assertEquals(
                        ratio,
                        resolveHomeFeedCardLayout(style, columns, width).coverAspectRatio,
                        0.0001f,
                        "Selected $style must survive $columns columns on $width",
                    )
                }
            }
        }
    }

    @Test
    fun multipleColumns_keepSelectedCardStyleRatio() {
        assertEquals(
            HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO,
            resolveHomeFeedCoverAspectRatio(
                style = HomeFeedCardStyle.OFFICIAL,
                gridColumns = 2,
            ),
            0.0001f,
        )
        assertEquals(
            HOME_FEED_BILIPAI_COVER_ASPECT_RATIO,
            resolveHomeFeedCoverAspectRatio(
                style = HomeFeedCardStyle.BILIPAI,
                gridColumns = 3,
            ),
            0.0001f,
        )
    }

    @Test
    fun phoneNarrowGrid_promotesCoverStatsWithoutChangingCoverRatio() {
        val base = resolveHomeFeedCardLayout(
            HomeFeedCardStyle.CURRENT,
            gridColumns = 2,
            widthSizeClass = com.android.bilix.app.core.util.WindowWidthSizeClass.Compact,
        )
        val layout = resolvePhoneHomeFeedCardLayout(
            category = HomeCategory.RECOMMEND,
            layout = base,
            gridColumns = 2,
            widthSizeClass = com.android.bilix.app.core.util.WindowWidthSizeClass.Compact,
            displayMode = 0,
        )

        assertEquals(true, layout.compactMetadata)
        assertEquals(2, layout.titleMinLines)
        assertEquals(2, layout.titleMaxLines)
        assertEquals(true, layout.compactStatsOnCover)
        assertEquals(true, layout.inlinePublishTime)
        // 只调整信息层级，不动用户选的封面比例与网格间距。
        assertEquals(base.coverAspectRatio, layout.coverAspectRatio, 0.0001f)
        assertEquals(base.itemSpacingDp, layout.itemSpacingDp)
        assertEquals(base.outerPaddingDp, layout.outerPaddingDp)
    }

    @Test
    fun officialFeedOverrides_onlyApplyWhenHomeAsksForThem() {
        val untouched = resolveHomeFeedCardLayout(HomeFeedCardStyle.CURRENT)
        assertEquals(HOME_FEED_FULL_COVER_ASPECT_RATIO, untouched.coverAspectRatio, 0.0001f)
        assertEquals(6, untouched.itemSpacingDp)
        // 未传覆盖时沿用 AppShapes 的 Card 档次圆角，而不是硬编码值。
        assertEquals(null, untouched.cardCornerDp)

        val feed = resolveHomeFeedCardLayout(
            HomeFeedCardStyle.CURRENT,
            gridSpacingDpOverride = HOME_FEED_FEED_GRID_SPACING_DP,
            feedCoverAspectRatioOverride = HOME_FEED_OFFICIAL_FEED_COVER_ASPECT_RATIO,
            cardCornerDpOverride = HOME_FEED_GRID_CARD_CORNER_DP,
        )
        assertEquals(HOME_FEED_OFFICIAL_FEED_COVER_ASPECT_RATIO, feed.coverAspectRatio, 0.0001f)
        assertEquals(ContentScale.Crop, resolveHomeFeedCoverContentScale(feed.coverAspectRatio))
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, feed.outerPaddingDp)
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, feed.itemSpacingDp)
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, feed.verticalItemSpacingDp)
        // 卡片圆角跟着网格间距一起收紧：8dp，是卡间距的 2 倍。
        assertEquals(HOME_FEED_GRID_CARD_CORNER_DP, feed.cardCornerDp)

        // 单列故事流（首页传 null + null）保持用户档位的比例与 6dp 间距。
        val story = resolveHomeFeedCardLayout(HomeFeedCardStyle.BILIPAI)
        assertEquals(HOME_FEED_BILIPAI_COVER_ASPECT_RATIO, story.coverAspectRatio, 0.0001f)
        assertEquals(6, story.itemSpacingDp)
        assertEquals(null, story.cardCornerDp)
    }

    @Test
    fun bothBaseStyles_shareTheSamePhoneNarrowHierarchy() {
        val compact = com.android.bilix.app.core.util.WindowWidthSizeClass.Compact
        val layouts = listOf(HomeFeedCardStyle.CURRENT, HomeFeedCardStyle.BILIPAI).map { style ->
            resolvePhoneHomeFeedCardLayout(
                category = HomeCategory.RECOMMEND,
                layout = resolveHomeFeedCardLayout(style, 2, compact),
                gridColumns = 2,
                widthSizeClass = compact,
                displayMode = 0,
            )
        }

        layouts.forEach { layout ->
            assertEquals(true, layout.compactMetadata)
            assertEquals(true, layout.compactStatsOnCover)
            assertEquals(true, layout.inlinePublishTime)
        }
        // 层级一致，只有封面比例跟随用户选择的风格。
        assertTrue(layouts[0].coverAspectRatio != layouts[1].coverAspectRatio)
    }

    @Test
    fun otherCompactCategories_keepTheCallerLayout() {
        val base = resolveHomeFeedCardLayout(HomeFeedCardStyle.CURRENT)
        assertTrue(resolvePhoneHomeFeedCardLayout(
            category = HomeCategory.POPULAR,
            layout = base,
            gridColumns = 2,
            widthSizeClass = WindowWidthSizeClass.Compact,
            displayMode = 0,
        ) === base)
    }

    @Test
    fun compactRecommend_respectsExplicitStatsPlacementAndExistingOnlineCount() {
        val base = resolveHomeFeedCardLayout(HomeFeedCardStyle.CURRENT)
        fun layout(preference: Boolean?, showOnlineCount: Boolean) = resolvePhoneHomeFeedCardLayout(
            category = HomeCategory.RECOMMEND,
            layout = base,
            gridColumns = 2,
            widthSizeClass = WindowWidthSizeClass.Compact,
            displayMode = 0,
            statsOnCoverPreference = preference,
            showOnlineCount = showOnlineCount,
        )

        assertEquals(false, layout(false, false).compactStatsOnCover)
        assertEquals(false, layout(null, true).compactStatsOnCover)
        assertEquals(true, layout(true, true).compactStatsOnCover)
        assertEquals(true, layout(false, false).inlinePublishTime)
    }

    @Test
    fun wideScreensAndStoryMode_keepTheCallerLayout() {
        val medium = resolveHomeFeedCardLayout(
            HomeFeedCardStyle.CURRENT,
            gridColumns = 3,
            widthSizeClass = com.android.bilix.app.core.util.WindowWidthSizeClass.Medium,
        )
        val compact = resolveHomeFeedCardLayout(
            HomeFeedCardStyle.CURRENT,
            gridColumns = 2,
            widthSizeClass = com.android.bilix.app.core.util.WindowWidthSizeClass.Compact,
        )

        assertTrue(
            resolvePhoneHomeFeedCardLayout(
                category = HomeCategory.RECOMMEND,
                layout = medium,
                gridColumns = 3,
                widthSizeClass = com.android.bilix.app.core.util.WindowWidthSizeClass.Medium,
                displayMode = 0,
            ) === medium,
        )
        // 单列故事流（displayMode = 1）不走网格层级。
        assertTrue(
            resolvePhoneHomeFeedCardLayout(
                category = HomeCategory.RECOMMEND,
                layout = compact,
                gridColumns = 2,
                widthSizeClass = com.android.bilix.app.core.util.WindowWidthSizeClass.Compact,
                displayMode = 1,
            ) === compact,
        )
    }
}
