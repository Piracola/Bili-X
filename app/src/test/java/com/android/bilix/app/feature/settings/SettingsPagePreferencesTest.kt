package com.android.bilix.app.feature.settings

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.android.bilix.app.core.store.AppChromeMaterialSetting
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.ui.blur.BlurIntensity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsPagePreferencesTest {
    private fun state(prefs: Preferences, glassSupported: Boolean = true) =
        SettingsManager.mapSettingsPagePreferences(
            prefs,
            defaultSidebar = {
                check(prefs[booleanPreferencesKey("tablet_use_sidebar")] == null)
                true
            },
            liquidGlassSupported = glassSupported,
        ).toSettingsUiState()

    @Test
    fun missingPreferencesUseStoredDefaultsAndDeviceLayout() {
        val result = state(mutablePreferencesOf())
        assertTrue(result.tabletUseSidebar)
        assertFalse(result.isBottomBarFloating)
        assertEquals(0, result.bottomBarLabelMode)
        assertFalse(result.bottomBarSearchEnabled)
        assertFalse(result.headerBlurEnabled)
        assertFalse(result.bottomBarBlurEnabled)
        assertFalse(result.androidNativeLiquidGlassEnabled)
        assertFalse(result.progressiveTopBlurEnabled)
        assertTrue(result.progressiveTopFadeEnabled)
        assertTrue(result.dynamicColor)
        assertFalse(result.bgPlay)
        assertEquals(BlurIntensity.THIN, result.blurIntensity)
        assertEquals(SettingsDiagnosticsLoadState.NOT_LOADED, result.diagnosticsLoadState)
    }

    @Test
    fun oneSnapshotMapsAppearancePlaybackAndExperimentOverridesTogether() {
        val result = state(mutablePreferencesOf(
            booleanPreferencesKey("hw_decode") to false,
            intPreferencesKey("mini_player_mode") to SettingsManager.MiniPlayerMode.IN_APP_ONLY.value,
            booleanPreferencesKey("tablet_use_sidebar") to false,
            booleanPreferencesKey("header_collapse_enabled") to false,
            booleanPreferencesKey("bottom_bar_floating") to true,
            booleanPreferencesKey("haptic_feedback_enabled") to false,
            floatPreferencesKey("gesture_sensitivity") to 1.5f,
            booleanPreferencesKey("dynamic_color") to false,
            stringPreferencesKey("app_font_display_name") to "Custom",
            intPreferencesKey("app_dpi_override_percent") to 180,
            stringPreferencesKey("blur_intensity") to "APPLE_DOCK",
            booleanPreferencesKey("progressive_top_blur_enabled") to true,
            booleanPreferencesKey("progressive_top_fade_enabled") to false,
            booleanPreferencesKey("exp_auto_1080p") to false,
            booleanPreferencesKey("exp_auto_skip_op_ed") to true,
            booleanPreferencesKey("exp_prefetch_video") to true,
            booleanPreferencesKey("exp_double_tap_like") to false,
            booleanPreferencesKey("sponsor_block_enabled") to true,
            booleanPreferencesKey("sponsor_block_auto_skip") to false,
        ))
        assertFalse(result.hwDecode)
        assertTrue(result.bgPlay)
        assertFalse(result.tabletUseSidebar)
        assertFalse(result.isHeaderCollapseEnabled)
        assertTrue(result.isBottomBarFloating)
        assertFalse(result.hapticFeedbackEnabled)
        assertEquals(1.5f, result.gestureSensitivity)
        assertEquals(Md3ColorSource.CUSTOM, result.md3ColorSource)
        assertFalse(result.dynamicColor)
        assertEquals("Custom", result.appFontDisplayName)
        assertEquals(115, result.appDpiOverridePercent)
        assertEquals(BlurIntensity.APPLE_DOCK, result.blurIntensity)
        assertTrue(result.progressiveTopBlurEnabled)
        assertFalse(result.progressiveTopFadeEnabled)
        assertFalse(result.auto1080p)
        assertTrue(result.autoSkipOpEd)
        assertTrue(result.prefetchVideo)
        assertFalse(result.doubleTapLike)
        assertTrue(result.sponsorBlockEnabled)
        assertFalse(result.sponsorBlockAutoSkip)
    }

    @Test
    fun legacyGlassPreferenceUsesTheSameCapabilityGateAcrossBars() {
        val prefs = mutablePreferencesOf(booleanPreferencesKey("android_native_liquid_glass_enabled") to true)
        val supported = state(prefs)
        assertEquals(AppChromeMaterialSetting.LIQUID_GLASS, supported.chromeMaterial)
        assertTrue(supported.androidNativeLiquidGlassEnabled)
        assertFalse(supported.headerBlurEnabled)
        assertFalse(supported.bottomBarBlurEnabled)
        val fallback = state(prefs, glassSupported = false)
        assertEquals(AppChromeMaterialSetting.BLUR, fallback.chromeMaterial)
        assertFalse(fallback.androidNativeLiquidGlassEnabled)
        assertTrue(fallback.headerBlurEnabled)
        assertTrue(fallback.bottomBarBlurEnabled)
    }
}
