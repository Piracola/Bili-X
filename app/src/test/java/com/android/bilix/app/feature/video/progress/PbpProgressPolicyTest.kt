package com.android.bilix.app.feature.video.progress

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PbpProgressPolicyTest {

    @Test
    fun parsePbpProgressData_readsStepAndDefaultEventsFromApiPayload() {
        val data = parsePbpProgressData(
            """
            {
              "step_sec": 3,
              "events": {
                "default": [0, 8853, 8011, 0]
              }
            }
            """.trimIndent()
        )

        assertEquals(3, data.stepSeconds)
        assertEquals(listOf(0f, 8853f, 8011f, 0f), data.values)
    }

    @Test
    fun normalizePbpProgressValues_keepsEmptyAndScalesPeakToOne() {
        assertTrue(normalizePbpProgressValues(emptyList()).isEmpty())
        assertEquals(
            listOf(0f, 0.5f, 1f),
            normalizePbpProgressValues(listOf(0f, 10f, 20f))
        )
    }

    @Test
    fun buildPbpRidgeSamples_mapsNormalizedEventsAcrossDuration() {
        val samples = buildPbpRidgeSamples(
            data = PbpProgressData(
                stepSeconds = 3,
                values = listOf(0f, 5f, 10f)
            ),
            durationMs = 9_000L
        )

        assertEquals(3, samples.size)
        assertEquals(0f, samples[0].fraction)
        assertEquals(0f, samples[0].intensity)
        assertEquals(1f / 3f, samples[1].fraction)
        assertEquals(0.5f, samples[1].intensity)
        assertEquals(2f / 3f, samples[2].fraction)
        assertEquals(1f, samples[2].intensity)
    }

    @Test
    fun buildPbpRidgeSamples_mapsDensityBucketsFromNormalizedIntensity() {
        val samples = buildPbpRidgeSamples(
            data = PbpProgressData(
                stepSeconds = 1,
                values = listOf(0f, 2.9f, 3f, 6.9f, 7f, 10f)
            ),
            durationMs = 10_000L
        )

        assertEquals(
            listOf(
                PbpRidgeDensity.QUIET,
                PbpRidgeDensity.QUIET,
                PbpRidgeDensity.NORMAL,
                PbpRidgeDensity.NORMAL,
                PbpRidgeDensity.HOT,
                PbpRidgeDensity.HOT
            ),
            samples.map { it.density }
        )
    }

    @Test
    fun buildPbpRidgeSamples_ignoresInvalidDataAndClampsFractions() {
        assertTrue(
            buildPbpRidgeSamples(
                data = PbpProgressData(stepSeconds = 0, values = listOf(1f)),
                durationMs = 10_000L
            ).isEmpty()
        )

        val samples = buildPbpRidgeSamples(
            data = PbpProgressData(stepSeconds = 10, values = listOf(1f, 1f, 1f)),
            durationMs = 5_000L
        )

        assertEquals(listOf(0f, 1f, 1f), samples.map { it.fraction })
    }

    @Test
    fun buildDanmakuDensityValues_bucketsPositionsByAdaptiveStep() {
        // 600s 视频 -> step = max(2, min(10, 600/240=2)) = 2s，桶数 = 300
        val values = buildDanmakuDensityValues(
            positionsMs = listOf(0L, 1_999L, 2_000L, 5_000L, 599_000L),
            durationSeconds = 600L
        )
        assertEquals(300, values.size)
        assertEquals(2f, values[0])
        assertEquals(1f, values[1])
        assertEquals(1f, values[2])
        assertEquals(0f, values[3])
        assertEquals(1f, values.last())

        // 超出时长的位置被丢弃
        val clamped = buildDanmakuDensityValues(
            positionsMs = listOf(0L, 700_000L, -1L),
            durationSeconds = 600L
        )
        assertEquals(300, clamped.size)
        assertEquals(1f, clamped[0])
        assertTrue(clamped.drop(1).all { it == 0f })
    }

    @Test
    fun buildDanmakuDensityValues_stepClampsToTenSecondsForLongVideos() {
        val values = buildDanmakuDensityValues(
            positionsMs = listOf(0L, 60_000L),
            durationSeconds = 10_800L // 3h -> step = 10s
        )
        assertEquals(1080, values.size)
        // 两条弹幕分属不同桶：0ms 落桶 0、60000ms 落桶 6，各自计数都是 1。
        assertEquals(1f, values[0])
        assertEquals(1f, values[6])
    }

    @Test
    fun buildDanmakuDensityValues_rejectsInvalidInput() {
        assertTrue(buildDanmakuDensityValues(emptyList(), durationSeconds = 0L).isEmpty())
        assertTrue(buildDanmakuDensityValues(emptyList(), durationSeconds = 100L, stepSeconds = 0).isEmpty())
    }

    @Test
    fun buildDanmakuDensityValues_selectorMatchesTimestampListBuckets() {
        val positions = listOf(-1L, 0L, 1_999L, 2_000L, 5_000L, 5_999L, 6_000L)
        val expected = listOf(2f, 1f, 2f)
        assertEquals(expected, buildDanmakuDensityValues(positions, durationSeconds = 6L))
        assertEquals(
            expected,
            buildDanmakuDensityValues(positions.map(::TimedPosition), durationSeconds = 6L) { it.positionMs }
        )
    }

    @Test
    fun danmakuDensityBuckets_matchesBuildDanmakuDensityValuesAcrossShuffledSegments() {
        // 10s 视频、3s 一桶 -> 4 个桶，最后一桶覆盖 [9s,12s)。
        val buckets = DanmakuDensityBuckets(durationSeconds = 10L, stepSeconds = 3)
        val shuffled = listOf(9_999L, 0L, 3_000L, 3_000L)
        val outOfBounds = listOf(12_000L, -5L, 60_000L, 6_011L)
        val empty = emptyList<Long>()
        val tail = listOf(2_999L, 1_000L)

        buckets.addAll(shuffled.map(::TimedPosition)) { it.positionMs }
        buckets.addAll(outOfBounds) { it }
        buckets.addAll(empty) { it }
        buckets.addAll(tail) { it }

        val expected = listOf(3f, 2f, 1f, 1f)
        assertEquals(expected, buckets.values())

        val allPositions = shuffled + outOfBounds + empty + tail
        assertEquals(
            expected,
            buildDanmakuDensityValues(allPositions, durationSeconds = 10L, stepSeconds = 3)
        )
        assertEquals(
            expected,
            buildDanmakuDensityValues(allPositions.map(::TimedPosition), durationSeconds = 10L, stepSeconds = 3) {
                it.positionMs
            }
        )
    }

    @Test
    fun danmakuDensityBuckets_matchesBuildDanmakuDensityValuesForNonDivisibleTailBucket() {
        // 11s 视频、4s 一桶 -> 3 个桶，末桶覆盖 [8s,12s)，12s 处越界应丢弃。
        val buckets = DanmakuDensityBuckets(durationSeconds = 11L, stepSeconds = 4)
        val positions = listOf(11_000L, 8_000L, 7_999L, 12_000L, 10_999L)
        buckets.addAll(positions) { it }

        assertEquals(listOf(0f, 1f, 3f), buckets.values())
        assertEquals(
            listOf(0f, 1f, 3f),
            buildDanmakuDensityValues(positions, durationSeconds = 11L, stepSeconds = 4)
        )
    }
}

private data class TimedPosition(val positionMs: Long)
