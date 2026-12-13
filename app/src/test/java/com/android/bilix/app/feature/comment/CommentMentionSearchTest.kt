package com.android.bilix.app.feature.comment

import com.android.bilix.app.data.model.response.MentionSearchUser
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CommentMentionSearchTest {
    @Test
    fun cancelledSameQueryCannotReplaceNewerResults() = runTest {
        val first = CompletableDeferred<Unit>()
        val calls = mutableListOf<String>()
        val search = CommentMentionSearch(backgroundScope) { query ->
            calls.add(query)
            val index = calls.size
            if (index == 1) withContext(NonCancellable) { first.await() }
            Result.success(listOf(MentionSearchUser(uid = index.toLong())))
        }
        search.search(" A ")
        advanceTimeBy(249)
        search.search(" A ")
        assertTrue(calls.isEmpty())
        advanceTimeBy(1)
        runCurrent()
        search.clear()
        search.search(" A ")
        advanceTimeBy(250)
        runCurrent()
        first.complete(Unit)
        runCurrent()
        assertEquals(listOf(" A ", " A "), calls)
        assertEquals(2L, search.state.value.users.single().uid)

        search.search(" A ")
        advanceTimeBy(250)
        runCurrent()
        assertEquals(3L, search.state.value.users.single().uid)
    }

    @Test
    fun emptyLookupAndErrorsAreIsolatedBetweenComposers() = runTest {
        val video = CommentMentionSearch(backgroundScope) { Result.failure(Exception()) }
        val dynamic = CommentMentionSearch(backgroundScope) { Result.success(listOf(MentionSearchUser(5L))) }
        video.search("")
        dynamic.search("")
        runCurrent()
        assertEquals("搜索@好友失败", video.state.value.errorMessage)
        video.clear()
        assertEquals(CommentMentionSearchUiState(), video.state.value)
        assertEquals(5L, dynamic.state.value.users.single().uid)
    }
}
