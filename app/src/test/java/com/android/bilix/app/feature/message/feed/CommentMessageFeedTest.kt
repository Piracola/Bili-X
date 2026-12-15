package com.android.bilix.app.feature.message.feed

import androidx.lifecycle.ViewModelStore
import com.android.bilix.app.core.coroutines.AccountScopedRequests
import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.core.store.AccountSessionIdentity
import com.android.bilix.app.core.store.TokenManager
import com.android.bilix.app.data.model.response.MessageFeedCursor
import com.android.bilix.app.data.model.response.SystemNoticeItem
import com.android.bilix.app.data.repository.MessageRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CommentMessageFeedTest {
    private val identities = MutableStateFlow(AccountSessionIdentity(10L, 1L))
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    private fun page(time: Long, vararg ids: Long) =
        Result.success(CommentMessagePage(MessageFeedCursor(id = 7L, time = time), ids.toList()))

    private fun notice(id: Int, cursor: Long) = SystemNoticeItem(id = id, cursor = cursor, title = "通知$id")

    /** 系统通知走真实 ViewModel，只把仓库换成假实现，任何网络调用都不会发生。 */
    private fun mockSystemNoticeRepository() {
        Dispatchers.setMain(dispatcher)
        mockkObject(NetworkModule)
        every { NetworkModule.api } returns mockk(relaxed = true)
        every { NetworkModule.messageApi } returns mockk(relaxed = true)
        mockkObject(TokenManager, MessageRepository)
        every { TokenManager.accountIdentity } returns identities
        coEvery { MessageRepository.updateSystemNoticeCursor(any(), any()) } returns Result.success(Unit)
    }

    private fun releaseSystemNoticeRepository() {
        store.clear()
        dispatcher.scheduler.runCurrent()
        unmockkAll()
        Dispatchers.resetMain()
    }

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

    @Test
    fun systemNoticeWritesBackOnlyTheFirstPositiveCursor() = runTest(dispatcher) {
        mockSystemNoticeRepository()
        try {
            coEvery { MessageRepository.getSystemNotices(any()) } returns
                Result.success(listOf(notice(1, 100), notice(2, 90)))
            val feed = SystemNoticeViewModel().also { store.put("systemNotice", it) }.feed
            runCurrent()

            assertEquals(listOf(1, 2), feed.uiState.value.items.map { it.id })
            assertTrue(feed.uiState.value.hasMore)
            assertFalse(feed.uiState.value.isLoading)
            coVerify(exactly = 1) { MessageRepository.updateSystemNoticeCursor(100L, identities.value) }
            coVerify(exactly = 1) { MessageRepository.updateSystemNoticeCursor(any(), identities.value) }
        } finally {
            releaseSystemNoticeRepository()
        }
    }

    @Test
    fun systemNoticeLoadMoreRequestsTheLastItemCursor() = runTest(dispatcher) {
        mockSystemNoticeRepository()
        try {
            val calls = mutableListOf<Long?>()
            coEvery { MessageRepository.getSystemNotices(any()) } coAnswers {
                val cursor = firstArg<Long?>()
                calls.add(cursor)
                if (cursor == null) Result.success(listOf(notice(1, 100), notice(2, 90)))
                else Result.success(listOf(notice(3, 80)))
            }
            val feed = SystemNoticeViewModel().also { store.put("systemNotice", it) }.feed
            runCurrent()
            feed.loadMore()
            runCurrent()

            assertEquals(listOf(null, 90L), calls)
            assertEquals(listOf(1, 2, 3), feed.uiState.value.items.map { it.id })
            assertTrue(feed.uiState.value.hasMore)
            assertFalse(feed.uiState.value.isLoadingMore)
            coVerify(exactly = 1) { MessageRepository.updateSystemNoticeCursor(any(), identities.value) }
        } finally {
            releaseSystemNoticeRepository()
        }
    }

    @Test
    fun systemNoticeStopsPagingWhenTheNextPageRepeatsTheLastItem() = runTest(dispatcher) {
        mockSystemNoticeRepository()
        try {
            val calls = mutableListOf<Long?>()
            coEvery { MessageRepository.getSystemNotices(any()) } coAnswers {
                val cursor = firstArg<Long?>()
                calls.add(cursor)
                if (cursor == null) Result.success(listOf(notice(1, 100), notice(2, 90)))
                else Result.success(listOf(notice(2, 90)))
            }
            val feed = SystemNoticeViewModel().also { store.put("systemNotice", it) }.feed
            runCurrent()
            feed.loadMore()
            runCurrent()

            assertEquals(listOf(null, 90L), calls)
            assertEquals(listOf(1, 2), feed.uiState.value.items.map { it.id })
            assertFalse(feed.uiState.value.hasMore)
            assertFalse(feed.uiState.value.isLoadingMore)
            assertNull(feed.uiState.value.loadMoreError)
            feed.loadMore()
            runCurrent()
            assertEquals(listOf(null, 90L), calls)
        } finally {
            releaseSystemNoticeRepository()
        }
    }

    @Test
    fun systemNoticeStopsPagingOnAnEmptyPage() = runTest(dispatcher) {
        mockSystemNoticeRepository()
        try {
            val calls = mutableListOf<Long?>()
            coEvery { MessageRepository.getSystemNotices(any()) } coAnswers {
                val cursor = firstArg<Long?>()
                calls.add(cursor)
                if (cursor == null) Result.success(listOf(notice(1, 100)))
                else Result.success(emptyList())
            }
            val feed = SystemNoticeViewModel().also { store.put("systemNotice", it) }.feed
            runCurrent()
            feed.loadMore()
            runCurrent()

            assertEquals(listOf(null, 100L), calls)
            assertEquals(listOf(1), feed.uiState.value.items.map { it.id })
            assertFalse(feed.uiState.value.hasMore)
            assertFalse(feed.uiState.value.isLoadingMore)
            assertNull(feed.uiState.value.loadMoreError)
            feed.loadMore()
            runCurrent()
            assertEquals(listOf(null, 100L), calls)
        } finally {
            releaseSystemNoticeRepository()
        }
    }

    @Test
    fun systemNoticeFirstPageDisplaysWhileCursorUpdateSuspendsAndDoesNotRegressAfterCompletion() = runTest(dispatcher) {
        mockSystemNoticeRepository()
        try {
            val cursorUpdate = CompletableDeferred<Unit>()
            val calls = mutableListOf<Long?>()
            coEvery { MessageRepository.getSystemNotices(any()) } coAnswers {
                val cursor = firstArg<Long?>()
                calls.add(cursor)
                if (cursor == null) Result.success(listOf(notice(1, 100), notice(2, 90)))
                else Result.success(emptyList())
            }
            coEvery { MessageRepository.updateSystemNoticeCursor(any(), any()) } coAnswers {
                cursorUpdate.await()
                Result.success(Unit)
            }
            val feed = SystemNoticeViewModel().also { store.put("systemNotice", it) }.feed
            runCurrent()

            assertEquals(listOf(1, 2), feed.uiState.value.items.map { it.id })
            assertFalse(feed.uiState.value.isLoading)
            assertFalse(feed.uiState.value.isRefreshing)
            assertFalse(feed.uiState.value.isLoadingMore)
            assertTrue(feed.uiState.value.hasMore)
            assertNull(feed.uiState.value.error)
            assertNull(feed.uiState.value.loadMoreError)
            assertEquals(listOf<Long?>(null), calls)
            coVerify(exactly = 1) { MessageRepository.updateSystemNoticeCursor(100L, identities.value) }

            cursorUpdate.complete(Unit)
            runCurrent()

            assertEquals(listOf(1, 2), feed.uiState.value.items.map { it.id })
            assertFalse(feed.uiState.value.isLoading)
            assertFalse(feed.uiState.value.isRefreshing)
            assertFalse(feed.uiState.value.isLoadingMore)
            assertTrue(feed.uiState.value.hasMore)
            assertNull(feed.uiState.value.error)
            assertNull(feed.uiState.value.loadMoreError)
            assertEquals(listOf<Long?>(null), calls)
            coVerify(exactly = 1) { MessageRepository.updateSystemNoticeCursor(any(), identities.value) }
        } finally {
            releaseSystemNoticeRepository()
        }
    }

    @Test
    fun systemNoticeRefreshKeepsTheNewPageWhenTheOldPageArrivesLate() = runTest(dispatcher) {
        mockSystemNoticeRepository()
        try {
            val late = CompletableDeferred<Unit>()
            var requested = 0
            coEvery { MessageRepository.getSystemNotices(any()) } coAnswers {
                if (++requested == 1) {
                    withContext(NonCancellable) { late.await() }
                    Result.success(listOf(notice(9, 99)))
                } else {
                    Result.success(listOf(notice(1, 10), notice(2, 5)))
                }
            }
            val feed = SystemNoticeViewModel().also { store.put("systemNotice", it) }.feed
            runCurrent()
            assertTrue(feed.uiState.value.items.isEmpty())

            feed.refresh()
            runCurrent()
            assertEquals(listOf(1, 2), feed.uiState.value.items.map { it.id })
            assertFalse(feed.uiState.value.isRefreshing)

            late.complete(Unit)
            runCurrent()
            assertEquals(listOf(1, 2), feed.uiState.value.items.map { it.id })
            assertFalse(feed.uiState.value.isRefreshing)
            coVerify(exactly = 1) { MessageRepository.updateSystemNoticeCursor(10L, identities.value) }
            coVerify(exactly = 0) { MessageRepository.updateSystemNoticeCursor(99L, identities.value) }
        } finally {
            releaseSystemNoticeRepository()
        }
    }
}
