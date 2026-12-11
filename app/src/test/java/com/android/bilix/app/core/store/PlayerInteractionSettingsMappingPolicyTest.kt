package com.android.bilix.app.core.store

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.android.bilix.app.core.store.player.PlayerSettingsStore
import com.android.bilix.app.core.store.player.longPressSpeedPreferenceKey
import com.android.bilix.app.core.store.player.playbackSpeedOptionsPreferenceKey
import com.android.bilix.app.feature.video.subtitle.SubtitleAutoPreference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerInteractionSettingsMappingPolicyTest {

    @Test
    fun populatedPreferences_mapAndNormalizeInteractionSettings() {
        val prefs = mutablePreferencesOf(
            floatPreferencesKey("gesture_sensitivity") to 2.8f,
            booleanPreferencesKey("exp_double_tap_like") to false,
            booleanPreferencesKey("double_tap_seek_enabled") to false,
            booleanPreferencesKey("fullscreen_swipe_seek_enabled") to false,
            intPreferencesKey("fullscreen_aspect_ratio") to FullscreenAspectRatio.RATIO_4_3.value,
            intPreferencesKey("subtitle_auto_preference") to SubtitleAutoPreference.ON.ordinal,
            booleanPreferencesKey("hide_video_page_status_bar") to true,
            intPreferencesKey("tablet_comment_panel_width_preset") to TabletCommentPanelWidthPreset.ULTRA_WIDE.value,
            floatPreferencesKey("long_press_speed") to 4.6f,
            stringPreferencesKey("playback_speed_options") to "1,1.5,2",
            booleanPreferencesKey("long_press_speed_lock_enabled") to true,
            booleanPreferencesKey("long_press_speed_lock_feedback_enabled") to false,
            booleanPreferencesKey("long_press_speed_lock_hint_shown") to true,
            floatPreferencesKey("subtitle_vertical_offset_fraction") to -0.42f,
            booleanPreferencesKey("subtitle_position_locked") to false,
            booleanPreferencesKey("two_finger_vertical_speed_enabled") to true,
            booleanPreferencesKey("hi_res_long_press_compat_hint_shown") to true
        )

        val result = mapPlayerInteractionSettingsFromPreferences(prefs)

        assertEquals(2.0f, result.gestureSensitivity)
        assertFalse(result.doubleTapLikeEnabled)
        assertFalse(result.doubleTapSeekEnabled)
        assertFalse(result.fullscreenSwipeSeekEnabled)
        assertEquals(FullscreenAspectRatio.RATIO_4_3, result.fixedFullscreenAspectRatio)
        assertEquals(SubtitleAutoPreference.ON, result.subtitleAutoPreference)
        assertTrue(result.hideVideoPageStatusBar)
        assertEquals(TabletCommentPanelWidthPreset.ULTRA_WIDE, result.tabletCommentPanelWidthPreset)
        assertEquals(4.6f, result.longPressSpeed)
        assertTrue(result.longPressSpeedLockEnabled)
        assertFalse(result.longPressSpeedLockFeedbackEnabled)
        assertTrue(result.longPressSpeedLockHintShown)
        assertEquals(-0.30f, result.subtitleVerticalOffsetFraction)
        assertFalse(result.subtitlePositionLocked)
        assertTrue(result.twoFingerVerticalSpeedEnabled)
        assertTrue(result.hiResLongPressCompatHintShown)
    }

    @Test
    fun subtitleAutoPreference_readsFollowPlayerAsDefault() {
        // 从没设过：默认跟随播放器。
        assertEquals(
            SubtitleAutoPreference.FOLLOW_PLAYER,
            SettingsManager.resolveEffectiveSubtitleAutoPreference(null, null)
        )
        // 存量用户显式选过「关闭」：保持他选过的语义，不被当成默认档改成跟随。
        assertEquals(
            SubtitleAutoPreference.OFF,
            SettingsManager.resolveEffectiveSubtitleAutoPreference(
                SubtitleAutoPreference.OFF.ordinal,
                null
            )
        )
        // 存量用户显式选过其它档：保持原语义。
        assertEquals(
            SubtitleAutoPreference.ON,
            SettingsManager.resolveEffectiveSubtitleAutoPreference(
                SubtitleAutoPreference.ON.ordinal,
                null
            )
        )
        // 跟随标记在：按标记走；显式选了「关闭」时不再被当成跟随。
        assertEquals(
            SubtitleAutoPreference.FOLLOW_PLAYER,
            SettingsManager.resolveEffectiveSubtitleAutoPreference(
                SubtitleAutoPreference.ON.ordinal,
                true
            )
        )
        assertEquals(
            SubtitleAutoPreference.OFF,
            SettingsManager.resolveEffectiveSubtitleAutoPreference(
                SubtitleAutoPreference.OFF.ordinal,
                false
            )
        )
        // 越界档位 + 显式档位：回退关闭，不当成跟随。
        assertEquals(
            SubtitleAutoPreference.OFF,
            SettingsManager.resolveEffectiveSubtitleAutoPreference(99, false)
        )
    }

    @Test
    fun removingPlaybackOption_doesNotChangeIndependentLongPressSpeed() {
        val defaultKey = floatPreferencesKey("default_playback_speed")
        val lastKey = floatPreferencesKey("last_playback_speed")
        val prefs = mutablePreferencesOf(
            playbackSpeedOptionsPreferenceKey to "1,1.5,2",
            defaultKey to 1.5f,
            lastKey to 2f,
            longPressSpeedPreferenceKey to 2.75f
        )

        prefs[playbackSpeedOptionsPreferenceKey] = "1,1.5"
        PlayerSettingsStore.reconcilePlaybackSpeedSelections(prefs)

        assertEquals(1.5f, prefs[lastKey])
        assertEquals(2.75f, prefs[longPressSpeedPreferenceKey])
    }

    @Test
    fun savedDoubleTapSeekPreference_keepsUserChoice() {
        val prefs = mutablePreferencesOf(
            booleanPreferencesKey("double_tap_seek_enabled") to true
        )

        val result = mapPlayerInteractionSettingsFromPreferences(prefs)

        assertTrue(result.doubleTapSeekEnabled)
    }

    @Test
    fun legacySwipeHidePreference_keepsSavedUserChoice() {
        assertEquals(
            PortraitPlayerCollapseMode.OFF,
            SettingsManager.resolvePortraitPlayerCollapseModePreference(
                rawMode = null,
                legacySwipeHide = false
            )
        )
        assertFalse(
            SettingsManager.resolveSwipeHidePlayerEnabledPreference(
                rawMode = null,
                legacySwipeHide = false
            )
        )
    }

    @Test
    fun portraitCollapseModePreference_takesPriorityOverLegacySwitch() {
        assertEquals(
            PortraitPlayerCollapseMode.BOTH,
            SettingsManager.resolvePortraitPlayerCollapseModePreference(
                rawMode = PortraitPlayerCollapseMode.BOTH.value,
                legacySwipeHide = false
            )
        )
        assertTrue(
            SettingsManager.resolveSwipeHidePlayerEnabledPreference(
                rawMode = PortraitPlayerCollapseMode.BOTH.value,
                legacySwipeHide = false
            )
        )
    }

    @Test
    fun pausedOnlyPortraitCollapseModePreference_keepsSavedUserChoice() {
        assertEquals(
            PortraitPlayerCollapseMode.PAUSED_ONLY,
            SettingsManager.resolvePortraitPlayerCollapseModePreference(
                rawMode = PortraitPlayerCollapseMode.PAUSED_ONLY.value,
                legacySwipeHide = false
            )
        )
        assertTrue(
            SettingsManager.resolveSwipeHidePlayerEnabledPreference(
                rawMode = PortraitPlayerCollapseMode.PAUSED_ONLY.value,
                legacySwipeHide = false
            )
        )
    }

    @Test
    fun invalidTabletCommentPanelWidthPresetFallsBackToStandard() {
        val prefs = mutablePreferencesOf(
            intPreferencesKey("tablet_comment_panel_width_preset") to 99
        )

        val result = mapPlayerInteractionSettingsFromPreferences(prefs)

        assertEquals(TabletCommentPanelWidthPreset.STANDARD, result.tabletCommentPanelWidthPreset)
    }
}
