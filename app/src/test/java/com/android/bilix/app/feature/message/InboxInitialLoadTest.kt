package com.android.bilix.app.feature.message

import androidx.lifecycle.ViewModelStore
import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.core.store.AccountSessionIdentity
import com.android.bilix.app.core.store.TokenManager
import com.android.bilix.app.data.model.response.SessionItem
import com.android.bilix.app.data.repository.ImSession
import com.android.bilix.app.data.repository.ImSessionPage
import com.android.bilix.app.data.repository.MessageCenterUnread
import com.android.bilix.app.data.repository.MessageImRepository
import com.android.bilix.app.data.repository.MessageRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class InboxInitialLoadTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        mockkObject(NetworkModule)
        every { NetworkModule.api } returns mockk(relaxed = true)
        every { NetworkModule.messageApi } returns mockk(relaxed = true)
        mockkObject(TokenManager, MessageRepository, MessageImRepository)
        every { TokenManager.accountIdentity } returns MutableStateFlow(AccountSessionIdentity(1, 1))
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(page(10))
    }

    @AfterEach
    fun tearDown() {
        store.clear()
        dispatcher.scheduler.runCurrent()
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun `sessions appear while unread summary is pending`() = runTest(dispatcher) {
        val summary = CompletableDeferred<Result<MessageCenterUnread>>()
        coEvery { MessageRepository.getMessageCenterUnread() } coAnswers { summary.await() }
        val model = InboxViewModel().also { store.put("inbox", it) }
        runCurrent()
        assertFalse(model.uiState.value.isLoading)
        assertEquals(10L, model.uiState.value.sessions.single().talker_id)
        assertNull(model.uiState.value.feedUnreadData)

        summary.complete(Result.success(MessageCenterUnread(6, 1, 2, 3, 0)))
        runCurrent()
        assertEquals(2, model.uiState.value.feedUnreadData?.at)
        assertEquals(10L, model.uiState.value.sessions.single().talker_id)
    }

    @Test
    fun `old unread summary cannot overwrite a refreshed list`() = runTest(dispatcher) {
        val old = CompletableDeferred<Result<MessageCenterUnread>>()
        coEvery { MessageRepository.getMessageCenterUnread() } coAnswers {
            withContext(NonCancellable) { old.await() }
        }
        val model = InboxViewModel().also { store.put("inbox", it) }
        runCurrent()
        coEvery { MessageRepository.getMessageCenterUnread() } returns Result.success(MessageCenterUnread(2, 2, 0, 0, 0))
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(page(20))
        model.refresh()
        runCurrent()
        old.complete(Result.success(MessageCenterUnread(99, 99, 0, 0, 0)))
        runCurrent()

        assertEquals(20L, model.uiState.value.sessions.single().talker_id)
        assertEquals(2, model.uiState.value.feedUnreadData?.reply)
        assertFalse(model.uiState.value.isRefreshing)
    }

    @Test
    fun `load more keeps a repeated session at its original position with the newer value`() = runTest(dispatcher) {
        coEvery { MessageRepository.getMessageCenterUnread() } returns Result.success(MessageCenterUnread(0, 0, 0, 0, 0))
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(
            pageOf(listOf(session(10, unread = 1), session(20, unread = 2)), pagination = byteArrayOf(7), hasMore = true)
        )
        val model = InboxViewModel().also { store.put("inbox", it) }
        runCurrent()
        assertEquals(listOf(10L, 20L), model.uiState.value.sessions.map { it.talker_id })

        // 10 重复出现且排在末位，30 是新会话。
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(
            pageOf(listOf(session(30, unread = 3), session(10, unread = 9)), pagination = byteArrayOf(8), hasMore = true)
        )
        model.loadMoreSessions()
        runCurrent()

        assertEquals(listOf(10L, 20L, 30L), model.uiState.value.sessions.map { it.talker_id })
        assertEquals(9, model.uiState.value.sessions.first().unread_count)
        assertEquals(9, model.uiState.value.entries["10_1"]?.item?.unread_count)
        assertEquals(2, model.uiState.value.entries["20_1"]?.item?.unread_count)
        assertFalse(model.uiState.value.isLoadingMore)
    }

    @Test
    fun `load more has more depends on the opaque cursor advancing`() = runTest(dispatcher) {
        coEvery { MessageRepository.getMessageCenterUnread() } returns Result.success(MessageCenterUnread(0, 0, 0, 0, 0))
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(
            pageOf(listOf(session(10)), pagination = byteArrayOf(7), hasMore = true)
        )
        val model = InboxViewModel().also { store.put("inbox", it) }
        runCurrent()
        assertTrue(model.uiState.value.hasMore)

        val cursors = mutableListOf<ByteArray>()
        coEvery { MessageImRepository.sessions(any(), capture(cursors)) } returns Result.success(
            pageOf(listOf(session(20)), pagination = byteArrayOf(8), hasMore = true)
        )
        model.loadMoreSessions()
        runCurrent()
        assertTrue(cursors.single().contentEquals(byteArrayOf(7)))
        assertTrue(model.uiState.value.hasMore)

        coEvery { MessageImRepository.sessions(any(), capture(cursors)) } returns Result.success(
            pageOf(listOf(session(30)), pagination = byteArrayOf(8), hasMore = true)
        )
        model.loadMoreSessions()
        runCurrent()
        assertTrue(cursors.last().contentEquals(byteArrayOf(8)))
        assertFalse(model.uiState.value.hasMore)
    }

    private fun page(mid: Long) = pageOf(listOf(session(mid)), byteArrayOf(), hasMore = false)

    private fun session(mid: Long, unread: Int = 0) = ImSession(
        key = mid.toString(), id = byteArrayOf(1), item = SessionItem(talker_id = mid, unread_count = unread),
    )

    private fun pageOf(sessions: List<ImSession>, pagination: ByteArray, hasMore: Boolean) = ImSessionPage(
        sessions = sessions, pagination = pagination, hasMore = hasMore, menu = emptyList(), outside = emptyList(),
    )
}
