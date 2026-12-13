package com.android.bilix.app.feature.video.ui.components

import com.android.bilix.app.data.model.response.Owner
import com.android.bilix.app.data.model.response.RelatedVideo
import com.android.bilix.app.data.model.response.VideoItem
import com.android.bilix.app.feature.video.player.ExternalPlaylistSource
import com.android.bilix.app.feature.video.player.PlayMode
import com.android.bilix.app.feature.video.player.PlaylistItem
import com.android.bilix.app.feature.video.player.PlaylistManager
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoQueueActionsTest {
    private val first = PlaylistItem("A", 1L, "第一集", "封面", "作者", "头像", 123L)
    private val other = first.copy(bvid = "B", cid = 5L)
    private val second = first.copy(cid = 2L, title = "第二集")

    @BeforeTest
    @AfterTest
    fun resetQueue() {
        PlaylistManager.clearPlaylist()
        PlaylistManager.setPlayMode(PlayMode.SEQUENTIAL)
        PlaylistManager.setShuffleEnabled(false)
    }

    @Test
    fun bothMenusKeepMetadataAndQueueDefaults() {
        val owner = Owner(mid = 9, name = "作者", face = "头像")
        val home = VideoItem(
            bvid = "A", cid = 1L, title = "第一集", pic = "封面", owner = owner,
            duration = 123, pubdate = 42L, isCollectionResource = true,
        )
        val related = RelatedVideo(
            bvid = "A", cid = 1L, title = "第一集", pic = "封面", owner = owner,
            duration = 123, pubdate = 42L,
        )
        assertEquals(first, home.toQueueItem())
        assertEquals(first, related.toQueueItem())
    }

    @Test
    fun firstInsertionAndRepeatedClicksUseTheSelectedAction() {
        assertEquals("已设为下一集播放", first.enqueueFromMenu(playNext = true))
        assertEquals(0, PlaylistManager.currentIndex.value)
        assertEquals("当前正在播放该视频", second.enqueueFromMenu(playNext = true))
        assertEquals("已加入待播队列", other.enqueueFromMenu(playNext = false))
        assertEquals("已在待播队列中", other.enqueueFromMenu(playNext = false))
        assertEquals(listOf(first, other), PlaylistManager.playlist.value)
        PlaylistManager.clearPlaylist()
        assertEquals("已加入待播队列", first.enqueueFromMenu(playNext = false))
        assertEquals(0, PlaylistManager.currentIndex.value)
        assertEquals(first, PlaylistManager.getCurrentItem())
    }

    @Test
    fun playNextMovesFirstMatchingPartAndInvalidatesOldSession() {
        val session = PlaylistManager.setExternalPlaylist(
            listOf(first, other, second), startIndex = 2, source = ExternalPlaylistSource.WATCH_LATER,
        )
        PlaylistManager.setShuffleEnabled(true)
        val third = first.copy(cid = 3L, title = "第三集")
        assertEquals("已在待播队列中", third.enqueueFromMenu(playNext = false))
        assertEquals(listOf(first, other, second), PlaylistManager.playlist.value)
        assertEquals("已设为下一集播放", third.enqueueFromMenu(playNext = true))
        assertFalse(PlaylistManager.addAllToPlaylistIfCurrent(listOf(other.copy(bvid = "C")), session))
        assertEquals(listOf(other, second, first), PlaylistManager.playlist.value)
        assertEquals(second, PlaylistManager.getCurrentItem())
        assertTrue(PlaylistManager.hasQueuedNext)
        assertEquals(first, PlaylistManager.playNext())
    }

    @Test
    fun blankOrDuplicateRejectionsDoNotInvalidateSession() {
        val session = PlaylistManager.setExternalPlaylist(
            listOf(first), source = ExternalPlaylistSource.WATCH_LATER,
        )
        val blank = first.copy(bvid = " ")
        assertFalse(PlaylistManager.enqueuePlayNext(blank))
        assertFalse(PlaylistManager.enqueueToEnd(blank))
        assertEquals("当前正在播放该视频", second.enqueueFromMenu(playNext = true))
        assertEquals("已在待播队列中", second.enqueueFromMenu(playNext = false))
        assertTrue(PlaylistManager.addAllToPlaylistIfCurrent(listOf(other), session))
        assertEquals(listOf(first, other), PlaylistManager.playlist.value)
    }

    @Test
    fun newThenExistingItemKeepsCurrentVideoAndOriginalMetadata() {
        val last = first.copy(bvid = "C")
        PlaylistManager.setPlaylist(listOf(first, last))
        assertEquals("已设为下一集播放", other.enqueueFromMenu(playNext = true))
        assertEquals(listOf(first, other, last), PlaylistManager.playlist.value)
        repeat(2) {
            assertEquals("已设为下一集播放", last.copy(title = "新标题").enqueueFromMenu(playNext = true))
            assertEquals(listOf(first, last, other), PlaylistManager.playlist.value)
            assertEquals(first, PlaylistManager.getCurrentItem())
            assertEquals(last, PlaylistManager.peekUpcomingNext("A"))
        }
    }
}
