package com.android.bilix.app.feature.video.ui.overlay


import androidx.media3.common.Player
import com.android.bilix.app.data.model.response.SponsorCategory
import com.android.bilix.app.data.model.response.SponsorProgressMarker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.android.bilix.app.core.store.BottomProgressBehavior
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

class VideoPlayerOverlayPolicyTest {
    @Test
    fun endedPlayback_ignoresStaleRecoveryAndQualitySwitchFlags() {
        assertNull(resolveCenterLoadingUiState(
            isBuffering = true,
            isQualitySwitching = true,
            isSeekTransitionPending = true,
            playWhenReady = true,
            isPlaying = false,
            bandwidthEstimate = "",
            playbackState = androidx.media3.common.Player.STATE_ENDED,
        ))
        assertFalse(resolveOverlayPlaybackButtonPlayingState(
            isPlaying = false,
            playWhenReady = true,
            playbackState = androidx.media3.common.Player.STATE_ENDED,
            hasPendingSeekResume = true,
        ))
    }

    @Test
    fun progressSnapshot_fillsLastTwoSecondsOnlyAfterPlaybackEnded() {
        val ended = resolvePlayerProgressSnapshot(
            58_000L, 60_000L, 59_000L, androidx.media3.common.Player.STATE_ENDED,
        )
        assertEquals(60_000L, ended.current)
        assertEquals(60_000L, ended.buffered)
        for (state in listOf(
            androidx.media3.common.Player.STATE_READY,
            androidx.media3.common.Player.STATE_BUFFERING,
        )) {
            assertEquals(58_000L, resolvePlayerProgressSnapshot(
                58_000L, 60_000L, 59_000L, state,
            ).current)
        }
        assertEquals(58_000L, resolvePlayerProgressSnapshot(
            58_000L, 0L, 59_000L, androidx.media3.common.Player.STATE_ENDED,
        ).current)
    }

    @Test
    fun `long press speed keeps shared progress snapshot at high frequency`() {
        assertEquals(
            100L,
            resolveInlineVideoOverlayProgressPollingIntervalMs(
                controlsVisible = false,
                isPlaying = true,
                highFrequencyProgressActive = true
            )
        )
        assertEquals(
            1000L,
            resolveInlineVideoOverlayProgressPollingIntervalMs(
                controlsVisible = false,
                isPlaying = true,
                highFrequencyProgressActive = false
            )
        )
    }

    @Test
    fun sponsorProgressBarMarkers_areClampedIntoTrackBounds() {
        val markers = resolveSponsorProgressBarMarkers(
            durationMs = 100_000L,
            markers = listOf(
                SponsorProgressMarker(
                    segmentId = "segment",
                    category = SponsorCategory.SPONSOR,
                    startTimeMs = -5_000L,
                    endTimeMs = 130_000L
                )
            )
        )

        assertEquals(1, markers.size)
        assertEquals(0f, markers.single().startFraction)
        assertEquals(1f, markers.single().endFraction)
    }

    @Test
    fun sponsorProgressBarMarkers_areEmptyWhenDurationIsInvalid() {
        val markers = resolveSponsorProgressBarMarkers(
            durationMs = 0L,
            markers = listOf(
                SponsorProgressMarker(
                    segmentId = "segment",
                    category = SponsorCategory.SPONSOR,
                    startTimeMs = 10_000L,
                    endTimeMs = 20_000L
                )
            )
        )

        assertTrue(markers.isEmpty())
    }

    @Test
    fun sponsorProgressBarMarkers_useSecondaryStyleForNonSponsorSegments() {
        val markers = resolveSponsorProgressBarMarkers(
            durationMs = 100_000L,
            markers = listOf(
                SponsorProgressMarker(
                    segmentId = "segment",
                    category = SponsorCategory.INTRO,
                    startTimeMs = 10_000L,
                    endTimeMs = 20_000L
                )
            )
        )

        assertEquals(1, markers.size)
        assertEquals(SponsorCategory.INTRO, markers.single().category)
        assertTrue(markers.single().color.alpha < 1f)
    }

