package com.android.bilix.app.feature.plugin

import android.app.Application
import android.content.Context
import com.android.bilix.app.core.plugin.BuiltinPluginIds
import com.android.bilix.app.core.plugin.PluginManager
import com.android.bilix.app.core.plugin.PluginStore
import com.android.bilix.app.core.util.AnalyticsHelper
import com.android.bilix.app.core.util.Logger
import com.android.bilix.app.data.model.response.SponsorActionType
import com.android.bilix.app.data.model.response.SponsorCategory
import com.android.bilix.app.data.model.response.SponsorSegment
import com.android.bilix.app.data.model.response.SponsorSegmentSource
import com.android.bilix.app.data.model.response.ViewPoint
import com.android.bilix.app.data.repository.SponsorBlockRepository
import com.android.bilix.app.plugin.sdk.SkipAction
import com.android.bilix.app.feature.video.viewmodel.resolveSponsorBlockSkipTargetPositionMs
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class SponsorBlockPlaybackSessionTest {
    private val context = mockk<Context>()
    private val segment = SponsorSegment(
        segment = listOf(10f, 20f),
        UUID = "shared-segment",
        category = SponsorCategory.SPONSOR,
    )
    private var storedJson: String? = null

    @Before
    fun setUp() {
        mockkObject(PluginManager, PluginStore, SponsorBlockRepository, AnalyticsHelper, Logger)
        every { PluginManager.getContext() } returns context
        every { Logger.d(any(), any<String>()) } just Runs
        every { Logger.e(any(), any(), any()) } just Runs
        every { AnalyticsHelper.logSponsorBlockSkip(any(), any()) } just Runs
        storedJson = Json.encodeToString(
            SponsorBlockConfig(
                userId = "persistent-user",
                dataSourceModeRaw = SponsorBlockDataSourceMode.REMOTE_ONLY.name,
            )
        )
        coEvery { PluginStore.getConfigJson(context, BuiltinPluginIds.SPONSOR_BLOCK) } answers { storedJson }
        coEvery { PluginStore.setConfigJson(context, BuiltinPluginIds.SPONSOR_BLOCK, any()) } answers {
            storedJson = thirdArg()
        }
        coEvery { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) } returns listOf(segment)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun factorySessionsAutoSkipIdenticalSegmentsIndependently() = runTest {
        val definition = SponsorBlockPlugin()
        val first = definition.createSession()
        val second = definition.createSession()
        assertNotSame(first, second)
        first.onVideoLoad("BV1", 1L)
        second.onVideoLoad("BV1", 1L)

        val expected = SkipAction.SkipTo(
            positionMs = 20_000L,
            reason = "已跳过: ${segment.categoryName}",
            segmentId = segment.UUID,
            startMs = 10_000L,
            category = segment.category,
            categoryName = segment.categoryName,
            showToast = true,
        )
        assertEquals(expected, first.onPositionUpdate(12_000L))
        assertEquals(expected, second.onPositionUpdate(12_000L))
        assertEquals(SkipAction.None, first.onPositionUpdate(12_500L))
        assertEquals(SkipAction.None, second.onPositionUpdate(12_500L))
        verify(exactly = 2) { AnalyticsHelper.logSponsorBlockSkip(segment.UUID, segment.categoryName) }
    }

    @Test
    fun automaticTailSkipReachesDurationOnlyOnceDespiteRepeatedTailTicks() = runTest {
        for (endSeconds in listOf(120f, 121.5f)) {
            val tail = segment.copy(segment = listOf(115f, endSeconds))
            coEvery { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) } returns listOf(tail)
            val session = SponsorBlockPlaybackSession()
            session.onVideoLoad("BV1", 1L)

            val action = assertIs<SkipAction.SkipTo>(session.onPositionUpdate(115_000L))
            val target = resolveSponsorBlockSkipTargetPositionMs(action.positionMs, 120_000L)
            assertEquals(120_000L, target)
            // Completion and decoder position callbacks must not seek back into the tail.
            for (position in listOf(115_000L, 119_000L, target, target, target)) {
                assertEquals(SkipAction.None, session.onPositionUpdate(position))
            }
            assertNull(session.getActiveSegment())
        }
        verify(exactly = 2) { AnalyticsHelper.logSponsorBlockSkip(segment.UUID, segment.categoryName) }
    }

    @Test
    fun slightlyShortTailTargetLeavesRemainingFramesWithoutSkippingAgain() = runTest {
        val tail = segment.copy(segment = listOf(115f, 119.95f))
        coEvery { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) } returns listOf(tail)
        val session = SponsorBlockPlaybackSession()
        session.onVideoLoad("BV1", 1L)

        val action = assertIs<SkipAction.SkipTo>(session.onPositionUpdate(115_000L))
        val target = resolveSponsorBlockSkipTargetPositionMs(action.positionMs, 120_000L)
        assertEquals(tail.endTimeMs, target)
        assertTrue(target in 119_900L until 120_000L)
        for (position in listOf(target, target, 119_999L, 120_000L)) {
            assertEquals(SkipAction.None, session.onPositionUpdate(position))
        }
        verify(exactly = 1) { AnalyticsHelper.logSponsorBlockSkip(segment.UUID, segment.categoryName) }
    }

    @Test
    fun explicitSeekRearmsAutomaticTailEvenImmediatelyAfterSkip() = runTest {
        val tail = segment.copy(segment = listOf(115f, 121.5f))
        coEvery { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) } returns listOf(tail)
        val session = SponsorBlockPlaybackSession()
        session.onVideoLoad("BV1", 1L)
        assertIs<SkipAction.SkipTo>(session.onPositionUpdate(115_000L))
        assertEquals(SkipAction.None, session.onPositionUpdate(120_000L))

        session.onUserSeek(115_500L)
        assertIs<SkipAction.SkipTo>(session.onPositionUpdate(115_500L))
        assertEquals(SkipAction.None, session.onPositionUpdate(120_000L))
        verify(exactly = 2) { AnalyticsHelper.logSponsorBlockSkip(segment.UUID, segment.categoryName) }
    }

    @Test
    fun manualTailSkipStaysConsumedUntilUserReturnsToTheSegment() = runTest {
        storedJson = Json.encodeToString(
            SponsorBlockConfig(
                autoSkip = false,
                userId = "persistent-user",
                dataSourceModeRaw = SponsorBlockDataSourceMode.REMOTE_ONLY.name,
            )
        )
        for (endSeconds in listOf(120f, 121.5f)) {
            val tail = segment.copy(segment = listOf(115f, endSeconds))
            coEvery { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) } returns listOf(tail)
            val session = SponsorBlockPlaybackSession()
            session.onVideoLoad("BV1", 1L)

            val button = assertIs<SkipAction.ShowButton>(session.onPositionUpdate(115_000L))
            assertEquals(tail, session.markAsSkipped(button.segmentId))
            val target = resolveSponsorBlockSkipTargetPositionMs(button.skipToMs, 120_000L)
            assertEquals(120_000L, target)
            repeat(3) {
                assertEquals(SkipAction.None, session.onPositionUpdate(target))
            }

            session.onUserSeek(115_500L)
            assertEquals(button, session.onPositionUpdate(115_500L))
            session.markAsSkipped(button.segmentId)
            assertEquals(SkipAction.None, session.onPositionUpdate(target))
        }
        verify(exactly = 0) { AnalyticsHelper.logSponsorBlockSkip(any(), any()) }
    }

    @Test
    fun manualMarkSkippedAndSeekRearmingAreIsolatedToTheirSession() = runTest {
        storedJson = Json.encodeToString(
            SponsorBlockConfig(
                autoSkip = false,
                userId = "persistent-user",
                dataSourceModeRaw = SponsorBlockDataSourceMode.REMOTE_ONLY.name,
            )
        )
        val first = SponsorBlockPlaybackSession()
        val second = SponsorBlockPlaybackSession()
        first.onVideoLoad("BV1", 1L)
        second.onVideoLoad("BV1", 1L)
        assertIs<SkipAction.ShowButton>(first.onPositionUpdate(12_000L))
        assertEquals(segment, first.getActiveSegment())

        assertEquals(segment, first.markAsSkipped(segment.UUID))
        assertEquals(SkipAction.None, first.onPositionUpdate(12_500L))
        assertIs<SkipAction.ShowButton>(second.onPositionUpdate(12_500L))
        assertEquals(segment, second.getActiveSegment())
        first.onUserSeek(12_000L)
        assertIs<SkipAction.ShowButton>(first.onPositionUpdate(12_000L))
    }

    @Test
    fun muteActionRetainsItsEndAndToastPreferenceWithoutSeeking() = runTest {
        val muted = segment.copy(actionType = SponsorActionType.MUTE)
        coEvery { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) } returns listOf(muted)
        for (showToast in listOf(false, true)) {
            storedJson = Json.encodeToString(
                SponsorBlockConfig(
                    userId = "persistent-user",
                    skipToastEnabled = showToast,
                    dataSourceModeRaw = SponsorBlockDataSourceMode.REMOTE_ONLY.name,
                )
            )
            val session = SponsorBlockPlaybackSession()
            session.onVideoLoad("BV1", 1L)
            assertEquals(SponsorActionType.MUTE, session.getProgressMarkers().single().actionType)
            assertEquals(
                SkipAction.Mute(
                    untilMs = muted.endTimeMs,
                    reason = "已静音: ${muted.categoryName}",
                    segmentId = muted.UUID,
                    showToast = showToast,
                ),
                session.onPositionUpdate(12_000L),
            )
            assertEquals(SkipAction.None, session.onPositionUpdate(13_000L))
            assertNull(session.getActiveSegment())
        }
        verify(exactly = 0) { AnalyticsHelper.logSponsorBlockSkip(any(), any()) }
    }

    @Test
    fun hybridModeUsesRemoteSegmentsAndRunsLocalDetectionOnlyWhenRemoteIsEmpty() = runTest {
        // 生产未设 dataSourceModeRaw 时兜底 REMOTE_ONLY（默认值在 SponsorBlockCommunityPolicy.kt:162-164，
        // 兜底读取在 SponsorBlockPlugin.kt:2118-2119），会话里 localContext 会被清成 null、本地检测整段跳过。
        // 这里显式写 HYBRID：本用例要守的是「混合模式下远端片段 + 本地检测」的组合行为；
        // 「新装用户默认该选哪种数据源模式」是产品口径，本批不代答。
        storedJson = Json.encodeToString(
            SponsorBlockConfig(
                userId = "persistent-user",
                dataSourceModeRaw = SponsorBlockDataSourceMode.HYBRID.name,
            )
        )
        mockkObject(LocalSponsorStore, LocalSponsorDetector)
        // MockK 把 suspend 续体放在最后一个参数位，lastArg() 取到的是续体；第 4 个参数才是片段列表。
        coEvery { LocalSponsorStore.filterSuppressed(context, any(), any(), any()) } answers { arg(3) }
        coEvery { LocalSponsorStore.queryLocalSegments(context, "BV1", 1L, any(), any(), false, false) } returns emptyList()
        val local = segment.copy(UUID = "local", source = SponsorSegmentSource.LOCAL_MANUAL)
        coEvery { LocalSponsorDetector.resolveLocalSegments(context, "BV2", 2L, any()) } returns listOf(local)
        coEvery { SponsorBlockRepository.loadSegments("BV2", 2L, any(), SponsorBlockRepository.DEFAULT_BASE_URL) } returns emptyList()

        val session = SponsorBlockPlaybackSession()
        session.onVideoLoad("BV1", 1L)

        assertEquals(listOf(segment), session.getSegments())
        coVerify(exactly = 0) { LocalSponsorDetector.resolveLocalSegments(any(), any(), any(), any()) }
        coVerify { SponsorBlockRepository.loadSegments("BV1", 1L, any(), SponsorBlockRepository.DEFAULT_BASE_URL) }

        session.onVideoLoad("BV2", 2L)

        assertEquals(listOf(local), session.getSegments())
    }

    @Test
    fun skipOnceDoesNotRearmAfterExplicitSeekButTheNextVideoStartsFresh() = runTest {
        storedJson = Json.encodeToString(
            SponsorBlockConfig(
                userId = "persistent-user",
                dataSourceModeRaw = SponsorBlockDataSourceMode.REMOTE_ONLY.name,
                categoryBehaviorRaw = mapOf(SponsorCategory.SPONSOR to SponsorBlockSegmentBehavior.SKIP_ONCE.name),
            )
        )
        val session = SponsorBlockPlaybackSession()
        session.onVideoLoad("BV1", 1L)
        assertIs<SkipAction.SkipTo>(session.onPositionUpdate(12_000L))

        session.onUserSeek(12_000L)
        assertEquals(SkipAction.None, session.onPositionUpdate(12_000L))

        session.onVideoLoad("BV2", 2L)
        assertIs<SkipAction.SkipTo>(session.onPositionUpdate(12_000L))
    }

    @Test
    fun shortSegmentsAndWholeVideoLabelsRemainInTheListWithTimelineHidden() = runTest {
        val whole = segment.copy(segment = listOf(0f, 0f), UUID = "whole", actionType = SponsorActionType.FULL)
        storedJson = Json.encodeToString(
            SponsorBlockConfig(
                userId = "persistent-user",
                dataSourceModeRaw = SponsorBlockDataSourceMode.REMOTE_ONLY.name,
                markerModeRaw = "OFF",
                minimumSegmentDurationSeconds = 15f,
            )
        )
        coEvery { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) } returns listOf(segment, whole)
        val session = SponsorBlockPlaybackSession()
        session.onVideoLoad("BV1", 1L)

        assertTrue(session.getProgressMarkers().isEmpty())
        assertEquals(listOf("whole", segment.UUID), session.getSegmentInfo().map { it.segmentId })
        assertEquals(SkipAction.None, session.onPositionUpdate(12_000L))
    }

    @Test
    fun chapterKeywordShowsAManualPromptAndPoiNeverSeeks() = runTest {
        storedJson = Json.encodeToString(
            SponsorBlockConfig(userId = "persistent-user", dataSourceModeRaw = SponsorBlockDataSourceMode.LOCAL_ONLY.name)
        )
        mockkObject(LocalSponsorDetector)
        val chapter = detectSponsorSegmentsFromViewPoints(
            listOf(ViewPoint(content = "广告投放教程", from = 10, to = 120)),
        ).single()
        val poi = SponsorSegment(
            segment = listOf(150f, 151f),
            UUID = "hint",
            category = SponsorCategory.POI_HIGHLIGHT,
            actionType = SponsorActionType.POI,
            source = SponsorSegmentSource.LOCAL_COMMENT,
        )
        coEvery { LocalSponsorDetector.resolveLocalSegments(context, "BV1", 1L, any()) } returns listOf(chapter, poi)
        val session = SponsorBlockPlaybackSession()
        session.onVideoLoad("BV1", 1L)

        assertIs<SkipAction.ShowButton>(session.onPositionUpdate(12_000L))
        assertEquals(SkipAction.None, session.onPositionUpdate(150_000L))
        coVerify(exactly = 0) { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) }
    }

    @Test
    fun endingOneSessionClearsOnlyItsMarkersSegmentsAndCursor() = runTest {
        val first = SponsorBlockPlaybackSession()
        val second = SponsorBlockPlaybackSession()
        first.onVideoLoad("BV1", 1L)
        second.onVideoLoad("BV1", 1L)
        assertEquals(1, first.getProgressMarkers().size)
        first.onVideoEnd()
        assertTrue(first.getSegments().isEmpty())
        assertTrue(first.getProgressMarkers().isEmpty())
        assertNull(first.getActiveSegment())
        assertEquals(SkipAction.None, first.onPositionUpdate(12_000L))
        assertEquals(listOf(segment), second.getSegments())
        assertEquals(1, second.getProgressMarkers().size)
        assertIs<SkipAction.SkipTo>(second.onPositionUpdate(12_000L))

        first.onVideoLoad("BV2", 2L)
        assertIs<SkipAction.SkipTo>(first.onPositionUpdate(12_000L))
    }

    @Test
    fun readFailureRetainsTheSessionsOwnNormalizedConfig() = runTest {
        storedJson = Json.encodeToString(SponsorBlockConfig(
            userId = "retained-user",
            serverBaseUrl = "https://community.example/api/",
            skipToastEnabled = false,
            dataSourceModeRaw = SponsorBlockDataSourceMode.REMOTE_ONLY.name,
        ))
        val session = SponsorBlockPlaybackSession()
        session.onVideoLoad("BV1", 1L)
        coEvery { PluginStore.getConfigJson(context, BuiltinPluginIds.SPONSOR_BLOCK) } throws
            IllegalStateException("read failed")
        session.onVideoLoad("BV2", 2L)
        assertEquals("https://community.example/api", session.getCommunityServerBaseUrl())
        assertEquals(false, assertIs<SkipAction.SkipTo>(session.onPositionUpdate(12_000L)).showToast)
        coVerify { SponsorBlockRepository.loadSegments("BV2", 2L, any(), "https://community.example/api") }
    }

    @Test
    fun configurationCancellationPropagatesWithoutLoadingSegments() = runTest {
        coEvery { PluginStore.getConfigJson(context, BuiltinPluginIds.SPONSOR_BLOCK) } throws
            CancellationException("cancelled")
        assertFailsWith<CancellationException> { SponsorBlockPlaybackSession().onVideoLoad("BV1", 1L) }
        coVerify(exactly = 0) { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) }
    }

    @Test
    fun repositoryFailuresReachTheOwnerForRetry() = runTest {
        coEvery { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) } throws
            IllegalStateException("repository failed")
        val session = SponsorBlockPlaybackSession()
        assertFailsWith<IllegalStateException> { session.onVideoLoad("BV1", 1L) }
        assertTrue(session.getSegments().isEmpty())
        coEvery { SponsorBlockRepository.loadSegments(any(), any(), any(), any()) } returns listOf(segment)
        session.onVideoLoad("BV1", 1L)
        assertIs<SkipAction.SkipTo>(session.onPositionUpdate(12_000L))
    }

    @Test
    fun communityRequestsKeepTheirSessionsConsentAndIdentitySnapshot() = runTest {
        val optedOut = SponsorBlockPlaybackSession()
        optedOut.onVideoLoad("BV1", 1L)
        storedJson = Json.encodeToString(SponsorBlockConfig(
            userId = "contributor",
            serverBaseUrl = "https://community.example/api",
            communityTrackingEnabled = true,
            communityContributionEnabled = true,
            dataSourceModeRaw = SponsorBlockDataSourceMode.REMOTE_ONLY.name,
        ))
        val optedIn = SponsorBlockPlaybackSession()
        optedIn.onVideoLoad("BV1", 1L)
        coEvery { SponsorBlockRepository.uploadViewedSegment(any(), any()) } returns Result.success(Unit)
        coEvery { SponsorBlockRepository.submitSegments(any(), any(), any(), any(), any(), any()) } returns
            Result.success(listOf(segment))
        coEvery { SponsorBlockRepository.voteOnSegment(any(), any(), any(), any(), any()) } returns Result.success(Unit)

        optedOut.uploadViewedSegmentIfEnabled(segment.UUID)
        assertTrue(optedOut.submitCommunitySegment("BV1", 1L, 60f, 10_000L, 20_000L,
            SponsorCategory.SPONSOR, SponsorActionType.SKIP).isFailure)
        assertEquals(false, optedOut.isCommunityContributionEnabled())
        assertTrue(optedIn.isCommunityContributionEnabled())
        optedIn.uploadViewedSegmentIfEnabled(segment.UUID)
        assertEquals(listOf(segment), optedIn.submitCommunitySegment("BV1", 1L, 60f, 10_000L, 20_000L,
            SponsorCategory.SPONSOR, SponsorActionType.SKIP).getOrThrow())
        optedIn.voteOnCommunitySegment(segment.UUID, 1).getOrThrow()
        coVerify(exactly = 1) {
            SponsorBlockRepository.uploadViewedSegment("https://community.example/api", segment.UUID)
            SponsorBlockRepository.submitSegments(
                "https://community.example/api", "BV1", 1L, "contributor", 60f,
                listOf(SponsorBlockRepository.SegmentSubmission(listOf(10f, 20f), SponsorCategory.SPONSOR)),
            )
            SponsorBlockRepository.voteOnSegment("https://community.example/api", "contributor", segment.UUID, 1, null)
        }
    }
}
