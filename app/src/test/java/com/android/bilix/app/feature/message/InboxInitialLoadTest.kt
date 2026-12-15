package com.android.bilix.app.feature.message

import androidx.lifecycle.ViewModelStore
import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.core.store.AccountSessionIdentity
import com.android.bilix.app.core.store.TokenManager
import com.android.bilix.app.data.model.response.MessageFeedUnreadData
import com.android.bilix.app.data.model.response.SessionItem
import com.android.bilix.app.data.repository.ImSession
import com.android.bilix.app.data.repository.ImSessionPage
import com.android.bilix.app.data.repository.MessageCenterUnread
import com.android.bilix.app.data.repository.MessageImRepository
import com.android.bilix.app.data.repository.MessageReadEvent
import com.android.bilix.app.data.repository.MessageRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
    private val events = MutableSharedFlow<MessageReadEvent>(extraBufferCapacity = 1)
    private val identity = AccountSessionIdentity(1L, 1L)
    private val identities = MutableStateFlow(identity)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        mockkObject(NetworkModule)
        every { NetworkModule.api } returns mockk(relaxed = true)
        every { NetworkModule.messageApi } returns mockk(relaxed = true)
        mockkObject(TokenManager, MessageRepository, MessageImRepository)
        every { MessageRepository.readEvents } returns events
        every { TokenManager.accountIdentity } returns identities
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

    @Test
    fun `read ack updates every session sharing the talker across identity keys`() = runTest(dispatcher) {
        coEvery { MessageRepository.getMessageCenterUnread() } returns Result.success(MessageCenterUnread(0, 0, 0, 0, 0))
        coEvery { MessageRepository.getFeedUnread() } returns Result.success(MessageFeedUnreadData(reply = 3))
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(
            pageOf(
                listOf(
                    session(10, unread = 2, identityKey = "10_dm", maxSeqno = 20),
                    session(10, unread = 3, identityKey = "10_group", maxSeqno = 20),
                ),
                pagination = byteArrayOf(),
                hasMore = false,
            )
        )
        val model = InboxViewModel().also { store.put("inbox", it) }
        runCurrent()

        events.emit(
            MessageReadEvent.PrivateSession(
                talkerId = 10,
                sessionType = 1,
                ackSeqno = 20,
                accountIdentity = identity,
            )
        )
        runCurrent()

        assertEquals(listOf("10_dm", "10_group"), model.uiState.value.sessions.map { it.identity_key })
        assertEquals(listOf(20L, 20L), model.uiState.value.sessions.map { it.ack_seqno })
        assertEquals(listOf(0, 0), model.uiState.value.sessions.map { it.unread_count })
        assertEquals(20L, model.uiState.value.entries["10_dm"]?.item?.ack_seqno)
        assertEquals(20L, model.uiState.value.entries["10_group"]?.item?.ack_seqno)
        assertEquals(0, model.uiState.value.entries["10_dm"]?.item?.unread_count)
        assertEquals(0, model.uiState.value.entries["10_group"]?.item?.unread_count)
        assertEquals(3, model.uiState.value.feedUnreadData?.reply)
    }

    @Test
    fun `stale read ack keeps newer ack and unread messages while refreshing feed unread`() = runTest(dispatcher) {
        coEvery { MessageRepository.getMessageCenterUnread() } returns Result.success(MessageCenterUnread(0, 0, 0, 0, 0))
        coEvery { MessageRepository.getFeedUnread() } returns Result.success(MessageFeedUnreadData(reply = 1))
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(
            pageOf(
                listOf(session(10, unread = 5, maxSeqno = 30, ackSeqno = 10)),
                pagination = byteArrayOf(),
                hasMore = false,
            )
        )
        val model = InboxViewModel().also { store.put("inbox", it) }
        runCurrent()

        events.emit(MessageReadEvent.PrivateSession(10, 1, 20, accountIdentity = identity))
        runCurrent()
        assertEquals(20L, model.uiState.value.sessions.single().ack_seqno)
        assertEquals(5, model.uiState.value.sessions.single().unread_count)
        assertEquals(1, model.uiState.value.feedUnreadData?.reply)

        coEvery { MessageRepository.getFeedUnread() } returns Result.success(MessageFeedUnreadData(reply = 4))
        events.emit(MessageReadEvent.PrivateSession(10, 1, 15, accountIdentity = identity))
        runCurrent()
        assertEquals(20L, model.uiState.value.sessions.single().ack_seqno)
        assertEquals(5, model.uiState.value.sessions.single().unread_count)
        assertEquals(4, model.uiState.value.feedUnreadData?.reply)
    }

    @Test
    fun `read ack clears unread only when ack reaches max seqno`() = runTest(dispatcher) {
        coEvery { MessageRepository.getMessageCenterUnread() } returns Result.success(MessageCenterUnread(0, 0, 0, 0, 0))
        coEvery { MessageRepository.getFeedUnread() } returns Result.success(MessageFeedUnreadData())
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(
            pageOf(
                listOf(session(10, unread = 4, maxSeqno = 30, unreadLabel = "4", unreadDot = true)),
                pagination = byteArrayOf(),
                hasMore = false,
            )
        )
        val model = InboxViewModel().also { store.put("inbox", it) }
        runCurrent()

        events.emit(MessageReadEvent.PrivateSession(10, 1, 29, accountIdentity = identity))
        runCurrent()
        assertEquals(29L, model.uiState.value.sessions.single().ack_seqno)
        assertEquals(4, model.uiState.value.sessions.single().unread_count)
        assertEquals("4", model.uiState.value.entries["10_1"]?.unreadLabel)
        assertTrue(model.uiState.value.entries["10_1"]?.unreadDot == true)

        events.emit(MessageReadEvent.PrivateSession(10, 1, 30, accountIdentity = identity))
        runCurrent()
        assertEquals(30L, model.uiState.value.sessions.single().ack_seqno)
        assertEquals(0, model.uiState.value.sessions.single().unread_count)
        assertEquals("", model.uiState.value.entries["10_1"]?.unreadLabel)
        assertFalse(model.uiState.value.entries["10_1"]?.unreadDot == true)
    }

    @Test
    fun `refresh and load more preserve an earlier read ack over stale server sessions`() = runTest(dispatcher) {
        coEvery { MessageRepository.getMessageCenterUnread() } returns Result.success(MessageCenterUnread(0, 0, 0, 0, 0))
        coEvery { MessageRepository.getFeedUnread() } returns Result.success(MessageFeedUnreadData())
        val stale = session(10, unread = 5, maxSeqno = 30, ackSeqno = 0)
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(
            pageOf(listOf(stale), pagination = byteArrayOf(7), hasMore = true)
        )
        val model = InboxViewModel().also { store.put("inbox", it) }
        runCurrent()

        events.emit(MessageReadEvent.PrivateSession(10, 1, 30, accountIdentity = identity))
        runCurrent()
        assertEquals(30L, model.uiState.value.sessions.single().ack_seqno)
        assertEquals(0, model.uiState.value.sessions.single().unread_count)

        model.refresh()
        runCurrent()
        assertEquals(30L, model.uiState.value.sessions.single().ack_seqno)
        assertEquals(0, model.uiState.value.sessions.single().unread_count)
        assertEquals(30L, model.uiState.value.entries["10_1"]?.item?.ack_seqno)

        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(
            pageOf(
                listOf(stale, session(20, unread = 1, maxSeqno = 10)),
                pagination = byteArrayOf(8),
                hasMore = true,
            )
        )
        model.loadMoreSessions()
        runCurrent()
        assertEquals(listOf(10L, 20L), model.uiState.value.sessions.map { it.talker_id })
        assertEquals(30L, model.uiState.value.entries["10_1"]?.item?.ack_seqno)
        assertEquals(0, model.uiState.value.entries["10_1"]?.item?.unread_count)
        assertEquals(1, model.uiState.value.entries["20_1"]?.item?.unread_count)
    }

    @Test
    fun `old account read ack does not update the same contact in the new account`() =
        verifyStaleAccountAck(AccountSessionIdentity(2L, 2L))

    @Test
    fun `old generation read ack does not update the same contact after account re-login`() =
        verifyStaleAccountAck(AccountSessionIdentity(1L, 2L))

    private fun verifyStaleAccountAck(newIdentity: AccountSessionIdentity) = runTest(dispatcher) {
        coEvery { MessageRepository.getMessageCenterUnread() } returns Result.success(MessageCenterUnread(0, 0, 0, 0, 0))
        coEvery { MessageRepository.getFeedUnread() } returns Result.success(MessageFeedUnreadData())
        coEvery { MessageImRepository.sessions(any(), any()) } returns Result.success(
            pageOf(
                listOf(session(10, unread = 5, maxSeqno = 30, ackSeqno = 10)),
                pagination = byteArrayOf(),
                hasMore = false,
            )
        )
        val model = InboxViewModel().also { store.put("inbox", it) }
        runCurrent()

        identities.value = newIdentity
        runCurrent()
        assertEquals(newIdentity, model.uiState.value.accountIdentity)

        events.emit(MessageReadEvent.PrivateSession(10, 1, 30, accountIdentity = identity))
        runCurrent()
        assertEquals(10L, model.uiState.value.sessions.single().ack_seqno)
        assertEquals(5, model.uiState.value.sessions.single().unread_count)
        assertEquals(10L, model.uiState.value.entries["10_1"]?.item?.ack_seqno)
        assertEquals(5, model.uiState.value.entries["10_1"]?.item?.unread_count)
    }

    @Test
    fun `account changed before the call cancels markAsRead before any ack request`() = runTest(dispatcher) {
        unmockkObject(MessageRepository)
        val emitted = collectRealReadEvents()
        every { TokenManager.csrfCache } returns null
        coEvery { MessageImRepository.updateAck(any(), any(), any()) } returns Result.success(Unit)

        identities.value = AccountSessionIdentity(2L, 2L)

        assertCancelledByAccountChange {
            MessageRepository.markAsRead(talkerId = 10, sessionType = 1, ackSeqno = 30, accountIdentity = identity)
        }

        coVerify(exactly = 0) { MessageImRepository.updateAck(any(), any(), any()) }
        verify(exactly = 0) { TokenManager.csrfCache }
        assertTrue(emitted.isEmpty())
    }

    @Test
    fun `account changed while updateAck fails cancels markAsRead without falling back`() = runTest(dispatcher) {
        unmockkObject(MessageRepository)
        val emitted = collectRealReadEvents()
        every { TokenManager.csrfCache } returns null
        coEvery { MessageImRepository.updateAck(any(), any(), any()) } coAnswers {
            identities.value = AccountSessionIdentity(2L, 2L)
            Result.failure(IllegalStateException("gRPC 不可用"))
        }

        assertCancelledByAccountChange {
            MessageRepository.markAsRead(talkerId = 10, sessionType = 1, ackSeqno = 30, accountIdentity = identity)
        }

        coVerify(exactly = 1) { MessageImRepository.updateAck(1, 10, 30) }
        verify(exactly = 0) { TokenManager.csrfCache }
        assertTrue(emitted.isEmpty())
    }

    @Test
    fun `account changed while updateAck succeeds cannot emit a stale read event`() = runTest(dispatcher) {
        unmockkObject(MessageRepository)
        val emitted = collectRealReadEvents()
        every { TokenManager.csrfCache } returns null
        coEvery { MessageImRepository.updateAck(any(), any(), any()) } coAnswers {
            identities.value = AccountSessionIdentity(2L, 2L)
            Result.success(Unit)
        }

        assertCancelledByAccountChange {
            MessageRepository.markAsRead(talkerId = 10, sessionType = 1, ackSeqno = 30, accountIdentity = identity)
        }

        coVerify(exactly = 1) { MessageImRepository.updateAck(1, 10, 30) }
        verify(exactly = 0) { TokenManager.csrfCache }
        assertTrue(emitted.isEmpty())
    }

    @Test
    fun `stale notice cursor is cancelled before requesting a write`() = runTest(dispatcher) {
        unmockkObject(MessageRepository)
        every { TokenManager.csrfCache } returns null
        identities.value = AccountSessionIdentity(1L, 2L)

        assertCancelledByAccountChange {
            MessageRepository.updateSystemNoticeCursor(100L, identity)
        }
        verify(exactly = 0) { TokenManager.csrfCache }
    }

    private fun TestScope.collectRealReadEvents(): MutableList<MessageReadEvent> {
        val emitted = mutableListOf<MessageReadEvent>()
        backgroundScope.launch { MessageRepository.readEvents.collect { emitted += it } }
        runCurrent()
        return emitted
    }

    private suspend fun assertCancelledByAccountChange(block: suspend () -> Result<Unit>) {
        val error = try {
            block()
            null
        } catch (e: Throwable) {
            e
        }
        assertTrue(error is CancellationException, "账号变更必须传播 CancellationException，实际：$error")
    }

    private fun page(mid: Long) = pageOf(listOf(session(mid)), byteArrayOf(), hasMore = false)

    private fun session(
        mid: Long,
        unread: Int = 0,
        maxSeqno: Long = 0,
        ackSeqno: Long = 0,
        identityKey: String = "",
        unreadLabel: String = "",
        unreadDot: Boolean = false,
    ) = ImSession(
        key = identityKey.ifBlank { mid.toString() },
        id = byteArrayOf(1),
        item = SessionItem(
            talker_id = mid,
            unread_count = unread,
            identity_key = identityKey,
            max_seqno = maxSeqno,
            ack_seqno = ackSeqno,
        ),
        unreadLabel = unreadLabel,
        unreadDot = unreadDot,
    )

    private fun pageOf(sessions: List<ImSession>, pagination: ByteArray, hasMore: Boolean) = ImSessionPage(
        sessions = sessions, pagination = pagination, hasMore = hasMore, menu = emptyList(), outside = emptyList(),
    )
}
