package com.android.bilix.app.feature.video.screen

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WatchLaterQueueSheetPresentationPolicyTest {

    @Test
    fun useInlineSheetWhenRealtimeHazeRequired() {
        assertEquals(
            ExternalPlaylistQueueSheetPresentation.INLINE_HAZE,
            resolveExternalPlaylistQueueSheetPresentation(requireRealtimeHaze = true)
        )
    }

    @Test
    fun canFallbackToModalWhenRealtimeHazeNotRequired() {
        assertEquals(
            ExternalPlaylistQueueSheetPresentation.MODAL,
            resolveExternalPlaylistQueueSheetPresentation(requireRealtimeHaze = false)
        )
    }
}
