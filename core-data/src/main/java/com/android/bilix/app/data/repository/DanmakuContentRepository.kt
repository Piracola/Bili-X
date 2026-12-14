package com.android.bilix.app.data.repository

import com.android.bilix.app.core.network.NetworkModule
import com.android.bilix.app.core.store.TokenManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class DanmakuCacheStats(
    val rawEntryCount: Int,
    val segmentEntryCount: Int,
    val totalBytes: Long
)

private data class DanmakuRawCacheKey(
    val cid: Long,
    val authenticated: Boolean,
)

private data class DanmakuSegmentCacheKey(
    val cid: Long,
    val segmentIndex: Int,
    val authenticated: Boolean,
)

internal class DanmakuByteCache<K>(
    initialCapacity: Int,
    private val maxCount: Int,
    private val maxBytes: Long,
) {
    private val entries = LinkedHashMap<K, ByteArray>(initialCapacity, 0.75f, true)
    private var bytes = 0L
    private var generation = 0L

    fun get(key: K): ByteArray? = synchronized(entries) {
        entries[key]
    }

    internal inline fun generationOnMiss(key: K, hit: (ByteArray) -> Nothing): Long = synchronized(entries) {
        entries[key]?.let(hit)
        generation
    }

    fun putIfGeneration(key: K, value: ByteArray, expectedGeneration: Long, loaderJob: Job? = null) {
        synchronized(entries) {
            if (loaderJob?.isActive == false) return
            val entrySize = value.size.toLong()
            if (entrySize > maxBytes) return
            if (generation != expectedGeneration) return

            entries.remove(key)?.let { removed ->
                bytes -= removed.size.toLong()
            }

            val iterator = entries.entries.iterator()
            while (
                iterator.hasNext() &&
                (entries.size >= maxCount || bytes + entrySize > maxBytes)
            ) {
                bytes -= iterator.next().value.size.toLong()
                iterator.remove()
            }

            entries[key] = value
            bytes += entrySize
        }
    }

    fun removeBoth(first: K, second: K) = synchronized(entries) {
        bytes -= (entries.remove(first)?.size ?: 0)
        bytes -= (entries.remove(second)?.size ?: 0)
    }

    fun clear() {
        synchronized(entries) {
            entries.clear()
            bytes = 0L
            generation++
        }
    }

    fun snapshot(): Pair<Int, Long> = synchronized(entries) {
        entries.size to bytes
    }
}

/**
 * 弹幕读取与缓存切片。
 *
 * 只负责网络拉取、解压与字节缓存；协议解析在 :danmaku-engine 的
 * `com.android.bilix.app.danmaku.parser.DanmakuParser`，调用同一实现。
 * 发送/点赞/举报/云同步/直播 WebSocket 等账号向操作仍在端侧 DanmakuRepository。
 */
object DanmakuContentRepository {
    // Cache eviction must not initialize Retrofit/OkHttp when no danmaku was loaded yet.
    private val api get() = NetworkModule.api

    const val DANMAKU_SEGMENT_DURATION_MS = 360_000L
    private const val DANMAKU_SEGMENT_SAFE_FALLBACK_COUNT = 3

    private val danmakuRawCache = DanmakuByteCache<DanmakuRawCacheKey>(5, 3, 4L * 1024 * 1024)
    private val danmakuSegmentCache = DanmakuByteCache<DanmakuSegmentCacheKey>(12, 12, 12L * 1024 * 1024)
    private val danmakuSegmentRequests = OnDemandRequestCache<DanmakuSegmentCacheKey, ByteArray?>(
        maxEntries = 1,
        maxAgeMs = 0L,
    )
    private const val MAX_SEGMENT_PARALLELISM = 3

    private fun isDanmakuRequestAuthenticated(): Boolean {
        TokenManager.awaitRestore()
        return !TokenManager.sessDataCache.isNullOrBlank()
    }

