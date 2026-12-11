package com.android.bilix.app.feature.video.viewmodel

import androidx.media3.common.Player
import com.android.bilix.app.core.store.PlaybackCompletionBehavior

internal enum class PlaybackEndAction {
    STOP,
    PLAY_NEXT_IN_PLAYLIST,
    PLAY_NEXT_IN_PLAYLIST_LOOP,
    REPEAT_CURRENT,
    AUTO_CONTINUE
}

internal fun shouldSuppressPlaybackCompletionForCommentInteraction(
    commentInteractionActive: Boolean
): Boolean = commentInteractionActive

internal fun shouldStopAfterCurrentPlayback(
    armedIdentity: Pair<String, Long>?,
    currentBvid: String,
    currentCid: Long,
): Boolean = armedIdentity != null && armedIdentity == (currentBvid to currentCid)

internal fun resolvePlaybackEndAction(
    behavior: PlaybackCompletionBehavior,
    isExternalPlaylist: Boolean,
    externalPlaylistAutoContinueEnabled: Boolean,
    hasNextPage: Boolean,
    hasNextSeasonEpisode: Boolean
): PlaybackEndAction {
    return when (behavior) {
        PlaybackCompletionBehavior.STOP_AFTER_CURRENT -> PlaybackEndAction.STOP
        PlaybackCompletionBehavior.PLAY_IN_ORDER -> PlaybackEndAction.PLAY_NEXT_IN_PLAYLIST
        PlaybackCompletionBehavior.REPEAT_ONE -> PlaybackEndAction.REPEAT_CURRENT
        PlaybackCompletionBehavior.LOOP_PLAYLIST -> PlaybackEndAction.PLAY_NEXT_IN_PLAYLIST_LOOP
        PlaybackCompletionBehavior.CONTINUE_CURRENT_LOGIC -> {
            // 「分 P 和合集续播」开关已下线：分 P 与合集边界一律不再自动续播；
            // 外部队列的视频边界仍由「播放列表续播」决定。
            val shouldAutoContinue = when {
                hasNextPage || hasNextSeasonEpisode -> false
                isExternalPlaylist -> externalPlaylistAutoContinueEnabled
                else -> false
            }
            if (shouldAutoContinue) {
                PlaybackEndAction.AUTO_CONTINUE
            } else {
                PlaybackEndAction.STOP
            }
        }
    }
}


internal fun resolvePlaybackCompletionRepeatMode(
    behavior: PlaybackCompletionBehavior,
    isInAudioMode: Boolean = false,
): Int {
    if (isInAudioMode) return Player.REPEAT_MODE_OFF
    return when (behavior) {
        PlaybackCompletionBehavior.REPEAT_ONE -> Player.REPEAT_MODE_ONE
        PlaybackCompletionBehavior.CONTINUE_CURRENT_LOGIC,
        PlaybackCompletionBehavior.STOP_AFTER_CURRENT,
        PlaybackCompletionBehavior.PLAY_IN_ORDER,
        PlaybackCompletionBehavior.LOOP_PLAYLIST -> Player.REPEAT_MODE_OFF
    }
}