    @Test
    fun episodeEntryHiddenWhenOnlyRelatedVideosExist() {
        assertFalse(
            shouldShowEpisodeEntryFromVideoData(
                relatedVideosCount = 1,
                hasSeasonEpisodes = false,
                pagesCount = 1,
                hasExternalPlaylist = false
            )
        )
    }

    @Test
    fun episodeEntryShownWhenSingleItemExternalPlaylistExists() {
        assertTrue(
            shouldShowEpisodeEntryFromVideoData(
                relatedVideosCount = 0,
                hasSeasonEpisodes = false,
                pagesCount = 1,
                hasExternalPlaylist = true
            )
        )
        assertTrue(
            com.android.bilix.app.feature.video.ui.overlay.glass.shouldShowEpisodeEntryFromVideoData(
                relatedVideosCount = 0,
                hasSeasonEpisodes = false,
                pagesCount = 1,
                hasExternalPlaylist = true
            )
        )
    }

    @Test
    fun episodeEntryShownWhenSeasonEpisodesExist() {
        assertTrue(
            shouldShowEpisodeEntryFromVideoData(
                relatedVideosCount = 0,
                hasSeasonEpisodes = true,
                pagesCount = 1
            )
        )
    }

    @Test
    fun episodeEntryShownWhenPagesExist() {
        assertTrue(
            shouldShowEpisodeEntryFromVideoData(
                relatedVideosCount = 0,
                hasSeasonEpisodes = false,
                pagesCount = 3
            )
        )
    }

    @Test
    fun episodeEntryHiddenWhenNoEpisodeData() {
        assertFalse(
            shouldShowEpisodeEntryFromVideoData(
                relatedVideosCount = 0,
                hasSeasonEpisodes = false,
                pagesCount = 1
            )
        )
    }

    @Test
    fun episodeNavigationExhaustsPartsBeforeCrossingCollectionBoundaryWithExactIdentity() {
        val first = PiliEpisodeNavigationEntry("current", 11, pageIndex = 0)
        val second = PiliEpisodeNavigationEntry("current", 12, pageIndex = 1)
        val nextVideo = PiliEpisodeNavigationEntry("next", 71, pageIndex = 3)
        val parts = listOf(first, second)
        val collection = listOf(first, nextVideo)
        assertEquals(second, navigateEpisode(first, parts, collection))
        assertEquals(nextVideo, navigateEpisode(second, parts, collection))
        assertEquals(first, navigateEpisode(second, parts, collection, forward = false))
    }

    @Test
    fun episodeNavigationReversesPartsWithoutReversingCollection() {
        val previous = PiliEpisodeNavigationEntry("previous", 1)
        val first = PiliEpisodeNavigationEntry("current", 11, pageIndex = 0)
        val middle = PiliEpisodeNavigationEntry("current", 12, pageIndex = 1)
        val last = PiliEpisodeNavigationEntry("current", 13, pageIndex = 2)
        val next = PiliEpisodeNavigationEntry("next", 21)
        val parts = listOf(first, middle, last)
        val collection = listOf(previous, first, next)
        assertEquals(first, navigateEpisode(middle, parts, collection, reversePages = true))
        assertEquals(next, navigateEpisode(first, parts, collection, reversePages = true))
        assertEquals(last, navigateEpisode(middle, parts, collection, forward = false, reversePages = true))
    }

    @Test
    fun episodeNavigationReversesCollectionWithoutReversingParts() {
        val previous = PiliEpisodeNavigationEntry("previous", 1)
        val first = PiliEpisodeNavigationEntry("current", 11, pageIndex = 0)
        val last = PiliEpisodeNavigationEntry("current", 12, pageIndex = 1)
        val next = PiliEpisodeNavigationEntry("next", 21)
        val parts = listOf(first, last)
        val collection = listOf(previous, first, next)
        assertEquals(last, navigateEpisode(first, parts, collection, reverseOuter = true))
        assertEquals(previous, navigateEpisode(last, parts, collection, reverseOuter = true))
        assertEquals(next, navigateEpisode(first, parts, collection, forward = false, reverseOuter = true))
    }

