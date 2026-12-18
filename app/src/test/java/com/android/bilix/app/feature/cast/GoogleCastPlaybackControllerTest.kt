package com.android.bilix.app.feature.plugin.googlecast

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleCastPlaybackControllerTest {

    private val timeoutMs = 10_000L

    @Test
    fun `waits while remote playback is inactive and elapsed below timeout`() {
        assertTrue(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = false,
                elapsedMs = 0L,
                timeoutMs = timeoutMs,
            )
        )
    }

    @Test
    fun `waits at last moment before timeout`() {
        assertTrue(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = false,
                elapsedMs = timeoutMs - 1L,
                timeoutMs = timeoutMs,
            )
        )
    }

    @Test
    fun `stops waiting when elapsed reaches timeout`() {
        assertFalse(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = false,
                elapsedMs = timeoutMs,
                timeoutMs = timeoutMs,
            )
        )
    }

    @Test
    fun `stops waiting when elapsed exceeds timeout`() {
        assertFalse(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = false,
                elapsedMs = timeoutMs + 2_500L,
                timeoutMs = timeoutMs,
            )
        )
    }

    @Test
    fun `stops waiting as soon as remote playback becomes active`() {
        assertFalse(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = true,
                elapsedMs = 0L,
                timeoutMs = timeoutMs,
            )
        )
    }

    @Test
    fun `does not wait when session is already active early`() {
        assertFalse(
            shouldContinueWaitingForMedia3CastSession(
                remotePlaybackActive = true,
                elapsedMs = 500L,
                timeoutMs = timeoutMs,
            )
        )
    }
}
