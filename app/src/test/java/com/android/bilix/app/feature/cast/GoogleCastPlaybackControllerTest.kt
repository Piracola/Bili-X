package com.android.bilix.app.feature.plugin.googlecast

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleCastPlaybackControllerTest {

    private val maxAttempts = 20

    @Test
    fun `shouldKeepPolling when remote client exists and attempts below max`() {
        assertTrue(
            shouldKeepPollingForMediaStatus(
                remoteClientExists = true,
                missingMediaAttempts = 0,
                maxAttempts = maxAttempts
            )
        )
    }

    @Test
    fun `shouldKeepPolling at last allowed attempt`() {
        assertTrue(
            shouldKeepPollingForMediaStatus(
                remoteClientExists = true,
                missingMediaAttempts = maxAttempts - 1,
                maxAttempts = maxAttempts
            )
        )
    }

    @Test
    fun `shouldStopPolling when attempts reach max`() {
        assertFalse(
            shouldKeepPollingForMediaStatus(
                remoteClientExists = true,
                missingMediaAttempts = maxAttempts,
                maxAttempts = maxAttempts
            )
        )
    }

    @Test
    fun `shouldStopPolling when attempts exceed max`() {
        assertFalse(
            shouldKeepPollingForMediaStatus(
                remoteClientExists = true,
                missingMediaAttempts = maxAttempts + 5,
                maxAttempts = maxAttempts
            )
        )
    }

    @Test
    fun `shouldStopPolling when remote client is null regardless of attempts`() {
        assertFalse(
            shouldKeepPollingForMediaStatus(
                remoteClientExists = false,
                missingMediaAttempts = 0,
                maxAttempts = maxAttempts
            )
        )
    }

    @Test
    fun `shouldStopPolling when remote client is null even with low attempts`() {
        assertFalse(
            shouldKeepPollingForMediaStatus(
                remoteClientExists = false,
                missingMediaAttempts = 5,
                maxAttempts = maxAttempts
            )
        )
    }
}
