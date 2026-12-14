package com.android.bilix.app.data.repository

import kotlinx.coroutines.Job
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DanmakuByteCacheTest {
    private fun DanmakuByteCache<String>.readThrough(key: String, load: () -> ByteArray): ByteArray {
        val expectedGeneration = generationOnMiss(key) { return it }
        return load().also { putIfGeneration(key, it, expectedGeneration) }
    }

    @Test
    fun countLimitEvictsLeastRecentlyUsedEntry() {
        val cache = DanmakuByteCache<String>(initialCapacity = 3, maxCount = 2, maxBytes = 64)
        val first = byteArrayOf(1)
        cache.readThrough("first") { first }
        cache.readThrough("second") { byteArrayOf(2) }
        assertSame(first, cache.get("first"))
        cache.readThrough("third") { byteArrayOf(3) }
        assertNull(cache.get("second"))
        assertSame(first, cache.get("first"))
        assertNotNull(cache.get("third"))
        assertEquals(2 to 2L, cache.snapshot())
    }

    @Test
    fun byteLimitEvictsLeastRecentlyUsedEntry() {
        val cache = DanmakuByteCache<String>(initialCapacity = 3, maxCount = 8, maxBytes = 8)
        val first = ByteArray(4)
        cache.readThrough("first") { first }
        cache.readThrough("second") { ByteArray(4) }
        // get 会刷新 first 的访问顺序，超预算时先淘汰 second。
        assertSame(first, cache.get("first"))
        cache.readThrough("third") { ByteArray(4) }
        assertNull(cache.get("second"))
        assertSame(first, cache.get("first"))
        assertNotNull(cache.get("third"))
        assertEquals(2 to 8L, cache.snapshot())
    }

    @Test
    fun replacingEntryUpdatesByteAccountingWithoutGrowingCount() {
        val cache = DanmakuByteCache<String>(initialCapacity = 3, maxCount = 4, maxBytes = 32)
        val kept = ByteArray(4)
        cache.putIfGeneration("kept", kept, 0L)
        cache.putIfGeneration("replace", ByteArray(6), 0L)
        assertEquals(2 to 10L, cache.snapshot())

        val replacement = ByteArray(2)
        cache.putIfGeneration("replace", replacement, 0L)
        assertSame(replacement, cache.get("replace"))
        assertSame(kept, cache.get("kept"))
        assertEquals(2 to 6L, cache.snapshot())
    }

    @Test
    fun entryLargerThanByteBudgetIsSkippedWithoutEvictingCachedEntries() {
        val cache = DanmakuByteCache<String>(initialCapacity = 2, maxCount = 4, maxBytes = 8)
        val kept = byteArrayOf(1, 2)
        cache.putIfGeneration("kept", kept, 0L)
        cache.putIfGeneration("too-large", ByteArray(9), 0L)
        assertNull(cache.get("too-large"))
        assertSame(kept, cache.get("kept"))
        assertEquals(1 to 2L, cache.snapshot())
    }

    @Test
    fun staleGenerationAfterClearCannotBackfillOldBytes() {
        val cache = DanmakuByteCache<String>(initialCapacity = 2, maxCount = 2, maxBytes = 16)
        val staleGeneration = cache.generationOnMiss("first") { error("cache miss expected") }
        cache.putIfGeneration("kept", byteArrayOf(1, 2), staleGeneration)
        assertEquals(1 to 2L, cache.snapshot())

        cache.clear()
        assertEquals(0 to 0L, cache.snapshot())
        // clear 之后旧请求携带的 generation 已失效，迟到的响应不得回填。
        cache.putIfGeneration("first", byteArrayOf(3), staleGeneration)
        assertNull(cache.get("first"))
        assertEquals(0 to 0L, cache.snapshot())

        val freshGeneration = cache.generationOnMiss("first") { error("cache miss expected") }
        assertTrue(freshGeneration != staleGeneration)
        cache.putIfGeneration("first", byteArrayOf(3), freshGeneration)
        assertEquals(1 to 1L, cache.snapshot())
    }

    @Test
    fun cancelledLoaderCannotOverwriteSameKeyOrEvictUnrelatedEntry() {
        val cache = DanmakuByteCache<String>(initialCapacity = 3, maxCount = 2, maxBytes = 16)
        val fresh = byteArrayOf(1, 2)
        cache.putIfGeneration("same", fresh, 0L)
        val unrelated = byteArrayOf(3, 4, 5, 6)
        cache.putIfGeneration("unrelated", unrelated, 0L)
        assertEquals(2 to 6L, cache.snapshot())

        val cancelledLoader = Job().apply { cancel() }
        // 覆盖 same 本会移除旧值并因 13 字节超预算而淘汰 unrelated；取消的加载不得改动缓存。
        cache.putIfGeneration("same", ByteArray(13), 0L, cancelledLoader)

        assertSame(fresh, cache.get("same"))
        assertSame(unrelated, cache.get("unrelated"))
        assertEquals(2 to 6L, cache.snapshot())
    }

    @Test
    fun removeBothDropsBothKeysAndTheirBytes() {
        val cache = DanmakuByteCache<String>(initialCapacity = 3, maxCount = 4, maxBytes = 64)
        cache.putIfGeneration("authenticated", ByteArray(3), 0L)
        cache.putIfGeneration("anonymous", ByteArray(5), 0L)
        val kept = byteArrayOf(7)
        cache.putIfGeneration("kept", kept, 0L)
        assertEquals(3 to 9L, cache.snapshot())

        cache.removeBoth("authenticated", "anonymous")
        assertNull(cache.get("authenticated"))
        assertNull(cache.get("anonymous"))
        assertSame(kept, cache.get("kept"))
        assertEquals(1 to 1L, cache.snapshot())

        cache.removeBoth("kept", "missing")
        assertEquals(0 to 0L, cache.snapshot())
    }

    @Test
    fun emptySegmentIsCachedAndCountsTowardEntryLimit() {
        val cache = DanmakuByteCache<String>(initialCapacity = 2, maxCount = 1, maxBytes = 16)
        cache.putIfGeneration("empty", ByteArray(0), 0L)
        // 空 protobuf 段是合法结果，必须命中缓存并参与条目计数。
        val empty = assertNotNull(cache.get("empty"))
        assertTrue(empty.isEmpty())
        assertNull(cache.get("missing"))
        assertEquals(1 to 0L, cache.snapshot())

        cache.putIfGeneration("next", byteArrayOf(1), 0L)
        assertNull(cache.get("empty"))
        assertEquals(1 to 1L, cache.snapshot())
    }

    @Test
    fun cacheHitReturnsStoredBytesWithoutReloading() {
        val cache = DanmakuByteCache<String>(initialCapacity = 2, maxCount = 2, maxBytes = 16)
        var loads = 0
        val first = cache.readThrough("segment") {
            loads += 1
            byteArrayOf(1, 2, 3)
        }
        val second = cache.readThrough("segment") {
            loads += 1
            byteArrayOf(9)
        }
        assertEquals(1, loads)
        assertSame(first, second)
        assertEquals(1 to 3L, cache.snapshot())
    }
}
