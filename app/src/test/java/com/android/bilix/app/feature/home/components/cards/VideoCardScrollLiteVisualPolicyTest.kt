package com.android.bilix.app.feature.home.components.cards

import androidx.compose.ui.graphics.Color
import com.android.bilix.app.core.ui.transition.VideoCardTransitionBackgroundPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoCardScrollLiteVisualPolicyTest {

    @Test
    fun `normal mode adds cover gradient behind compact stats`() {
        val policy = resolveVideoCardScrollLiteVisualPolicy(
            scrollLiteModeEnabled = false,
            compactStatsOnCover = true
        )

        assertEquals(0f, policy.coverShadowElevationDp, 0.0001f)
        assertTrue(policy.showCoverGradientMask)
        assertTrue(policy.showHistoryProgressBar)
        assertTrue(policy.showCompactStatsOnCover)
        assertFalse(policy.showSecondaryStatsRow)
    }

    @Test
    fun `normal mode removes cover gradient when stats move below cover`() {
        val policy = resolveVideoCardScrollLiteVisualPolicy(
            scrollLiteModeEnabled = false,
            compactStatsOnCover = false
        )

        assertEquals(0f, policy.coverShadowElevationDp, 0.0001f)
        assertFalse(policy.showCoverGradientMask)
        assertTrue(policy.showHistoryProgressBar)
        assertFalse(policy.showCompactStatsOnCover)
        assertTrue(policy.showSecondaryStatsRow)
    }

    @Test
    fun `scroll lite mode keeps stats without cover shadow`() {
        val policy = resolveVideoCardScrollLiteVisualPolicy(
            scrollLiteModeEnabled = true,
            compactStatsOnCover = true
        )

        assertEquals(0f, policy.coverShadowElevationDp, 0.0001f)
        assertTrue(policy.showCoverGradientMask)
        assertFalse(policy.showHistoryProgressBar)
        assertTrue(policy.showCompactStatsOnCover)
        assertFalse(policy.showSecondaryStatsRow)
    }

    @Test
    fun `scroll lite mode keeps secondary row when cover stats are disabled`() {
        val policy = resolveVideoCardScrollLiteVisualPolicy(
            scrollLiteModeEnabled = true,
            compactStatsOnCover = false
        )

        assertEquals(0f, policy.coverShadowElevationDp, 0.0001f)
        assertFalse(policy.showCompactStatsOnCover)
        assertTrue(policy.showSecondaryStatsRow)
    }

    @Test
    fun `normal mode keeps story card secondary stats row`() {
        val policy = resolveStoryVideoCardScrollLiteVisualPolicy(
            scrollLiteModeEnabled = false
        )

        assertEquals(0f, policy.coverShadowElevationDp, 0.0001f)
        assertTrue(policy.showSecondaryStatsRow)
    }

    @Test
    fun `scroll lite mode removes story card shadows but keeps stats`() {
        val policy = resolveStoryVideoCardScrollLiteVisualPolicy(
            scrollLiteModeEnabled = true
        )

        assertEquals(0f, policy.coverShadowElevationDp, 0.0001f)
        assertTrue(policy.showSecondaryStatsRow)
    }



    @Test
    fun `return target cover disables crossfade during and after shared return`() {
        // 返回过程中
        assertFalse(
            shouldEnableVideoCardCoverCrossfade(
                isScrollInProgress = false,
                isReturningFromDetail = true,
                useCoverSharedBounds = true,
                isSharedReturnTarget = true
            )
        )
        // clearReturning 之后仍是 lastClicked 目标：必须继续关 crossfade，否则会再闪一次
        assertFalse(
            shouldEnableVideoCardCoverCrossfade(
                isScrollInProgress = false,
                isReturningFromDetail = false,
                useCoverSharedBounds = true,
                isSharedReturnTarget = true
            )
        )
        // 非返回目标可正常 crossfade
        assertTrue(
            shouldEnableVideoCardCoverCrossfade(
                isScrollInProgress = false,
                isReturningFromDetail = false,
                useCoverSharedBounds = true,
                isSharedReturnTarget = false
            )
        )
    }

    @Test
    fun `shared return target pins cover source to avoid mid-return swap flash`() {
        assertTrue(shouldPinVideoCardCoverForSharedReturn(isSharedReturnTarget = true))
        assertFalse(shouldPinVideoCardCoverForSharedReturn(isSharedReturnTarget = false))
    }

    @Test
    fun `non return target cover keeps crossfade`() {
        // 同屏其它卡：返回会话中仍可 crossfade
        assertTrue(
            shouldEnableVideoCardCoverCrossfade(
                isScrollInProgress = false,
                isReturningFromDetail = true,
                useCoverSharedBounds = true,
                isSharedReturnTarget = false
            )
        )
        // lastClicked 返回目标：clear 后仍关 crossfade（防落位闪）
        assertFalse(
            shouldEnableVideoCardCoverCrossfade(
                isScrollInProgress = false,
                isReturningFromDetail = false,
                useCoverSharedBounds = true,
                isSharedReturnTarget = true
            )
        )
    }

    @Test
    fun `scrolling disables cover crossfade`() {
        assertFalse(
            shouldEnableVideoCardCoverCrossfade(
                isScrollInProgress = true,
                isReturningFromDetail = false,
                useCoverSharedBounds = false,
                isSharedReturnTarget = false
            )
        )
    }

    @Test
    fun `home video metadata keeps creator secondary to title`() {
        val onSurface = Color(0xFF1D1B20)
        val onSurfaceVariant = Color(0xFF49454F)
        val colors = resolveHomeVideoCardMetadataColors(
            onSurfaceColor = onSurface,
            onSurfaceVariantColor = onSurfaceVariant,
        )

        assertEquals(onSurfaceVariant, colors.upNameColor)
        assertEquals(onSurface.copy(alpha = 0.82f), colors.upMetaColor)
        assertEquals(onSurface.copy(alpha = 0.68f), colors.upBadgeTextColor)
        assertEquals(onSurface.copy(alpha = 0.10f), colors.upBadgeBackgroundColor)
        assertEquals(onSurface.copy(alpha = 0.72f), colors.publishTimeColor)
    }

    @Test
    fun homeCardSourceVisual_staysHiddenWhileFlyingEntryOwnsReturn() {
        // Cover stays 0 until the flying entry unloads; the flying media slot owns those pixels.
        assertEquals(
            0f,
            resolveHomeCardReturnSourceVisualAlpha(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = true,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isVideoCardReturnGestureInProgress = false,
                transitionBackgroundProgress = 1f,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            resolveHomeCardReturnSourceVisualAlpha(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = true,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isVideoCardReturnGestureInProgress = false,
                transitionBackgroundProgress = 0.10f,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            resolveHomeCardReturnSourceVisualAlpha(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = true,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isVideoCardReturnGestureInProgress = false,
                transitionBackgroundProgress = 0.02f,
            ),
            0.001f,
        )
        assertEquals(
            1f,
            resolveHomeCardReturnSourceVisualAlpha(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = true,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.IDLE,
                isVideoCardReturnGestureInProgress = false,
                transitionBackgroundProgress = 0f,
            ),
            0.001f,
        )
        assertEquals(
            1f,
            resolveHomeCardReturnSourceVisualAlpha(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = true,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isVideoCardReturnGestureInProgress = false,
                transitionBackgroundProgress = 1f,
                preferWholeCardReturn = true,
            ),
            0.001f,
        )
    }

    @Test
    fun retainedSourceCardStaysTransparentUntilFlyingEntryLands() {
        assertEquals(
            1f,
            resolveHomeCardStationaryRevealAlpha(
                isReturnContext = false,
                preferWholeCardReturn = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.OPENING,
                isVideoCardReturnGestureInProgress = false,
                isSharedTransitionActive = false,
                transitionBackgroundProgress = 0f,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            resolveHomeCardStationaryRevealAlpha(
                isReturnContext = false,
                preferWholeCardReturn = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.OPENING,
                isVideoCardReturnGestureInProgress = false,
                isSharedTransitionActive = false,
                transitionBackgroundProgress = 0.2f,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            resolveHomeCardStationaryRevealAlpha(
                isReturnContext = true,
                preferWholeCardReturn = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isVideoCardReturnGestureInProgress = false,
                isSharedTransitionActive = false,
                transitionBackgroundProgress = 0.04f,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            resolveHomeCardStationaryRevealAlpha(
                isReturnContext = true,
                preferWholeCardReturn = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.HELD,
                isVideoCardReturnGestureInProgress = true,
                isSharedTransitionActive = false,
                transitionBackgroundProgress = 0.5f,
            ),
            0.001f,
        )
        assertEquals(
            1f,
            resolveHomeCardStationaryRevealAlpha(
                isReturnContext = true,
                preferWholeCardReturn = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.IDLE,
                isVideoCardReturnGestureInProgress = false,
                isSharedTransitionActive = false,
                transitionBackgroundProgress = 0f,
            ),
            0.001f,
        )
        // c816e9cfa 起 IDLE 不再算「飞行层已覆盖来源卡槽」：列表卡要继续画。
        // 所以即便共享转场仍在进行、进度已经走满，也必须回到 1f（不能落到 0f）。
        assertEquals(
            1f,
            resolveHomeCardStationaryRevealAlpha(
                isReturnContext = true,
                preferWholeCardReturn = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.IDLE,
                isVideoCardReturnGestureInProgress = false,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 1f,
            ),
            0.001f,
        )
        assertEquals(
            1f,
            resolveHomeCardStationaryRevealAlpha(
                isReturnContext = true,
                preferWholeCardReturn = true,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isVideoCardReturnGestureInProgress = true,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 0.5f,
            ),
            0.001f,
        )
    }

    @Test
    fun flyingReturnContextIncludesMiuixSettleEvenWhenLegacyPhaseIsHeld() {
        assertTrue(
            isVideoCardFlyingReturnContext(
                isReturningFromDetail = false,
                isVideoCardReturnGestureInProgress = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.HELD,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 0.4f,
            )
        )
        assertTrue(
            isVideoCardFlyingReturnContext(
                isReturningFromDetail = false,
                isVideoCardReturnGestureInProgress = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.HELD,
                isSharedTransitionActive = false,
                transitionBackgroundProgress = 0.4f,
            )
        )
        assertFalse(
            isVideoCardFlyingReturnContext(
                isReturningFromDetail = false,
                isVideoCardReturnGestureInProgress = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.OPENING,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 0.4f,
            )
        )
        // Stationary list info stays hidden so it does not remain in place while the card flies.
        assertEquals(
            0f,
            resolveHomeCardChromeAlphaDuringShellReturnMorph(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.HELD,
                isVideoCardReturnGestureInProgress = false,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 0.16f,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            resolveHomeCardReturnSourceVisualAlpha(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.HELD,
                isVideoCardReturnGestureInProgress = false,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 0.10f,
            ),
            0.001f,
        )
    }

    @Test
    fun homeCardChromeStaysHiddenUntilReverseReturnCompletes() {
        // 返回途中（RETURNING）才由飞行层接管，列表卡外壳保持隐藏。
        assertEquals(
            0f,
            resolveHomeCardChromeAlphaDuringShellReturnMorph(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = true,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 1f,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            resolveHomeCardChromeAlphaDuringShellReturnMorph(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = true,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 0.16f,
            ),
            0.001f,
        )
        // Morph finished: ownership transfers back to the stationary source card.
        assertEquals(
            1f,
            resolveHomeCardChromeAlphaDuringShellReturnMorph(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = true,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.IDLE,
                isSharedTransitionActive = false,
                transitionBackgroundProgress = 0f,
            ),
            0.001f,
        )
        assertEquals(
            1f,
            resolveHomeCardChromeAlphaDuringShellReturnMorph(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = true,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 1f,
                preferWholeCardReturn = true,
            ),
            0.001f,
        )
        // 进场 OPENING：点击预武装时仍画整卡，飞卡盖住后再藏字。
        assertEquals(
            1f,
            resolveHomeCardChromeAlphaDuringShellReturnMorph(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.OPENING,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 0f,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            resolveHomeCardChromeAlphaDuringShellReturnMorph(
                useCardContainerSharedBounds = true,
                isSharedMorphSourceCard = true,
                isReturningFromDetail = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.OPENING,
                isSharedTransitionActive = true,
                transitionBackgroundProgress = 0.5f,
            ),
            0.001f,
        )
        assertTrue(
            isVideoCardSharedReturnTarget(
                bvid = "BV1xx",
                sourceRoute = "home?category=1",
                lastClickedVideoSourceKey = "home?category=1:BV1xx",
            )
        )
    }

    @Test
    fun sourceCardTakesOverAtTerminalDepthBeforeClockReachesIdle() {
        assertEquals(
            1f,
            resolveHomeCardStationaryRevealAlpha(
                isReturnContext = true,
                preferWholeCardReturn = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isVideoCardReturnGestureInProgress = false,
                isSharedTransitionActive = false,
                transitionBackgroundProgress = 0f,
            ),
            0.001f,
        )
        assertEquals(
            0f,
            resolveHomeCardStationaryRevealAlpha(
                isReturnContext = true,
                preferWholeCardReturn = false,
                transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
                isVideoCardReturnGestureInProgress = false,
                isSharedTransitionActive = false,
                transitionBackgroundProgress = 0.01f,
            ),
            0.001f,
        )
    }

    @Test
    fun duplicateLargeScreenCards_onlyClickedInstanceOwnsSharedReturn() {
        assertTrue(isVideoCardSharedSourceInstanceOwner(12L, null))
        assertTrue(isVideoCardSharedSourceInstanceOwner(12L, 12L))
        assertFalse(isVideoCardSharedSourceInstanceOwner(13L, 12L))
    }

    @Test
    fun horizontalCardChrome_followsOpeningAndStaysHiddenOnReturn() {
        val openingStart = resolveHorizontalCardChromeMotionFrame(
            useCardContainerSharedBounds = true,
            isSharedMorphSourceCard = true,
            transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.OPENING,
            transitionBackgroundProgress = 0f,
        )
        assertEquals(1f, openingStart.alpha, 0.001f)
        assertEquals(0f, openingStart.translationProgress, 0.001f)

        val openingMid = resolveHorizontalCardChromeMotionFrame(
            useCardContainerSharedBounds = true,
            isSharedMorphSourceCard = true,
            transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.OPENING,
            transitionBackgroundProgress = 0.14f,
        )
        assertEquals(0.5f, openingMid.alpha, 0.001f)
        assertEquals(0.5f, openingMid.translationProgress, 0.001f)

        val openingFinished = resolveHorizontalCardChromeMotionFrame(
            useCardContainerSharedBounds = true,
            isSharedMorphSourceCard = true,
            transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.OPENING,
            transitionBackgroundProgress = 0.28f,
        )
        assertEquals(0f, openingFinished.alpha, 0.001f)
        assertEquals(1f, openingFinished.translationProgress, 0.001f)

        val returnReveal = resolveHorizontalCardChromeMotionFrame(
            useCardContainerSharedBounds = true,
            isSharedMorphSourceCard = true,
            isReturningFromDetail = true,
            transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.RETURNING,
            transitionBackgroundProgress = 0.19f,
        )
        assertEquals(0f, returnReveal.alpha, 0.001f)
        assertEquals(0f, returnReveal.translationProgress, 0.001f)

        val landed = resolveHorizontalCardChromeMotionFrame(
            useCardContainerSharedBounds = true,
            isSharedMorphSourceCard = true,
            isReturningFromDetail = true,
            transitionBackgroundPhase = VideoCardTransitionBackgroundPhase.IDLE,
            transitionBackgroundProgress = 0f,
        )
        assertEquals(1f, landed.alpha, 0.001f)
        assertEquals(0f, landed.translationProgress, 0.001f)
    }
}
