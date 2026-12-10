package com.android.bilix.app.feature.video.ambient

import kotlin.math.abs
import kotlin.math.roundToInt

internal fun ambientSampleSize(width: Int, height: Int, longEdge: Int = 96): Pair<Int, Int> {
    val w = width.coerceAtLeast(1)
    val h = height.coerceAtLeast(1)
    val edge = longEdge.coerceAtLeast(1)
    return if (w >= h) edge to (edge.toFloat() * h / w).roundToInt().coerceAtLeast(1)
    else (edge.toFloat() * w / h).roundToInt().coerceAtLeast(1) to edge
}

// 静态和省电时降低频率，避免模糊条半秒才跟随画面。
internal fun ambientIntervalMs(
    saving: Boolean,
    static: Boolean,
): Long = if (saving || static) 250L else 125L

/** Pure pixel analysis; scratch arrays belong to a single controller worker. */
internal class AmbientFrameAnalyzer {
    private var previous = IntArray(0)
    private var unchangedSince = -1L
    var static: Boolean = false
        private set

    fun analyze(pixels: IntArray, now: Long) {
        if (previous.size == pixels.size && pixels.isNotEmpty()) {
            val difference = pixels.indices.sumOf { i ->
                val a = pixels[i]; val b = previous[i]
                abs((a shr 16 and 255) - (b shr 16 and 255)) +
                    abs((a shr 8 and 255) - (b shr 8 and 255)) + abs((a and 255) - (b and 255))
            }.toFloat() / (pixels.size * 3 * 255)
            if (difference < 0.01f) {
                if (unchangedSince < 0) unchangedSince = now
                static = now - unchangedSince >= 3000
            } else { unchangedSince = -1; static = false }
        } else { previous = IntArray(pixels.size); unchangedSince = -1; static = false }
        pixels.copyInto(previous)
    }
}

internal fun shouldSampleAmbientFrame(playing: Boolean, refreshGeneration: Int, lastRefresh: Int): Boolean =
    playing || refreshGeneration != lastRefresh
