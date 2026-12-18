package com.android.bilix.app.feature.message.feed

import androidx.compose.runtime.Immutable
import com.android.bilix.app.core.coroutines.AccountScopedRequests
import com.android.bilix.app.data.model.response.MessageFeedCursor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

internal class CommentMessagePage<T>(
    val cursor: MessageFeedCursor?,
    val items: List<T>?,
    val secondaryItems: List<T>? = null,
)

@Immutable
internal data class CommentMessageState<T>(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val items: ImmutableList<T> = persistentListOf(),
    val secondaryItems: ImmutableList<T> = persistentListOf(),
    val cursor: MessageFeedCursor? = null,
    val hasMore: Boolean = false,
    val error: String? = null,
    val operationBusy: Boolean = false,
    val loadMoreError: String? = null,
)

internal class CommentMessageFeed<T : Any>(
    private val requests: AccountScopedRequests,
    val itemId: (T) -> Long,
    private val fetch: suspend (Long?, Long?) -> Result<CommentMessagePage<T>>,
    private val delete: suspend (Long) -> Result<Unit>,
    private val deleteFailureText: String = "操作失败",
    private val onFirstPageLoaded: (suspend (List<T>) -> Unit)? = null,
    private val updateItemAction: (suspend (T) -> Result<T>)? = null,
    private val updateFailureText: String = "操作失败",
) {
    private val state = MutableStateFlow(CommentMessageState<T>())
    val uiState = state.asStateFlow()
    private val messages = Channel<String>(Channel.BUFFERED)
    val events = messages.receiveAsFlow()
    private var listJob: Job? = null
    private var moreJob: Job? = null
    private var requestVersion = 0L

    init {
        requests.observe {
            state.value = CommentMessageState()
            loadInitial()
        }
        loadInitial()
    }

    fun loadInitial() = reload(refreshing = false)

    fun refresh() = reload(refreshing = true)

    private fun reload(refreshing: Boolean) {
        val version = ++requestVersion
        listJob?.cancel()
        moreJob?.cancel()
        listJob = requests.launch {
            state.update {
                it.copy(
                    isLoading = !refreshing || it.isLoading,
                    isRefreshing = refreshing,
                    isLoadingMore = false,
                    error = null,
                    loadMoreError = null,
                )
            }
            val result = fetch(null, null)
            if (version != requestVersion || !requests.isCurrent()) return@launch
            result.fold(
                onSuccess = { page ->
                    val loaded = page.items.orEmpty().toImmutableList()
                    val secondaryLoaded = page.secondaryItems.orEmpty().toImmutableList()
                    state.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            items = loaded,
                            secondaryItems = secondaryLoaded,
                            cursor = page.cursor,
                            hasMore = page.cursor?.isEnd != true && loaded.isNotEmpty(),
                        )
                    }
                    if (onFirstPageLoaded != null) {
                        if (version != requestVersion || !requests.isCurrent()) return@launch
                        onFirstPageLoaded.invoke(loaded)
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    state.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = error.message ?: if (refreshing) "刷新失败" else "加载失败",
                        )
                    }
                }
            )
        }
    }

    fun loadMore() {
        val current = state.value
        if (current.isLoadingMore || current.isLoading || current.isRefreshing || !current.hasMore) return
        if (moreJob?.isActive == true) return
        val version = requestVersion
        val cursor = current.cursor
        moreJob = requests.launch {
            state.update { it.copy(isLoadingMore = true, loadMoreError = null) }
            val result = fetch(cursor?.id, cursor?.time)
            if (version != requestVersion || !requests.isCurrent()) return@launch
            result.fold(
                onSuccess = { page ->
                    val advanced = page.cursor?.id != cursor?.id || page.cursor?.time != cursor?.time
                    state.update {
                        val items = it.items.asSequence() + page.items.orEmpty().asSequence()
                        val secondaryItems = it.secondaryItems.asSequence() + page.secondaryItems.orEmpty().asSequence()
                        it.copy(
                            isLoadingMore = false,
                            items = items.distinctBy(itemId).asIterable().toImmutableList(),
                            secondaryItems = secondaryItems.distinctBy(itemId).asIterable().toImmutableList(),
                            cursor = page.cursor,
                            hasMore = page.cursor?.isEnd != true && !page.items.isNullOrEmpty() && advanced,
                        )
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    state.update { it.copy(isLoadingMore = false, loadMoreError = error.message ?: "加载更多失败") }
                }
            )
        }
    }

    fun remove(id: Long, secondary: Boolean = false) {
        if (state.getAndUpdate { it.copy(operationBusy = true) }.operationBusy) return
        requests.launch {
            try {
                val result = delete(id)
                if (!requests.isCurrent()) return@launch
                result.onSuccess {
                    state.update { latest ->
                        if (secondary) {
                            latest.copy(secondaryItems = latest.secondaryItems.filterNot { itemId(it) == id }.toImmutableList())
                        } else {
                            latest.copy(items = latest.items.filterNot { itemId(it) == id }.toImmutableList())
                        }
                    }
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    messages.trySend(error.message ?: deleteFailureText)
                }
            } finally {
                state.update { it.copy(operationBusy = false) }
            }
        }
    }

    fun updateItem(item: T) {
        val action = updateItemAction ?: return
        if (state.getAndUpdate { it.copy(operationBusy = true) }.operationBusy) return
        requests.launch {
            try {
                val result = action(item)
                if (!requests.isCurrent()) return@launch
                result.onSuccess { updated ->
                    state.update { latest ->
                        latest.copy(
                            items = latest.items.map { if (itemId(it) == itemId(updated)) updated else it }.toImmutableList(),
                            secondaryItems = latest.secondaryItems.map { if (itemId(it) == itemId(updated)) updated else it }.toImmutableList(),
                        )
                    }
                }.onFailure { error ->
                    if (error is CancellationException) throw error
                    messages.trySend(error.message ?: updateFailureText)
                }
            } finally {
                state.update { it.copy(operationBusy = false) }
            }
        }
    }
}
