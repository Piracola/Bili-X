package com.android.bilix.app.feature.video.screen

import com.android.bilix.app.core.store.TabletSecondaryDefaultTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TabletVideoLayoutPolicyTest {

    @Test
    fun secondaryPaneDefaultFindsTheRequestedTabInEitherOrder() {
        assertEquals(
            0,
            resolveTabletSecondaryDefaultTabIndex(
                tabs = listOf(TabletSecondaryTab.RELATED, TabletSecondaryTab.COMMENTS),
                preferRelated = true,
            ),
        )
        assertEquals(
            1,
            resolveTabletSecondaryDefaultTabIndex(
                tabs = listOf(TabletSecondaryTab.COMMENTS, TabletSecondaryTab.RELATED),
                preferRelated = true,
            ),
        )
        assertEquals(
            1,
            resolveTabletSecondaryDefaultTabIndex(
                tabs = listOf(TabletSecondaryTab.RELATED, TabletSecondaryTab.COMMENTS),
                preferRelated = false,
            ),
        )
        assertEquals(1, resolveTabletCinemaDefaultTab(TabletSecondaryDefaultTab.RELATED))
        assertEquals(0, resolveTabletCinemaDefaultTab(TabletSecondaryDefaultTab.COMMENTS))
        assertEquals(
            1,
            resolveTabletCommentTabIndex(
                listOf(TabletSecondaryTab.RELATED, TabletSecondaryTab.COMMENTS),
            ),
        )
        assertEquals(TabletSecondaryDefaultTab.RELATED, TabletSecondaryDefaultTab.fromValue(99))
        assertTrue(shouldShowTabletSecondaryDanmakuActions())
        assertTrue(shouldShowTabletSecondaryDanmakuActions(enabled = true))
        assertFalse(shouldShowTabletSecondaryDanmakuActions(enabled = false))
    }

    @Test
    fun expandedTablet_prioritizesPrimaryPaneWidth() {
        val policy = resolveTabletVideoLayoutPolicy(widthDp = 1280)

        assertEquals(0.72f, policy.primaryRatio)
        assertEquals(1080, policy.playerMaxWidthDp)
        assertEquals(1000, policy.infoMaxWidthDp)
    }

    @Test
    fun ultraWideTablet_balancesPaneRatioAndPlayerCap() {
        val policy = resolveTabletVideoLayoutPolicy(widthDp = 1920)

        assertEquals(0.66f, policy.primaryRatio)
        assertTrue(policy.playerMaxWidthDp >= 1240)
        assertTrue(policy.infoMaxWidthDp >= 1160)
    }

    @Test
    fun ultraWidePolicy_keepsLargePrimaryPane() {
        val policy = resolveTabletVideoLayoutPolicy(widthDp = 1920)

        assertEquals(0.66f, policy.primaryRatio)
        assertEquals(1240, policy.playerMaxWidthDp)
        assertEquals(1160, policy.infoMaxWidthDp)
    }
}
