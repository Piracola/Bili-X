package com.android.bilix.app.feature.audio.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MusicPlaybackSessionPolicyTest {

    @Test
    fun `single audio song disables unavailable queue controls`() {
        assertEquals(
            MusicQueueControlState(
                hasPrevious = false,
                hasNext = false,
                showQueue = true
            ),
            resolveMusicQueueControlState(queueSize = 1, currentIndex = 0)
        )
    }

    @Test
    fun `middle item enables both directions and queue`() {
        assertEquals(
            MusicQueueControlState(
                hasPrevious = true,
                hasNext = true,
                showQueue = true
            ),
            resolveMusicQueueControlState(queueSize = 3, currentIndex = 1)
        )
    }

    @Test
    fun `shuffle queue keeps next enabled at sequential boundary`() {
        assertEquals(
            MusicQueueControlState(
                hasPrevious = true,
                hasNext = true,
                showQueue = true
            ),
            resolveMusicQueueControlState(
                queueSize = 3,
                currentIndex = 2,
                playMode = com.android.bilix.app.feature.video.player.PlayMode.SHUFFLE
            )
        )
    }

    @Test
    fun `mini player managed session survives screen exit`() {
        assertFalse(shouldReleaseMusicPlayerOnScreenExit(isManagedByMiniPlayer = true))
        assertTrue(shouldReleaseMusicPlayerOnScreenExit(isManagedByMiniPlayer = false))
    }

    @Test
    fun `playback sources expose stable cache and media ids`() {
        val audio = MusicPlaybackSource.AudioSong(42L)
        val video = MusicPlaybackSource.VideoAudio("BV1abc", 7L, "Title")

        assertEquals("au:42", audio.stableId)
        assertEquals("video:BV1abc:7", video.stableId)
    }

    @Test
    fun `video audio remains owned by player view model`() {
        assertEquals(
            MusicPlaybackOwner.MINI_PLAYER_MANAGER,
            resolveMusicPlaybackOwner(MusicPlaybackSource.AudioSong(42L))
        )
        assertEquals(
            MusicPlaybackOwner.PLAYER_VIEW_MODEL,
            resolveMusicPlaybackOwner(MusicPlaybackSource.VideoAudio("BV1abc", 7L, "Title"))
        )
    }
}
