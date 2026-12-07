package com.android.bilix.app.feature.video.ui.section

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoPlayerDanmakuLoadPolicyTest {

    @Test
    fun immediateLoad_startsAsSoonAsCidIsAvailable_evenWithoutDurationHint() {
        val policy = resolveVideoPlayerDanmakuLoadPolicy(
            cid = 10086L,
            danmakuEnabled = true,
            durationHintMs = 0L
        )

        assertTrue(policy.shouldEnable)
        assertTrue(policy.shouldLoadImmediately)
        assertEquals(0L, policy.durationHintMs)
    }

    @Test
    fun immediateLoad_keepsDurationHintWhenPlayerAlreadyKnowsIt() {
        val policy = resolveVideoPlayerDanmakuLoadPolicy(
            cid = 10010L,
            danmakuEnabled = true,
            durationHintMs = 360_000L
        )

        assertTrue(policy.shouldLoadImmediately)
        assertEquals(360_000L, policy.durationHintMs)
    }

    @Test
    fun immediateLoad_staysDisabledWhenCidInvalidOrDanmakuOff() {
        assertFalse(
            resolveVideoPlayerDanmakuLoadPolicy(
                cid = 0L,
                danmakuEnabled = true,
                durationHintMs = 0L
            ).shouldLoadImmediately
        )

        assertFalse(
            resolveVideoPlayerDanmakuLoadPolicy(
                cid = 10010L,
                danmakuEnabled = false,
                durationHintMs = 0L
            ).shouldLoadImmediately
        )
    }

    @Test
    fun engineSync_disablesAndClearsWhenSettingTurnsOff() {
        assertEquals(
            VideoPlayerDanmakuEngineSyncAction.DisableAndClear,
            resolveVideoPlayerDanmakuEngineSyncAction(
                danmakuEnabled = false,
                cid = 10010L
            )
        )
    }

    @Test
    fun engineSync_preservesCurrentTimelineWhileCidIsTemporarilyUnavailable() {
        assertEquals(
            VideoPlayerDanmakuEngineSyncAction.Enable,
            resolveVideoPlayerDanmakuEngineSyncAction(
                danmakuEnabled = true,
                cid = 10010L
            )
        )
        assertEquals(
            VideoPlayerDanmakuEngineSyncAction.KeepCurrent,
            resolveVideoPlayerDanmakuEngineSyncAction(
                danmakuEnabled = true,
                cid = 0L
            )
        )
    }

    @Test
    fun hostOwnership_survivesPreviewButYieldsToAnotherPlaybackHost() {
        assertTrue(shouldKeepVideoPlayerDanmakuHost(true, false))
        assertFalse(shouldKeepVideoPlayerDanmakuHost(false, false))
        assertFalse(shouldKeepVideoPlayerDanmakuHost(true, true))
    }

    @Test
    fun relatedNavigation_outgoingHostCannotBindOrLoadSharedDanmakuEngine() {
        assertFalse(
            shouldRunVideoPlayerDanmakuHostEffects(
                danmakuHostActive = false,
                hostLifecycleStarted = true,
            )
        )
        assertFalse(
            shouldRunVideoPlayerDanmakuHostEffects(
                danmakuHostActive = true,
                hostLifecycleStarted = false,
            )
        )
        assertTrue(
            shouldRunVideoPlayerDanmakuHostEffects(
                danmakuHostActive = true,
                hostLifecycleStarted = true,
            )
        )
    }
}
