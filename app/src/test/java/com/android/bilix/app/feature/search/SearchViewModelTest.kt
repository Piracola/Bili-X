package com.android.bilix.app.feature.search

import androidx.lifecycle.viewModelScope
import com.android.bilix.app.core.database.AppDatabase
import com.android.bilix.app.core.database.dao.SearchHistoryDao
import com.android.bilix.app.core.filter.ContentFilterDispatcher
import com.android.bilix.app.core.performance.PerformanceCapture
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.util.AnalyticsHelper
import com.android.bilix.app.data.model.response.SearchSuggestTag
import com.android.bilix.app.data.repository.SearchRepository
import com.android.bilix.app.testutil.relaxedApplication
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        ContentFilterDispatcher.projection = Dispatchers.Unconfined
        mockkObject(
            SettingsManager,
            AppDatabase.Companion,
            SearchRepository,
            AnalyticsHelper,
            PerformanceCapture,
        )
        every { SettingsManager.isSearchHistoryRecordingEnabledSync(any()) } returns false
        every { SettingsManager.isPrivacyModeEnabledSync(any()) } returns false
        every { SettingsManager.isEasterEggEnabledSync(any()) } returns false
        every { SettingsManager.getSearchHistoryRecordingEnabled(any()) } returns flowOf(false)
        every { SettingsManager.getPrivacyModeEnabled(any()) } returns flowOf(false)
        every { SettingsManager.getSearchDiscoverSectionEnabled(any()) } returns flowOf(true)
        every { SettingsManager.getSearchSuggestionsEnabled(any()) } returns flowOf(true)
        val dao = mockk<SearchHistoryDao>(relaxed = true)
        every { dao.getAll() } returns flowOf(emptyList())
        val database = mockk<AppDatabase>(relaxed = true)
        every { database.searchHistoryDao() } returns dao
        every { AppDatabase.getDatabase(any()) } returns database
        every { AnalyticsHelper.logSearch(any()) } just Runs
        every { PerformanceCapture.recordDataEvent(any(), any()) } just Runs
    }

    @AfterTest
    fun tearDown() {
        ContentFilterDispatcher.projection = Dispatchers.Default
        unmockkObject(
            SettingsManager,
            AppDatabase.Companion,
            SearchRepository,
            AnalyticsHelper,
            PerformanceCapture,
        )
        Dispatchers.resetMain()
    }

    @Test
    fun `suggestions are debounced trimmed and keep eight entries without blank filtering`() = runTest(dispatcher) {
        val requested = mutableListOf<String>()
        val tags = listOf(
            SearchSuggestTag(term = "", value = "", name = ""),
            SearchSuggestTag(term = "one"),
            SearchSuggestTag(term = "two"),
            SearchSuggestTag(term = "three"),
            SearchSuggestTag(term = "four"),
            SearchSuggestTag(term = "five"),
            SearchSuggestTag(term = "six"),
            SearchSuggestTag(term = "seven"),
        )
        coEvery { SearchRepository.getSuggest(any()) } coAnswers {
            requested += firstArg<String>()
            Result.success(tags)
        }
        withViewModel { viewModel ->
            viewModel.onQueryChange("  bili  ")
            runCurrent()
            assertEquals("  bili  ", viewModel.uiState.value.query)
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS - 1)
            runCurrent()
            assertTrue(requested.isEmpty())
            advanceTimeBy(1)
            runCurrent()
            assertEquals(listOf("bili"), requested)
            val suggestions = viewModel.uiState.value.suggestions
            assertEquals(SEARCH_SUGGEST_LIMIT, suggestions.size)
            assertEquals("", suggestions.first().keyword)
            assertEquals("seven", suggestions.last().keyword)
        }
    }

    @Test
    fun `same trimmed query keeps existing suggestions while debounce reloads`() = runTest(dispatcher) {
        val requested = mutableListOf<String>()
        coEvery { SearchRepository.getSuggest(any()) } coAnswers {
            requested += firstArg<String>()
            Result.success(listOf(SearchSuggestTag(term = "bili")))
        }
        withViewModel { viewModel ->
            viewModel.onQueryChange("bili")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            assertEquals("bili", viewModel.uiState.value.suggestions.single().keyword)

            viewModel.onQueryChange(" bili ")
            runCurrent()
            assertEquals("bili", viewModel.uiState.value.suggestions.single().keyword)
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            assertEquals(listOf("bili", "bili"), requested)
        }
    }

    @Test
    fun `new query clears old suggestions and discards late response`() = runTest(dispatcher) {
        val oldStarted = CompletableDeferred<Unit>()
        val oldRelease = CompletableDeferred<Unit>()
        coEvery { SearchRepository.getSuggest("old") } coAnswers {
            oldStarted.complete(Unit)
            withContext(NonCancellable) { oldRelease.await() }
            Result.success(listOf(SearchSuggestTag(term = "stale")))
        }
        coEvery { SearchRepository.getSuggest("new") } returns
            Result.success(listOf(SearchSuggestTag(term = "fresh")))
        withViewModel { viewModel ->
            viewModel.onQueryChange("old")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            oldStarted.await()
            viewModel.onQueryChange("new")
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            assertEquals("fresh", viewModel.uiState.value.suggestions.single().keyword)
            oldRelease.complete(Unit)
            runCurrent()
            assertEquals("fresh", viewModel.uiState.value.suggestions.single().keyword)
        }
    }

    @Test
    fun `dismissSuggestions clears suggestions and drops a pending late response`() = runTest(dispatcher) {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        coEvery { SearchRepository.getSuggest("shown") } returns
            Result.success(listOf(SearchSuggestTag(term = "shown")))
        coEvery { SearchRepository.getSuggest("pending") } coAnswers {
            started.complete(Unit)
            withContext(NonCancellable) { release.await() }
            Result.success(listOf(SearchSuggestTag(term = "late")))
        }
        withViewModel { viewModel ->
            viewModel.onQueryChange("shown")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            assertEquals("shown", viewModel.uiState.value.suggestions.single().keyword)
            viewModel.dismissSuggestions()
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())

            viewModel.onQueryChange("pending")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            started.await()
            viewModel.dismissSuggestions()
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())
            release.complete(Unit)
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())
        }
    }

    @Test
    fun `exitResultsToLanding clears suggestions and drops a pending late response`() = runTest(dispatcher) {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        coEvery { SearchRepository.getSuggest("shown") } returns
            Result.success(listOf(SearchSuggestTag(term = "shown")))
        coEvery { SearchRepository.getSuggest("pending") } coAnswers {
            started.complete(Unit)
            withContext(NonCancellable) { release.await() }
            Result.success(listOf(SearchSuggestTag(term = "late")))
        }
        withViewModel { viewModel ->
            viewModel.onQueryChange("shown")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            assertEquals("shown", viewModel.uiState.value.suggestions.single().keyword)
            viewModel.exitResultsToLanding()
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())

            viewModel.onQueryChange("pending")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            started.await()
            viewModel.exitResultsToLanding()
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())
            release.complete(Unit)
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())
        }
    }

    @Test
    fun `blank query clears suggestions and cancels a pending load`() = runTest(dispatcher) {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        coEvery { SearchRepository.getSuggest("shown") } returns
            Result.success(listOf(SearchSuggestTag(term = "shown")))
        coEvery { SearchRepository.getSuggest("pending") } coAnswers {
            started.complete(Unit)
            withContext(NonCancellable) { release.await() }
            Result.success(listOf(SearchSuggestTag(term = "late")))
        }
        withViewModel { viewModel ->
            viewModel.onQueryChange("shown")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            assertEquals("shown", viewModel.uiState.value.suggestions.single().keyword)
            viewModel.onQueryChange("")
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())

            viewModel.onQueryChange("pending")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            started.await()
            viewModel.onQueryChange("   ")
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())
            release.complete(Unit)
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())
        }
    }

    @Test
    fun `search cancels pending suggestions so a late response cannot overwrite`() = runTest(dispatcher) {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        coEvery { SearchRepository.getSuggest("pending") } coAnswers {
            started.complete(Unit)
            withContext(NonCancellable) { release.await() }
            Result.success(listOf(SearchSuggestTag(term = "late")))
        }
        coEvery {
            SearchRepository.searchAllPage(any(), any(), any(), any(), any(), any(), any())
        } returns Result.failure(IllegalStateException("stop"))
        withViewModel { viewModel ->
            viewModel.onQueryChange("pending")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            started.await()
            viewModel.search("pending", updateDraft = false)
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())
            release.complete(Unit)
            runCurrent()
            assertTrue(viewModel.uiState.value.suggestions.isEmpty())
        }
    }

    @Test
    fun `searchSuggestionsEnabled false does not gate suggestion loading`() = runTest(dispatcher) {
        every { SettingsManager.getSearchSuggestionsEnabled(any()) } returns flowOf(false)
        coEvery { SearchRepository.getSuggest("off") } returns
            Result.success(listOf(SearchSuggestTag(term = "still")))
        withViewModel { viewModel ->
            viewModel.onQueryChange("off")
            advanceTimeBy(SEARCH_SUGGEST_DEBOUNCE_MS)
            runCurrent()
            assertEquals("still", viewModel.uiState.value.suggestions.single().keyword)
        }
    }

    private suspend fun TestScope.withViewModel(block: suspend TestScope.(SearchViewModel) -> Unit) {
        val viewModel = SearchViewModel(relaxedApplication())
        try {
            runCurrent()
            block(viewModel)
        } finally {
            viewModel.viewModelScope.cancel()
            runCurrent()
        }
    }
}
