package com.android.bilix.app.feature.search

import com.android.bilix.app.data.model.response.SearchSuggestTag
import com.android.bilix.app.data.repository.SearchRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal const val SEARCH_SUGGEST_DEBOUNCE_MS: Long = 300L
internal const val SEARCH_SUGGEST_LIMIT: Int = 8

/**
 * 搜索联想词加载：300ms 防抖 + 单调递增 generation 守卫。
 * 新输入、清空与关闭都会推进 generation，使迟到结果不能覆盖当前状态；
 * 关键词为空时立即回调清空。映射规则由调用方传入，搜索页保留空词映射后的条数，
 * 底栏面板过滤空词。
 */
internal class SearchSuggestionsLoader(
    private val scope: CoroutineScope,
    private val loadSuggest: suspend (String) -> Result<List<SearchSuggestTag>> = { keyword ->
        SearchRepository.getSuggest(keyword)
    },
) {
    private var suggestJob: Job? = null
    private var generation: Long = 0L

    fun update(
        rawQuery: String,
        clearBeforeLoading: Boolean,
        map: (List<SearchSuggestTag>) -> List<SearchSuggestionUiModel>,
        onSuggestions: (List<SearchSuggestionUiModel>) -> Unit,
    ) {
        val nextGeneration = ++generation
        suggestJob?.cancel()
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            onSuggestions(emptyList())
            return
        }
        if (clearBeforeLoading) onSuggestions(emptyList())
        suggestJob = scope.launch {
            delay(SEARCH_SUGGEST_DEBOUNCE_MS)
            val result = loadSuggest(trimmed)
            if (nextGeneration != generation) return@launch
            result.onSuccess { tags -> onSuggestions(map(tags)) }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    onSuggestions(emptyList())
                }
        }
    }

    fun cancel(onCleared: (() -> Unit)? = null) {
        generation++
        suggestJob?.cancel()
        suggestJob = null
        onCleared?.invoke()
    }
}
