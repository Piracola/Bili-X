package com.android.bilix.app.navigation

import com.android.bilix.app.core.ui.AppSplitPane
import com.android.bilix.app.feature.home.components.BottomNavItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class AdaptiveStateRestorationPolicyTest {

    @Test
    fun `logical page identity does not include window size or fold posture`() {
        assertEquals("bottom:${ScreenRoutes.Home.route}", resolveBottomPagerSaveableStateKey(BottomNavItem.HOME))
        assertEquals("bottom:${ScreenRoutes.Dynamic.route}", resolveBottomPagerSaveableStateKey(BottomNavItem.DYNAMIC))
        assertEquals(AppSplitPane.Primary.name, "Primary")
        assertEquals(AppSplitPane.Secondary.name, "Secondary")
        assertFalse(resolveBottomPagerSaveableStateKey(BottomNavItem.HOME).contains("Compact"))
        assertFalse(resolveBottomPagerSaveableStateKey(BottomNavItem.HOME).contains("Book"))
    }
}
