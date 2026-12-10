package com.android.bilix.app.navigation

import com.android.bilix.app.core.store.HomeSettings
import com.android.bilix.app.core.store.SettingsManager.BottomBarVisibilityMode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppNavigationAppearancePolicyTest {

    @Test
    fun scrollHideTakesPriorityOverCompactAndAudioMergeWithoutChangingSavedSettings() {
        for (glassEnabled in listOf(false, true)) {
            for (floating in listOf(false, true)) {
                val saved = HomeSettings(
                    androidNativeLiquidGlassEnabled = glassEnabled,
                    isBottomBarFloating = floating,
                    bottomBarScrollCompactEnabled = true,
                    linkedDockMergeOnScrollEnabled = true,
                )
                val effective = resolveBottomBarScrollSettings(saved, BottomBarVisibilityMode.SCROLL_HIDE)
                assertFalse(effective.bottomBarScrollCompactEnabled)
                assertFalse(effective.linkedDockMergeOnScrollEnabled)
                kotlin.test.assertEquals(
                    saved.copy(bottomBarScrollCompactEnabled = false, linkedDockMergeOnScrollEnabled = false),
                    effective,
                )
                assertTrue(saved.bottomBarScrollCompactEnabled)
                assertTrue(saved.linkedDockMergeOnScrollEnabled)
                kotlin.test.assertSame(saved, resolveBottomBarScrollSettings(saved, BottomBarVisibilityMode.ALWAYS_VISIBLE))
            }
        }
    }

    @Test
    fun scrollHideFollowsBothScrollDirectionsWhileFixedModesKeepTheirPriority() {
        assertFalse(resolveBottomBarVisibleForMode(BottomBarVisibilityMode.SCROLL_HIDE, scrollVisible = false))
        assertTrue(resolveBottomBarVisibleForMode(BottomBarVisibilityMode.SCROLL_HIDE, scrollVisible = true))
        for (scrollVisible in listOf(false, true)) {
            assertTrue(resolveBottomBarVisibleForMode(BottomBarVisibilityMode.ALWAYS_VISIBLE, scrollVisible))
            assertFalse(resolveBottomBarVisibleForMode(BottomBarVisibilityMode.ALWAYS_HIDDEN, scrollVisible))
        }
    }

    @Test
    fun fixedVisibilityModesPreserveExistingDockPreferences() {
        for (compact in listOf(false, true)) {
            for (merge in listOf(false, true)) {
                val saved = HomeSettings(bottomBarScrollCompactEnabled = compact, linkedDockMergeOnScrollEnabled = merge)
                kotlin.test.assertSame(saved, resolveBottomBarScrollSettings(saved, BottomBarVisibilityMode.ALWAYS_VISIBLE))
                kotlin.test.assertSame(saved, resolveBottomBarScrollSettings(saved, BottomBarVisibilityMode.ALWAYS_HIDDEN))
            }
        }
    }


    @Test
    fun mapsBottomBarAndTransitionFlagsFromHomeSettings() {
        val appearance = resolveAppNavigationAppearance(
            HomeSettings(
                isBottomBarFloating = false,
                bottomBarLabelMode = 2,
                isBottomBarBlurEnabled = false,
                cardTransitionEnabled = false
            )
        )

        assertFalse(appearance.cardTransitionEnabled)
        assertFalse(appearance.bottomBarBlurEnabled)
        kotlin.test.assertEquals(2, appearance.bottomBarLabelMode)
        assertFalse(appearance.bottomBarFloating)
    }

    @Test
    fun keepsDefaultsWithoutRemovedBackPreviewAppearanceState() {
        val appearance = resolveAppNavigationAppearance(HomeSettings())

        // 卡片展开过渡按需开启、底栏默认贴底，两项默认值都是 false。
        assertFalse(appearance.cardTransitionEnabled)
        assertFalse(appearance.bottomBarBlurEnabled)
        kotlin.test.assertEquals(0, appearance.bottomBarLabelMode)
        assertFalse(appearance.bottomBarFloating)
    }

    @Test
    fun defaultSettings_keepFloatingBottomBar() {
        val appearance = resolveAppNavigationAppearance(HomeSettings())

        // 底栏默认贴底；浮底是显式设置项，默认档案 default_settings_profile.json 也是 false。
        assertFalse(appearance.bottomBarFloating)
        assertFalse(appearance.bottomBarBlurEnabled)
        kotlin.test.assertEquals(0, appearance.bottomBarLabelMode)
    }

    @Test
    fun explicitSettings_keepDockedBottomBarBlur() {
        val appearance = resolveAppNavigationAppearance(
            homeSettings = HomeSettings(
                isBottomBarFloating = false,
                isBottomBarBlurEnabled = true,
                androidNativeLiquidGlassEnabled = false,
            ),
        )

        assertFalse(appearance.bottomBarFloating)
        assertTrue(appearance.bottomBarBlurEnabled)
    }

    @Test
    fun defaultSettings_disableBottomBarBlur() {
        val appearance = resolveAppNavigationAppearance(HomeSettings())

        assertFalse(appearance.bottomBarBlurEnabled)
    }

    @Test
    fun preservesExplicitBottomBarShellCustomization() {
        val appearance = resolveAppNavigationAppearance(
            homeSettings = HomeSettings(
                isBottomBarFloating = true,
                bottomBarLabelMode = 1,
                isBottomBarBlurEnabled = false
            ),
        )

        assertTrue(appearance.bottomBarFloating)
        assertFalse(appearance.bottomBarBlurEnabled)
        kotlin.test.assertEquals(1, appearance.bottomBarLabelMode)
    }

    @Test
    fun shellDefaults_keepFloatingBottomBar() {
        val appearance = resolveAppNavigationAppearance(HomeSettings())

        assertFalse(appearance.bottomBarFloating)
        assertFalse(appearance.bottomBarBlurEnabled)
        kotlin.test.assertEquals(0, appearance.bottomBarLabelMode)
    }
}