    @Test
    fun episodeNavigationLoopsPartsOnlyWhenNoOuterQueueExists() {
        val first = PiliEpisodeNavigationEntry("current", 11, pageIndex = 0)
        val last = PiliEpisodeNavigationEntry("current", 12, pageIndex = 1)
        val parts = listOf(first, last)
        assertEquals(first, navigateEpisode(last, parts, loop = true))
        assertEquals(last, navigateEpisode(first, parts, forward = false, loop = true))
        assertNull(navigateEpisode(last, parts))
        val next = PiliEpisodeNavigationEntry("next", 21)
        assertEquals(next, navigateEpisode(last, parts, listOf(first, next), loop = true))
        assertNull(navigateEpisode(first, listOf(first), loop = true))
    }

    @Test
    fun episodeNavigationLoopsOuterQueueInBothDirectionsWithoutLosingCid() {
        val first = PiliEpisodeNavigationEntry("first", 11)
        val last = PiliEpisodeNavigationEntry("last", 98, pageIndex = 4)
        val queue = listOf(first, last)
        assertEquals(first, navigateEpisode(last, outer = queue, loop = true))
        assertEquals(last, navigateEpisode(first, outer = queue, forward = false, loop = true))
        assertNull(navigateEpisode(last, outer = queue))
    }

    @Test
    fun episodeRecommendationsRequireForwardAutomaticContinuationAndSkipCurrentVideo() {
        val current = PiliEpisodeNavigationEntry("current", 11)
        val sameVideoOtherPart = PiliEpisodeNavigationEntry("current", 12)
        val related = PiliEpisodeNavigationEntry("related", 84)
        val recommendations = listOf(sameVideoOtherPart, related)
        assertNull(navigateEpisode(current, related = recommendations))
        assertNull(navigateEpisode(current, related = recommendations, forward = false, autoContinue = true))
        assertEquals(related, navigateEpisode(current, related = recommendations, autoContinue = true))
    }

    @Test
    fun episodeNavigationDoesNotGuessAnIndexForUnknownPlaybackIdentity() {
        val first = PiliEpisodeNavigationEntry("first", 11, pageIndex = 0)
        val second = PiliEpisodeNavigationEntry("second", 21, pageIndex = 1)
        val unknown = PiliEpisodeNavigationEntry("unknown", 999)
        for (forward in listOf(false, true)) {
            assertNull(navigateEpisode(unknown, listOf(first, second), listOf(first, second), forward = forward))
            assertNull(navigateEpisode(unknown, listOf(first, second), listOf(first, second), forward = forward, loop = true))
        }
        assertNull(navigateEpisode(first.copy(cid = 999), pages = listOf(first)))
    }

    @Test
    fun externalQueueTraversesPartsBeforeNextVideoRegardlessOfCollectionSort() {
        val previous = PiliEpisodeNavigationEntry("previous", 7)
        val first = PiliEpisodeNavigationEntry("A", 11, pageIndex = 0)
        val middle = PiliEpisodeNavigationEntry("A", 12, pageIndex = 1)
        val last = PiliEpisodeNavigationEntry("A", 13, pageIndex = 2)
        val queued = PiliEpisodeNavigationEntry("B", 29)
        val seasonSuccessor = PiliEpisodeNavigationEntry("C", 31)
        val parts = listOf(first, middle, last)
        val queue = listOf(previous, first.copy(pageIndex = null), queued)
        val season = listOf(previous, first, seasonSuccessor)
        for (reverseOuter in listOf(false, true)) {
            for (reversePages in listOf(false, true)) {
                val orderedParts = if (reversePages) parts.asReversed() else parts
                fun next(current: PiliEpisodeNavigationEntry, forward: Boolean = true) = navigateEpisode(
                    current, pages = parts, outer = season, externalPlaylist = queue,
                    related = listOf(PiliEpisodeNavigationEntry("related", 41)),
                    forward = forward, reversePages = reversePages, reverseOuter = reverseOuter,
                    autoContinue = true,
                )
                assertEquals(orderedParts[1], next(orderedParts[0]))
                assertEquals(orderedParts[2], next(orderedParts[1]))
                assertEquals(queued, next(orderedParts[2]))
                assertEquals(orderedParts[1], next(orderedParts[2], forward = false))
                assertEquals(orderedParts[0], next(orderedParts[1], forward = false))
                assertEquals(previous, next(orderedParts[0], forward = false))
            }
        }
    }

