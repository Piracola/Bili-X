package com.android.bilix.app.core.paging

import androidx.paging.LoadState
import androidx.paging.PagingConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ForwardPagingSessionTest {
    @Test fun appendFailureKeepsPresentedRowsAndRetryReusesFailedKey() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var items = emptyList<Int>()
            var appendError = false
            var shouldFail = true
            val requested = mutableListOf<Int>()
            val session = ForwardPagingSession(
                config = PagingConfig(pageSize = 1, initialLoadSize = 1, prefetchDistance = 1, enablePlaceholders = false),
                sourceFactory = {
                    ForwardPagingSource<Int, Int>(1) { key ->
                        requested += key
                        if (key == 2 && shouldFail) { shouldFail = false; error("暂时失败") }
                        ForwardPage(listOf(key), (key + 1).takeIf { key < 2 })
                    }
                },
                onChanged = { rows, states -> items = rows; appendError = states?.append is LoadState.Error }
            )
            val collection = backgroundScope.launch { session.run() }
            runCurrent()
            session.awaitInitialLoad()
            assertEquals(listOf(1), items)
            session.retry()
            runCurrent()
            assertEquals(listOf(1), requested)
            session.append()
            runCurrent()
            assertTrue(appendError)
            assertEquals(listOf(1), items)
            session.retry()
            runCurrent()
            assertFalse(appendError)
            assertEquals(listOf(1, 2), items)
            assertEquals(listOf(1, 2, 2), requested)
            collection.cancelAndJoin()
        } finally { Dispatchers.resetMain() }
    }

    @Test fun initialFailureFinishesRefreshWaitAndCanRetryWithoutANewSession() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var items = emptyList<Int>()
            var shouldFail = true
            val session = ForwardPagingSession(
                config = PagingConfig(pageSize = 1, initialLoadSize = 1, enablePlaceholders = false),
                sourceFactory = {
                    ForwardPagingSource<Int, Int>(1) {
                        if (shouldFail) { shouldFail = false; error("暂时失败") }
                        ForwardPage(listOf(1), nextKey = null)
                    }
                },
                onChanged = { rows, _ -> items = rows }
            )
            val collection = backgroundScope.launch { session.run() }
            runCurrent()
            session.awaitInitialLoad()
            assertTrue(items.isEmpty())
            session.retry()
            runCurrent()
            assertEquals(listOf(1), items)
            collection.cancelAndJoin()
        } finally { Dispatchers.resetMain() }
    }

    @Test fun pageProjectionReusesTheResultForTheSamePageInstancesInAnotherContainer() {
        val pageOne = listOf(1)
        val pageTwo = listOf(2)
        var calls = 0
        val projection = PageProjection<List<Int>, List<Int>> { pages ->
            calls++
            pages.flatten()
        }

        val first = projection(listOf(pageOne, pageTwo))
        assertSame(first, projection(arrayListOf(pageOne, pageTwo)))
        assertEquals(listOf(1, 2), first)
        assertEquals(1, calls)
    }

    @Test fun pageProjectionRecomputesForReorderedPagesAndForEqualButNewPageObjects() {
        val pageOne = listOf(1)
        val pageTwo = listOf(2)
        var calls = 0
        val projection = PageProjection<List<Int>, List<Int>> { pages ->
            calls++
            pages.flatten()
        }

        val first = projection(listOf(pageOne, pageTwo))
        val reordered = projection(listOf(pageTwo, pageOne))
        val replaced = projection(listOf(listOf(2), pageOne))

        assertEquals(listOf(1, 2), first)
        assertEquals(listOf(2, 1), reordered)
        assertEquals(listOf(2, 1), replaced)
        assertEquals(3, calls)
    }

    @Test fun pageProjectionCountsRecomputationForEmptyAndAppendedPages() {
        val pageOne = listOf(1)
        val pageTwo = listOf(2)
        var calls = 0
        val projection = PageProjection<List<Int>, List<Int>> { pages ->
            calls++
            pages.flatten()
        }

        val empty = projection(emptyList())
        assertSame(empty, projection(emptyList()))
        assertEquals(1, calls)

        val single = projection(listOf(pageOne))
        assertSame(single, projection(listOf(pageOne)))
        assertEquals(2, calls)

        val appended = projection(listOf(pageOne, pageTwo))
        assertSame(appended, projection(arrayListOf(pageOne, pageTwo)))
        assertEquals(listOf(1, 2), appended)
        assertEquals(3, calls)
    }

    @Test fun pageProjectionKeepsThePreviousPairWhenTheTransformFails() {
        val page = listOf(1)
        var calls = 0
        var shouldFail = false
        val projection = PageProjection<List<Int>, List<Int>> { pages ->
            calls++
            if (shouldFail) error("暂时失败")
            pages.flatten()
        }

        val first = projection(listOf(page))
        shouldFail = true
        try {
            projection(listOf(listOf(2)))
            fail("转换失败时应当抛出")
        } catch (expected: IllegalStateException) {
        }
        shouldFail = false

        assertSame(first, projection(listOf(page)))
        assertEquals(listOf(1), first)
        assertEquals(2, calls)
    }
}
