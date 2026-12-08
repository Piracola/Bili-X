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
    fun phoneRecommendGrid_matchesOfficialBilibiliSpacingAndCoverRatio() {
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
        // 首页推荐流对齐官方 B 站：封面 3:2、外边距与卡间距 4dp。
        assertEquals(HOME_FEED_OFFICIAL_FEED_COVER_ASPECT_RATIO, layout.coverAspectRatio, 0.0001f)
        assertEquals(3f / 2f, layout.coverAspectRatio, 0.0001f)
        assertEquals(ContentScale.Crop, resolveHomeFeedCoverContentScale(layout.coverAspectRatio))
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, layout.outerPaddingDp)
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, layout.itemSpacingDp)
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, layout.verticalItemSpacingDp)
        assertEquals(4, layout.itemSpacingDp)
    }

    @Test
    fun officialSpacing_followsTheOverrideWithoutTouchingOtherPages() {
        assertEquals(6, resolveHomeFeedCardLayout(HomeFeedCardStyle.CURRENT).itemSpacingDp)
        val feedLayout = resolveHomeFeedCardLayout(
            HomeFeedCardStyle.CURRENT,
            gridSpacingDpOverride = HOME_FEED_FEED_GRID_SPACING_DP,
        )
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, feedLayout.outerPaddingDp)
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, feedLayout.itemSpacingDp)
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, feedLayout.verticalItemSpacingDp)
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
        // 首页推荐流统一使用官方 3:2 封面框，层级与比例都不再跟随基础风格。
        assertEquals(HOME_FEED_OFFICIAL_FEED_COVER_ASPECT_RATIO, layouts[0].coverAspectRatio, 0.0001f)
        assertEquals(layouts[0].coverAspectRatio, layouts[1].coverAspectRatio, 0.0001f)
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

        // 横屏/平板的中等宽度档同样对齐官方比例与间距，只是不做窄屏信息层级压缩。
        val mediumLayout = resolvePhoneHomeFeedCardLayout(
            category = HomeCategory.RECOMMEND,
            layout = medium,
            gridColumns = 3,
            widthSizeClass = com.android.bilix.app.core.util.WindowWidthSizeClass.Medium,
            displayMode = 0,
        )
        assertEquals(HOME_FEED_OFFICIAL_FEED_COVER_ASPECT_RATIO, mediumLayout.coverAspectRatio, 0.0001f)
        assertEquals(HOME_FEED_FEED_GRID_SPACING_DP, mediumLayout.itemSpacingDp)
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
