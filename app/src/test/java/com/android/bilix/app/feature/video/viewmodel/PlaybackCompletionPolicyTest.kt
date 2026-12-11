package com.android.bilix.app.feature.video.viewmodel

import androidx.media3.common.Player
import com.android.bilix.app.core.store.PlaybackCompletionBehavior
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaybackCompletionPolicyTest {
    @Test
    fun `end timer only stops the selected video part`() {
        val selected = "BV1" to 123L
        assertTrue(shouldStopAfterCurrentPlayback(selected, "BV1", 123L))
        assertFalse(shouldStopAfterCurrentPlayback(selected, "BV1", 456L))
        assertFalse(shouldStopAfterCurrentPlayback(selected, "BV2", 123L))
        assertFalse(shouldStopAfterCurrentPlayback(null, "BV1", 123L))
    }

    @Test
    fun `audio mode leaves repeat decisions to audio queue`() {
        assertEquals(
            Player.REPEAT_MODE_OFF,
            resolvePlaybackCompletionRepeatMode(PlaybackCompletionBehavior.REPEAT_ONE, isInAudioMode = true),
        )
        assertEquals(
            Player.REPEAT_MODE_ONE,
            resolvePlaybackCompletionRepeatMode(PlaybackCompletionBehavior.REPEAT_ONE, isInAudioMode = false),
        )
    }

    @Test
    fun `comment interaction suppresses playback completion navigation`() {
        assertTrue(shouldSuppressPlaybackCompletionForCommentInteraction(true))
        assertFalse(shouldSuppressPlaybackCompletionForCommentInteraction(false))
    }

    @Test
    fun `explicit completion modes override both continuation switches at every boundary`() {
        val actions = mapOf(
            PlaybackCompletionBehavior.STOP_AFTER_CURRENT to PlaybackEndAction.STOP,
            PlaybackCompletionBehavior.PLAY_IN_ORDER to PlaybackEndAction.PLAY_NEXT_IN_PLAYLIST,
            PlaybackCompletionBehavior.REPEAT_ONE to PlaybackEndAction.REPEAT_CURRENT,
            PlaybackCompletionBehavior.LOOP_PLAYLIST to PlaybackEndAction.PLAY_NEXT_IN_PLAYLIST_LOOP
        )
        actions.forEach { (behavior, expected) ->
            listOf(false, true).forEach { external ->
                listOf(false, true).forEach { listEnabled ->
                    listOf(false, true).forEach { hasPage ->
                        assertEquals(expected, resolvePlaybackEndAction(
                            behavior = behavior,
                            isExternalPlaylist = external,
                            externalPlaylistAutoContinueEnabled = listEnabled,
                            hasNextPage = hasPage,
                            hasNextSeasonEpisode = true
                        ))
                    }
                }
            }
        }
    }

    @Test
    fun `external auto remaining parts stop because part continuation switch was removed`() {
        listOf(false, true).forEach { listEnabled ->
            assertEquals(
                PlaybackEndAction.STOP,
                resolvePlaybackEndAction(
                    behavior = PlaybackCompletionBehavior.CONTINUE_CURRENT_LOGIC,
                    isExternalPlaylist = true,
                    externalPlaylistAutoContinueEnabled = listEnabled,
                    hasNextPage = true,
                    hasNextSeasonEpisode = true
                ),
                "remaining P: L=$listEnabled"
            )
        }
    }

    @Test
    fun `external auto video boundary uses list switch only when no season episode`() {
        listOf(false, true).forEach { listEnabled ->
            listOf(false, true).forEach { hasSeason ->
                assertEquals(
                    if (listEnabled && !hasSeason) PlaybackEndAction.AUTO_CONTINUE else PlaybackEndAction.STOP,
                    resolvePlaybackEndAction(
                        behavior = PlaybackCompletionBehavior.CONTINUE_CURRENT_LOGIC,
                        isExternalPlaylist = true,
                        externalPlaylistAutoContinueEnabled = listEnabled,
                        hasNextPage = false,
                        hasNextSeasonEpisode = hasSeason
                    ),
                    "video boundary: L=$listEnabled season=$hasSeason"
                )
            }
        }
    }

    @Test
    fun `non external auto stops after current because continuation switch was removed`() {
        listOf(false, true).forEach { listEnabled ->
            listOf(false to false, true to false, false to true, true to true).forEach { (page, season) ->
                assertEquals(
                    PlaybackEndAction.STOP,
                    resolvePlaybackEndAction(
                        behavior = PlaybackCompletionBehavior.CONTINUE_CURRENT_LOGIC,
                        isExternalPlaylist = false,
                        externalPlaylistAutoContinueEnabled = listEnabled,
                        hasNextPage = page,
                        hasNextSeasonEpisode = season
                    )
                )
            }
        }
    }

    @Test
    fun `repeat one maps to exoplayer repeat one mode`() {
        assertEquals(Player.REPEAT_MODE_ONE,
            resolvePlaybackCompletionRepeatMode(PlaybackCompletionBehavior.REPEAT_ONE))
    }

    @Test
    fun `non repeat one completion modes keep exoplayer repeat off`() {
        PlaybackCompletionBehavior.entries.filter { it != PlaybackCompletionBehavior.REPEAT_ONE }.forEach {
            assertEquals(Player.REPEAT_MODE_OFF, resolvePlaybackCompletionRepeatMode(it))
        }
    }
}
