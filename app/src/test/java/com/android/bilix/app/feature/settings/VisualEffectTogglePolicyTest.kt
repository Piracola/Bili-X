package com.android.bilix.app.feature.settings

import com.android.bilix.app.core.store.HomeSettings
import com.android.bilix.app.core.store.resolveEffectiveHomeSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VisualEffectTogglePolicyTest {

    @Test
    fun `progressive top blur no longer rewrites the shared material tier`() {
        assertTrue(resolveProgressiveTopBlurToggleState(enableProgressiveTopBlur = true).progressiveTopBlurEnabled)
        assertFalse(resolveProgressiveTopBlurToggleState(enableProgressiveTopBlur = false).progressiveTopBlurEnabled)
    }

    @Test
    fun `android native preset preserves the bottom bar liquid glass choice`() {
        val enabled = resolveEffectiveHomeSettings(
            HomeSettings(isBottomBarLiquidGlassEnabled = true),
        )
        val disabled = resolveEffectiveHomeSettings(
            HomeSettings(
                isBottomBarLiquidGlassEnabled = false,
                androidNativeLiquidGlassEnabled = true
            ),
        )

        assertTrue(enabled.isBottomBarLiquidGlassEnabled)
        assertFalse(disabled.isBottomBarLiquidGlassEnabled)
    }
}