    @Test
    fun externalQueueBoundariesStopOnlyAfterPartsAndNeverEscapeToSeasonOrRelated() {
        val first = PiliEpisodeNavigationEntry("A", 11, pageIndex = 0)
        val second = PiliEpisodeNavigationEntry("A", 12, pageIndex = 1)
        val penultimate = PiliEpisodeNavigationEntry("B", 21, pageIndex = 0)
        val last = PiliEpisodeNavigationEntry("B", 22, pageIndex = 1)
        val queue = listOf(first.copy(pageIndex = null), penultimate.copy(pageIndex = null))
        for ((parts, boundary, forward) in listOf(
            Triple(listOf(first, second), first, false),
            Triple(listOf(penultimate, last), last, true),
        )) {
            assertNull(
                navigateEpisode(
                    boundary, pages = parts, externalPlaylist = queue,
                    outer = listOf(PiliEpisodeNavigationEntry("before", 1), boundary, PiliEpisodeNavigationEntry("after", 41)),
                    related = listOf(PiliEpisodeNavigationEntry("C", 31)),
                    forward = forward, autoContinue = true,
                )
            )
        }
        assertEquals(second, navigateEpisode(first, pages = listOf(first, second), externalPlaylist = queue))
        assertEquals(penultimate, navigateEpisode(last, pages = listOf(penultimate, last), externalPlaylist = queue, forward = false))
    }

    @Test
    fun externalLoopFinishesPartsBeforeWrappingQueueAndPreservesTargetCid() {
        val first = PiliEpisodeNavigationEntry("A", 11)
        val beforeLast = PiliEpisodeNavigationEntry("B", 28, pageIndex = 0)
        val last = PiliEpisodeNavigationEntry("B", 29, pageIndex = 1)
        val parts = listOf(beforeLast, last)
        val queue = listOf(first, beforeLast.copy(pageIndex = null))
        assertEquals(last, navigateEpisode(beforeLast, pages = parts, externalPlaylist = queue, loop = true))
        assertEquals(
            first,
            navigateEpisode(
                last, pages = parts, externalPlaylist = queue, loop = true,
                related = listOf(PiliEpisodeNavigationEntry("C", 31)), autoContinue = true,
            )
        )
        assertEquals(beforeLast, navigateEpisode(last, pages = parts, externalPlaylist = queue, forward = false, loop = true))
        assertEquals(queue.last(), navigateEpisode(first, externalPlaylist = queue, forward = false, loop = true))
        assertEquals(
            beforeLast,
            navigateEpisode(last, pages = parts, externalPlaylist = queue, reversePages = true, loop = true)
        )
        assertEquals(
            first,
            navigateEpisode(beforeLast, pages = parts, externalPlaylist = queue, reversePages = true, loop = true)
        )
    }

