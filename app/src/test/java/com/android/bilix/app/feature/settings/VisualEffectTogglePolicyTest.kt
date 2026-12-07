package com.android.bilix.app.feature.settings

import com.android.bilix.app.core.store.HomeSettings
import com.android.bilix.app.core.store.resolveEffectiveHomeSettings
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VisualEffectTogglePolicyTest {

    @Test
    fun `top bar blur no longer coordinates with top liquid glass`() {
        val result = resolveTopBarBlurToggleState(
            enableHeaderBlur = true
        )

        assertTrue(result.headerBlurEnabled)
    }

    @Test
    fun `bottom bar blur toggles alone after the liquid glass switch is removed`() {
        assertTrue(resolveBottomBarBlurToggleState(enableBottomBarBlur = true).bottomBarBlurEnabled)
        assertFalse(resolveBottomBarBlurToggleState(enableBottomBarBlur = false).bottomBarBlurEnabled)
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
