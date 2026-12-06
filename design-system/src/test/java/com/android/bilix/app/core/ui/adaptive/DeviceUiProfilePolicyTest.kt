package com.android.bilix.app.core.ui.adaptive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeviceUiProfilePolicyTest {

    @Test
    fun expandedTabletUsesNormalMotionTier() {
        val profile = resolveDeviceUiProfileSpec(
            widthClass = AdaptiveWidthClass.Expanded,
        )

        // 只有 Large 及以上才给 Enhanced，与 app 模块的同名策略测试保持同一口径。
        assertEquals(MotionTier.Normal, profile.motionTier)
        assertTrue(profile.isTablet)
    }

    @Test
    fun largeTabletPrefersEnhancedMotionTier() {
        val profile = resolveDeviceUiProfileSpec(
            widthClass = AdaptiveWidthClass.Large,
        )

        assertEquals(MotionTier.Enhanced, profile.motionTier)
        assertTrue(profile.isTablet)
    }

    @Test
    fun mediumTabletUsesNormalMotionTier() {
        val profile = resolveDeviceUiProfileSpec(
            widthClass = AdaptiveWidthClass.Medium,
        )

        assertEquals(MotionTier.Normal, profile.motionTier)
        assertTrue(profile.isTablet)
    }

    @Test
    fun compactPhoneUsesNormalMotionAndIsNotTablet() {
        val profile = resolveDeviceUiProfileSpec(
            widthClass = AdaptiveWidthClass.Compact,
        )

        assertEquals(MotionTier.Normal, profile.motionTier)
        assertFalse(profile.isTablet)
    }
}