    @Test
    fun emptyOrSingleExternalQueueStillTraversesPartsButNeverFallsBackToSeason() {
        val first = PiliEpisodeNavigationEntry("A", 11, pageIndex = 0)
        val last = PiliEpisodeNavigationEntry("A", 12, pageIndex = 1)
        val parts = listOf(first, last)
        val season = listOf(PiliEpisodeNavigationEntry("before", 1), first, PiliEpisodeNavigationEntry("after", 41))
        for (queue in listOf(emptyList(), listOf(first.copy(pageIndex = null)))) {
            for (loop in listOf(false, true)) {
                assertEquals(last, navigateEpisode(first, pages = parts, externalPlaylist = queue, loop = loop))
                assertEquals(first, navigateEpisode(last, pages = parts, externalPlaylist = queue, forward = false, loop = loop))
                assertNull(
                    navigateEpisode(
                        first, pages = parts, externalPlaylist = queue, outer = season,
                        forward = false, loop = loop, autoContinue = true,
                    )
                )
            }
            assertNull(
                navigateEpisode(
                    last, pages = parts, externalPlaylist = queue, outer = season,
                    related = listOf(PiliEpisodeNavigationEntry("C", 31)), autoContinue = true,
                )
            )
        }
        assertNull(navigateEpisode(last, pages = parts, externalPlaylist = emptyList(), loop = true, outer = season, autoContinue = true))
        assertEquals(
            first.copy(pageIndex = null),
            navigateEpisode(last, pages = parts, externalPlaylist = listOf(first.copy(pageIndex = null)), loop = true),
        )
    }

    private fun navigateEpisode(
        current: PiliEpisodeNavigationEntry,
        pages: List<PiliEpisodeNavigationEntry> = emptyList(),
        outer: List<PiliEpisodeNavigationEntry> = emptyList(),
        related: List<PiliEpisodeNavigationEntry> = emptyList(),
        externalPlaylist: List<PiliEpisodeNavigationEntry>? = null,
        forward: Boolean = true,
        reversePages: Boolean = false,
        reverseOuter: Boolean = false,
        loop: Boolean = false,
        autoContinue: Boolean = false,
    ): PiliEpisodeNavigationEntry? = resolvePiliEpisodeNavigation(
        pages = pages, outer = outer, related = related,
        externalPlaylist = externalPlaylist,
        currentBvid = current.bvid, currentCid = current.cid,
        forward = forward, reversePages = reversePages, reverseOuter = reverseOuter,
        loop = loop, autoContinue = autoContinue,
    )

    @Test
    fun drawerVisibleShouldConsumeBackgroundGestures() {
        assertTrue(
            shouldConsumeBackgroundGesturesForEndDrawer(
                endDrawerVisible = true
            )
        )
    }

    @Test
    fun drawerHiddenShouldNotConsumeBackgroundGestures() {
        assertFalse(
            shouldConsumeBackgroundGesturesForEndDrawer(
                endDrawerVisible = false
            )
        )
    }


    @Test
    fun playbackButtonState_staysActiveWhilePlayerIsBufferingForResume() {
        assertTrue(
            resolveOverlayPlaybackButtonPlayingState(
                isPlaying = false,
                playWhenReady = true,
                playbackState = Player.STATE_BUFFERING
            )
        )
    }

    @Test
    fun playbackButtonState_staysInactiveForPausedReadyPlayer() {
        assertFalse(
            resolveOverlayPlaybackButtonPlayingState(
                isPlaying = false,
                playWhenReady = false,
                playbackState = Player.STATE_READY
            )
        )
    }

    @Test
    fun bufferingIndicatorShowsDuringPlaybackStartup() {
        assertTrue(
            shouldShowBufferingIndicator(
                isBuffering = true,
                isQualitySwitching = false,
                playWhenReady = true
            )
        )
        assertFalse(
            shouldShowBufferingIndicator(
                isBuffering = true,
                isQualitySwitching = false,
                playWhenReady = false
            )
        )
        assertFalse(
            shouldShowBufferingIndicator(
                isBuffering = true,
                isQualitySwitching = true,
                playWhenReady = true
            )
        )
    }

    @Test
    fun bufferingIndicatorHidesUntilFirstFrameIsRendered() {
        // 进场时 playWhenReady=true 且 STATE_BUFFERING，但首帧未到：
        // 此时必须由封面承担加载表达，不能再叠转圈。
        assertFalse(
            shouldShowBufferingIndicator(
                isBuffering = true,
                isQualitySwitching = false,
                playWhenReady = true,
                hasRenderedFirstFrame = false,
            )
        )
        assertTrue(
            shouldShowBufferingIndicator(
                isBuffering = true,
                isQualitySwitching = false,
                playWhenReady = true,
                hasRenderedFirstFrame = true,
            )
        )
    }