    /** 清除弹幕缓存 */
    fun clearCache() {
        danmakuRawCache.clear()
        danmakuSegmentCache.clear()
        danmakuSegmentRequests.clearCompleted()
        android.util.Log.d("DanmakuRepo", "Danmaku cache cleared")
    }

    /** Evict only a segment whose bytes failed protocol parsing. */
    fun invalidateDanmakuSegment(cid: Long, segmentIndex: Int) {
        danmakuSegmentRequests.invalidateWhere { it.cid == cid && it.segmentIndex == segmentIndex }
        danmakuSegmentCache.removeBoth(
            DanmakuSegmentCacheKey(cid, segmentIndex, true),
            DanmakuSegmentCacheKey(cid, segmentIndex, false),
        )
    }

    fun getDanmakuCacheStats(): DanmakuCacheStats {
        val (rawEntryCount, rawBytes) = danmakuRawCache.snapshot()
        val (segmentEntryCount, segmentBytes) = danmakuSegmentCache.snapshot()
        return DanmakuCacheStats(
            rawEntryCount = rawEntryCount,
            segmentEntryCount = segmentEntryCount,
            totalBytes = rawBytes + segmentBytes
        )
    }

    fun resolveSegmentCount(
        durationMs: Long,
        metadataSegmentCount: Int?
    ): Int {
        // dmSge belongs to the requested cid and is therefore authoritative. During an in-place
        // page switch ExoPlayer can still expose the previous page's positive duration; preferring
        // that stale value truncates/extends the new cid's segment window until danmaku is toggled.
        val fromMetadata = metadataSegmentCount?.coerceAtLeast(0) ?: 0
        if (fromMetadata > 0) return fromMetadata

        val fromDuration = if (durationMs > 0) {
            ((durationMs + DANMAKU_SEGMENT_DURATION_MS - 1) / DANMAKU_SEGMENT_DURATION_MS).toInt()
        } else {
            0
        }
        if (fromDuration > 0) return fromDuration

        // duration 与 metadata 同时缺失时，默认预取 3 段，避免从非首段位置进入时“无弹幕”
        return DANMAKU_SEGMENT_SAFE_FALLBACK_COUNT
    }

    /**
     * 获取 XML 格式弹幕原始数据（旧版 API，后备路径）
     */
    suspend fun getDanmakuRawData(cid: Long): ByteArray? = withContext(Dispatchers.IO) {
        val cacheKey = DanmakuRawCacheKey(cid = cid, authenticated = isDanmakuRequestAuthenticated())
        val expectedGeneration = danmakuRawCache.generationOnMiss(cacheKey) { return@withContext it }

        try {
            val responseBody = api.getDanmakuXml(cid)
            val bytes = responseBody.bytes()

            if (bytes.isEmpty()) {
                android.util.Log.w("DanmakuRepo", "Danmaku response is empty!")
                return@withContext null
            }

            // 检查首字节判断是否压缩；XML 以 '<' 开头 (0x3C)
            val result = if (bytes[0] == 0x3C.toByte()) {
                bytes
            } else {
                // 尝试 Deflate 解压
                try {
                    val inflater = java.util.zip.Inflater(true) // nowrap=true
                    inflater.setInput(bytes)
                    val outputStream = java.io.ByteArrayOutputStream(bytes.size * 3)
                    val tempBuffer = ByteArray(1024)
                    while (!inflater.finished()) {
                        val count = inflater.inflate(tempBuffer)
                        if (count == 0) {
                            if (inflater.needsInput()) break
                            if (inflater.needsDictionary()) break
                        }
                        outputStream.write(tempBuffer, 0, count)
                    }
                    inflater.end()
                    outputStream.toByteArray()
                } catch (e: Exception) {
                    android.util.Log.e("DanmakuRepo", "Deflate failed: ${e.message}")
                    // 解压失败，返回原始数据
                    bytes
                }
            }

            if (result.isNotEmpty() && cacheKey.authenticated == !TokenManager.sessDataCache.isNullOrBlank()) {
                danmakuRawCache.putIfGeneration(cacheKey, result, expectedGeneration)
            }

            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e("DanmakuRepo", "getDanmakuRawData failed: ${e.message}")
            null
        }
    }

