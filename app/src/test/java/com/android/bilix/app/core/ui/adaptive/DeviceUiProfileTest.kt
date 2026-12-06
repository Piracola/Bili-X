package com.android.bilix.app.core.ui.adaptive

import com.android.bilix.app.core.util.WindowWidthSizeClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DeviceUiProfileTest {

    @Test
    fun expandedTablet_usesNormalMotionTier() {
        val profile = resolveDeviceUiProfile(
            widthSizeClass = WindowWidthSizeClass.Expanded
        )

        // Enhanced 只给 Large 及以上档位，Expanded 仍是 Normal。
        assertEquals(MotionTier.Normal, profile.motionTier)
        assertEquals(true, profile.isTablet)
    }

    @Test
    fun mediumTablet_usesNormalMotionTier() {
        val profile = resolveDeviceUiProfile(
            widthSizeClass = WindowWidthSizeClass.Medium
        )

        assertEquals(MotionTier.Normal, profile.motionTier)
        assertEquals(true, profile.isTablet)
    }

    @Test
    fun compactPhone_usesNormalMotionAndNotTablet() {
        val profile = resolveDeviceUiProfile(
            widthSizeClass = WindowWidthSizeClass.Compact
        )

        assertEquals(MotionTier.Normal, profile.motionTier)
        assertFalse(profile.isTablet)
    }
}
