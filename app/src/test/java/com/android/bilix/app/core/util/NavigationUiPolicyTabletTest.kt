package com.android.bilix.app.core.util

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationUiPolicyTabletTest {

    @Test
    fun sidebarEnabledOnBookPostureBecauseCreaseIsVertical() {
        val windowSizeClass = WindowSizeClass(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Medium,
            widthDp = 900.dp,
            heightDp = 800.dp
        )
        // Book 姿态的铰链在屏幕中央（竖向），侧栏留在最左侧、远离折痕，所以不禁用；
        // 只有 Tabletop 的横向铰链会压到侧栏（NavigationUiPolicy.kt:16-23 的注释）。
        assertTrue(
            shouldUseSidebarNavigationForLayout(
                windowSizeClass = windowSizeClass,
                tabletUseSidebar = true,
                foldPosture = AppFoldPosture.Book
            )
        )
    }

    @Test
    fun sidebarDisabledOnTabletopPosture() {
        val windowSizeClass = WindowSizeClass(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Medium,
            widthDp = 900.dp,
            heightDp = 800.dp
        )
        assertFalse(
            shouldUseSidebarNavigationForLayout(
                windowSizeClass = windowSizeClass,
                tabletUseSidebar = true,
                foldPosture = AppFoldPosture.Tabletop
            )
        )
    }

    @Test
    fun sidebarEnabledOnFlatWhenUserPrefers() {
        val windowSizeClass = WindowSizeClass(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            heightSizeClass = WindowHeightSizeClass.Medium,
            widthDp = 900.dp,
            heightDp = 800.dp
        )
        assertTrue(
            shouldUseSidebarNavigationForLayout(
                windowSizeClass = windowSizeClass,
                tabletUseSidebar = true,
                foldPosture = AppFoldPosture.Flat
            )
        )
    }

    @Test
    fun expandedRailDisabledOnFoldPosture() {
        val windowSizeClass = WindowSizeClass(
            widthSizeClass = WindowWidthSizeClass.Large,
            heightSizeClass = WindowHeightSizeClass.Medium,
            widthDp = 1300.dp,
            heightDp = 800.dp
        )
        assertFalse(
            shouldUseExpandedNavigationRailForLayout(
                windowSizeClass = windowSizeClass,
                foldPosture = AppFoldPosture.Book
            )
        )
    }

    @Test
    fun expandedRailEnabledOnLargeFlat() {
        val windowSizeClass = WindowSizeClass(
            widthSizeClass = WindowWidthSizeClass.Large,
            heightSizeClass = WindowHeightSizeClass.Medium,
            widthDp = 1300.dp,
            heightDp = 800.dp
        )
        assertTrue(
            shouldUseExpandedNavigationRailForLayout(
                windowSizeClass = windowSizeClass,
                foldPosture = AppFoldPosture.Flat
            )
        )
    }
}
