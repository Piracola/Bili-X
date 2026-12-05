package com.android.bilix.app.navigation

import com.android.bilix.app.feature.home.components.BottomNavItem
import com.android.bilix.app.navigation3.BiliPaiNavEntryContentRole
import com.android.bilix.app.navigation3.BiliPaiNavKey
import com.android.bilix.app.navigation3.legacyRouteToBiliPaiNavKey
import com.android.bilix.app.navigation3.resolveBiliPaiNavEntryContentRole
import com.android.bilix.app.navigation3.toLegacyRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ListenVideoNavigationPolicyTest {

    @Test
    fun `listen video route round trips and owns top level role`() {
        assertEquals(ScreenRoutes.ListenVideo.route, BiliPaiNavKey.ListenVideo.toLegacyRoute())
        assertEquals(
            BiliPaiNavKey.ListenVideo,
            legacyRouteToBiliPaiNavKey(ScreenRoutes.ListenVideo.route)
        )
        assertEquals(
            BiliPaiNavEntryContentRole.LISTEN_VIDEO,
            resolveBiliPaiNavEntryContentRole(BiliPaiNavKey.ListenVideo)
        )
        assertEquals(ScreenRoutes.ListenVideo.route, BottomNavItem.LISTEN_VIDEO.route)
    }

    @Test
    fun `listen video is a visible bottom pager destination`() {
        val visibleItems = resolveVisibleBottomBarItems(
            listOf("HOME", "DYNAMIC", "HISTORY", "LISTEN_VIDEO", "PROFILE")
        )

        assertEquals(BottomNavItem.LISTEN_VIDEO, visibleItems[3])
        assertEquals(
            3,
            resolveBottomPagerPageForRoute(ScreenRoutes.ListenVideo.route, visibleItems)
        )
        assertTrue(shouldBypassNavigationDebounceForRoute(ScreenRoutes.ListenVideo.route))
    }
}
