package com.android.bilix.app.feature.video.playback.policy

import androidx.media3.common.C
import com.android.bilix.app.core.store.SettingsManager
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackPowerPolicyTest {

    @Test
    fun `pip mode keeps network wake mode`() {
        assertEquals(
            C.WAKE_MODE_NETWORK,
            resolvePlaybackWakeMode(
                miniPlayerMode = SettingsManager.MiniPlayerMode.SYSTEM_PIP,
            )
        )
    }

    @Test
    fun `combined mini player and pip mode keeps network wake mode`() {
        assertEquals(
            C.WAKE_MODE_NETWORK,
            resolvePlaybackWakeMode(
                miniPlayerMode = SettingsManager.MiniPlayerMode.IN_APP_AND_SYSTEM_PIP,
            )
        )
    }

    @Test
    fun `default foreground playback uses local wake mode`() {
        assertEquals(
            C.WAKE_MODE_LOCAL,
            resolvePlaybackWakeMode(
                miniPlayerMode = SettingsManager.MiniPlayerMode.OFF,
            )
        )
        assertEquals(
            C.WAKE_MODE_LOCAL,
            resolvePlaybackWakeMode(
                miniPlayerMode = SettingsManager.MiniPlayerMode.IN_APP_ONLY,
            )
        )
    }
}
