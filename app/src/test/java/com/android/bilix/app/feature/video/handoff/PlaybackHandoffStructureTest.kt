package com.android.bilix.app.feature.video.handoff

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaybackHandoffStructureTest {
    @Test
    fun `video handoff decoder accepts valid identifiers and normalizes position`() {
        val payload = PlaybackHandoffCodec.decodeV1(
            version = 1,
            kind = "video",
            bvid = "BV1xx411c7mD",
            cid = 123L,
            seasonId = 0L,
            epId = 0L,
            positionMs = -1L,
            startAudio = true
        ) as PlaybackHandoffPayload.V1.Video

        assertEquals(0L, payload.resumePositionMs)
        assertTrue(payload.startAudio)
    }

    @Test
    fun `handoff decoder rejects unknown versions and invalid ids`() {
        assertNull(
            PlaybackHandoffCodec.decodeV1(
                version = 2,
                kind = "video",
                bvid = "BV1xx411c7mD",
                cid = 123L,
                seasonId = 0L,
                epId = 0L,
                positionMs = 1L,
                startAudio = false
            )
        )
        assertNull(
            PlaybackHandoffCodec.decodeV1(
                version = 1,
                kind = "bangumi",
                bvid = null,
                cid = 0L,
                seasonId = 123L,
                epId = 0L,
                positionMs = 1L,
                startAudio = false
            )
        )
    }
}
