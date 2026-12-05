package com.android.bilix.app.feature.settings

import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.AppAdaptiveSceneLayout
import com.android.bilix.app.core.ui.AppSplitLayoutState
import com.android.bilix.app.core.ui.AppSplitPane
import com.android.bilix.app.core.ui.resolveAppAdaptiveSceneLayout
import com.android.bilix.app.core.util.AppWindowAdaptiveInfo
import com.android.bilix.app.core.util.WindowHeightSizeClass
import com.android.bilix.app.core.util.WindowSizeClass
import com.android.bilix.app.core.util.WindowWidthSizeClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsTabletShellPolicyTest {
    @Test
    fun mediumAndExpandedWindowsResolveExpectedPaneCounts() {
        assertEquals(
            AppAdaptiveSceneLayout.OptionalTwoPane,
            resolveAppAdaptiveSceneLayout(adaptiveInfo(WindowWidthSizeClass.Medium)),
        )
        assertEquals(
            AppAdaptiveSceneLayout.TwoPane,
            resolveAppAdaptiveSceneLayout(adaptiveInfo(WindowWidthSizeClass.Expanded)),
        )
        assertEquals(
            AppAdaptiveSceneLayout.ThreePane,
            resolveAppAdaptiveSceneLayout(adaptiveInfo(WindowWidthSizeClass.ExtraLarge)),
        )
    }

    @Test
    fun paneNavigatorKeepsDetailSelectionAndPredictableBackHistory() {
        val state = AppSplitLayoutState(listOf(AppSplitPane.Primary))

        state.navigateTo(AppSplitPane.Secondary)
        assertEquals(AppSplitPane.Secondary, state.currentPane)
        assertTrue(state.navigateBack())
        assertEquals(AppSplitPane.Primary, state.currentPane)
    }

    private fun adaptiveInfo(widthClass: WindowWidthSizeClass) = AppWindowAdaptiveInfo(
        windowSizeClass = WindowSizeClass(
            widthSizeClass = widthClass,
            heightSizeClass = WindowHeightSizeClass.Medium,
            widthDp = 1000.dp,
            heightDp = 700.dp,
        ),
    )

    @Test
    fun shouldRenderSettingsTabletDetailPane_returnsTrueForCategoryOrSearch() {
        // Root settings with no category selected -> false (empty detail pane)
        kotlin.test.assertFalse(
            shouldRenderSettingsTabletDetailPane(selectedCategory = null, isSearchActive = false)
        )
        // Category selected -> true
        assertTrue(
            shouldRenderSettingsTabletDetailPane(
                selectedCategory = SettingsRootCategory.APPEARANCE_THEME,
                isSearchActive = false
            )
        )
        // Search active -> true (even with no category selected)
        assertTrue(
            shouldRenderSettingsTabletDetailPane(selectedCategory = null, isSearchActive = true)
        )
    }

    @Test
    fun isSettingsSearchNavKey_matchesSettingsSearch() {
        assertTrue(isSettingsSearchNavKey(com.android.bilix.app.navigation3.BiliPaiNavKey.SettingsSearch))
        kotlin.test.assertFalse(isSettingsSearchNavKey(com.android.bilix.app.navigation3.BiliPaiNavKey.Settings))
        kotlin.test.assertFalse(
            isSettingsSearchNavKey(com.android.bilix.app.navigation3.BiliPaiNavKey.AppearanceSettings)
        )
    }
}
