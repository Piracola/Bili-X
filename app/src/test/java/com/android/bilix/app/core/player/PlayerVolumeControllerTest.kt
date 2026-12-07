package com.android.bilix.app.core.player

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerVolumeControllerTest {

    @Test
    fun `normal playback does not apply legacy player attenuation`() {
        assertEquals(1f, PlayerVolumeController.preferredVolumeSync())
    }
}
