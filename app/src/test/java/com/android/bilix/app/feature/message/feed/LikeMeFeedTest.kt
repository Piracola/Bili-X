package com.android.bilix.app.feature.message.feed

import androidx.lifecycle.ViewModelStore
import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.core.store.AccountSessionIdentity
import com.android.bilix.app.core.store.TokenManager
import com.android.bilix.app.data.model.response.MessageFeedCursor
import com.android.bilix.app.data.model.response.MessageFeedLikeBucket
import com.android.bilix.app.data.model.response.MessageFeedLikeData
import com.android.bilix.app.data.model.response.MessageFeedLikeItem
import com.android.bilix.app.data.repository.MessageRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LikeMeFeedTest {
    private val identities = MutableStateFlow(AccountSessionIdentity(10L, 1L))
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    private fun likeItem(id: Long, notice: Int = 0) = MessageFeedLikeItem(
        id = id,
        counts = 1,
        likeTime = 1000,
        noticeState = notice,
    )

    private fun bucket(
        ids: List<Long>,
        cursorId: Long = 7,
        cursorTime: Long = 90,
        isEnd: Boolean = false,
        notice: Int = 0,
    ) = MessageFeedLikeBucket(
        cursor = MessageFeedCursor(id = cursorId, time = cursorTime, isEnd = isEnd),
        items = ids.map { likeItem(it, notice) },
    )

    private fun likeData(
        latestIds: List<Long>,
        totalIds: List<Long>,
        cursorId: Long = 7,
        cursorTime: Long = 90,
        isEnd: Boolean = false,
    ) = MessageFeedLikeData(
        latest = bucket(latestIds),
        total = bucket(totalIds, cursorId, cursorTime, isEnd),
    )

    private fun mockLikeMeRepository() {
        Dispatchers.setMain(dispatcher)
        mockkObject(NetworkModule)
        every { NetworkModule.api } returns mockk(relaxed = true)
        every { NetworkModule.messageApi } returns mockk(relaxed = true)
        mockkObject(TokenManager, MessageRepository)
        every { TokenManager.accountIdentity } returns identities
    }

    private fun releaseLikeMeRepository() {
        store.clear()
        dispatcher.scheduler.runCurrent()
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun firstPageMapsBothBucketsAndLoadMoreMergesThemSeparately() = runTest(dispatcher) {
        try {
            mockLikeMeRepository()
            val calls = mutableListOf<Pair<Long?, Long?>>()
            coEvery { MessageRepository.getLikeFeed(any(), any()) } coAnswers {
                val id = firstArg<Long?>()
                val time = secondArg<Long?>()
                calls.add(id to time)
                when (calls.size) {
                    1 -> Result.success(
                        MessageFeedLikeData(
                            latest = bucket(listOf(10L, 11L)),
                            total = bucket(listOf(1L, 2L), cursorId = 7L, cursorTime = 100L),
                        )
                    )
                    2 -> Result.success(
                        MessageFeedLikeData(
                            latest = bucket(listOf(11L, 12L)),
                            total = bucket(listOf(2L, 3L), cursorId = 7L, cursorTime = 90L),
                        )
                    )
                    else -> Result.success(
                        MessageFeedLikeData(
                            latest = bucket(listOf(13L)),
                            total = bucket(listOf(4L), cursorId = 7L, cursorTime = 90L),
                        )
                    )
                }
            }
            val viewModel = LikeMeViewModel().also { store.put("likeMe", it) }
            runCurrent()
            val first = viewModel.feed.uiState.value
            assertEquals(listOf(1L, 2L), first.items.map { it.id })
            assertEquals(listOf(10L, 11L), first.secondaryItems.map { it.id })
            assertEquals(7L, first.cursor?.id)
            assertEquals(100L, first.cursor?.time)
            assertTrue(first.hasMore)
            assertFalse(first.isLoading)

            viewModel.feed.loadMore()
            runCurrent()
            val second = viewModel.feed.uiState.value
            assertEquals(listOf(1L, 2L, 3L), second.items.map { it.id })
            assertEquals(listOf(10L, 11L, 12L), second.secondaryItems.map { it.id })
            assertEquals(90L, second.cursor?.time)
            assertTrue(second.hasMore)

            viewModel.feed.loadMore()
            runCurrent()
            val third = viewModel.feed.uiState.value
            assertEquals(listOf(1L, 2L, 3L, 4L), third.items.map { it.id })
            assertEquals(listOf(10L, 11L, 12L, 13L), third.secondaryItems.map { it.id })
            assertFalse(third.hasMore)
            assertEquals(listOf(null to null, 7L to 100L, 7L to 90L), calls)
        } finally {
            releaseLikeMeRepository()
        }
    }

    @Test
    fun removalOnlyAffectsTheSelectedSectionAndKeepsTypeZero() = runTest(dispatcher) {
        try {
            mockLikeMeRepository()
            coEvery { MessageRepository.getLikeFeed(any(), any()) } returns Result.success(
                likeData(latestIds = listOf(10L, 11L), totalIds = listOf(10L, 11L))
            )
            val removed = mutableListOf<Pair<Int, Long>>()
            coEvery { MessageRepository.deleteFeedItem(any(), any()) } coAnswers {
                removed.add(firstArg<Int>() to secondArg<Long>())
                Result.success(Unit)
            }
            val viewModel = LikeMeViewModel().also { store.put("likeMe", it) }
            runCurrent()

            viewModel.feed.remove(10L, secondary = true)
            runCurrent()
            assertEquals(listOf(11L), viewModel.feed.uiState.value.secondaryItems.map { it.id })
            assertEquals(listOf(10L, 11L), viewModel.feed.uiState.value.items.map { it.id })

            viewModel.feed.remove(11L)
            runCurrent()
            assertEquals(listOf(11L), viewModel.feed.uiState.value.secondaryItems.map { it.id })
            assertEquals(listOf(10L), viewModel.feed.uiState.value.items.map { it.id })
            assertEquals(listOf(0 to 10L, 0 to 11L), removed)
        } finally {
            releaseLikeMeRepository()
        }
    }

    @Test
    fun removalFailureKeepsBothSectionsAndEmitsError() = runTest(dispatcher) {
        try {
            mockLikeMeRepository()
            coEvery { MessageRepository.getLikeFeed(any(), any()) } returns Result.success(
                likeData(latestIds = listOf(10L), totalIds = listOf(10L))
            )
            coEvery { MessageRepository.deleteFeedItem(any(), any()) } returns Result.failure(Exception("失败"))
            val viewModel = LikeMeViewModel().also { store.put("likeMe", it) }
            runCurrent()

            viewModel.feed.remove(10L, secondary = true)
            runCurrent()
            assertEquals(listOf(10L), viewModel.feed.uiState.value.secondaryItems.map { it.id })
            assertEquals(listOf(10L), viewModel.feed.uiState.value.items.map { it.id })
            assertFalse(viewModel.feed.uiState.value.operationBusy)
            assertEquals("失败", viewModel.feed.events.first())
        } finally {
            releaseLikeMeRepository()
        }
    }

    @Test
    fun noticeToggleUpdatesMatchingItemInBothSectionsAndCanToggleBack() = runTest(dispatcher) {
        try {
            mockLikeMeRepository()
            coEvery { MessageRepository.getLikeFeed(any(), any()) } returns Result.success(
                MessageFeedLikeData(
                    latest = MessageFeedLikeBucket(
                        cursor = null,
                        items = listOf(likeItem(10L, notice = 1)),
                    ),
                    total = MessageFeedLikeBucket(
                        cursor = MessageFeedCursor(id = 7L, time = 90L),
                        items = listOf(likeItem(10L, notice = 1), likeItem(11L, notice = 0)),
                    ),
                )
            )
            val toggled = mutableListOf<Pair<Long, Boolean>>()
            coEvery { MessageRepository.setLikeFeedNotice(any(), any()) } coAnswers {
                toggled.add(firstArg<Long>() to secondArg<Boolean>())
                Result.success(Unit)
            }
            val viewModel = LikeMeViewModel().also { store.put("likeMe", it) }
            runCurrent()

            viewModel.feed.updateItem(viewModel.feed.uiState.value.secondaryItems.first())
            runCurrent()
            assertEquals(listOf(0), viewModel.feed.uiState.value.secondaryItems.map { it.noticeState })
            assertEquals(listOf(0, 0), viewModel.feed.uiState.value.items.map { it.noticeState })

            viewModel.feed.updateItem(viewModel.feed.uiState.value.secondaryItems.first())
            runCurrent()
            assertEquals(listOf(10L to true, 10L to false), toggled)
            assertEquals(listOf(1), viewModel.feed.uiState.value.secondaryItems.map { it.noticeState })
            assertEquals(listOf(1, 0), viewModel.feed.uiState.value.items.map { it.noticeState })
        } finally {
            releaseLikeMeRepository()
        }
    }

    @Test
    fun accountSwitchResetsBothBucketsAndReloads() = runTest(dispatcher) {
        try {
            mockLikeMeRepository()
            var calls = 0
            coEvery { MessageRepository.getLikeFeed(any(), any()) } coAnswers {
                calls++
                if (calls == 1) {
                    Result.success(likeData(latestIds = listOf(10L), totalIds = listOf(1L)))
                } else {
                    Result.success(likeData(latestIds = listOf(20L), totalIds = listOf(2L)))
                }
            }
            val viewModel = LikeMeViewModel().also { store.put("likeMe", it) }
            runCurrent()
            assertEquals(listOf(1L), viewModel.feed.uiState.value.items.map { it.id })
            assertEquals(listOf(10L), viewModel.feed.uiState.value.secondaryItems.map { it.id })

            identities.value = AccountSessionIdentity(20L, 2L)
            runCurrent()
            assertEquals(listOf(2L), viewModel.feed.uiState.value.items.map { it.id })
            assertEquals(listOf(20L), viewModel.feed.uiState.value.secondaryItems.map { it.id })
        } finally {
            releaseLikeMeRepository()
        }
    }
}
