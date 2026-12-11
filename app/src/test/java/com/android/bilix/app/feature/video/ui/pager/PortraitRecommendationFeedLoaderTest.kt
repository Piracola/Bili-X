package com.android.bilix.app.feature.video.ui.pager

import com.android.bilix.app.data.model.response.Owner
import com.android.bilix.app.data.model.response.RelatedVideo
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PortraitRecommendationFeedLoaderTest {

    @Test
    fun `fetchPortraitRecommendationAppendBatch prioritizes story then falls back to home and related while filtering vertical`() = runTest {
        val storyCalls = mutableListOf<Int>()
        val homeCalls = mutableListOf<Int>()
        var relatedCalls = 0

        val result = fetchPortraitRecommendationAppendBatch(
            request = PortraitRecommendationBatchRequest(
                currentBvid = "BV_CUR",
                currentAid = 100L,
                startingStoryDisplayId = 2,
                startingHomeFeedCursor = 0,
                onlyVertical = true,
                minVerticalRatio = 1.2f,
                recommendationShuffleSeed = 42,
                existingBvids = setOf("BV_CUR", "BV_EXISTING"),
                existingRecommendations = emptyList(),
                precedingOwnerMid = 1L,
                // 目标批量按「最终产出数」给 3：生产侧在计数前就剔除已在列表里的 BV，
                // 所以 3 条候选正好产出 3 条。
                // 若生产侧把剔除退回合并阶段，home 第一页就会看着攒满，
                // home 第二页与 related 回退根本走不到，本用例会失败 ⇒ 它正是那个回归的护栏。
                targetBatchSize = 3,
            ),
            // 夹具标题说明：三条竖屏视频原本都用「Title $bvid」，分词后关键词是
            // {title, story, vert} / {title, home, vert} / {title, rel, vert}，
            // 两两重叠恰好 2（title+vert）且时长全 0，会被判成近重复、被去重掉两条。
            // 真实推荐流里「同标题、同时长、只差一个词」的两条视频本来就该去重，
            // 所以这里改夹具标题让三条互不相似，不放宽生产去重规则；断言一条未动。
            fetchStoryPage = { _, _, displayId ->
                storyCalls += displayId
                when (displayId) {
                    2 -> listOf(
                        video("BV_STORY_LAND", ownerMid = 10L, isVertical = false),
                        video("BV_STORY_VERT", ownerMid = 11L, isVertical = true, title = "Story Clip"),
                    )
                    else -> emptyList()
                }
            },
            fetchHomePage = { cursor ->
                homeCalls += cursor
                when (cursor) {
                    0 -> listOf(
                        video("BV_EXISTING", ownerMid = 12L, isVertical = true),
                        video("BV_HOME_VERT", ownerMid = 13L, isVertical = true, title = "Home Feed Pick"),
                    )
                    else -> emptyList()
                }
            },
            fetchRelated = {
                relatedCalls += 1
                listOf(
                    video("BV_REL_LAND", ownerMid = 14L, isVertical = false),
                    video("BV_REL_VERT", ownerMid = 15L, isVertical = true, title = "Related Clip"),
                )
            },
            filterVertical = { items, enabled, _ ->
                if (!enabled) items else items.filter { it.isVertical == true }
            },
        )

        assertEquals(listOf(2, 3), storyCalls)
        assertEquals(listOf(0, 1), homeCalls)
        assertEquals(1, relatedCalls)
        assertEquals(4, result.nextStoryDisplayId)
        assertEquals(2, result.nextHomeFeedCursor)
        assertEquals(
            setOf("BV_STORY_VERT", "BV_HOME_VERT", "BV_REL_VERT"),
            result.appendItems.map { it.bvid }.toSet()
        )
        assertTrue(result.appendItems.none { it.bvid == "BV_EXISTING" || it.bvid == "BV_CUR" })
    }

    @Test
    fun `fetchPortraitRecommendationAppendBatch skips home and related when story already fills target batch`() = runTest {
        var homeCalled = false
        var relatedCalled = false

        val result = fetchPortraitRecommendationAppendBatch(
            request = PortraitRecommendationBatchRequest(
                currentBvid = "BV_CUR",
                currentAid = 100L,
                startingStoryDisplayId = 2,
                startingHomeFeedCursor = 5,
                onlyVertical = true,
                minVerticalRatio = 1.0f,
                recommendationShuffleSeed = 7,
                existingBvids = setOf("BV_CUR"),
                existingRecommendations = emptyList(),
                precedingOwnerMid = 0L,
                targetBatchSize = 2,
            ),
            fetchStoryPage = { _, _, _ ->
                listOf(
                    video("BV_S1", ownerMid = 21L, isVertical = true),
                    video("BV_S2", ownerMid = 22L, isVertical = true),
                )
            },
            fetchHomePage = {
                homeCalled = true
                emptyList()
            },
            fetchRelated = {
                relatedCalled = true
                emptyList()
            },
            filterVertical = { items, enabled, _ ->
                if (!enabled) items else items.filter { it.isVertical == true }
            },
        )

        assertEquals(false, homeCalled)
        assertEquals(false, relatedCalled)
        assertEquals(3, result.nextStoryDisplayId)
        assertEquals(5, result.nextHomeFeedCursor)
        assertEquals(setOf("BV_S1", "BV_S2"), result.appendItems.map { it.bvid }.toSet())
    }

    @Test
    fun `fetchPortraitRecommendationAppendBatch keeps fetching while pages only repeat videos already in the list`() = runTest {
        val storyCalls = mutableListOf<Int>()
        val homeCalls = mutableListOf<Int>()
        var relatedCalls = 0

        val result = fetchPortraitRecommendationAppendBatch(
            request = PortraitRecommendationBatchRequest(
                currentBvid = "BV_CUR",
                currentAid = 100L,
                startingStoryDisplayId = 2,
                startingHomeFeedCursor = 0,
                onlyVertical = true,
                minVerticalRatio = 1.2f,
                recommendationShuffleSeed = 42,
                existingBvids = setOf("BV_CUR", "BV_EXISTING"),
                existingRecommendations = emptyList(),
                precedingOwnerMid = 1L,
                targetBatchSize = 1,
            ),
            fetchStoryPage = { _, _, displayId ->
                storyCalls += displayId
                when (displayId) {
                    2 -> listOf(video("BV_EXISTING", ownerMid = 12L, isVertical = true))
                    else -> emptyList()
                }
            },
            fetchHomePage = { cursor ->
                homeCalls += cursor
                when (cursor) {
                    0 -> listOf(video("BV_EXISTING", ownerMid = 12L, isVertical = true))
                    1 -> listOf(video("BV_FRESH", ownerMid = 13L, isVertical = true))
                    else -> emptyList()
                }
            },
            fetchRelated = {
                relatedCalls += 1
                emptyList()
            },
            filterVertical = { items, enabled, _ ->
                if (!enabled) items else items.filter { it.isVertical == true }
            },
        )

        // 已经在列表里的视频不占名额：Story 第 0 页全是重复项，首页要继续翻到第 1 页才凑够。
        assertEquals(listOf(2, 3), storyCalls)
        assertEquals(listOf(0, 1), homeCalls)
        assertEquals(0, relatedCalls)
        assertEquals(2, result.nextHomeFeedCursor)
        assertEquals(listOf("BV_FRESH"), result.appendItems.map { it.bvid })
    }

    @Test
    fun `fetchPortraitRecommendationAppendBatch drops a candidate whose title matches an accepted one`() = runTest {
        val result = fetchPortraitRecommendationAppendBatch(
            request = PortraitRecommendationBatchRequest(
                currentBvid = "BV_CUR",
                currentAid = 100L,
                startingStoryDisplayId = 2,
                startingHomeFeedCursor = 0,
                onlyVertical = true,
                minVerticalRatio = 1.0f,
                recommendationShuffleSeed = 11,
                existingBvids = setOf("BV_CUR"),
                existingRecommendations = emptyList(),
                precedingOwnerMid = 0L,
                targetBatchSize = 3,
            ),
            fetchStoryPage = { _, _, _ ->
                listOf(
                    video("BV_DUP_1", ownerMid = 31L, isVertical = true, title = "Same Title Here"),
                    video("BV_DUP_2", ownerMid = 32L, isVertical = true, title = "Same Title Here"),
                )
            },
            fetchHomePage = { emptyList() },
            fetchRelated = { emptyList() },
            filterVertical = { items, enabled, _ ->
                if (!enabled) items else items.filter { it.isVertical == true }
            },
        )

        // 同标题、同时长、不同作者的两条视频，生产按「标题相同」判成近重复，只保留一条。
        assertEquals(1, result.appendItems.size)
        assertTrue(result.appendItems.single().bvid in setOf("BV_DUP_1", "BV_DUP_2"))
    }

    // 默认标题仍按 bvid 生成；三条竖屏夹具要显式给不同标题，见上方注释：
    // 标题分词后的关键词重叠 ≥ 2 且时长差 ≤ 30 会被生产判成近重复并去重。
    private fun video(
        bvid: String,
        ownerMid: Long,
        isVertical: Boolean,
        title: String = "Title $bvid",
    ) = RelatedVideo(
        bvid = bvid,
        aid = ownerMid * 10L,
        title = title,
        owner = Owner(mid = ownerMid, name = "UP $ownerMid"),
        isVertical = isVertical,
    )
}
