package com.android.bilix.app.danmaku.parser

import com.android.bilix.app.danmaku.engine.DanmakuItem
import com.android.bilix.app.danmaku.parser.bas.BasDanmaku
import com.android.bilix.app.danmaku.parser.bas.BasParseException
import com.android.bilix.app.danmaku.parser.bas.BasScriptParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** A seekable remote range or an existing local file; never a whole-file byte cache. */
interface SpecialDanmakuSource {
    val byteLength: Long
    suspend fun readRange(offset: Long, byteCount: Int): ByteArray
}

data class IndexedSpecialDanmakuSource(
    val source: SpecialDanmakuSource,
    val entries: List<SpecialDanmakuEntry>
)

data class SpecialDanmakuWindowResult(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val parsed: ParsedDanmaku
)

/**
 * Retains compact offsets/lifetimes for the session, but compiled scenes only for the playback
 * window. Calls must be serialized by the owner. A cold seek has to inspect unknown earlier BAS
 * lifetimes: protobuf supplies a start time, not an end time. That pass discards visual values.
 */
class SpecialDanmakuWindow(sources: List<IndexedSpecialDanmakuSource> = emptyList()) {
    private class Record(val source: SpecialDanmakuSource, val entry: SpecialDanmakuEntry) {
        var durationMs: Long? = null
        var parsed: ParsedDanmaku? = null
    }

    private val records = ArrayList<Record>()

    init {
        for (source in sources) addSource(source)
    }

    /** The owner serializes index additions with [load], so ready files need not wait for others. */
    fun addSource(indexed: IndexedSpecialDanmakuSource) {
        for (entry in indexed.entries) {
            if (entry.mode < 8 || entry.mode == 9) records.add(Record(indexed.source, entry))
        }
        records.sortBy { it.entry.startTimeMs }
    }

    fun clearPrograms() {
        for (record in records) record.parsed = null
    }

    suspend fun load(
        positionMs: Long,
        lookAheadMs: Long = 3_000L,
        standardDurationMs: Long = 10_000L
    ): SpecialDanmakuWindowResult {
        require(lookAheadMs > 0L)
        val start = positionMs.coerceAtLeast(0L)
        val end = saturatedAdd(start, lookAheadMs)

        // 未知寿命的旧记录仍需探测。用首末候选约束后续加载与收集，区间内可能有空洞。
        val size = records.size
        var firstCandidate = size
        var candidateEnd = 0
        for (position in 0 until size) {
            val record = records[position]
            if (record.entry.mode != 7 && record.entry.mode != 9) {
                record.durationMs = standardDurationMs.coerceAtLeast(0L)
            }
            if (record.entry.startTimeMs >= end || !overlaps(record, start)) {
                record.parsed = null
                continue
            }
            if (position < firstCandidate) firstCandidate = position
            candidateEnd = position + 1
        }

        currentCoroutineContext().ensureActive()
        var index = firstCandidate
        while (index < candidateEnd) {
            currentCoroutineContext().ensureActive()
            coroutineScope {
                var pending = 0
                while (index < candidateEnd && pending < 4) {
                    val record = records[index++]
                    if (record.parsed != null || !overlaps(record, start)) continue
                    pending++
                    launch(Dispatchers.Default) { loadRecord(record, start, standardDurationMs) }
                }
            }
        }

        val standard = mutableListOf<DanmakuItem>()
        val advanced = mutableListOf<AdvancedDanmakuData>()
        val bas = mutableListOf<BasDanmaku>()
        for (position in firstCandidate until candidateEnd) {
            val parsed = records[position].parsed ?: continue
            standard.addAll(parsed.standardList)
            advanced.addAll(parsed.advancedList)
            bas.addAll(parsed.basList)
        }
        return SpecialDanmakuWindowResult(start, end, ParsedDanmaku(standard, advanced, basList = bas))
    }

    private suspend fun loadRecord(record: Record, start: Long, standardDurationMs: Long) {
        val entry = record.entry
        val bytes = record.source.readRange(entry.offset, entry.byteLength)
        val elem = DanmakuProto.parseReply(bytes).elems.singleOrNull()
        if (elem == null) {
            record.durationMs = 0L
            return
        }
        if (entry.mode == 9 && entry.startTimeMs < start && record.durationMs == null) {
            record.durationMs = try {
                BasScriptParser.parseDurationMs(elem.content)
            } catch (_: BasParseException) {
                0L
            }
            if (!overlaps(record, start)) return
        }
        val parsed = DanmakuParser.parseElement(elem)
        currentCoroutineContext().ensureActive()
        record.durationMs = when {
            parsed.basList.isNotEmpty() -> parsed.basList.single().durationMs
            parsed.advancedList.isNotEmpty() -> parsed.advancedList.single().durationMs
            parsed.standardList.isNotEmpty() -> standardDurationMs.coerceAtLeast(0L)
            else -> 0L
        }
        if (overlaps(record, start)) record.parsed = parsed
    }

    private fun overlaps(record: Record, positionMs: Long): Boolean {
        val duration = record.durationMs ?: return true
        return duration > 0L && saturatedAdd(record.entry.startTimeMs, duration) > positionMs
    }

    private fun saturatedAdd(start: Long, duration: Long): Long =
        if (start > Long.MAX_VALUE - duration) Long.MAX_VALUE else start + duration
}
