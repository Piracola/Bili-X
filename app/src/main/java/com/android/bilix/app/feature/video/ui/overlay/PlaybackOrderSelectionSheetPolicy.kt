package com.android.bilix.app.feature.video.ui.overlay

import com.android.bilix.app.core.store.PlaybackCompletionBehavior

/** Source order is independent of persisted enum values and application material. */
internal val playerPlaybackOrderOptions = listOf(
    PlaybackCompletionBehavior.STOP_AFTER_CURRENT,
    PlaybackCompletionBehavior.PLAY_IN_ORDER,
    PlaybackCompletionBehavior.REPEAT_ONE,
    PlaybackCompletionBehavior.LOOP_PLAYLIST,
    PlaybackCompletionBehavior.CONTINUE_CURRENT_LOGIC,
)