    /**
     * 获取 Protobuf 格式弹幕单段（每段 6 分钟，下标从 1 开始）
     */
    suspend fun getDanmakuSegment(
        cid: Long,
        segmentIndex: Int
    ): ByteArray? = withContext(Dispatchers.IO) {
        require(segmentIndex >= 1) { "segmentIndex must be one-based" }
        val cacheKey = DanmakuSegmentCacheKey(
            cid = cid,
            segmentIndex = segmentIndex,
            authenticated = isDanmakuRequestAuthenticated(),
        )
        danmakuSegmentCache.get(cacheKey)?.let { return@withContext it }

        danmakuSegmentRequests.getOrLoad(cacheKey) {
            val expectedGeneration = danmakuSegmentCache.generationOnMiss(cacheKey) { return@getOrLoad it }
            val loaderJob = currentCoroutineContext()[Job]

            val bytes = try {
                api.getDanmakuSeg(oid = cid, segmentIndex = segmentIndex).bytes()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("DanmakuRepo", "Segment $segmentIndex failed: ${e.message}")
                return@getOrLoad null
            }
            // A successful empty protobuf body is a valid segment with no comments.
            // Reserve null for fetch failures so playback can retry those segments.

            if (cacheKey.authenticated == !TokenManager.sessDataCache.isNullOrBlank()) {
                danmakuSegmentCache.putIfGeneration(cacheKey, bytes, expectedGeneration, loaderJob)
            }
            bytes
        }
    }

    /**
     * 并发拉取整支视频的所有分段
     *
     * @param cid 视频 cid
     * @param durationMs 视频时长 (毫秒)，用于计算所需分段数
     * @param metadataSegmentCount 弹幕元数据返回的总分段数（可选）
     */
    suspend fun getDanmakuSegments(
        cid: Long,
        durationMs: Long,
        metadataSegmentCount: Int? = null
    ): List<ByteArray> = withContext(Dispatchers.IO) {
        mapDanmakuSegments(cid, durationMs, metadataSegmentCount) { _, bytes -> bytes }
    }

    /**
     * 并发拉取整支视频的所有分段，并在同一并发许可内把每段字节交给 [transform]。
     * [transform] 收到原始 1 基段号与原字节，其异常向上传播；下载失败的分段按原逻辑跳过。
     */
    suspend fun <T : Any> mapDanmakuSegments(
        cid: Long,
        durationMs: Long,
        metadataSegmentCount: Int? = null,
        transform: (Int, ByteArray) -> T
    ): List<T> = withContext(Dispatchers.IO) {
        mapDanmakuSegmentResults(
            segmentCount = resolveSegmentCount(durationMs, metadataSegmentCount),
            load = { index -> getDanmakuSegment(cid, index) },
            transform = transform,
        )
    }

    /** 纯加载与映射，不涉及 cid 与缓存；仅供测试直接驱动。 */
    internal suspend fun <T : Any> mapDanmakuSegmentResults(
        segmentCount: Int,
        load: suspend (Int) -> ByteArray?,
        transform: (Int, ByteArray) -> T
    ): List<T> {
        val semaphore = Semaphore(MAX_SEGMENT_PARALLELISM)

        // awaitAll 按传入顺序返回，传入顺序即段号升序，因此无需再排序。
        val results: List<T?> = coroutineScope {
            (1..segmentCount).map { index ->
                async {
                    semaphore.withPermit {
                        val bytes = try {
                            load(index)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            android.util.Log.w("DanmakuRepo", "Segment $index failed: ${e.message}")
                            null
                        }
                        bytes?.let { transform(index, it) }
                    }
                }
            }.awaitAll()
        }

        return results.filterNotNull()
    }
}
