package com.android.bilix.app.feature.video.viewmodel

import com.android.bilix.app.testutil.relaxedApplication
import com.android.bilix.app.testutil.releaseMiniPlayerManagerForTest

import android.app.Application
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.android.bilix.app.core.plugin.BuiltinPlugin
import com.android.bilix.app.core.plugin.PluginInfo
import com.android.bilix.app.core.plugin.PluginManager
import com.android.bilix.app.core.plugin.SponsorBlockSessionApi
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.util.AnalyticsHelper
import com.android.bilix.app.feature.plugin.CdnTransferRuntime
import com.android.bilix.app.data.model.response.SponsorProgressMarker
import com.android.bilix.app.data.model.response.SponsorCategory
import com.android.bilix.app.data.model.response.SponsorSegment
import com.android.bilix.app.data.model.response.ViewInfo
import com.android.bilix.app.plugin.sdk.PlayerPluginApi
import com.android.bilix.app.plugin.sdk.SkipAction
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class VideoPlaybackViewModelPluginSessionTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setup() { Dispatchers.setMain(dispatcher) }
    @AfterTest
    fun teardown() {
        // VideoPlaybackViewModel 的属性初始化会建起进程级 MiniPlayerManager，其 init 在 Dispatchers.Main 上收真实 DataStore；不释放会在本类收尾后继续派发到 Main。
        releaseMiniPlayerManagerForTest()
        Dispatchers.resetMain()
    }

    @Test fun disablingSponsorRestoresVolumeAndClearsOldReviewAndButton() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.prepareMutedReview()
            fixture.enabled.value = emptyList()
            runCurrent()
            fixture.assertReleased()
        }
    }

    @Test fun changingCidEndsOldSessionAndClearsItsVolumeButtonAndReview() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.prepareMutedReview()
            fixture.state.value = success(cid = 2L)
            runCurrent()
            fixture.assertReleased(expectedPhase = SponsorContributionPhase.READY)
            assertEquals(2, fixture.definition.sessions.size)
            assertEquals(2L, fixture.definition.sessions.last().loadedCid)
        }
    }

    @Test fun switchingToAnotherVideoThatAlsoHasAdsRestoresThenMutesAgain() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.prepareMutedReview()
            // 新视频同样有广告段：旧会话的静音先被复原，随后被新的广告段重新静音。
            fixture.definition.adsForEveryCid = true
            fixture.state.value = success(cid = 2L)
            runCurrent()

            // 复原与重新静音发生在同一轮调度里，只能从音量写入顺序上看出来：先写 0.65，再写 0。
            val history = fixture.volumeHistory
            val restoredAt = history.indexOf(0.65f)
            assertTrue(restoredAt >= 0, "换 cid 后没有复原过音量：$history")
            assertTrue(restoredAt < history.lastIndexOf(0f), "复原必须发生在再次静音之前：$history")
            assertEquals(0f, history.last())
        }
    }

    @Test fun localWriteFailureKeepsTheMarkedRangeAvailableForRetry() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.loadPlayer()
            val session = fixture.definition.sessions.single()
            session.localOnly = true
            session.submissionFailure = IOException("disk full")
            fixture.position = 7_000L
            fixture.owner.openSponsorContributionEditor()
            fixture.owner.editSponsorContribution(SponsorContributionEditorAction.SetTime(0, true, "00:02.000"))

            fixture.owner.submitSponsorContribution()
            runCurrent()
            val failed = fixture.owner.sponsorContributionUiState.value
            assertEquals(SponsorContributionPhase.REVIEW, failed.phase)
            assertEquals("00:02.000", failed.drafts.single().start)
            assertEquals("00:07.000", failed.drafts.single().end)
            assertTrue(failed.message.orEmpty().contains("保存本地片段失败"))

            session.submissionFailure = null
            fixture.owner.submitSponsorContribution()
            runCurrent()
            assertEquals(SponsorContributionPhase.SUCCESS, fixture.owner.sponsorContributionUiState.value.phase)
        }
    }

    @Test fun leavingPlayerRestoresVolumeAndClearsOldReviewAndButton() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.prepareMutedReview()
            fixture.owner.callPrivate("onCleared")
            fixture.assertReleased()
            fixture.owner.callPrivate("onCleared")
            assertEquals(1, fixture.definition.sessions.first().ends)
        }
    }

    @Test fun suspendedPositionActionCannotMuteAfterPluginWasDisabled() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.loadPlayer()
            val action = CompletableDeferred<SkipAction>()
            fixture.definition.sessions.single().pendingAction = action
            fixture.owner.callPrivate("startPlaybackTasks")
            runCurrent()
            advanceTimeBy(1_000L)
            runCurrent()
            fixture.enabled.value = emptyList()
            runCurrent()
            action.complete(SkipAction.Mute(60_000L, "late mute", showToast = false))
            runCurrent()
            fixture.assertReleased()
        }
    }

    @Test fun pausedPluginWaitsForEvents_andResumesPositionChecksWhenPlaying() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.playing = false
            fixture.loadPlayer()
            fixture.owner.callPrivate("startPlaybackTasks")
            runCurrent()
            val session = fixture.definition.sessions.single()
            val initialUpdates = session.updates
            val readsWhilePaused = fixture.positionReads
            advanceTimeBy(30_000L)
            runCurrent()
            assertEquals(initialUpdates, session.updates)
            assertEquals(readsWhilePaused, fixture.positionReads)

            fixture.position = 8_000L
            fixture.notifyPlayerChanged()
            runCurrent()
            assertEquals(initialUpdates + 1, session.updates)
            advanceTimeBy(30_000L)
            runCurrent()
            assertEquals(initialUpdates + 1, session.updates)

            fixture.playing = true
            fixture.notifyPlayerChanged()
            runCurrent()
            fixture.position = 9_000L
            advanceTimeBy(750L)
            runCurrent()
            assertEquals(initialUpdates + 2, session.updates)
        }
    }

    @Test fun disablingLastPlugin_stopsPeriodicPlayerReadsWhenOtherSamplingIsDisabled() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.loadPlayer()
            fixture.owner.callPrivate("startPlaybackTasks")
            runCurrent()
            fixture.enabled.value = emptyList()
            runCurrent()
            val readsAfterDisable = fixture.positionReads
            advanceTimeBy(30_000L)
            runCurrent()
            assertEquals(readsAfterDisable, fixture.positionReads)
        }
    }

    @Test fun failedPluginRetriesAtItsDeadline_evenWhilePausedWithoutPositionPolling() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.playing = false
            fixture.definition.failNextLoads = 1
            fixture.loadPlayer()
            assertEquals(1, fixture.definition.loads)
            advanceTimeBy(1_999L)
            runCurrent()
            assertEquals(1, fixture.definition.loads)
            advanceTimeBy(1L)
            runCurrent()
            assertEquals(2, fixture.definition.loads)
            assertTrue(fixture.owner.sponsorProgressMarkers.value.isNotEmpty())
        }
    }

    @Test fun disablingPlugin_cancelsItsPendingLoadRetry() = runTest(dispatcher) {
        withFixture { fixture ->
            fixture.definition.failNextLoads = 1
            fixture.loadPlayer()
            fixture.enabled.value = emptyList()
            runCurrent()
            advanceTimeBy(30_000L)
            runCurrent()
            assertEquals(1, fixture.definition.loads)
            assertEquals(1, fixture.definition.sessions.single().ends)
        }
    }

    private suspend fun TestScope.withFixture(block: suspend (Fixture) -> Unit) {
        mockkObject(SettingsManager, PluginManager, AnalyticsHelper, CdnTransferRuntime)
        every { AnalyticsHelper.isCollectionEnabled() } returns false
        every { AnalyticsHelper.collectionEnabled } returns MutableStateFlow(false)
        every { CdnTransferRuntime.enabled } returns false
        every { CdnTransferRuntime.enabledFlow } returns MutableStateFlow(false)
        val application = relaxedApplication()
        every { application.applicationContext } returns application
        every { SettingsManager.getPlaybackCdnPreference(application) } returns flowOf("base_url")
        val definition = Definition()
        val enabled = MutableStateFlow(listOf(PluginInfo(definition, true)))
        every { PluginManager.pluginsFlow } returns enabled
        every { PluginManager.getEnabledPlayerPlugins() } answers {
            if (enabled.value.any { it.enabled }) listOf(definition) else emptyList()
        }
        every { PluginManager.isEnabled(any()) } answers { enabled.value.any { it.enabled } }
        val owner = VideoPlaybackViewModel(application)
        val fixture = Fixture(owner, definition, enabled, this)
        try {
            block(fixture)
        } finally {
            owner.viewModelScope.cancel()
            unmockkObject(SettingsManager, PluginManager, AnalyticsHelper, CdnTransferRuntime)
        }
    }

    private inner class Fixture(
        val owner: VideoPlaybackViewModel,
        val definition: Definition,
        val enabled: MutableStateFlow<List<PluginInfo>>,
        private val testScope: TestScope,
    ) {
        @Suppress("UNCHECKED_CAST")
        val state = owner.field("_uiState") as MutableStateFlow<VideoPlaybackUiState>
        var volume = 0.65f
        /** 记录每一次音量写入，用来断言「先复原再重新静音」的先后顺序。 */
        val volumeHistory = mutableListOf<Float>()
        var position = 1_000L
        var playing = true
        var positionReads = 0
        private val player = mockk<ExoPlayer>(relaxed = true).also { player ->
            every { player.volume } answers { volume }
            every { player.volume = any() } answers { volume = firstArg(); volumeHistory += volume }
            every { player.currentPosition } answers { positionReads++; position }
            every { player.duration } returns 120_000L
            every { player.isPlaying } answers { playing }
        }

        fun notifyPlayerChanged() {
            val listener = owner.field("playbackEndListener") as Player.Listener
            listener.onEvents(player, mockk<Player.Events>())
        }

        suspend fun loadPlayer() {
            owner.setField("exoPlayer", player)
            owner.field("playbackUseCase")!!.setField("exoPlayer", player)
            state.value = success(cid = 1L)
            testScope.runCurrent()
        }

        suspend fun prepareMutedReview() {
            loadPlayer()
            owner.callPrivate("startPlaybackTasks")
            testScope.runCurrent()
            testScope.advanceTimeBy(1_000L)
            testScope.runCurrent()
            assertEquals(0f, volume)
            position = 3_000L
            testScope.advanceTimeBy(1_000L)
            testScope.runCurrent()
            assertTrue(owner.showSkipButton.value)
            assertTrue(owner.sponsorProgressMarkers.value.isNotEmpty())
            assertEquals("segment", owner.currentSponsorSegment.value?.UUID)
            owner.openSponsorContributionEditor()
            assertEquals(SponsorContributionPhase.REVIEW, owner.sponsorContributionUiState.value.phase)
        }

        fun assertReleased(expectedPhase: SponsorContributionPhase = SponsorContributionPhase.HIDDEN) {
            assertEquals(0.65f, volume)
            assertNull(owner.field("sponsorMutedOriginalVolume"))
            assertNull(owner.field("sponsorMuteRestoreAtMs"))
            assertFalse(owner.showSkipButton.value)
            assertNull(owner.currentSponsorSegment.value)
            assertTrue(owner.sponsorProgressMarkers.value.isEmpty())
            assertNull(owner.field("sponsorContributionRequest"))
            assertEquals(expectedPhase, owner.sponsorContributionUiState.value.phase)
            assertEquals(1, definition.sessions.first().ends)
        }
    }

    private class Definition : BuiltinPlugin, PlayerPluginApi {
        override val id = "test_sponsor_session"
        override val name = "Test sponsor"
        override val description = ""
        override val version = "1"
        val sessions = mutableListOf<Session>()
        var failNextLoads = 0
        var loads = 0
        /** 置位后新建的会话对任意 cid 都配广告段，用来观察「先复原再重新静音」。 */
        var adsForEveryCid = false
        override fun createSession() = Session(adsForEveryCid) {
            loads++
            if (failNextLoads > 0) {
                failNextLoads--
                throw IllegalStateException("load failed")
            }
        }.also(sessions::add)
    }

    private class Session(
        private val adsForEveryCid: Boolean,
        private val load: () -> Unit,
    ) : SponsorBlockSessionApi {
        var ends = 0
        var updates = 0
        var loadedCid = 0L
        var pendingAction: CompletableDeferred<SkipAction>? = null
        var localOnly = false
        var submissionFailure: IOException? = null
        private val segment = SponsorSegment(
            segment = listOf(1f, 30f),
            UUID = "segment",
            category = SponsorCategory.SPONSOR,
        )
        override suspend fun onVideoLoad(bvid: String, cid: Long) { load(); loadedCid = cid }
        override suspend fun onPositionUpdate(positionMs: Long): SkipAction {
            // 会话还没 onVideoLoad 就收到位置回调，说明静音路径根本没走到：要报错，不能静默跳过。
            check(loadedCid != 0L) { "会话未加载就收到位置回调" }
            pendingAction?.let { return it.await() }
            // 夹具只给 cid=1 的视频配了广告段，cid=2 代表另一段没有广告的视频：
            // 否则新会话会立刻重新静音，旧会话静音被释放这件事就观测不到。
            if (!hasAds()) return SkipAction.None
            return if (updates++ == 0) SkipAction.Mute(60_000L, "mute", showToast = false)
            else SkipAction.ShowButton(30_000L, "skip", "segment")
        }

        private fun hasAds(): Boolean = loadedCid == 1L || adsForEveryCid
        override fun onVideoEnd() { ends++ }
        override fun markAsSkipped(segmentId: String): SponsorSegment? = null
        override fun getProgressMarkers(): List<SponsorProgressMarker> =
            if (hasAds()) listOf(
                SponsorProgressMarker("segment", SponsorCategory.SPONSOR, 1_000L, 30_000L),
            ) else emptyList()
        override fun getSegments(): List<SponsorSegment> =
            if (hasAds()) listOf(segment) else emptyList()
        override fun getActiveSegment(): SponsorSegment = segment
        override fun isCommunityContributionEnabled() = true
        override fun isLocalModeOnly() = localOnly
        override fun getCommunityServerBaseUrl() = "https://community.example"
        override suspend fun uploadViewedSegmentIfEnabled(segmentId: String) = Unit
        override suspend fun voteOnCommunitySegment(segmentId: String, voteType: Int) = Result.success(Unit)
        override suspend fun submitCommunitySegment(
            bvid: String, cid: Long, videoDurationSeconds: Float, startMs: Long, endMs: Long,
            category: String, actionType: String,
        ): Result<List<SponsorSegment>> {
            submissionFailure?.let { throw it }
            return Result.success(emptyList())
        }
    }

    private fun success(cid: Long) = VideoPlaybackUiState.Success(
        info = ViewInfo(bvid = "BV_session", cid = cid), playUrl = "",
    )

    private fun Any.field(name: String): Any? = javaClass.getDeclaredField(name).let {
        it.isAccessible = true
        it.get(this)
    }

    private fun Any.setField(name: String, value: Any?) {
        javaClass.getDeclaredField(name).let {
            it.isAccessible = true
            it.set(this, value)
        }
    }

    private fun Any.callPrivate(name: String) {
        javaClass.getDeclaredMethod(name).let {
            it.isAccessible = true
            it.invoke(this)
        }
    }
}
