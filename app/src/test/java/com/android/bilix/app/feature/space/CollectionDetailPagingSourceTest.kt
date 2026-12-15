package com.android.bilix.app.feature.space

import androidx.paging.PagingSource
import com.android.bilix.app.data.model.response.FavoriteInfo
import com.android.bilix.app.data.model.response.VideoItem
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class CollectionDetailPagingSourceTest {
    private fun params(page: Int? = null) = PagingSource.LoadParams.Refresh(CollectionDetailPageKey(page), 1, false)
    private fun video(id: Int) = VideoItem(id = id.toLong(), bvid = "BV$id")

    @Test fun oldestFirstTraversesFromLastPageAndDoesNotRestartAtServerPageOne() = runTest {
        val requested = mutableListOf<Int>()
        val source = collectionDetailPagingSource(ordinaryFavorite = true, oldestFirst = true) { number ->
            requested += number
            CollectionDetailServerPage(
                items = when (number) { 1 -> (41 downTo 22).map(::video); 2 -> (21 downTo 2).map(::video); else -> listOf(video(1)) },
                hasMore = number < 3,
                info = FavoriteInfo(media_count = 41)
            )
        }
        val first = source.load(params()) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertEquals(listOf(1L), first.data.single().page.items.map { it.id })
        assertEquals(CollectionDetailPageKey(2), first.nextKey)
        val second = source.load(params(2)) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertEquals(CollectionDetailPageKey(1), second.nextKey)
        val last = source.load(params(1)) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertEquals((22L..41L).toList(), last.data.single().page.items.map { it.id })
        assertNull(last.nextKey)
        assertEquals(listOf(1, 3, 2, 1), requested)
    }

    @Test fun failedOldestFirstInitialPageCanRetryWithFreshMetadata() = runTest {
        var fail = true
        val source = collectionDetailPagingSource(ordinaryFavorite = true, oldestFirst = true) { number ->
            if (number == 3 && fail) { fail = false; error("末页失败") }
            CollectionDetailServerPage(listOf(video(number)), hasMore = true, info = FavoriteInfo(media_count = 41))
        }
        assertTrue(source.load(params()) is PagingSource.LoadResult.Error)
        val retried = source.load(params()) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertEquals(listOf(3L), retried.data.single().page.items.map { it.id })
        assertEquals(41, retried.data.single().page.info?.media_count)
        assertEquals(CollectionDetailPageKey(2), retried.nextKey)
    }

    @Test fun subscribedSeasonUsesServerEndFlagAndDuplicateOnlyPageStops() = runTest {
        val source = collectionDetailPagingSource(ordinaryFavorite = false, oldestFirst = false) {
            CollectionDetailServerPage(listOf(video(1)), hasMore = true)
        }
        val first = source.load(params()) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertEquals(CollectionDetailPageKey(2), first.nextKey)
        val duplicate = source.load(params(2)) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertTrue(duplicate.data.single().page.items.isEmpty())
        assertNull(duplicate.nextKey)
    }

    @Test fun randomBrowsePreloadsBatchesReusesFirstPageAndSkipsEmptyTail() = runTest {
        val requested = mutableListOf<Int>()
        val pageData = mapOf(
            1 to (1..20).map(::video),
            2 to (21..40).map(::video),
            3 to (41..60).map(::video),
            4 to (61..80).map(::video),
            5 to emptyList(),
        )
        val source = collectionDetailPagingSource(
            ordinaryFavorite = true,
            oldestFirst = false,
            randomBrowse = true,
            randomBatchPageCount = 2,
            random = Random(42),
        ) { number ->
            requested += number
            CollectionDetailServerPage(
                items = pageData.getValue(number),
                hasMore = number < 5,
                info = FavoriteInfo(media_count = 81),
            )
        }
        val first = source.load(params()) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertEquals(40, first.data.single().page.items.size)
        assertNotNull(first.nextKey)
        assertEquals(81, first.data.single().page.info?.media_count)

        val second = source.load(params(first.nextKey!!.serverPage)) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertEquals(40, second.data.single().page.items.size)
        assertNull(second.nextKey)

        val allIds = (first.data.single().page.items + second.data.single().page.items).map { it.id }
        assertEquals((1L..80L).toSet(), allIds.toSet())
        assertEquals(80, allIds.size)
        assertEquals(1, requested.count { it == 1 })
    }

    @Test fun favoriteRandomAllDrawsAcrossFoldersDeduplicatesAndExhaustsPool() = runTest {
        val folderPages = mapOf(
            FavoriteRandomPageSlot(10L, 1) to listOf(video(1), video(2), video(3)),
            FavoriteRandomPageSlot(10L, 2) to listOf(video(4), video(5)),
            FavoriteRandomPageSlot(20L, 1) to listOf(video(3), video(6), video(7)),
        )
        val source = favoriteRandomAllPagingSource(
            randomBatchPageCount = 2,
            random = Random(7),
            loadFolders = { listOf(10L to 22, 20L to 3, 30L to 0) },
            loadSlot = { slot ->
                CollectionDetailServerPage(
                    items = folderPages[slot].orEmpty(),
                    hasMore = false,
                )
            },
        )
        val first = source.load(params()) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertNotNull(first.nextKey)
        assertEquals(25, first.data.single().page.info?.media_count)

        val second = source.load(params(first.nextKey!!.serverPage)) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        assertNull(second.nextKey)

        val allIds = (first.data.single().page.items + second.data.single().page.items).map { it.id }
        assertEquals((1L..7L).toSet(), allIds.toSet())
        assertEquals(7, allIds.size)
    }

    @Test fun randomBrowseFailedBatchRetryKeepsSeenCleanAndMetadata() = runTest {
        var pageLoads = 0
        var failOnce = true
        val source = collectionDetailPagingSource(
            ordinaryFavorite = true,
            oldestFirst = false,
            randomBrowse = true,
            randomBatchPageCount = 3,
            random = Random(5),
        ) { number ->
            pageLoads += 1
            if (failOnce && pageLoads == 3) {
                failOnce = false
                error("随机批次中途失败")
            }
            CollectionDetailServerPage(
                items = listOf(video(number)),
                hasMore = true,
                info = FavoriteInfo(media_count = 60),
                invalidCount = number,
            )
        }
        assertTrue(source.load(params()) is PagingSource.LoadResult.Error)
        val retried = source.load(params()) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        val page = retried.data.single().page
        assertEquals((1L..3L).toSet(), page.items.map { it.id }.toSet())
        assertEquals(3, page.items.size)
        assertEquals(60, page.info?.media_count)
        assertEquals(6, page.invalidCount)
        assertNull(retried.nextKey)
    }

    @Test fun favoriteRandomAllFailedBatchRetryKeepsSeenCleanAndMetadata() = runTest {
        var slotLoads = 0
        var failOnce = true
        val source = favoriteRandomAllPagingSource(
            randomBatchPageCount = 3,
            random = Random(8),
            loadFolders = { listOf(10L to 3, 20L to 4, 30L to 5) },
            loadSlot = { slot ->
                slotLoads += 1
                if (failOnce && slotLoads == 3) {
                    failOnce = false
                    error("跨夹批次中途失败")
                }
                val id = slot.mediaId.toInt() * 10 + slot.pageNumber
                CollectionDetailServerPage(
                    items = listOf(video(id)),
                    hasMore = false,
                    invalidCount = 1,
                )
            },
        )
        assertTrue(source.load(params()) is PagingSource.LoadResult.Error)
        val retried = source.load(params()) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        val page = retried.data.single().page
        assertEquals(setOf(101L, 201L, 301L), page.items.map { it.id }.toSet())
        assertEquals(3, page.items.size)
        assertEquals(12, page.info?.media_count)
        assertEquals(3, page.invalidCount)
        assertNull(retried.nextKey)
    }

    @Test fun randomBrowseEmptyPagesDoNotUseBatchQuotaAndAggregateInvalidCount() = runTest {
        val source = collectionDetailPagingSource(
            ordinaryFavorite = true,
            oldestFirst = false,
            randomBrowse = true,
            randomBatchPageCount = 2,
            random = Random(9),
        ) { number ->
            if (number == 1) {
                CollectionDetailServerPage(
                    items = listOf(video(1)),
                    hasMore = true,
                    info = FavoriteInfo(media_count = 80),
                    invalidCount = 2,
                )
            } else {
                CollectionDetailServerPage(
                    items = emptyList(),
                    hasMore = true,
                    invalidCount = 1,
                )
            }
        }
        val first = source.load(params()) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        val page = first.data.single().page
        assertEquals(listOf(1L), page.items.map { it.id })
        assertEquals(80, page.info?.media_count)
        assertEquals(5, page.invalidCount)
        assertNull(first.nextKey)
    }

    @Test fun randomBrowseDuplicateOnlyPagesDoNotUseBatchQuota() = runTest {
        var pageLoads = 0
        val source = collectionDetailPagingSource(
            ordinaryFavorite = true,
            oldestFirst = false,
            randomBrowse = true,
            randomBatchPageCount = 2,
            random = Random(11),
        ) { number ->
            pageLoads += 1
            CollectionDetailServerPage(
                items = listOf(video(if (pageLoads <= 3) 1 else 2)),
                hasMore = true,
                info = if (number == 1) FavoriteInfo(media_count = 80) else null,
            )
        }
        val first = source.load(params()) as PagingSource.LoadResult.Page<CollectionDetailPageKey, CollectionDetailPageChunk>
        val page = first.data.single().page
        assertEquals(setOf(1L, 2L), page.items.map { it.id }.toSet())
        assertEquals(2, page.items.size)
    }
}
