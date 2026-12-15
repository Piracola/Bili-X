package com.android.bilix.app.feature.video.viewmodel

import com.android.bilix.app.data.model.response.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class CommentSearchLoaderTest {
    @Test
    fun `search loads every thread page and deduplicates preview replies`() = runTest {
        val seenOffsets = mutableListOf<String?>()
        val result = loadCommentSearchReplies(
            loadMain = { _, _ -> Result.success(ReplyData(
                cursor = ReplyCursor(isEnd = true),
                replies = listOf(ReplyItem(rpid = 1, count = 3, replies = listOf(ReplyItem(rpid = 2)))),
            )) },
            loadThread = { root, offset ->
                assertEquals(1L, root)
                seenOffsets += offset
                Result.success(if (offset == null) ReplyData(
                    replies = listOf(ReplyItem(rpid = 2), ReplyItem(rpid = 3)), grpcNextOffset = "next",
                ) else ReplyData(cursor = ReplyCursor(isEnd = true), replies = listOf(ReplyItem(rpid = 4))))
            },
        )
        assertEquals(listOf(null, "next"), seenOffsets)
        assertEquals(listOf(2L, 3L, 4L), result.replies.single().replies?.map { it.rpid })
        assertEquals(4, result.loadedCount)
        assertTrue(result.isComplete)
    }

    @Test
    fun `empty intermediate main page does not hide later results`() = runTest {
        var requests = 0
        val result = loadCommentSearchReplies(
            loadMain = { page, _ ->
                requests++
                Result.success(if (page == 1) ReplyData(mainListContinuation = CommentMainListContinuation(
                    CommentMainListRoute.GRPC, next = 99,
                )) else ReplyData(cursor = ReplyCursor(isEnd = true), replies = listOf(ReplyItem(rpid = 1))))
            },
            loadThread = { _, _ -> error("No threads") },
        )
        assertEquals(2, requests)
        assertEquals(1, result.loadedCount)
        assertTrue(result.isComplete)
    }

    @Test
    fun `request cap keeps partial results without declaring completion`() = runTest {
        val result = loadCommentSearchReplies(
            maxRequests = 1,
            loadMain = { _, _ -> Result.success(ReplyData(
                cursor = ReplyCursor(isEnd = true), replies = listOf(ReplyItem(rpid = 1, count = 10)),
            )) },
            loadThread = { _, _ -> error("Budget exhausted") },
        )
        assertEquals(1, result.loadedCount)
        assertFalse(result.isComplete)
    }

    @Test
    fun `thread failure preserves earlier results and cancellation propagates`() = runTest {
        val result = loadCommentSearchReplies(
            loadMain = { _, _ -> Result.success(ReplyData(
                cursor = ReplyCursor(isEnd = true), replies = listOf(ReplyItem(rpid = 1, count = 1)),
            )) },
            loadThread = { _, _ -> Result.failure(IllegalStateException("offline")) },
        )
        assertFalse(result.isComplete)
        assertEquals("offline", result.error)
        assertEquals(1, result.loadedCount)
        assertFailsWith<CancellationException> {
            loadCommentSearchReplies(
                loadMain = { _, _ -> throw CancellationException("changed video") },
                loadThread = { _, _ -> error("Cancelled") },
            )
        }
    }

    @Test
    fun `progress snapshots keep historical results after final load completes`() = runTest {
        val snapshots = mutableListOf<CommentSearchLoadResult>()
        val expected = mutableListOf<CommentSearchLoadResult>()
        val seenThreads = mutableListOf<Pair<Long, String?>>()
        val result = loadCommentSearchReplies(
            loadMain = { page, _ -> Result.success(when (page) {
                1 -> ReplyData(
                    cursor = ReplyCursor(allCount = 20, isEnd = false),
                    mainListContinuation = CommentMainListContinuation(CommentMainListRoute.GRPC, offset = "main-2"),
                    replies = listOf(
                        ReplyItem(rpid = 1, count = 2, replies = listOf(ReplyItem(rpid = 11, like = 1))),
                        ReplyItem(rpid = 2, count = 1, replies = listOf(ReplyItem(rpid = 21, like = 2))),
                    ),
                )
                else -> ReplyData(
                    cursor = ReplyCursor(allCount = 18, isEnd = true),
                    replies = listOf(ReplyItem(rpid = 3)),
                )
            }) },
            loadThread = { root, offset ->
                seenThreads += root to offset
                Result.success(when {
                    root == 1L && offset == null -> ReplyData(
                        replies = listOf(ReplyItem(rpid = 11, like = 10), ReplyItem(rpid = 12, like = 3)),
                        grpcNextOffset = "t1",
                    )
                    root == 1L -> ReplyData(
                        cursor = ReplyCursor(isEnd = true),
                        replies = listOf(ReplyItem(rpid = 13, like = 4)),
                    )
                    else -> ReplyData(
                        cursor = ReplyCursor(isEnd = true),
                        replies = listOf(ReplyItem(rpid = 22, like = 5)),
                    )
                })
            },
            onProgress = {
                snapshots += it
                expected += it.copy(replies = it.replies.map { root ->
                    root.copy(replies = root.replies?.map { child -> child.copy() })
                })
            },
        )
        assertTrue(result.isComplete)
        assertEquals(8, result.loadedCount)
        assertEquals(20, result.totalCount)
        assertEquals(listOf(1L, 2L, 3L), result.replies.map { it.rpid })
        assertEquals(listOf(11L, 12L, 13L), result.replies[0].replies?.map { it.rpid })
        assertEquals(listOf(10, 3, 4), result.replies[0].replies?.map { it.like })
        assertEquals(listOf(21L, 22L), result.replies[1].replies?.map { it.rpid })
        assertEquals(listOf(2, 5), result.replies[1].replies?.map { it.like })
        assertEquals(listOf(1L to null, 1L to "t1", 2L to null), seenThreads)

        assertEquals(5, snapshots.size)
        assertEquals(expected, snapshots)
        assertEquals(listOf(4, 5, 6, 7, 8), snapshots.map { it.loadedCount })
        assertTrue(snapshots.all { !it.isComplete && it.totalCount == 20 && it.error == null })
        assertEquals(listOf(11L), snapshots.first().replies[0].replies?.map { it.rpid })
        assertEquals(listOf(1), snapshots.first().replies[0].replies?.map { it.like })
        assertEquals(listOf(11L, 12L), snapshots[2].replies[0].replies?.map { it.rpid })
        assertEquals(listOf(10, 3), snapshots[2].replies[0].replies?.map { it.like })
    }

    @Test
    fun `duplicate root across main pages keeps first order and replaces previews`() = runTest {
        val progress = mutableListOf<CommentSearchLoadResult>()
        val firstContinuation = CommentMainListContinuation(CommentMainListRoute.GRPC, offset = "main-2")
        val seenPages = mutableListOf<Pair<Int, CommentMainListContinuation?>>()
        val result = loadCommentSearchReplies(
            loadMain = { page, continuation ->
                seenPages += page to continuation
                Result.success(when (page) {
                    1 -> ReplyData(
                        cursor = ReplyCursor(allCount = 10, isEnd = false),
                        mainListContinuation = firstContinuation,
                        replies = listOf(
                            ReplyItem(rpid = 10, replies = listOf(ReplyItem(rpid = 101), ReplyItem(rpid = 102))),
                            ReplyItem(rpid = 20),
                        ),
                    )
                    else -> ReplyData(
                        cursor = ReplyCursor(allCount = 12, isEnd = true),
                        replies = listOf(
                            ReplyItem(rpid = 10, replies = emptyList()),
                            ReplyItem(rpid = 30),
                        ),
                    )
                })
            },
            loadThread = { _, _ -> error("No threads") },
            onProgress = { progress += it },
        )
        assertEquals(listOf<Pair<Int, CommentMainListContinuation?>>(1 to null, 2 to firstContinuation), seenPages)
        assertEquals(listOf(4, 3), progress.map { it.loadedCount })
        assertEquals(
            listOf(listOf(10L, 20L), listOf(10L, 20L, 30L)),
            progress.map { it.replies.map { root -> root.rpid } },
        )
        assertEquals(listOf(101L, 102L), progress.first().replies.first().replies?.map { it.rpid })
        assertEquals(emptyList<ReplyItem>(), progress.last().replies.first().replies)
        assertEquals(listOf(10L, 20L, 30L), result.replies.map { it.rpid })
        assertEquals(emptyList<ReplyItem>(), result.replies.first().replies)
        assertEquals(3, result.loadedCount)
        assertEquals(12, result.totalCount)
        assertTrue(result.isComplete)
        assertEquals(listOf(101L, 102L), progress.first().replies.first().replies?.map { it.rpid })
    }

    @Test
    fun `multi page thread replies overwrite and deduplicate with progress counts`() = runTest {
        val offsets = mutableListOf<String?>()
        val progress = mutableListOf<CommentSearchLoadResult>()
        val result = loadCommentSearchReplies(
            loadMain = { _, _ -> Result.success(ReplyData(
                cursor = ReplyCursor(allCount = 10, isEnd = true),
                replies = listOf(ReplyItem(rpid = 1, count = 5, replies = listOf(
                    ReplyItem(rpid = 11, like = 1),
                    ReplyItem(rpid = 12, like = 2),
                ))),
            )) },
            loadThread = { root, offset ->
                assertEquals(1L, root)
                offsets += offset
                Result.success(when (offset) {
                    null -> ReplyData(
                        replies = listOf(ReplyItem(rpid = 11, like = 10), ReplyItem(rpid = 13, like = 3)),
                        grpcNextOffset = "next",
                    )
                    else -> ReplyData(
                        cursor = ReplyCursor(isEnd = true),
                        replies = listOf(
                            ReplyItem(rpid = 12, like = 20),
                            ReplyItem(rpid = 13, like = 30),
                            ReplyItem(rpid = 14, like = 4),
                            ReplyItem(rpid = 14, like = 40),
                        ),
                    )
                })
            },
            onProgress = { progress += it },
        )
        assertEquals(listOf(null, "next"), offsets)
        assertEquals(listOf(3, 4, 5), progress.map { it.loadedCount })
        assertEquals(
            listOf(listOf(11L, 12L), listOf(11L, 12L, 13L), listOf(11L, 12L, 13L, 14L)),
            progress.map { snapshot -> snapshot.replies.single().replies?.map { it.rpid } },
        )
        assertEquals(listOf(1, 2), progress.first().replies.single().replies?.map { it.like })
        assertEquals(listOf(10, 2, 3), progress[1].replies.single().replies?.map { it.like })
        assertEquals(listOf(10, 20, 30, 40), progress.last().replies.single().replies?.map { it.like })
        assertEquals(5, result.loadedCount)
        assertEquals(10, result.totalCount)
        assertEquals(listOf(11L, 12L, 13L, 14L), result.replies.single().replies?.map { it.rpid })
        assertEquals(listOf(10, 20, 30, 40), result.replies.single().replies?.map { it.like })
        assertTrue(result.isComplete)
        assertEquals(listOf(1, 2), progress.first().replies.single().replies?.map { it.like })
        assertEquals(listOf(3, 4, 5), progress.map { it.loadedCount })
    }
}