    @Test
    fun bufferingIndicatorHidesDuringTransitionOverlaySuppression() {
        assertFalse(
            shouldShowBufferingIndicator(
                isBuffering = true,
                isQualitySwitching = false,
                playWhenReady = true,
                hasRenderedFirstFrame = true,
                suppressTransientOverlays = true,
            )
        )
    }

    @Test
    fun centerLoadingUiState_prefersQualitySwitchReasonAndShowsBandwidth() {
        val state = resolveCenterLoadingUiState(
            isBuffering = true,
            isQualitySwitching = true,
            isSeekTransitionPending = true,
            playWhenReady = true,
            isPlaying = false,
            bandwidthEstimate = "1.8 Mbps"
        )

        assertNotNull(state)
        assertEquals(CenterLoadingReason.QUALITY_SWITCH, state.reason)
        assertEquals("1.8 Mbps", state.primaryText)
        assertEquals("正在切换清晰度...", state.secondaryText)
    }

    @Test
    fun centerLoadingUiState_usesSeekReasonDuringSeekBuffering() {
        val state = resolveCenterLoadingUiState(
            isBuffering = true,
            isQualitySwitching = false,
            isSeekTransitionPending = true,
            playWhenReady = true,
            isPlaying = false,
            bandwidthEstimate = "856 kbps"
        )

        assertNotNull(state)
        assertEquals(CenterLoadingReason.SEEK_BUFFERING, state.reason)
        assertEquals("856 kbps", state.primaryText)
        assertEquals("正在定位新进度...", state.secondaryText)
    }

    @Test
    fun centerLoadingUiState_returnsNullForPlainBuffering() {
        assertNull(
            resolveCenterLoadingUiState(
                isBuffering = true,
                isQualitySwitching = false,
                isSeekTransitionPending = false,
                playWhenReady = true,
                isPlaying = false,
                bandwidthEstimate = "2.4 Mbps"
            )
        )
    }

    @Test
    fun centerLoadingUiState_fallsBackToGenericMessageWhenBandwidthMissing() {
        val state = resolveCenterLoadingUiState(
            isBuffering = true,
            isQualitySwitching = false,
            isSeekTransitionPending = true,
            playWhenReady = true,
            isPlaying = false,
            bandwidthEstimate = "  "
        )

        assertNotNull(state)
        assertEquals("正在缓冲...", state.primaryText)
        assertEquals("正在定位新进度...", state.secondaryText)
    }

    @Test
    fun centerLoadingUiState_showsRecoveringPlaybackWhenSeekPendingWithoutBuffering() {
        val state = resolveCenterLoadingUiState(
            isBuffering = false,
            isQualitySwitching = false,
            isSeekTransitionPending = true,
            playWhenReady = true,
            isPlaying = false,
            bandwidthEstimate = ""
        )

        assertNotNull(state)
        assertEquals(CenterLoadingReason.SEEK_BUFFERING, state.reason)
        assertEquals("正在恢复播放...", state.primaryText)
        assertEquals("正在等待视频重新跟上进度...", state.secondaryText)
    }

    @Test
    fun centerLoadingVisualState_usesThemePrimaryForSpinnerAndHighlight() {
        val state = resolveCenterLoadingVisualState(
            themePrimary = Color(0xFF7CB342)
        )

        assertEquals(Color(0xFF7CB342), state.indicatorColor)
        assertEquals(Color(0xFF7CB342), state.primaryTextColor)
        assertTrue(state.secondaryTextColor.alpha < 1f)
    }

