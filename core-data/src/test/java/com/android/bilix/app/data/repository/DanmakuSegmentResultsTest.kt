package com.android.bilix.app.data.repository

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DanmakuSegmentResultsTest {
    @Test
    fun outOfOrderCompletionsKeepOneBasedSegmentOrder() = runTest {
        val gates = List(3) { CompletableDeferred<Unit>() }

        val request = async {
            DanmakuContentRepository.mapDanmakuSegmentResults(
                segmentCount = 3,
                load = { index ->
                    gates[index - 1].await()
                    byteArrayOf(index.toByte())
                },
                transform = { index, bytes -> "$index:${bytes.single()}" },
            )
        }
        runCurrent()
        gates.reversed().forEach { it.complete(Unit) }

        assertEquals(listOf("1:1", "2:2", "3:3"), request.await())
    }

    @Test
    fun nullSegmentsAreSkipped() = runTest {
        val results = DanmakuContentRepository.mapDanmakuSegmentResults(
            segmentCount = 3,
            load = { index -> if (index == 2) null else byteArrayOf(index.toByte()) },
            transform = { index, bytes -> "segment-$index-${bytes.size}" },
        )

        assertEquals(listOf("segment-1-1", "segment-3-1"), results)
    }

    @Test
    fun emptySegmentBytesAreKept() = runTest {
        val results = DanmakuContentRepository.mapDanmakuSegmentResults(
            segmentCount = 2,
            load = { index -> if (index == 1) ByteArray(0) else byteArrayOf(7) },
            transform = { index, bytes -> "$index:${bytes.size}" },
        )

        assertEquals(listOf("1:0", "2:1"), results)
    }

    @Test
    fun transformIOExceptionPropagates() = runTest {
        val failure = runCatching {
            DanmakuContentRepository.mapDanmakuSegmentResults(
                segmentCount = 2,
                load = { byteArrayOf(1) },
                transform = { index, _ ->
                    if (index == 2) throw IOException("transform failed")
                    index
                },
            )
        }.exceptionOrNull()

        assertTrue(failure is IOException)
        assertEquals("transform failed", failure?.message)
    }

    @Test
    fun cancellationPropagatesToSegmentLoaders() = runTest {
        val loaderStarted = CompletableDeferred<Unit>()
        val loaderCancelled = CompletableDeferred<Unit>()
        val request = launch {
            DanmakuContentRepository.mapDanmakuSegmentResults(
                segmentCount = 2,
                load = {
                    loaderStarted.complete(Unit)
                    try {
                        awaitCancellation()
                    } finally {
                        loaderCancelled.complete(Unit)
                    }
                },
                transform = { _, bytes -> bytes },
            )
        }
        loaderStarted.await()
        request.cancelAndJoin()

        assertTrue(request.isCancelled)
        assertTrue(loaderCancelled.isCompleted)
    }
}
