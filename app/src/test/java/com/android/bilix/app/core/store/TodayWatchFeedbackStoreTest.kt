package com.android.bilix.app.core.store

import android.content.Context
import android.content.SharedPreferences
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TodayWatchFeedbackStoreTest {

    @Test
    fun dislikedVideoFeedback_keepsRecentVideoMetadataAndSignals() {
        val snapshot = TodayWatchFeedbackSnapshot().withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "吵闹整活合集",
                creatorName = "UP-X",
                creatorMid = 42L,
                dislikedAtMillis = 1_700_010_000_000L
            ),
            keywords = setOf("吵闹", "整活")
        )

        assertEquals(setOf("BV1"), snapshot.dislikedBvids)
        assertEquals(setOf(42L), snapshot.dislikedCreatorMids)
        assertTrue(snapshot.dislikedKeywords.contains("吵闹"))
        assertTrue(snapshot.dislikedKeywords.contains("整活"))
        assertEquals("吵闹整活合集", snapshot.recentDislikedVideos.single().title)
        assertEquals("UP-X", snapshot.recentDislikedVideos.single().creatorName)
    }

    @Test
    fun dislikedVideoFeedback_movesRepeatedVideoToLatestPosition() {
        val first = TodayWatchFeedbackSnapshot().withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "旧标题",
                creatorName = "UP-A",
                creatorMid = 1L,
                dislikedAtMillis = 100L
            ),
            keywords = emptySet()
        )
        val second = first.withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV2",
                title = "另一个视频",
                creatorName = "UP-B",
                creatorMid = 2L,
                dislikedAtMillis = 200L
            ),
            keywords = emptySet()
        )
        val repeated = second.withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "新标题",
                creatorName = "UP-A",
                creatorMid = 1L,
                dislikedAtMillis = 300L
            ),
            keywords = emptySet()
        )

        assertEquals(listOf("BV2", "BV1"), repeated.recentDislikedVideos.map { it.bvid })
        assertEquals("新标题", repeated.recentDislikedVideos.last().title)
    }

    @Test
    fun dislikedVideoFeedback_canAvoidAddingCreatorSignal() {
        val snapshot = TodayWatchFeedbackSnapshot().withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "普通内容",
                creatorName = "UP-X",
                creatorMid = 42L,
                dislikedAtMillis = 100L
            ),
            keywords = emptySet(),
            includeCreatorSignal = false
        )

        assertEquals(setOf("BV1"), snapshot.dislikedBvids)
        assertTrue(snapshot.dislikedCreatorMids.isEmpty())
    }

    @Test
    fun undoHelpersRemoveIndividualCreatorVideoAndKeywordAndResolveName() {
        val snapshot = TodayWatchFeedbackSnapshot().withDislikedVideoFeedback(
            video = TodayWatchDislikedVideoSnapshot(
                bvid = "BV1",
                title = "不想看的视频",
                creatorName = "某UP主",
                creatorMid = 99L,
                dislikedAtMillis = 500L,
            ),
            keywords = setOf("标题党", "吵闹"),
            includeCreatorSignal = true,
        )

        assertEquals("某UP主", snapshot.resolveDislikedCreatorName(99L))
        assertEquals("UP主77", snapshot.resolveDislikedCreatorName(77L))

        val afterCreatorUndo = snapshot.withoutDislikedCreator(99L)
        assertTrue(afterCreatorUndo.dislikedCreatorMids.isEmpty())
        assertEquals(setOf("BV1"), afterCreatorUndo.dislikedBvids)

        val afterKeywordUndo = afterCreatorUndo.withoutDislikedKeyword("标题党")
        assertEquals(setOf("吵闹"), afterKeywordUndo.dislikedKeywords)

        val afterVideoUndo = afterKeywordUndo.withoutDislikedVideo("BV1")
        assertTrue(afterVideoUndo.dislikedBvids.isEmpty())
        assertTrue(afterVideoUndo.recentDislikedVideos.isEmpty())
    }

    @Test
    fun getSnapshot_reusesSnapshotWhileRawPayloadIsUnchanged() {
        val environment = mockStoreEnvironment()
        val snapshot = sampleSnapshot()
        TodayWatchFeedbackStore.saveSnapshot(environment.context, snapshot)

        val first = TodayWatchFeedbackStore.getSnapshot(environment.context)
        val second = TodayWatchFeedbackStore.getSnapshot(environment.context)

        assertEquals(snapshot, first)
        assertSame(first, second)
    }

    @Test
    fun getSnapshot_reloadsWhenExternalOverrideChangesRawPayload() {
        val environment = mockStoreEnvironment()
        TodayWatchFeedbackStore.saveSnapshot(environment.context, sampleSnapshot())
        val cached = TodayWatchFeedbackStore.getSnapshot(environment.context)
        val key = environment.entries.keys.single()

        environment.preferences.edit()
            .putString(key, EXTERNAL_OVERRIDE_RAW)
            .apply()

        val reloaded = TodayWatchFeedbackStore.getSnapshot(environment.context)

        assertEquals(overriddenSnapshot(), reloaded)
        assertNotSame(cached, reloaded)
    }

    @Test
    fun getSnapshot_isolatesDataAfterClear() {
        val environment = mockStoreEnvironment()
        TodayWatchFeedbackStore.saveSnapshot(environment.context, sampleSnapshot())
        val cached = TodayWatchFeedbackStore.getSnapshot(environment.context)

        TodayWatchFeedbackStore.clear(environment.context)

        assertTrue(environment.entries.isEmpty())
        val cleared = TodayWatchFeedbackStore.getSnapshot(environment.context)
        assertEquals(TodayWatchFeedbackSnapshot(), cleared)
        assertTrue(cleared.dislikedBvids.isEmpty())
        assertTrue(cleared.dislikedCreatorMids.isEmpty())
        assertTrue(cleared.dislikedKeywords.isEmpty())
        assertTrue(cleared.recentDislikedVideos.isEmpty())

        val nextSnapshot = sampleSnapshot(bvid = "BV2")
        TodayWatchFeedbackStore.saveSnapshot(environment.context, nextSnapshot)
        val reloaded = TodayWatchFeedbackStore.getSnapshot(environment.context)
        assertEquals(nextSnapshot, reloaded)
        assertTrue(cached.dislikedBvids.intersect(reloaded.dislikedBvids).isEmpty())
    }

    @Test
    fun getSnapshot_isolatesDataAfterMalformedRawInput() {
        val environment = mockStoreEnvironment()
        TodayWatchFeedbackStore.saveSnapshot(environment.context, sampleSnapshot())
        val cached = TodayWatchFeedbackStore.getSnapshot(environment.context)
        val key = environment.entries.keys.single()

        environment.preferences.edit()
            .putString(key, "{not-json")
            .apply()

        val malformed = TodayWatchFeedbackStore.getSnapshot(environment.context)
        assertEquals(TodayWatchFeedbackSnapshot(), malformed)
        assertTrue(malformed.dislikedBvids.isEmpty())
        assertNotSame(cached, malformed)

        environment.preferences.edit()
            .putString(key, EXTERNAL_OVERRIDE_RAW)
            .apply()
        val recovered = TodayWatchFeedbackStore.getSnapshot(environment.context)
        assertEquals(overriddenSnapshot(), recovered)
        assertTrue(recovered.dislikedBvids.intersect(cached.dislikedBvids).isEmpty())

        environment.preferences.edit()
            .putString(key, "[1,2,3]")
            .apply()
        assertEquals(TodayWatchFeedbackSnapshot(), TodayWatchFeedbackStore.getSnapshot(environment.context))

        environment.preferences.edit()
            .putString(key, "   ")
            .apply()
        assertEquals(TodayWatchFeedbackSnapshot(), TodayWatchFeedbackStore.getSnapshot(environment.context))
    }

    private fun sampleSnapshot(bvid: String = "BV1") = TodayWatchFeedbackSnapshot(
        dislikedBvids = setOf(bvid),
        dislikedCreatorMids = setOf(42L),
        dislikedKeywords = setOf("吵闹"),
        recentDislikedVideos = listOf(
            TodayWatchDislikedVideoSnapshot(
                bvid = bvid,
                title = "原标题",
                creatorName = "原UP",
                creatorMid = 42L,
                dislikedAtMillis = 100L
            )
        )
    )

    private fun overriddenSnapshot() = TodayWatchFeedbackSnapshot(
        dislikedBvids = setOf("BV9"),
        dislikedCreatorMids = setOf(77L),
        dislikedKeywords = setOf("外部覆盖"),
        recentDislikedVideos = listOf(
            TodayWatchDislikedVideoSnapshot(
                bvid = "BV9",
                title = "外部视频",
                creatorName = "外部UP",
                creatorMid = 77L,
                dislikedAtMillis = 900_000L
            )
        )
    )

    private fun mockStoreEnvironment(): MockStoreEnvironment {
        val entries = mutableMapOf<String, String?>()
        val editor = mockk<SharedPreferences.Editor>()
        every { editor.putString(any(), any()) } answers {
            entries[firstArg<String>()] = secondArg<String?>()
            editor
        }
        every { editor.remove(any()) } answers {
            entries.remove(firstArg<String>())
            editor
        }
        every { editor.clear() } answers {
            entries.clear()
            editor
        }
        every { editor.apply() } just Runs

        val preferences = mockk<SharedPreferences>()
        every { preferences.getString(any(), any()) } answers {
            entries[firstArg<String>()] ?: secondArg<String?>()
        }
        every { preferences.edit() } returns editor

        val context = mockk<Context>()
        every { context.getSharedPreferences(any(), any()) } returns preferences
        return MockStoreEnvironment(context, preferences, entries)
    }

    private class MockStoreEnvironment(
        val context: Context,
        val preferences: SharedPreferences,
        val entries: MutableMap<String, String?>
    )

    private companion object {
        const val EXTERNAL_OVERRIDE_RAW =
            """{"dislikedBvids":["BV9"],"dislikedCreatorMids":[77],"dislikedKeywords":["外部覆盖"],"recentDislikedVideos":[{"bvid":"BV9","title":"外部视频","creatorName":"外部UP","creatorMid":77,"dislikedAtMillis":900000}]}"""
    }
}
