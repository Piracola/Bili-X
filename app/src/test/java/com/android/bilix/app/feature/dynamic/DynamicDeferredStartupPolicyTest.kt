package com.android.bilix.app.feature.dynamic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DynamicDeferredStartupPolicyTest {
    @Test
    fun coldStartShowsLoadingInsteadOfEmptyFeedBeforeActivation() {
        val state = createDynamicStartupUiState()
        val presentation = resolveDynamicPagePresentation(state, 0, null)

        assertEquals("all", state.timelineRequestType)
        assertTrue(state.isLoading)
        assertTrue(presentation.items.isEmpty())
        assertTrue(presentation.isLoading)
        assertNull(presentation.error)
    }

    @Test
    fun restoredTimelineTabStartsLoadingBeforeActivation() {
        for (selectedTab in 1..3) {
            val state = createDynamicStartupUiState(selectedTab)
            val presentation = resolveDynamicPagePresentation(state, selectedTab, null)

            assertEquals(resolveDynamicFeedRequestType(selectedTab), state.timelineRequestType)
            assertTrue(state.isLoading)
            assertTrue(presentation.items.isEmpty())
            assertTrue(presentation.isLoading)
            assertNull(presentation.error)
        }
    }

    @Test
    fun selectedUserFeedNeverFallsBackToTimelineLoading() {
        // 9ee5fc5fe「合并动态分类并按当前分类筛选 UP 主内容」删掉了 logicalTab == 4 分支：
        // 现在逻辑 tab 是 0..3 四个，其中已选作者流在 0 / 1 / 3 生效
        // （生产 shouldUseSelectedUserDynamicFeed:225），作者 tab 是追加页、逻辑索引是 0。
        // 所以「选中 UP 主」必须按逻辑 tab + 已选作者来表达，
        // 沿用已经不存在的 tab 4 只会得到一条永远绿但没意义的用例。
        for (logicalTab in listOf(0, 1, 3)) {
            val state = createDynamicStartupUiState(logicalTab)
            val presentation = resolveDynamicPagePresentation(state, logicalTab, 123L)

            assertTrue(presentation.isSelectedUserFeed)
            assertFalse(presentation.isLoading)
            assertNull(presentation.error)
        }
        // 反向：tab 2（番剧）不在生效档位里，选了作者也仍是普通时间线流。
        assertFalse(
            resolveDynamicPagePresentation(createDynamicStartupUiState(2), 2, 123L).isSelectedUserFeed
        )
    }

    @Test
    fun successfulEmptyResponseEndsStartupLoading() {
        val initialState = createDynamicStartupUiState()
        val state = updateDynamicTimelinePage(initialState, "all") { page ->
            resolveDynamicTimelinePageAfterSuccess(
                currentPage = page,
                incomingItems = emptyList(),
                isRefresh = true,
                incrementalRefreshEnabled = false,
                hasMore = false,
            )
        }
        val presentation = resolveDynamicPagePresentation(state, 0, null)

        assertTrue(presentation.items.isEmpty())
        assertFalse(presentation.isLoading)
        assertFalse(presentation.hasMore)
        assertNull(presentation.error)
    }

    @Test
    fun failedInitialRequestEndsStartupLoadingAndShowsError() {
        val initialState = createDynamicStartupUiState(1)
        val state = updateDynamicTimelinePage(initialState, "video") { page ->
            resolveDynamicTimelinePageAfterFailure(
                currentPage = page,
                errorMessage = "network unavailable",
                refresh = true,
            )
        }
        val presentation = resolveDynamicPagePresentation(state, 1, null)

        assertFalse(presentation.isLoading)
        assertEquals("network unavailable", presentation.error)
        assertEquals(DynamicFeedErrorSource.INITIAL_LOAD, state.errorSource)
    }

    @Test
    fun sameAccountWithNoRequestCanUseCachePlaceholder() {
        assertTrue(shouldApplyDeferredDynamicCache(true, null, null, false))
    }

    @Test
    fun switchingAccountsDuringCacheReadRejectsOldCache() {
        assertFalse(shouldApplyDeferredDynamicCache(false, null, null, false))
    }

    @Test
    fun newerTimelineRequestRejectsCacheEvenBeforeItReturnsItems() {
        assertFalse(shouldApplyDeferredDynamicCache(true, null, 1L, false))
        assertFalse(shouldApplyDeferredDynamicCache(true, 1L, 2L, false))
    }

    @Test
    fun requestAlreadyStartedBeforeCacheReadKeepsItsLoadingState() {
        assertFalse(shouldApplyDeferredDynamicCache(true, 1L, 1L, false))
    }

    @Test
    fun existingTimelineItemsCannotBeOverwrittenByStartupCache() {
        assertFalse(shouldApplyDeferredDynamicCache(true, null, null, true))
    }
}
