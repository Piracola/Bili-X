package com.android.bilix.app.feature.home

import com.android.bilix.app.core.ui.resolvePullRefreshThresholdDp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePullRefreshUiPolicyTest {

    @Test
    fun `resolvePullRefreshThresholdDp returns comfortable trigger distance`() {
        assertEquals(44f, resolvePullRefreshThresholdDp(), 0.001f)
    }

    @Test
    fun `shouldResetToTopOnRefreshStart returns false when already at top`() {
        assertFalse(shouldResetToTopOnRefreshStart(firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 0))
    }

    @Test
    fun `shouldResetToTopOnRefreshStart returns true when list is scrolled`() {
        assertTrue(shouldResetToTopOnRefreshStart(firstVisibleItemIndex = 1, firstVisibleItemScrollOffset = 0))
        assertTrue(shouldResetToTopOnRefreshStart(firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 12))
    }

    @Test
    fun `shouldResetToTopAfterIncrementalRefresh returns false for non-recommend category`() {
        assertFalse(
            shouldResetToTopAfterIncrementalRefresh(
                currentCategory = HomeCategory.POPULAR,
                newItemsCount = 3,
                isRefreshing = false,
                firstVisibleItemIndex = 2,
                firstVisibleItemScrollOffset = 0
            )
        )
    }

    @Test
    fun `shouldResetToTopAfterIncrementalRefresh returns true for follow even at top`() {
        assertTrue(
            shouldResetToTopAfterIncrementalRefresh(
                currentCategory = HomeCategory.FOLLOW,
                newItemsCount = 2,
                isRefreshing = false,
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0
            )
        )
    }

    @Test
    fun `shouldResetToTopAfterIncrementalRefresh returns false while refreshing`() {
        assertFalse(
            shouldResetToTopAfterIncrementalRefresh(
                currentCategory = HomeCategory.RECOMMEND,
                newItemsCount = 3,
                isRefreshing = true,
                firstVisibleItemIndex = 2,
                firstVisibleItemScrollOffset = 0
            )
        )
    }

    @Test
    fun `shouldResetToTopAfterIncrementalRefresh returns false when no new items`() {
        assertFalse(
            shouldResetToTopAfterIncrementalRefresh(
                currentCategory = HomeCategory.RECOMMEND,
                newItemsCount = 0,
                isRefreshing = false,
                firstVisibleItemIndex = 2,
                firstVisibleItemScrollOffset = 0
            )
        )
    }

    @Test
    fun `shouldResetToTopAfterIncrementalRefresh returns false when already at top`() {
        assertFalse(
            shouldResetToTopAfterIncrementalRefresh(
                currentCategory = HomeCategory.RECOMMEND,
                newItemsCount = 3,
                isRefreshing = false,
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0
            )
        )
    }

    @Test
    fun `shouldResetToTopAfterIncrementalRefresh returns true when recommend has new items and list is scrolled`() {
        assertTrue(
            shouldResetToTopAfterIncrementalRefresh(
                currentCategory = HomeCategory.RECOMMEND,
                newItemsCount = 3,
                isRefreshing = false,
                firstVisibleItemIndex = 2,
                firstVisibleItemScrollOffset = 0
            )
        )
    }
}
