package com.android.bilix.app.core.ui.popup

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PopupMorphFrameTest {
    private val card = Rect(60f, 320f, 360f, 740f)
    private val anchor = Rect(300f, 240f, 360f, 300f)

    private fun state() = PopupMorphState().apply {
        beginOpen(true)
        this.card = this@PopupMorphFrameTest.card
        this.anchor = this@PopupMorphFrameTest.anchor
    }

    @Test
    fun surfaceBoundsStayStableAcrossFramesAndCoverSettledRetargeting() {
        val state = state()
        val first = state.surfaceBounds(3f)
        assertEquals(glassPopupSurfaceBounds(card, anchor, 3f), first)
        state.advanceTo(0.1f)
        assertSame(first, state.surfaceBounds(3f))

        val movedAnchor = anchor.translate(Offset(180f, 0f))
        state.anchor = movedAnchor
        val moved = state.surfaceBounds(3f)
        assertEquals(glassPopupSurfaceBounds(card, movedAnchor, 3f), moved)
        assertNotSame(first, moved)

        state.advanceTo(state.openDuration)
        val next = card.translate(Offset(60f, 80f))
        state.updateCardBounds(next, animateSettled = true)
        val moving = state.surfaceBounds(3f)
        assertEquals(glassPopupSurfaceBounds(popupUnionBounds(card, next), movedAnchor, 3f), moving)
        state.updateSettledProgress(0.5f, state.settledGeneration)
        assertSame(moving, state.surfaceBounds(3f))
        state.updateSettledProgress(1f, state.settledGeneration)
        val settled = state.surfaceBounds(3f)
        assertEquals(glassPopupSurfaceBounds(next, movedAnchor, 3f), settled)
        assertNotSame(moving, settled)
        assertEquals(glassPopupSurfaceBounds(next, movedAnchor, 2f), state.surfaceBounds(2f))
    }

    @Test
    fun retargetingDuringResizeUsesCurrentVisualAndIgnoresObsoleteProgress() {
        val state = state()
        state.advanceTo(state.openDuration)
        val firstTarget = Rect(160f, 400f, 500f, 920f)
        state.updateCardBounds(firstTarget, animateSettled = true)
        val oldGeneration = state.settledGeneration
        state.updateSettledProgress(0.5f, oldGeneration)
        val halfway = Rect(110f, 360f, 430f, 830f)
        assertEquals(halfway, state.settledRenderedRect())

        val next = Rect(40f, 350f, 400f, 745f)
        state.updateCardBounds(next, animateSettled = true)
        assertEquals(halfway, state.settledRenderedRect())
        val bounds = state.surfaceBounds(2f)
        assertEquals(glassPopupSurfaceBounds(popupUnionBounds(next, halfway), anchor, 2f), bounds)
        assertFalse(state.updateSettledProgress(1f, oldGeneration))
        assertSame(bounds, state.surfaceBounds(2f))
        state.updateSettledProgress(1f, state.settledGeneration)
        assertEquals(glassPopupSurfaceBounds(next, anchor, 2f), state.surfaceBounds(2f))
    }

    @Test
    fun renderersShareAFrameUntilTimeOrGeometryChanges() {
        val state = state()
        state.advanceTo(0.1f)
        val first = state.frame(24f, 1f)
        assertSame(first, state.frame(24f, 1f))
        state.advanceTo(0.2f)
        assertNotEquals(first.rect, state.frame(24f, 1f).rect)
        state.advanceTo(state.openDuration)
        assertEquals(card, state.frame(24f, 1f).rect)
        state.card = card.translate(Offset(20f, 10f))
        assertEquals(state.card, state.frame(24f, 1f).rect)
        assertEquals(36f, state.frame(36f, 2f).radius)
        state.safeBounds = Rect(0f, 0f, 200f, 400f)
        val fitted = state.frame(36f, 2f)
        assertTrue(fitted.rect.right <= 200f && fitted.rect.bottom <= 400f)
    }

    @Test
    fun predictiveBackAndSourceDetachmentUpdateWithoutAdvancingTheClock() {
        val state = state()
        state.advanceTo(0.2f)
        val resting = state.frame(24f, 1f)
        state.predictiveBack.beginGesture()
        state.predictiveBack.seek(0.5f)
        val preview = state.frame(24f, 1f)
        assertNotEquals(resting.rect, preview.rect)
        state.detachSource()
        assertNotEquals(preview, state.frame(24f, 1f))
        state.predictiveBack.reset()
        assertEquals(0f, state.frame(24f, 1f).sourceAlpha)
    }

    @Test
    fun closingReopeningAndNewSessionDoNotReuseThePreviousTransition() {
        val state = state()
        state.advanceTo(0.1f)
        val opening = state.frame(24f, 1f)
        state.beginClose(opening, opening)
        val closing = state.frame(24f, 1f)
        state.reopen(closing, closing)
        assertEquals(closing, state.frame(24f, 1f))
        state.beginOpen(false)
        state.card = card
        state.advanceTo(state.openDuration)
        assertEquals(card, state.frame(24f, 1f).rect)
        assertEquals(null, state.frame(24f, 1f).sourceRect)
    }

    @Test
    fun pressAndDragUpdateTheSharedFrameWhileOpeningTimeStaysFixed() = runTest {
        val clock = BroadcastFrameClock()
        withContext(clock) {
            val state = state()
            state.advanceTo(state.openDuration)
            val resting = state.frame(24f, 1f)
            state.elastic.isTracking = true
            state.elastic.retarget(this, true, Offset(20f, 10f), reduced = false)
            repeat(30) { frame ->
                testScheduler.runCurrent()
                clock.sendFrame(frame * 16_000_000L)
                testScheduler.runCurrent()
            }
            assertNotEquals(resting.rect, state.frame(24f, 1f).rect)
            state.elastic.stop()
            state.elastic.snapToRest()
            assertEquals(resting, state.frame(24f, 1f))
        }
    }
}
