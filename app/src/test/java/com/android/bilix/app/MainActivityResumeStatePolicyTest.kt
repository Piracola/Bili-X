package com.android.bilix.app

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 回到前台时是否恢复播放路由与音量，由这两个纯函数判定。 */
class MainActivityResumeStatePolicyTest {

    @Test
    fun restoresPlaybackRouteResumeStateWhenVideoOrAudioRouteIsActive() {
        assertTrue(
            shouldRestorePlaybackRouteStateOnResume(
                isPlaybackRouteActive = true
            )
        )
        assertFalse(
            shouldRestorePlaybackRouteStateOnResume(
                isPlaybackRouteActive = false
            )
        )
    }

    @Test
    fun restoresMutedPlayerVolumeOnlyWhenPlaybackPlayerWasInternallyMuted() {
        assertTrue(
            shouldRestoreMutedPlaybackPlayerVolumeOnResume(
                playerVolume = 0f
            )
        )
        assertTrue(
            shouldRestoreMutedPlaybackPlayerVolumeOnResume(
                playerVolume = -0.1f
            )
        )
        assertFalse(
            shouldRestoreMutedPlaybackPlayerVolumeOnResume(
                playerVolume = 0.3f
            )
        )
    }
}
