package com.android.bilix.app.feature.video.danmaku

import com.android.bilix.app.danmaku.engine.DanmakuItem
import com.android.bilix.app.danmaku.parser.ParsedDanmaku

internal fun standardDanmakuTimeline(
    segments: List<ParsedDanmaku>,
    special: ParsedDanmaku,
    external: List<DanmakuItem>,
) = assembleDanmakuTimeline(
    segments, special.standardList, external, ParsedDanmaku::standardList, DanmakuItem::showAtTime,
)

/** Preserve the original segment, special and external order for equal timestamps. */
internal inline fun <T> assembleDanmakuTimeline(
    segments: List<ParsedDanmaku>,
    special: List<T>,
    external: List<T> = emptyList(),
    select: (ParsedDanmaku) -> List<T>,
    crossinline time: (T) -> Long,
): List<T> {
    val size = segments.sumOf { select(it).size } + special.size + external.size
    if (size == 0) return emptyList()
    val result = ArrayList<T>(size)
    for (segment in segments) {
        for (item in select(segment)) result.add(item)
    }
    for (item in special) result.add(item)
    for (item in external) result.add(item)
    var previous = time(result.first())
    for (i in 1 until result.size) {
        val current = time(result[i])
        if (previous > current) {
            result.sortWith { a, b -> time(a).compareTo(time(b)) }
            break
        }
        previous = current
    }
    return result
}

private const val DANMAKU_SEGMENT_DURATION_MS = 360_000L

internal fun segmentIndexForPosition(positionMs: Long): Int =
    (positionMs.coerceAtLeast(0L) / DANMAKU_SEGMENT_DURATION_MS).toInt() + 1

/** XML contains the whole video; each cached segment must own only its own timestamps. */
internal fun sliceDanmakuFallbackSegment(parsed: ParsedDanmaku, segmentIndex: Int): ParsedDanmaku =
    parsed.copy(
        standardList = parsed.standardList.filter { segmentIndexForPosition(it.showAtTime) == segmentIndex },
        advancedList = parsed.advancedList.filter { segmentIndexForPosition(it.startTimeMs) == segmentIndex }
    )

internal fun segmentWindowForPosition(positionMs: Long, totalSegments: Int): List<Int> {
    val safeTotal = totalSegments.coerceAtLeast(1)
    val anchor = segmentIndexForPosition(positionMs).coerceIn(1, safeTotal)
    return (anchor - 1..anchor + 1).filter { it in 1..safeTotal }
}

internal fun shouldReplaceDanmakuWindow(
    activeSegments: Collection<Int>,
    positionMs: Long,
    totalSegments: Int
): Boolean = activeSegments.toSet() != segmentWindowForPosition(positionMs, totalSegments).toSet()

internal fun shouldRequestDanmakuWindow(
    activeSegments: Collection<Int>,
    pendingSegments: Collection<Int>,
    requestInFlight: Boolean,
    positionMs: Long,
    totalSegments: Int,
    hasMissingSegments: Boolean = false
): Boolean {
    val requestedSegments = segmentWindowForPosition(positionMs, totalSegments).toSet()
    if (activeSegments.toSet() == requestedSegments && !hasMissingSegments) return false
    return !requestInFlight || pendingSegments.toSet() != requestedSegments
}

/** A return to the displayed window must also invalidate a different pending window. */
internal fun shouldCancelPendingDanmakuWindow(
    pendingSegments: Collection<Int>,
    positionMs: Long,
    totalSegments: Int
): Boolean = pendingSegments.isNotEmpty() &&
    pendingSegments.toSet() != segmentWindowForPosition(positionMs, totalSegments).toSet()
