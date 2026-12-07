package com.android.bilix.app.feature.video.screen

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import com.android.bilix.app.data.model.response.Page

class AudioModePlayModeStructureTest {
    @Test
    fun singlePageAudioModePrefersVideoTitleOverPartFileName() {
        assertEquals(
            "CS2 比赛集锦",
            resolveAudioModeTrackTitle(
                videoTitle = "CS2 比赛集锦",
                currentCid = 11L,
                pages = listOf(Page(cid = 11L, page = 1, part = "TG-2026-11-21-151736325"))
            )
        )
    }

    @Test
    fun multiPageAudioModeUsesCurrentPartForLyricsMatching() {
        val pages = listOf(
            Page(cid = 11L, page = 1, part = "001. 海屿你 - 马也_Crabbit"),
            Page(cid = 22L, page = 2, part = "002. 如果可以 - 韦礼安")
        )

        assertTrue(
            resolveAudioModeTrackTitle(
                videoTitle = "2026网络最好听100首热门歌曲",
                currentCid = 11L,
                pages = pages
            ) == "001. 海屿你 - 马也_Crabbit"
        )
        val metadata = resolveAudioModeLyricMetadata(
            trackTitle = "001. 海屿你 - 马也_Crabbit",
            fallbackArtist = "那首你最爱的歌谣啊"
        )
        assertTrue(metadata.title == "海屿你")
        assertTrue(metadata.artist == "马也_Crabbit")
    }
}
