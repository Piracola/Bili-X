package com.android.bilix.app.feature.message.feed

import com.android.bilix.app.core.coroutines.AccountScopedRequests
import com.android.bilix.app.core.store.AccountSessionIdentity
import com.android.bilix.app.data.model.response.MessageFeedCursor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CommentMessageFeedTest {
    private val identities = MutableStateFlow(AccountSessionIdentity(10L, 1L))

    private fun page(time: Long, vararg ids: Long) =
        Result.success(CommentMessagePage(MessageFeedCursor(id = 7L, time = time), ids.toList()))

    @Test
    fun pagingUsesBothCursorsAndRetriesTheSamePageAfterFailure() = runTest {
        val calls = mutableListOf<Pair<Long?, Long?>>()
        val feed = CommentMessageFeed<Long>(
            requests = AccountScopedRequests(backgroundScope, identities),
            itemId = { it },
            fetch = { id, time ->
                calls.add(id to time)
                when (calls.size) {
                    1 -> page(90, 1, 2)
                    2 -> Result.failure(Exception("断网"))
                    3 -> page(80, 2, 3)
                    else -> page(80, 4)
                }
            },
            delete = { Result.success(Unit) },
        )
        runCurrent()
        feed.loadMore()
        feed.loadMore()
        runCurrent()
        assertEquals("断网", feed.uiState.value.loadMoreError)
        feed.loadMore()
        runCurrent()
        assertNull(feed.uiState.value.loadMoreError)
        assertTrue(feed.uiState.value.hasMore)
        assertEquals(listOf(1L, 2L, 3L), feed.uiState.value.items)
        feed.loadMore()
        runCurrent()
        assertFalse(feed.uiState.value.hasMore)
        assertEquals(listOf(1L, 2L, 3L, 4L), feed.uiState.value.items)
        assertEquals(listOf(null to null, 7L to 90L, 7L to 90L, 7L to 80L), calls)
    }

    @Test
    fun refreshDiscardsEvenANonCancellableOldPageAndAccountSwitchResetsState() = runTest {
        val late = CompletableDeferred<Unit>()
        var firstPages = 0L
        val feed = CommentMessageFeed<Long>(
            requests = AccountScopedRequests(backgroundScope, identities),
            itemId = { it },
            fetch = { id, _ ->
                if (id == null) page(10, ++firstPages)
                else withContext(NonCancellable) {
                    late.await()
                    page(9, 99)
                }
            },
            delete = { Result.success(Unit) },
        )
        runCurrent()
        feed.loadMore()
        runCurrent()
        assertTrue(feed.uiState.value.isLoadingMore)
        feed.refresh()
        runCurrent()
        late.complete(Unit)
        runCurrent()
        assertEquals(listOf(2L), feed.uiState.value.items)
        identities.value = AccountSessionIdentity(20L, 2L)
        runCurrent()
        assertEquals(listOf(3L), feed.uiState.value.items)
        assertFalse(feed.uiState.value.isRefreshing)
        assertFalse(feed.uiState.value.isLoadingMore)
    }

    @Test
    fun removalSerializesActionsAndKeepsFailedItemForRetry() = runTest {
        val removed = mutableListOf<Long>()
        val feed = CommentMessageFeed<Long>(
            requests = AccountScopedRequests(backgroundScope, identities),
            itemId = { it },
            fetch = { _, _ -> page(90, 1, 2) },
            delete = { id ->
                removed.add(id)
                if (removed.size == 1) Result.failure(Exception("失败")) else Result.success(Unit)
            },
        )
        runCurrent()
        feed.remove(1)
        feed.remove(2)
        runCurrent()
        assertEquals("失败", feed.events.first())
        assertFalse(feed.uiState.value.operationBusy)
        assertEquals(listOf(1L, 2L), feed.uiState.value.items)
        feed.remove(1)
        runCurrent()
        assertEquals(listOf(1L, 1L), removed)
        assertEquals(listOf(2L), feed.uiState.value.items)
    }
}
