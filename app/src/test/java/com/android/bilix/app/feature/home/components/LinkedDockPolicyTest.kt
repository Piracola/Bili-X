package com.android.bilix.app.feature.home.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LinkedDockPolicyTest {
    @Test
    fun onlyTheActiveDockSearchAvoidsTheKeyboard() {
        assertTrue(shouldLinkedDockAvoidIme(LinkedDockPhase.Search, isTopLevelDestination = true))
        LinkedDockPhase.entries.forEach { phase ->
            // 顶部搜索覆盖首页时，即便 dock 曾处于输入态也不能跟随该页的键盘。
            assertFalse(shouldLinkedDockAvoidIme(phase, isTopLevelDestination = false))
            if (phase != LinkedDockPhase.Search) {
                assertFalse(shouldLinkedDockAvoidIme(phase, isTopLevelDestination = true))
            }
        }
    }

    @Test
    fun glassHandoffIsContinuousMonotonicAndBoundedInBothDirections() {
        assertEquals(0f, resolveLinkedDockGlassHandoffProgress(-0.1f))
        assertEquals(1f, resolveLinkedDockGlassHandoffProgress(1.1f))
        assertEquals(0.125f, resolveLinkedDockGlassHandoffProgress(0.17f), 0.0001f)
        val forward = (0..100).map { resolveLinkedDockGlassHandoffProgress(it / 100f) }
        assertTrue(forward.zipWithNext().all { (a, b) -> b >= a && b - a < 0.09f })
        assertEquals(forward.reversed(), (100 downTo 0).map { resolveLinkedDockGlassHandoffProgress(it / 100f) })
        forward.forEach { compactAlpha ->
            val navigationAlpha = 1f - compactAlpha
            assertEquals(1f, navigationAlpha + compactAlpha, 0.0001f)
        }
    }

    @Test
    fun expandedDockKeepsSearchBesideActualNavigationWidth() {
        assertEquals(
            196,
            resolveLinkedDockNavigationX(
                maximumWidth = 600,
                navigationWidth = 144,
                button = 56,
                gap = 8,
                searchEnabled = true,
            ),
        )
        assertEquals(
            348,
            resolveLinkedDockSearchX(
                maximumWidth = 600,
                navigationWidth = 144,
                searchWidth = 56,
                button = 56,
                gap = 8,
                mergeProgress = 0f,
                searchProgress = 0f,
            ),
        )
        assertEquals(
            544,
            resolveLinkedDockSearchX(
                maximumWidth = 600,
                navigationWidth = 144,
                searchWidth = 56,
                button = 56,
                gap = 8,
                mergeProgress = 1f,
                searchProgress = 0f,
            ),
        )
    }

    @Test
    fun searchInsideDockCentersFullNavigationAndDetachesSearchFromTrailingEdge() {
        val navX = resolveLinkedDockNavigationX(
            maximumWidth = 600,
            navigationWidth = 400,
            button = 56,
            gap = 8,
            searchEnabled = true,
            searchInsideDock = true,
        )
        assertEquals(100, navX)
        assertEquals(
            444,
            resolveLinkedDockSearchX(
                maximumWidth = 600,
                navigationWidth = 400,
                searchWidth = 56,
                button = 56,
                gap = 8,
                mergeProgress = 0f,
                searchProgress = 0f,
                searchInsideDock = true,
            ),
        )
        assertEquals(
            544,
            resolveLinkedDockSearchX(
                maximumWidth = 600,
                navigationWidth = 400,
                searchWidth = 56,
                button = 56,
                gap = 8,
                mergeProgress = 1f,
                searchProgress = 0f,
                searchInsideDock = true,
            ),
        )
        assertEquals(0f, resolveLinkedDockDetachedSearchAlpha(0f, 0f, searchInsideDock = true))
        assertEquals(1f, resolveLinkedDockDetachedSearchAlpha(0.5f, 0f, searchInsideDock = true))
        assertEquals(1f, resolveLinkedDockDetachedSearchAlpha(0f, 0f, searchInsideDock = false))
    }

    @Test
    fun globalCollapseRequestUsesCompactPhaseOnlyWhenSearchMergeIsEnabled() {
        assertEquals(
            LinkedDockPhase.Compact,
            resolveLinkedDockRestingPhase(collapseRequested = true, searchMergeEnabled = true),
        )
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockRestingPhase(collapseRequested = true, searchMergeEnabled = false),
        )
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockRestingPhase(collapseRequested = false, searchMergeEnabled = true),
        )
    }

    @Test
    fun compactSearchDockKeepsHomeAndSearchOnOneRow() {
        val geometry = resolveLinkedDockGeometry(
            width = 336,
            button = 56,
            barHeight = 64,
            gap = 8,
            searchEnabled = true,
            searchProgress = 1f,
        )
        assertEquals(272, geometry.searchWidth)
        assertEquals(0, geometry.top)
        assertEquals(64, geometry.height)
    }

    @Test
    fun collapsedDockWithoutSearchMergeStaysExpanded() {
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockRestingPhase(collapseRequested = true, searchMergeEnabled = false),
        )
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockRestingPhase(collapseRequested = false, searchMergeEnabled = false),
        )
    }

    @Test
    fun searchDismissRestoresExpandedUnlessSearchMergeKeepsCompact() {
        assertEquals(LinkedDockPhase.Expanded, resolveLinkedDockPhaseOnSearchDismiss())
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockPhaseOnSearchDismiss(
                previousPhase = LinkedDockPhase.Compact,
                searchMergeEnabled = false,
            ),
        )
        assertEquals(
            LinkedDockPhase.Compact,
            resolveLinkedDockPhaseOnSearchDismiss(
                previousPhase = LinkedDockPhase.Compact,
                searchMergeEnabled = true,
            ),
        )
        assertTrue(shouldResetLinkedDockSearchQuery(LinkedDockPhase.Expanded))
        assertTrue(shouldResetLinkedDockSearchQuery(LinkedDockPhase.Compact))
        assertFalse(shouldResetLinkedDockSearchQuery(LinkedDockPhase.Search))
    }

    @Test
    fun compactPhaseIsDroppedOnceSearchMergeIsTurnedOff() {
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockPhaseOnSearchMergeChange(LinkedDockPhase.Compact, searchMergeEnabled = false),
        )
        assertEquals(
            LinkedDockPhase.Compact,
            resolveLinkedDockPhaseOnSearchMergeChange(LinkedDockPhase.Compact, searchMergeEnabled = true),
        )
        assertEquals(
            LinkedDockPhase.Search,
            resolveLinkedDockPhaseOnSearchMergeChange(LinkedDockPhase.Search, searchMergeEnabled = false),
        )
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockPhaseOnSearchMergeChange(LinkedDockPhase.Expanded, searchMergeEnabled = false),
        )
    }

    @Test
    fun initialPhasePreservesSavedPhaseAcrossMounts() {
        assertEquals(
            LinkedDockPhase.Search,
            resolveLinkedDockInitialPhase(
                currentItem = BottomNavItem.HOME,
                collapseRequested = false,
                savedPhase = LinkedDockPhase.Search,
            ),
        )
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockInitialPhase(
                currentItem = BottomNavItem.HOME,
                collapseRequested = false,
                savedPhase = LinkedDockPhase.Compact,
            ),
        )
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockInitialPhase(
                currentItem = BottomNavItem.HOME,
                collapseRequested = false,
                savedPhase = null,
            ),
        )
        assertEquals(
            LinkedDockPhase.Compact,
            resolveLinkedDockInitialPhase(
                currentItem = BottomNavItem.DYNAMIC,
                collapseRequested = true,
                savedPhase = null,
                searchMergeEnabled = true,
            ),
        )
        assertEquals(
            LinkedDockPhase.Expanded,
            resolveLinkedDockInitialPhase(
                currentItem = BottomNavItem.DYNAMIC,
                collapseRequested = true,
                savedPhase = null,
                searchMergeEnabled = false,
            ),
        )
    }

    @Test
    fun dockWithoutPlaybackKeepsASingleRowAtEveryWidth() {
        for (width in listOf(240, 336, 600)) {
            for (searchEnabled in listOf(false, true)) {
                val geometry = resolveLinkedDockGeometry(
                    width = width,
                    button = 56,
                    barHeight = 64,
                    gap = 8,
                    searchEnabled = searchEnabled,
                    searchProgress = 1f,
                )
                assertEquals(0, geometry.top)
                assertEquals(64, geometry.height)
                if (searchEnabled) {
                    assertTrue(geometry.searchWidth >= 56)
                    assertTrue(geometry.searchWidth <= width - 56)
                } else {
                    assertEquals(0, geometry.searchWidth)
                }
            }
        }
    }

    @Test
    fun searchCapsuleFillsTheRemainingRowWithoutPlayback() {
        for (width in listOf(240, 296, 336, 600)) {
            val geometry = resolveLinkedDockGeometry(
                width = width,
                button = 56,
                barHeight = 64,
                gap = 8,
                searchEnabled = true,
                searchProgress = 1f,
            )
            // 按钮 + 搜索胶囊 + 尾部间距恰好铺满一行。
            assertEquals(width, 56 + geometry.searchWidth + 8)
        }
    }

    @Test
    fun narrowAndWideLayoutsDoNotOverlapAtRest() {
        for (width in listOf(240, 296, 336, 600)) {
            val geometry = resolveLinkedDockGeometry(
                width = width,
                button = 56,
                barHeight = 64,
                gap = 8,
                searchEnabled = true,
                searchProgress = 1f,
            )
            assertTrue(geometry.searchWidth >= 56)
            val occupiedWidth = 56 + geometry.searchWidth + 8
            assertEquals(width, occupiedWidth)
        }
    }

    @Test
    fun outOfRangeAnimationProgressCannotProduceNegativeSizes() {
        val geometry = resolveLinkedDockGeometry(
            width = 336,
            button = 56,
            barHeight = 64,
            gap = 8,
            searchEnabled = true,
            searchProgress = 1.04f,
        )
        assertEquals(0, geometry.top)
        assertEquals(272, geometry.searchWidth)
        assertEquals(64, geometry.height)
    }

    @Test
    fun homeScrollDirectionChangeStartsANewThreshold() {
        assertEquals(16f, accumulateDockScroll(10f, 6f))
        assertEquals(-3f, accumulateDockScroll(16f, -3f))
        assertEquals(-13f, accumulateDockScroll(-3f, -10f))
    }

    @Test
    fun backHandlerOnlyEnabledForSearchAtTopLevel() {
        assertTrue(shouldEnableLinkedDockBackHandler(LinkedDockPhase.Search, isTopLevelDestination = true))
        kotlin.test.assertFalse(shouldEnableLinkedDockBackHandler(LinkedDockPhase.Search, isTopLevelDestination = false))
        kotlin.test.assertFalse(shouldEnableLinkedDockBackHandler(LinkedDockPhase.Compact, isTopLevelDestination = true))
        kotlin.test.assertFalse(shouldEnableLinkedDockBackHandler(LinkedDockPhase.Compact, isTopLevelDestination = false))
        kotlin.test.assertFalse(shouldEnableLinkedDockBackHandler(LinkedDockPhase.Expanded, isTopLevelDestination = true))
        kotlin.test.assertFalse(shouldEnableLinkedDockBackHandler(LinkedDockPhase.Expanded, isTopLevelDestination = false))
    }

    @Test
    fun scrollCompactIntentNeedsAFullThresholdInEitherDirection() {
        assertNull(resolveScrollCompactIntent(23f, 24f))
        assertEquals(true, resolveScrollCompactIntent(24f, 24f))
        assertEquals(false, resolveScrollCompactIntent(-24f, 24f))
    }

    @Test
    fun searchScrollMergeWorksWithoutPlaybackAndRespectsTheSwitch() {
        assertEquals(LinkedDockPhase.Compact, resolveLinkedDockScrollPhase(24f, 24f,
            searchEnabled = true, mergeOnScrollDownEnabled = true))
        assertEquals(null, resolveLinkedDockScrollPhase(24f, 24f,
            searchEnabled = true, mergeOnScrollDownEnabled = false))
        assertEquals(null, resolveLinkedDockScrollPhase(24f, 24f,
            searchEnabled = false, mergeOnScrollDownEnabled = true))
        assertEquals(null, resolveLinkedDockScrollPhase(23f, 24f,
            searchEnabled = true, mergeOnScrollDownEnabled = true))
        assertEquals(LinkedDockPhase.Expanded, resolveLinkedDockScrollPhase(-24f, 24f,
            searchEnabled = true, mergeOnScrollDownEnabled = false))
    }

    @Test
    fun searchMergeTakesPrecedenceOverStandaloneNavigationCompacting() {
        assertFalse(shouldUseScrollCompactNavigation(enabled = true, searchMergeEnabled = true))
        assertTrue(shouldUseScrollCompactNavigation(enabled = true, searchMergeEnabled = false))
        assertFalse(shouldUseScrollCompactNavigation(enabled = false, searchMergeEnabled = false))
    }

    @Test
    fun mergedSearchSurvivesReconciliationRemountAndInputDismissal() {
        assertEquals(LinkedDockPhase.Compact, resolveLinkedDockPhaseOnSearchMergeChange(
            LinkedDockPhase.Compact, searchMergeEnabled = true))
        assertEquals(LinkedDockPhase.Compact, resolveLinkedDockInitialPhase(
            BottomNavItem.HOME, collapseRequested = false, savedPhase = LinkedDockPhase.Compact,
            searchMergeEnabled = true))
        assertEquals(LinkedDockPhase.Compact, resolveLinkedDockPhaseOnSearchDismiss(
            previousPhase = LinkedDockPhase.Compact, searchMergeEnabled = true))
        assertEquals(LinkedDockPhase.Expanded, resolveLinkedDockPhaseOnSearchMergeChange(
            LinkedDockPhase.Compact, searchMergeEnabled = false))
        assertEquals(LinkedDockPhase.Search, resolveLinkedDockPhaseOnSearchMergeChange(
            LinkedDockPhase.Search, searchMergeEnabled = false))
    }

}
