package com.android.bilix.app.feature.audio.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals

class LyricsTimelinePolicyTest {

    @Test
    fun `active line honors explicit end and offset`() {
        val document = LyricDocument(
            lines = listOf(
                LyricLine(1_000L, 2_000L, "A"),
                LyricLine(10_000L, 12_000L, "B")
            ),
            offsetMs = 500L
        )

        assertEquals(0, resolveActiveLyricIndex(document, 2_000L))
        assertEquals(-1, resolveActiveLyricIndex(document, 5_000L))
        assertEquals(1, resolveActiveLyricIndex(document, 10_500L))
        assertEquals(-1, resolveActiveLyricIndex(document, 12_500L))
    }

    @Test
    fun `focus offset accepts adaptive viewport fraction`() {
        assertEquals(-300, resolveLyricFocusScrollOffsetPx(1_000, 0.30f))
        assertEquals(-760, resolveLyricFocusScrollOffsetPx(2_000, 0.38f))
    }

    @Test
    fun `auxiliary lyrics target unsorted primary by timestamp`() {
        val primary = listOf(
            LyricLine(3_000L, 3_500L, "C"),
            LyricLine(1_000L, 1_500L, "A"),
            LyricLine(2_000L, 2_500L, "B")
        )

        assertEquals(
            mapOf(2_000L to listOf("aux")),
            mergeAuxiliaryLyrics(
                primary,
                listOf(LyricLine(2_100L, 2_400L, "aux"))
            )
        )
    }

    @Test
    fun `duplicate timestamps share one key and keep distinct texts`() {
        val primary = listOf(
            LyricLine(1_000L, 1_500L, "first"),
            LyricLine(1_000L, 2_000L, "second"),
            LyricLine(3_000L, 3_500L, "third")
        )
        val auxiliary = listOf(
            LyricLine(1_100L, 1_200L, "a"),
            LyricLine(1_100L, 1_300L, "a"),
            LyricLine(1_200L, 1_400L, "b")
        )

        assertEquals(
            mapOf(1_000L to listOf("a", "b")),
            mergeAuxiliaryLyrics(primary, auxiliary)
        )
    }

    @Test
    fun `equidistant auxiliary prefers earlier start time`() {
        val primary = listOf(
            LyricLine(2_000L, 2_500L, "late"),
            LyricLine(1_000L, 1_500L, "early")
        )

        assertEquals(
            mapOf(1_000L to listOf("middle")),
            mergeAuxiliaryLyrics(
                primary,
                listOf(LyricLine(1_500L, 1_800L, "middle"))
            )
        )
    }

    @Test
    fun `deduplication keeps first occurrence order`() {
        val primary = listOf(LyricLine(1_000L, 1_600L, "A"))

        assertEquals(
            mapOf(1_000L to listOf("beta", "alpha")),
            mergeAuxiliaryLyrics(
                primary,
                listOf(
                    LyricLine(1_100L, 1_200L, "beta"),
                    LyricLine(1_200L, 1_250L, "alpha"),
                    LyricLine(1_150L, 1_250L, "beta")
                )
            )
        )
    }

    @Test
    fun `tolerance boundary includes edge and rejects beyond it`() {
        val primary = listOf(LyricLine(10_000L, 11_000L, "main"))

        assertEquals(
            mapOf(10_000L to listOf("late edge")),
            mergeAuxiliaryLyrics(
                primary,
                listOf(LyricLine(10_650L, 10_800L, "late edge"))
            )
        )
        assertEquals(
            mapOf(10_000L to listOf("early edge")),
            mergeAuxiliaryLyrics(
                primary,
                listOf(LyricLine(9_350L, 9_500L, "early edge"))
            )
        )
        assertEquals(
            emptyMap<Long, List<String>>(),
            mergeAuxiliaryLyrics(
                primary,
                listOf(LyricLine(10_651L, 10_800L, "late beyond"))
            )
        )
        assertEquals(
            emptyMap<Long, List<String>>(),
            mergeAuxiliaryLyrics(
                primary,
                listOf(LyricLine(9_349L, 9_500L, "early beyond"))
            )
        )
    }

}
