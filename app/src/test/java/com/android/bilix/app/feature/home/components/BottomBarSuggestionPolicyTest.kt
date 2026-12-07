package com.android.bilix.app.feature.home.components

import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.store.BottomBarSearchLayoutMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BottomBarSuggestionPolicyTest {

    @Test
    fun `suggestion follows toggle expanded state and non blank query`() {
        assertTrue(
            shouldShowBottomBarSuggestions(
                suggestionEnabled = true,
                expanded = true,
                query = "129",
                dismissed = false,
            )
        )
        assertFalse(
            shouldShowBottomBarSuggestions(
                suggestionEnabled = false,
                expanded = true,
                query = "129",
                dismissed = false,
            )
        )
        assertFalse(
            shouldShowBottomBarSuggestions(
                suggestionEnabled = true,
                expanded = false,
                query = "129",
                dismissed = false,
            )
        )
        assertFalse(
            shouldShowBottomBarSuggestions(
                suggestionEnabled = true,
                expanded = true,
                query = "   ",
                dismissed = false,
            )
        )
        assertFalse(
            shouldShowBottomBarSuggestions(
                suggestionEnabled = true,
                expanded = true,
                query = "129",
                dismissed = true,
            )
        )
    }

    @Test
    fun `FULL_DOCK capsule expansion still enables suggestion gate`() {
        // 真机 bug 核心回归：联想展开判据不得被 HOME_AND_SEARCH 布局模式绑架。
        val gateExpanded = resolveBottomBarSuggestionGateExpanded(
            effectiveExpanded = true,
            searchLayoutMode = BottomBarSearchLayoutMode.FULL_DOCK,
        )
        assertTrue(gateExpanded)
        assertTrue(
            shouldShowBottomBarSuggestions(
                suggestionEnabled = true,
                expanded = gateExpanded,
                query = "原神",
                dismissed = false,
            )
        )
        // 视觉展开态在 FULL_DOCK 下依旧为 false，保证胶囊外形不回归；
        // 但它不再决定联想是否显示。
        assertFalse(
            resolveBiliPaiBottomBarSearchFieldExpanded(
                searchExpanded = true,
                searchLayoutMode = BottomBarSearchLayoutMode.FULL_DOCK,
            )
        )
        assertTrue(
            resolveBiliPaiBottomBarSearchFieldExpanded(
                searchExpanded = true,
                searchLayoutMode = BottomBarSearchLayoutMode.HOME_AND_SEARCH,
            )
        )
        assertFalse(
            resolveBottomBarSuggestionGateExpanded(
                effectiveExpanded = false,
                searchLayoutMode = BottomBarSearchLayoutMode.FULL_DOCK,
            )
        )
    }

    @Test
    fun `anchor places popup bottom above capsule after host overlap and height`() {
        val capsuleTop = 1800f
        val gapPx = 36f
        val overlapPx = 24f
        val popupHeightPx = 960f
        val anchor = resolveBottomBarSuggestionAnchor(
            capsuleLeft = 100f,
            capsuleTop = capsuleTop,
            capsuleRight = 900f,
            gapPx = gapPx,
            overlapPx = overlapPx,
            popupHeightPx = popupHeightPx,
        )

        assertEquals(100f, anchor.left)
        assertEquals(900f, anchor.right)
        assertEquals(anchor.top, anchor.bottom)
        // 宿主 y = anchor.top - overlap 是弹窗上沿；下沿 = 上沿 + 弹窗高度。
        val popupTop = anchor.top - overlapPx
        assertEquals(capsuleTop - gapPx, popupTop + popupHeightPx)
        assertTrue(popupTop + popupHeightPx < capsuleTop)
    }

    @Test
    fun `suggestion toggle expands capsule in place instead of opening search screen`() {
        assertEquals(
            BottomBarSearchExpansionOverride.EXPANDED,
            resolveBottomBarSearchExpansionOverrideOnSuggestionClick(
                suggestionEnabled = true,
                currentItem = BottomNavItem.HOME,
                searchEnabled = true,
            ),
        )
        assertEquals(
            null,
            resolveBottomBarSearchExpansionOverrideOnSuggestionClick(
                suggestionEnabled = false,
                currentItem = BottomNavItem.HOME,
                searchEnabled = true,
            ),
        )
        assertEquals(
            null,
            resolveBottomBarSearchExpansionOverrideOnSuggestionClick(
                suggestionEnabled = true,
                currentItem = BottomNavItem.DYNAMIC,
                searchEnabled = true,
            ),
        )
        assertTrue(
            resolveBottomBarInlineSearchFieldExpanded(
                layoutAwareExpanded = false,
                inlineSuggestionActive = true,
                effectiveExpanded = true,
            )
        )
        assertFalse(
            resolveBottomBarInlineSearchFieldExpanded(
                layoutAwareExpanded = false,
                inlineSuggestionActive = true,
                effectiveExpanded = false,
            )
        )
        assertFalse(
            resolveBottomBarInlineSearchFieldExpanded(
                layoutAwareExpanded = false,
                inlineSuggestionActive = false,
                effectiveExpanded = true,
            )
        )
    }

    @Test
    fun `FULL_DOCK allocates expanded capsule width for inline suggestions`() {
        val containerWidth = 400.dp
        val collapsed = resolveBiliPaiBottomBarSearchLayout(
            containerWidth = containerWidth,
            itemCount = 5,
            minEdgePadding = 8.dp,
            searchEnabled = true,
            searchExpanded = true,
            searchLayoutMode = BottomBarSearchLayoutMode.FULL_DOCK,
        )
        val expanded = resolveBiliPaiBottomBarSearchLayout(
            containerWidth = containerWidth,
            itemCount = 5,
            minEdgePadding = 8.dp,
            searchEnabled = true,
            searchExpanded = true,
            searchLayoutMode = BottomBarSearchLayoutMode.FULL_DOCK,
            forceExpandedSearchWidth = true,
        )
        assertTrue(expanded.searchWidth > collapsed.searchWidth)
        assertTrue(expanded.dockWidth < collapsed.dockWidth)
    }

    @Test
    fun `inline suggestion override survives auto expand reset`() {
        assertTrue(
            shouldResetBottomBarSearchExpansionOverride(
                currentItem = BottomNavItem.HOME,
                bottomBarSearchEnabled = true,
                shouldAutoExpand = false,
                isPastTopThreshold = true,
            )
        )
        assertFalse(
            shouldResetBottomBarSearchExpansionOverride(
                currentItem = BottomNavItem.HOME,
                bottomBarSearchEnabled = true,
                shouldAutoExpand = false,
                isPastTopThreshold = true,
                inlineSuggestionActive = true,
            )
        )
    }
}
