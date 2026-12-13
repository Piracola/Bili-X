package com.android.bilix.app.feature.comment

import com.android.bilix.app.data.model.response.MentionSearchUser
import com.android.bilix.app.data.repository.CommentRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CommentMentionSearchUiState(
    val query: String = "",
    val users: List<MentionSearchUser> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

internal class CommentMentionSearch(
    private val scope: CoroutineScope,
    private val lookup: suspend (String) -> Result<List<MentionSearchUser>> = CommentRepository::searchMentionUsers,
) {
    private val mutable = MutableStateFlow(CommentMentionSearchUiState())
    val state = mutable.asStateFlow()
    private var job: Job? = null

    fun search(query: String) {
        if (mutable.value.query == query && job?.isActive == true) return
        job?.cancel()
        mutable.update { it.copy(query = query, isLoading = true, errorMessage = null) }
        job = scope.launch {
            if (query.isNotBlank()) delay(250L)
            val result = lookup(query)
            if (!isActive) return@launch
            mutable.update { current ->
                if (current.query != query) current else result.fold(
                    onSuccess = { current.copy(users = it, isLoading = false, errorMessage = null) },
                    onFailure = {
                        current.copy(
                            users = emptyList(),
                            isLoading = false,
                            errorMessage = it.message ?: "搜索@好友失败",
                        )
                    },
                )
            }
        }
    }

    fun clear() {
        job?.cancel()
        mutable.value = CommentMentionSearchUiState()
    }
}
