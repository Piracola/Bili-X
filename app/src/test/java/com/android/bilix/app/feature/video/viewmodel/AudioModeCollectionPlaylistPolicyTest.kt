package com.android.bilix.app.feature.video.viewmodel

import com.android.bilix.app.data.model.response.Page
import com.android.bilix.app.data.model.response.Owner
import com.android.bilix.app.data.model.response.RelatedVideo
import com.android.bilix.app.data.model.response.UgcEpisode
import com.android.bilix.app.data.model.response.UgcEpisodeArc
import com.android.bilix.app.data.model.response.UgcSeason
import com.android.bilix.app.data.model.response.UgcSection
import com.android.bilix.app.data.model.response.ViewInfo
import com.android.bilix.app.feature.video.player.ExternalPlaylistSource
import com.android.bilix.app.feature.video.player.PlaylistItem
import com.android.bilix.app.feature.video.screen.buildAudioModeDisplayQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AudioModeCollectionPlaylistPolicyTest {

    @Test
    fun `ugc season lookup prefers the matching cid when bvid is duplicated`() {
        val index = resolveUgcSeasonEpisodeIndex(
            episodes = listOf(
                UgcEpisode(bvid = "BV1", cid = 11L),
                UgcEpisode(bvid = "BV1", cid = 22L),
                UgcEpisode(bvid = "BV2", cid = 33L)
            ),
            currentBvid = "BV1",
            currentCid = 22L
        )

        assertEquals(1, index)
    }

    @Test
    fun `audio mode collection playlist uses collection episodes only`() {
        val result = buildAudioModeCollectionPlaylist(
            episodes = listOf(
                UgcEpisode(bvid = "BV1", cid = 11L, title = "合集 1"),
                UgcEpisode(
                    bvid = "BV2",
                    cid = 22L,
                    title = "合集 2",
                    arc = UgcEpisodeArc(pic = "cover2", duration = 60)
                ),
                UgcEpisode(bvid = "")
            ),
            currentBvid = "BV2",
            currentCid = 22L
        )

        assertNotNull(result)
        assertEquals(listOf("BV1", "BV2"), result.items.map { it.bvid })
        assertEquals(1, result.startIndex)
        assertEquals("合集 2", result.items[1].title)
        assertEquals("cover2", result.items[1].cover)
        assertEquals(60L, result.items[1].duration)
        assertEquals(22L, result.items[1].cid)
    }

    @Test
    fun `audio mode collection playlist falls back to bvid when cid is not available`() {
        val result = buildAudioModeCollectionPlaylist(
            episodes = listOf(
                UgcEpisode(bvid = "BV1", cid = 11L),
                UgcEpisode(bvid = "BV2", cid = 22L)
            ),
            currentBvid = "BV2",
            currentCid = 0L
        )

        assertNotNull(result)
        assertEquals(1, result.startIndex)
    }

    @Test
    fun `audio mode page playlist keeps cid for same bvid tracks`() {
        val result = buildAudioModePagePlaylist(
            pages = listOf(
                com.android.bilix.app.data.model.response.Page(cid = 11L, part = "第一集"),
                com.android.bilix.app.data.model.response.Page(cid = 22L, part = "第二集")
            ),
            currentBvid = "BV1",
            currentCid = 22L,
            videoTitle = "有声书",
            cover = "cover",
            owner = "作者"
        )

        assertNotNull(result)
        assertEquals(listOf(11L, 22L), result.items.map { it.cid })
        assertEquals(1, result.startIndex)
    }

    @Test
    fun `audio mode collection playlist is skipped when external queue is active`() {
        assertFalse(
            shouldApplyAudioModeCollectionPlaylist(
                isInAudioMode = true,
                keepExternalPlaylist = true
            )
        )
    }

    @Test
    fun `audio mode collection playlist applies without external queue`() {
        assertTrue(
            shouldApplyAudioModeCollectionPlaylist(
                isInAudioMode = true,
                keepExternalPlaylist = false
            )
        )
        assertFalse(
            shouldApplyAudioModeCollectionPlaylist(
                isInAudioMode = false,
                keepExternalPlaylist = false
            )
        )
    }

    @Test
    fun `space queue yields to audio mode when video has parts or season`() {
        val multiPageInfo = ViewInfo(
            bvid = "BV1",
            cid = 11L,
            pages = listOf(Page(cid = 11L, part = "P1"), Page(cid = 22L, part = "P2"))
        )
        val seasonInfo = ViewInfo(
            bvid = "BV1",
            cid = 11L,
            ugc_season = UgcSeason(
                sections = listOf(
                    UgcSection(
                        episodes = listOf(
                            UgcEpisode(bvid = "BV1", cid = 11L),
                            UgcEpisode(bvid = "BV2", cid = 22L)
                        )
                    )
                )
            )
        )
        val singleInfo = ViewInfo(bvid = "BV1", cid = 11L, pages = listOf(Page(cid = 11L, part = "P1")))

        assertTrue(shouldYieldSpaceQueueToAudioModeCollection(true, ExternalPlaylistSource.SPACE, multiPageInfo))
        assertTrue(shouldYieldSpaceQueueToAudioModeCollection(true, ExternalPlaylistSource.SPACE, seasonInfo))
        assertFalse(shouldYieldSpaceQueueToAudioModeCollection(true, ExternalPlaylistSource.SPACE, singleInfo))
        assertFalse(shouldYieldSpaceQueueToAudioModeCollection(true, ExternalPlaylistSource.FAVORITE, seasonInfo))
        assertFalse(shouldYieldSpaceQueueToAudioModeCollection(false, ExternalPlaylistSource.SPACE, seasonInfo))
    }

    @Test
    fun `audio mode collection and page playlist expands current episode parts inside season`() {
        val result = buildAudioModeCollectionAndPagePlaylist(
            episodes = listOf(
                UgcEpisode(bvid = "BV1", cid = 11L, title = "第一集"),
                UgcEpisode(bvid = "BV2", cid = 33L, title = "第二集")
            ),
            pages = listOf(
                Page(cid = 11L, part = "第一集 P1"),
                Page(cid = 22L, part = "第一集 P2")
            ),
            currentBvid = "BV1",
            currentCid = 22L,
            videoTitle = "第一集",
            cover = "cover1",
            owner = "UP"
        )

        assertNotNull(result)
        assertEquals(
            listOf("BV1" to 11L, "BV1" to 22L, "BV2" to 33L),
            result.items.map { it.bvid to it.cid }
        )
        assertEquals(1, result.startIndex)
    }

    @Test
    fun `appendRemainingSpaceItemsAfterAudioCollection appends only non-collection tail items when enabled`() {
        val collection = listOf(
            PlaylistItem("BV1", 11L, "Ep1", "", "UP"),
            PlaylistItem("BV2", 22L, "Ep2", "", "UP")
        )
        val spaceUploads = listOf(
            PlaylistItem("BV0", 0L, "Older", "", "UP"),
            PlaylistItem("BV1", 0L, "Ep1", "", "UP"),
            PlaylistItem("BV2", 0L, "Ep2", "", "UP"),
            PlaylistItem("BV9", 0L, "Vlog", "", "UP")
        )

        assertEquals(
            collection,
            appendRemainingSpaceItemsAfterAudioCollection(
                collectionItems = collection,
                spacePlaylist = spaceUploads,
                currentBvid = "BV1",
                includeRemainingSpaceUploads = false
            )
        )
        assertEquals(
            listOf("BV1", "BV2", "BV9"),
            appendRemainingSpaceItemsAfterAudioCollection(
                collectionItems = collection,
                spacePlaylist = spaceUploads,
                currentBvid = "BV1",
                includeRemainingSpaceUploads = true
            ).map { it.bvid }
        )
    }

    @Test
    fun `buildAudioModeDisplayQueue expands multi-part sub-items inside external playlist`() {
        val playlist = listOf(
            PlaylistItem("BV1", 0L, "合集视频", "c1", "UP1"),
            PlaylistItem("BV2", 0L, "另一视频", "c2", "UP2")
        )
        val info = ViewInfo(
            bvid = "BV1",
            cid = 22L,
            title = "合集视频",
            pic = "c1",
            owner = com.android.bilix.app.data.model.response.Owner(name = "UP1"),
            pages = listOf(
                Page(cid = 11L, page = 1, part = "上集"),
                Page(cid = 22L, page = 2, part = "下集")
            )
        )

        val display = buildAudioModeDisplayQueue(
            playlist = playlist,
            playlistIndex = 0,
            info = info,
            displayTitle = "下集",
            related = emptyList()
        )

        assertTrue(display.hasExpandedExternalSubItems)
        assertEquals(1, display.currentIndex)
        assertEquals(listOf("上集", "下集", "另一视频"), display.items.map { it.title })
        assertEquals(listOf(true, true, false), display.items.map { it.isSubItem })
        assertEquals(listOf("P1", "P2", null), display.items.map { it.badgeText })
        assertEquals(listOf(0, 1, null), display.entries.map { it.pageIndex })
    }

    @Test
    fun `display queue without external playlist keeps current first, related order and unique row keys`() {
        val info = ViewInfo(
            bvid = "BV1",
            cid = 11L,
            title = "当前视频",
            owner = Owner(name = "UP")
        )
        val related = listOf(
            RelatedVideo(bvid = "BV2", cid = 22L, title = "推荐 2", owner = Owner(name = "UP2")),
            RelatedVideo(bvid = "BV1", cid = 11L, title = "当前视频", owner = Owner(name = "UP")),
            RelatedVideo(bvid = "BV2", cid = 22L, title = "推荐 2 重复", owner = Owner(name = "UP2")),
            RelatedVideo(bvid = "BV3", cid = 33L, title = "推荐 3", owner = Owner(name = "UP3")),
            RelatedVideo(bvid = "BV2", cid = 22L, title = "推荐 2 再重复", owner = Owner(name = "UP2"))
        )

        val display = buildAudioModeDisplayQueue(
            playlist = emptyList(),
            playlistIndex = 0,
            info = info,
            displayTitle = "当前视频",
            related = related
        )

        assertEquals(
            listOf("当前视频", "推荐 2", "当前视频", "推荐 2 重复", "推荐 3", "推荐 2 再重复"),
            display.items.map { it.title }
        )
        assertEquals(
            listOf(
                "BV1" to 11L,
                "BV2" to 22L,
                "BV1" to 11L,
                "BV2" to 22L,
                "BV3" to 33L,
                "BV2" to 22L
            ),
            display.entries.map { it.bvid to it.cid }
        )
        assertEquals("video:BV1:11", display.items[0].stableId)
        assertEquals("video:BV2:22", display.items[1].stableId)
        assertEquals(display.items.size, display.items.map { it.stableId }.distinct().size)
        assertEquals(0, display.currentIndex)
        assertFalse(display.hasExpandedExternalSubItems)
    }

    @Test
    fun `display queue without external playlist keeps only the first ten related videos`() {
        val info = ViewInfo(
            bvid = "BV1",
            cid = 11L,
            title = "当前视频",
            owner = Owner(name = "UP")
        )
        val related = (2..13).map { index ->
            RelatedVideo(
                bvid = "BV$index",
                cid = index.toLong() * 10,
                title = "推荐 $index",
                owner = Owner(name = "UP$index")
            )
        }

        val display = buildAudioModeDisplayQueue(
            playlist = emptyList(),
            playlistIndex = 0,
            info = info,
            displayTitle = "当前视频",
            related = related
        )

        assertEquals(11, display.items.size)
        assertEquals(11, display.entries.size)
        assertEquals(
            listOf("当前视频") + (2..11).map { "推荐 $it" },
            display.items.map { it.title }
        )
        assertTrue(display.items.none { it.title == "推荐 12" || it.title == "推荐 13" })
        assertEquals(display.items.size, display.items.map { it.stableId }.distinct().size)
        assertEquals(0, display.currentIndex)
        assertFalse(display.hasExpandedExternalSubItems)
    }

    @Test
    fun `display queue without external playlist and without related falls back to the current video only`() {
        val info = ViewInfo(
            bvid = "BV1",
            cid = 11L,
            title = "当前视频",
            owner = Owner(name = "UP")
        )

        val display = buildAudioModeDisplayQueue(
            playlist = emptyList(),
            playlistIndex = 0,
            info = info,
            displayTitle = "当前视频",
            related = emptyList()
        )

        assertEquals(1, display.items.size)
        assertEquals("当前视频", display.items[0].title)
        assertEquals("UP", display.items[0].artist)
        assertEquals("video:BV1:11", display.items[0].stableId)
        assertEquals(1, display.entries.size)
        assertEquals("BV1" to 11L, display.entries[0].bvid to display.entries[0].cid)
        assertEquals(0, display.currentIndex)
        assertFalse(display.hasExpandedExternalSubItems)
    }

    @Test
    fun `buildAudioModeDisplayQueue does not expand duplicate current bvid entries in external playlist`() {
        val playlist = listOf(
            PlaylistItem("BV1", 11L, "第一集", "c1", "UP1"),
            PlaylistItem("BV1", 22L, "第二集", "c1", "UP1"),
            PlaylistItem("BV1", 22L, "第二集 重复", "c1", "UP1"),
            PlaylistItem("BV2", 33L, "其他视频", "c2", "UP2")
        )
        val info = ViewInfo(
            bvid = "BV1",
            cid = 22L,
            title = "当前视频",
            pic = "c1",
            owner = Owner(name = "UP1"),
            pages = listOf(
                Page(cid = 11L, page = 1, part = "上集"),
                Page(cid = 22L, page = 2, part = "下集")
            )
        )

        val display = buildAudioModeDisplayQueue(
            playlist = playlist,
            playlistIndex = 2,
            info = info,
            displayTitle = "当前视频",
            related = emptyList()
        )

        assertFalse(display.hasExpandedExternalSubItems)
        assertEquals(4, display.items.size)
        assertTrue(display.items.none { it.isSubItem })
        assertEquals(
            listOf("第一集", "第二集", "第二集 重复", "其他视频"),
            display.items.map { it.title }
        )
        assertEquals(
            listOf("video:BV1:11:0", "video:BV1:22:0", "video:BV1:22:1", "video:BV2:33:0"),
            display.items.map { it.stableId }
        )
        assertEquals(display.items.size, display.items.map { it.stableId }.distinct().size)
        assertEquals(listOf(0, 1, 2, 3), display.entries.map { it.playlistIndex })
        assertEquals(
            listOf("BV1" to 11L, "BV1" to 22L, "BV1" to 22L, "BV2" to 33L),
            display.entries.map { it.bvid to it.cid }
        )
        assertTrue(display.entries.all { it.pageIndex == null })
        assertEquals(2, display.currentIndex)
    }

    @Test
    fun `buildAudioModeDisplayQueue badges use first matching page and skip unmatched or other bvid`() {
        val playlist = listOf(
            PlaylistItem("BV1", 22L, "当前重复分P", "c1", "UP1"),
            PlaylistItem("BV1", 99L, "当前未命中", "c1", "UP1"),
            PlaylistItem("BV2", 11L, "其他 bvid", "c2", "UP2")
        )
        val info = ViewInfo(
            bvid = "BV1",
            cid = 22L,
            title = "当前视频",
            pic = "c1",
            owner = Owner(name = "UP1"),
            pages = listOf(
                Page(cid = 11L, page = 1, part = "上集"),
                Page(cid = 22L, page = 2, part = "下集"),
                Page(cid = 22L, page = 3, part = "重复下集")
            )
        )

        val display = buildAudioModeDisplayQueue(
            playlist = playlist,
            playlistIndex = 0,
            info = info,
            displayTitle = "当前视频",
            related = emptyList()
        )

        assertFalse(display.hasExpandedExternalSubItems)
        assertEquals(
            listOf("当前重复分P", "当前未命中", "其他 bvid"),
            display.items.map { it.title }
        )
        assertEquals(listOf("P2", null, null), display.items.map { it.badgeText })
        assertEquals(0, display.currentIndex)
    }
}