    @Test
    fun centerBufferingSlot_enforcesSingleExclusiveSlotAndRespectsStartupAndCenterControlGates() {
        val seekState = CenterLoadingUiState(
            reason = CenterLoadingReason.SEEK_BUFFERING,
            primaryText = "正在缓冲...",
            secondaryText = "正在定位新进度...",
        )
        // 首帧前或起播 Loading 活跃时返回 null，避免与外层 PlayerLoadingIndicator 叠图
        assertNull(
            resolveCenterBufferingSlotState(
                loadingIndicatorsActive = true,
                showCenterPlaybackControl = false,
                startupLoadingActive = true,
                hasRenderedFirstFrame = true,
                showRebufferingIndicator = true,
                centerLoadingUiState = seekState,
                isQualitySwitching = true,
            )
        )
        assertNull(
            resolveCenterBufferingSlotState(
                loadingIndicatorsActive = true,
                showCenterPlaybackControl = false,
                startupLoadingActive = false,
                hasRenderedFirstFrame = false,
                showRebufferingIndicator = true,
                centerLoadingUiState = seekState,
                isQualitySwitching = true,
            )
        )
        // 居中播放控制按钮可见时让位给按钮内加载态
        assertNull(
            resolveCenterBufferingSlotState(
                loadingIndicatorsActive = true,
                showCenterPlaybackControl = true,
                startupLoadingActive = false,
                hasRenderedFirstFrame = true,
                showRebufferingIndicator = true,
                centerLoadingUiState = seekState,
                isQualitySwitching = true,
            )
        )
        // 单槽互斥优先级：centerLoadingUiState > isQualitySwitching > showRebufferingIndicator
        assertEquals(
            CenterBufferingSlotState.DetailedLoading("正在缓冲...", "正在定位新进度..."),
            resolveCenterBufferingSlotState(
                loadingIndicatorsActive = true,
                showCenterPlaybackControl = false,
                startupLoadingActive = false,
                hasRenderedFirstFrame = true,
                showRebufferingIndicator = true,
                centerLoadingUiState = seekState,
                isQualitySwitching = true,
            ),
        )
        assertEquals(
            CenterBufferingSlotState.DetailedLoading("正在切换清晰度..."),
            resolveCenterBufferingSlotState(
                loadingIndicatorsActive = true,
                showCenterPlaybackControl = false,
                startupLoadingActive = false,
                hasRenderedFirstFrame = true,
                showRebufferingIndicator = true,
                centerLoadingUiState = null,
                isQualitySwitching = true,
            ),
        )
        assertEquals(
            CenterBufferingSlotState.Rebuffering,
            resolveCenterBufferingSlotState(
                loadingIndicatorsActive = true,
                showCenterPlaybackControl = false,
                startupLoadingActive = false,
                hasRenderedFirstFrame = true,
                showRebufferingIndicator = true,
                centerLoadingUiState = null,
                isQualitySwitching = false,
            ),
        )
    }

    @Test
    fun fullscreenLockButtonVisualState_matchesCurrentLockState() {
        val locked = resolveFullscreenLockButtonVisualState(isScreenLocked = true)
        assertEquals(FullscreenLockButtonIcon.LOCKED, locked.icon)
        assertEquals("已锁定", locked.contentDescription)
        assertTrue(locked.highlighted)

        val unlocked = resolveFullscreenLockButtonVisualState(isScreenLocked = false)
        assertEquals(FullscreenLockButtonIcon.UNLOCKED, unlocked.icon)
        assertEquals("未锁定", unlocked.contentDescription)
        assertFalse(unlocked.highlighted)
    }

    @Test
    fun persistentBottomProgressBarRespectsAlwaysShowBehavior() {
        assertTrue(
            shouldShowPersistentBottomProgressBar(
                controlsVisible = false,
                isFullscreen = false,
                behavior = BottomProgressBehavior.ALWAYS_SHOW
            )
        )
        assertFalse(
            shouldShowPersistentBottomProgressBar(
                controlsVisible = true,
                isFullscreen = true,
                behavior = BottomProgressBehavior.ALWAYS_SHOW
            )
        )
    }

    @Test
    fun persistentBottomProgressBarRespectsAlwaysHideBehavior() {
        assertFalse(
            shouldShowPersistentBottomProgressBar(
                controlsVisible = false,
                isFullscreen = true,
                behavior = BottomProgressBehavior.ALWAYS_HIDE
            )
        )
    }

