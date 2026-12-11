package com.android.bilix.app.feature.video.subtitle

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SubtitleOverridePolicyTest {

    @Test
    fun resolveSubtitlePreferenceSession_buildsStableKeyAndInitialModeFromAutoPreference() {
        val session = resolveSubtitlePreferenceSession(
            bvid = "BV1TEST",
            cid = 1001L,
            primaryLanguage = "zh-Hans",
            secondaryLanguage = "en-US",
            primaryTrackLikelyAi = false,
            secondaryTrackLikelyAi = false,
            hasPrimaryTrack = true,
            hasSecondaryTrack = true,
            preference = SubtitleAutoPreference.ON
        )

        // 会话键带上记忆值：玩家还没选过时是 none。
        assertEquals("BV1TEST_1001_zh-Hans_en-US_false_false_ON_none", session.key)
        assertEquals(SubtitleDisplayMode.BILINGUAL, session.initialMode)
    }

    @Test
    fun resolveSubtitlePreferenceSession_keyCarriesRememberedDisplayMode() {
        val withoutMemory = resolveSubtitlePreferenceSession(
            bvid = "BV1TEST",
            cid = 1001L,
            primaryLanguage = "zh-Hans",
            secondaryLanguage = "en-US",
            primaryTrackLikelyAi = false,
            secondaryTrackLikelyAi = false,
            hasPrimaryTrack = true,
            hasSecondaryTrack = true,
            preference = SubtitleAutoPreference.FOLLOW_PLAYER
        )
        val withMemory = resolveSubtitlePreferenceSession(
            bvid = "BV1TEST",
            cid = 1001L,
            primaryLanguage = "zh-Hans",
            secondaryLanguage = "en-US",
            primaryTrackLikelyAi = false,
            secondaryTrackLikelyAi = false,
            hasPrimaryTrack = true,
            hasSecondaryTrack = true,
            preference = SubtitleAutoPreference.FOLLOW_PLAYER,
            rememberedMode = SubtitleDisplayMode.PRIMARY_ONLY
        )

        // 记忆值进会话键：玩家改过字幕模式后重新进视频，初始模式要能重新解析。
        assertNotEquals(withoutMemory.key, withMemory.key)
        // 跟随播放器时：没选过按默认关闭，选过按记忆值。
        assertEquals(SubtitleDisplayMode.OFF, withoutMemory.initialMode)
        assertEquals(SubtitleDisplayMode.PRIMARY_ONLY, withMemory.initialMode)
    }

    @Test
    fun resolveSubtitleDisplayModePreference_keepsManualOverrideForSameVideoSession() {
        val mode = resolveSubtitleDisplayModePreference(
            previousSessionKey = "BV1TEST_1001_zh-Hans_en-US_false_false_ON_none",
            nextSessionKey = "BV1TEST_1001_zh-Hans_en-US_false_false_ON_none",
            previousMode = SubtitleDisplayMode.OFF,
            nextInitialMode = SubtitleDisplayMode.BILINGUAL
        )

        assertEquals(SubtitleDisplayMode.OFF, mode)
    }

    @Test
    fun resolveSubtitleDisplayModePreference_reinitializesForNewVideoSession() {
        val mode = resolveSubtitleDisplayModePreference(
            previousSessionKey = "BV1OLD_1000_zh-Hans_en-US_false_false_ON_none",
            nextSessionKey = "BV1NEW_1001_zh-Hans_en-US_false_false_ON_none",
            previousMode = SubtitleDisplayMode.OFF,
            nextInitialMode = SubtitleDisplayMode.BILINGUAL
        )

        assertEquals(SubtitleDisplayMode.BILINGUAL, mode)
    }
}
