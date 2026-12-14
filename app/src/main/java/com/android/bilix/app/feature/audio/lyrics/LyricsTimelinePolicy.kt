package com.android.bilix.app.feature.audio.lyrics

import kotlin.math.abs

internal const val LYRIC_AUXILIARY_ALIGNMENT_TOLERANCE_MS = 650L

internal fun normalizeLyricTimeline(lines: List<LyricLine>): List<LyricLine> {
    return lines
        .groupBy(LyricLine::startTimeMs)
        .toSortedMap()
        .map { (startTimeMs, simultaneous) ->
            val distinct = simultaneous.distinctBy(LyricLine::text)
            val representative = distinct.first()
            representative.copy(
                startTimeMs = startTimeMs,
                endTimeMs = simultaneous.maxOf(LyricLine::endTimeMs),
                text = distinct.joinToString("\n", transform = LyricLine::text),
                translations = simultaneous.flatMap(LyricLine::translations).distinct(),
                romanization = simultaneous.firstNotNullOfOrNull(LyricLine::romanization),
                spans = if (distinct.size == 1) representative.spans else emptyList()
            )
        }
}

internal fun mergeAuxiliaryLyrics(
    primary: List<LyricLine>,
    auxiliary: List<LyricLine>,
    toleranceMs: Long = LYRIC_AUXILIARY_ALIGNMENT_TOLERANCE_MS
): Map<Long, List<String>> {
    if (primary.isEmpty() || auxiliary.isEmpty()) return emptyMap()
    val starts = primary.map(LyricLine::startTimeMs).sorted()
    val merged = linkedMapOf<Long, MutableList<String>>()
    var index = 0
    auxiliary.sortedBy(LyricLine::startTimeMs).forEach { line ->
        val time = line.startTimeMs
        while (index < starts.size && starts[index] < time) index++
        val earlier = starts.getOrNull(index - 1)
        val later = starts.getOrNull(index)
        val nearest = when {
            earlier == null -> later
            later == null -> earlier
            abs(time - earlier) <= abs(later - time) -> earlier
            else -> later
        }
        if (nearest != null && abs(time - nearest) <= toleranceMs && line.text.isNotBlank()) {
            merged.getOrPut(nearest) { mutableListOf() } += line.text
        }
    }
    return merged.mapValues { (_, values) -> values.distinct() }
}

internal fun resolveActiveLyricIndex(
    document: LyricDocument,
    positionMs: Long
): Int {
    if (document.lines.isEmpty()) return -1
    val adjustedPosition = positionMs - document.offsetMs
    var low = 0
    var high = document.lines.lastIndex
    var candidate = -1
    while (low <= high) {
        val middle = (low + high) ushr 1
        if (document.lines[middle].startTimeMs <= adjustedPosition) {
            candidate = middle
            low = middle + 1
        } else {
            high = middle - 1
        }
    }
    for (index in candidate downTo 0) {
        if (index < candidate && !document.hasUnfinishedLineThrough(index, adjustedPosition)) break
        val line = document.lines[index]
        if (adjustedPosition >= line.startTimeMs && adjustedPosition < line.endTimeMs) {
            return index
        }
    }
    return -1
}

internal fun resolveLyricFocusScrollOffsetPx(
    viewportHeightPx: Int,
    focusFraction: Float = 0.30f
): Int {
    if (viewportHeightPx <= 0) return 0
    return -(viewportHeightPx * focusFraction.coerceIn(0f, 1f)).toInt()
}
