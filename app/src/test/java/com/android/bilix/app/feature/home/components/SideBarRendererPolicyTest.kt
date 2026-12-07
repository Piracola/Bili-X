package com.android.bilix.app.feature.home.components

import com.android.bilix.app.core.ui.PresetPrimitiveRenderer
import com.android.bilix.app.core.ui.resolveAppNavigationCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SideBarRendererPolicyTest {

    @Test
    fun miuixVariantRoutesToOfficialNavigationRail() {
        assertEquals(
            true,
            resolveAppNavigationCapabilities(PresetPrimitiveRenderer.MIUIX_BRIDGED).usePlatformSideRail
        )
    }

    @Test
    fun materialKeepsFrostedSideBar() {
        assertEquals(
            false,
            resolveAppNavigationCapabilities(PresetPrimitiveRenderer.MATERIAL3).usePlatformSideRail
        )
    }

    @Test
    fun expandableRailOnlyOnExpandedWidthClass() {
        assertTrue(shouldUseExpandableMiuixSideBar(isExpandedWidthClass = true))
        assertFalse(shouldUseExpandableMiuixSideBar(isExpandedWidthClass = false))
    }

    @Test
    fun officialSideBarItemRequiresNoSkinBitmap() {
        assertTrue(shouldUseMiuixOfficialSideBarItem(skinIconPath = null))
        assertFalse(shouldUseMiuixOfficialSideBarItem(skinIconPath = "/skin/home.png"))
    }

    @Test
    fun homeDoubleTapMapsFromRapidSuccessiveClicks() {
        assertEquals(
            HomeSideBarClickAction.NAVIGATE,
            resolveHomeSideBarClickAction(
                item = BottomNavItem.HOME,
                nowMs = 1_000L,
                lastHomeClickMs = 0L
            )
        )
        assertEquals(
            HomeSideBarClickAction.HOME_DOUBLE_TAP,
            resolveHomeSideBarClickAction(
                item = BottomNavItem.HOME,
                nowMs = 1_200L,
                lastHomeClickMs = 1_000L
            )
        )
        assertEquals(
            HomeSideBarClickAction.NAVIGATE,
            resolveHomeSideBarClickAction(
                item = BottomNavItem.DYNAMIC,
                nowMs = 1_200L,
                lastHomeClickMs = 1_000L
            )
        )
    }

    @Test
    fun dynamicDoubleTapMapsFromRapidSuccessiveClicks() {
        assertFalse(
            resolveDynamicSideBarClickAction(
                item = BottomNavItem.DYNAMIC,
                nowMs = 1_000L,
                lastDynamicClickMs = 0L
            )
        )
        assertTrue(
            resolveDynamicSideBarClickAction(
                item = BottomNavItem.DYNAMIC,
                nowMs = 1_200L,
                lastDynamicClickMs = 1_000L
            )
        )
        assertFalse(
            resolveDynamicSideBarClickAction(
                item = BottomNavItem.HOME,
                nowMs = 1_200L,
                lastDynamicClickMs = 1_000L
            )
        )
        assertFalse(
            resolveDynamicSideBarClickAction(
                item = BottomNavItem.DYNAMIC,
                nowMs = 1_400L,
                lastDynamicClickMs = 1_000L
            )
        )
    }
}