    @Test
    fun persistentBottomProgressBarRespectsOnlyShowFullscreenBehavior() {
        assertTrue(
            shouldShowPersistentBottomProgressBar(
                controlsVisible = false,
                isFullscreen = true,
                behavior = BottomProgressBehavior.ONLY_SHOW_FULLSCREEN
            )
        )
        assertFalse(
            shouldShowPersistentBottomProgressBar(
                controlsVisible = false,
                isFullscreen = false,
                behavior = BottomProgressBehavior.ONLY_SHOW_FULLSCREEN
            )
        )
    }

    @Test
    fun persistentBottomProgressBarRespectsOnlyHideFullscreenBehavior() {
        assertTrue(
            shouldShowPersistentBottomProgressBar(
                controlsVisible = false,
                isFullscreen = false,
                behavior = BottomProgressBehavior.ONLY_HIDE_FULLSCREEN
            )
        )
        assertFalse(
            shouldShowPersistentBottomProgressBar(
                controlsVisible = false,
                isFullscreen = true,
                behavior = BottomProgressBehavior.ONLY_HIDE_FULLSCREEN
            )
        )
    }

    @Test
    fun resolveDisplayedOnlineCountRespectsSetting() {
        assertEquals(
            "123人正在看",
            resolveDisplayedOnlineCount(
                onlineCount = "123人正在看",
                showOnlineCount = true
            )
        )
        assertEquals(
            "",
            resolveDisplayedOnlineCount(
                onlineCount = "123人正在看",
                showOnlineCount = false
            )
        )
    }

    @Test
    fun displayedProgressPrefersPreviewWhileSeeking() {
        val resolved = resolveDisplayedPlayerProgress(
            progress = PlayerProgress(
                current = 12_000L,
                duration = 60_000L,
                buffered = 20_000L
            ),
            previewPositionMs = 34_000L,
            previewActive = true
        )

        assertEquals(34_000L, resolved.current)
        assertEquals(60_000L, resolved.duration)
        assertEquals(20_000L, resolved.buffered)
    }

    @Test
    fun displayedProgressClampsPreviewWithinDuration() {
        val resolved = resolveDisplayedPlayerProgress(
            progress = PlayerProgress(
                current = 12_000L,
                duration = 60_000L,
                buffered = 20_000L
            ),
            previewPositionMs = 90_000L,
            previewActive = true
        )

        assertEquals(60_000L, resolved.current)
    }

    @Test
    fun displayedProgressFallsBackToPlayerPositionWhenPreviewInactive() {
        val resolved = resolveDisplayedPlayerProgress(
            progress = PlayerProgress(
                current = 12_000L,
                duration = 60_000L,
                buffered = 20_000L
            ),
            previewPositionMs = 34_000L,
            previewActive = false
        )

        assertEquals(12_000L, resolved.current)
    }

    @Test
    fun inlineControlsAutoHide_staysOffWhileSeekScrubbing() {
        assertFalse(
            shouldAutoHideInlineControlsAfterDelay(
                controlsVisible = true,
                isPlaying = true,
                isSeekScrubbing = true
            )
        )
    }

    @Test
    fun inlineControlsAutoHide_allowsPlayingIdleControlsToHide() {
        assertTrue(
            shouldAutoHideInlineControlsAfterDelay(
                controlsVisible = true,
                isPlaying = true,
                isSeekScrubbing = false
            )
        )
    }

    @Test
    fun inlineControlsAutoHide_staysOffWhileFloatingPanelVisible() {
        assertFalse(
            shouldAutoHideInlineControlsAfterDelay(
                controlsVisible = true,
                isPlaying = true,
                isSeekScrubbing = false,
                floatingPanelVisible = true
            )
        )
    }

    @Test
    fun hiddenInlineControls_cancelActiveSeekScrub() {
        assertTrue(
            shouldCancelSeekScrubWhenControlsHidden(
                controlsVisible = false,
                isSeekScrubbing = true
            )
        )
        assertFalse(
            shouldCancelSeekScrubWhenControlsHidden(
                controlsVisible = true,
                isSeekScrubbing = true
            )
        )
    }

}
