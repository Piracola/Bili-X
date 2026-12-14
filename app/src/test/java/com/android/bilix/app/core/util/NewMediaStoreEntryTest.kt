package com.android.bilix.app.core.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

class NewMediaStoreEntryTest {

    @Test
    fun completeWritePublishesAndKeepsEntry() = runTest {
        val bytes = ByteArray(200_000) { (it % 251).toByte() }
        val output = ByteArrayOutputStream()
        var published = 0
        var discarded = 0

        val saved = writeNewMediaEntry(
            openSource = { ByteArrayInputStream(bytes) },
            openOutput = { output },
            publish = { published++; true },
            discard = { discarded++ },
        )

        assertTrue(saved)
        assertEquals(1, published)
        assertEquals(0, discarded)
        assertArrayEquals(bytes, output.toByteArray())
    }

    @Test
    fun missingOutputDiscardsWithoutPublishing() = runTest {
        var published = 0
        var discarded = 0

        val saved = writeNewMediaEntry(
            openSource = { ByteArrayInputStream(byteArrayOf(1)) },
            openOutput = { null },
            publish = { published++; true },
            discard = { discarded++ },
        )

        assertFalse(saved)
        assertEquals(0, published)
        assertEquals(1, discarded)
    }

    @Test
    fun missingInputDiscardsAndClosesOutput() = runTest {
        var closed = false
        var published = 0
        var discarded = 0

        val saved = writeNewMediaEntry(
            openSource = { null },
            openOutput = {
                object : OutputStream() {
                    override fun write(b: Int) = Unit
                    override fun close() {
                        closed = true
                    }
                }
            },
            publish = { published++; true },
            discard = { discarded++ },
        )

        assertFalse(saved)
        assertTrue(closed)
        assertEquals(0, published)
        assertEquals(1, discarded)
    }

    @Test
    fun emptySourceDiscardsWithoutPublishing() = runTest {
        val output = ByteArrayOutputStream()
        var published = 0
        var discarded = 0

        val saved = writeNewMediaEntry(
            openSource = { ByteArrayInputStream(ByteArray(0)) },
            openOutput = { output },
            publish = { published++; true },
            discard = { discarded++ },
        )

        assertFalse(saved)
        assertEquals(0, published)
        assertEquals(1, discarded)
        assertEquals(0, output.size())
    }

    @Test
    fun readFailurePropagatesAndDiscards() = runTest {
        val failure = IOException("read failed")
        var discarded = 0

        val thrown = runCatching {
            writeNewMediaEntry(
                openSource = {
                    object : InputStream() {
                        override fun read(): Int = throw failure
                        override fun read(b: ByteArray, off: Int, len: Int): Int = throw failure
                    }
                },
                openOutput = { ByteArrayOutputStream() },
                publish = { true },
                discard = { discarded++ },
            )
        }.exceptionOrNull()

        assertSame(failure, thrown)
        assertEquals(1, discarded)
    }

    @Test
    fun mismatchedLengthDiscardsBeforePublishing() = runTest {
        for (expected in listOf(1L, 3L)) {
            var discarded = false
            val failure = runCatching {
                writeNewMediaEntry(
                    openSource = { byteArrayOf(1, 2).inputStream() },
                    openOutput = { ByteArrayOutputStream() },
                    publish = { error("不完整的数据不能发布") },
                    discard = { discarded = true },
                    expectedLength = expected,
                )
            }.exceptionOrNull()
            assertTrue(failure is IOException)
            assertTrue(discarded)
        }
    }

    @Test
    fun writeFailureDiscardsWithoutPublishing() = runTest {
        var discarded = 0
        val failure = IOException("write failed")
        val brokenSink = object : OutputStream() {
            override fun write(b: Int) = throw failure
        }
        val thrown = runCatching {
            writeNewMediaEntry(
                openSource = { byteArrayOf(1).inputStream() },
                openOutput = { brokenSink },
                publish = { error("发布了未写完的媒体") },
                discard = { discarded++ },
            )
        }.exceptionOrNull()
        assertSame(failure, thrown)
        assertEquals(1, discarded)
    }

    @Test
    fun cancellationDiscardsAndPropagates() = runTest {
        val job = Job()
        var discarded = 0

        val thrown = runCatching {
            withContext(job) {
                writeNewMediaEntry(
                    openSource = {
                        object : InputStream() {
                            override fun read(): Int = -1
                            override fun read(b: ByteArray, off: Int, len: Int): Int {
                                job.cancel()
                                return 1
                            }
                        }
                    },
                    openOutput = { ByteArrayOutputStream() },
                    publish = { true },
                    discard = { discarded++ },
                )
            }
        }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
        assertEquals(1, discarded)
    }

    @Test
    fun failedPublishDiscardsWrittenEntry() = runTest {
        val output = ByteArrayOutputStream()
        var discarded = 0

        val saved = writeNewMediaEntry(
            openSource = { ByteArrayInputStream(byteArrayOf(7, 8, 9)) },
            openOutput = { output },
            publish = { false },
            discard = { discarded++ },
        )

        assertFalse(saved)
        assertEquals(1, discarded)
        assertArrayEquals(byteArrayOf(7, 8, 9), output.toByteArray())
    }

    @Test
    fun publishFailurePropagatesAndDiscards() = runTest {
        val failure = IllegalStateException("publish failed")
        var discarded = 0

        val thrown = runCatching {
            writeNewMediaEntry(
                openSource = { ByteArrayInputStream(byteArrayOf(1)) },
                openOutput = { ByteArrayOutputStream() },
                publish = { throw failure },
                discard = { discarded++ },
            )
        }.exceptionOrNull()

        assertSame(failure, thrown)
        assertEquals(1, discarded)
    }
}
