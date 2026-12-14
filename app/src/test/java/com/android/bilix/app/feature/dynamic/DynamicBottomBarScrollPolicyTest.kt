package com.android.bilix.app.feature.dynamic

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.ui.BottomBarScrollHideConnection
import com.android.bilix.app.core.ui.BottomBarScrollHideIntent
import com.android.bilix.app.core.ui.BottomBarScrollHideState
import com.android.bilix.app.core.ui.reduceBottomBarScrollHideDelta
import com.android.bilix.app.core.ui.shouldAutoHideBottomBarOnScroll
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DynamicBottomBarScrollPolicyTest {

    @Test
    fun `only scroll hide mode auto collapses dynamic bottom bar`() {
        assertTrue(
            shouldAutoHideBottomBarOnScroll(SettingsManager.BottomBarVisibilityMode.SCROLL_HIDE)
        )
        assertFalse(
            shouldAutoHideBottomBarOnScroll(SettingsManager.BottomBarVisibilityMode.ALWAYS_VISIBLE)
        )
        assertFalse(
            shouldAutoHideBottomBarOnScroll(SettingsManager.BottomBarVisibilityMode.ALWAYS_HIDDEN)
        )
    }

    @Test
    fun `top of feed always shows bottom bar`() {
        val update = reduceBottomBarScrollHideDelta(
            previousState = BottomBarScrollHideState(accumulatedY = -200f),
            deltaY = -20f,
            isAtTop = true,
        )

        assertEquals(BottomBarScrollHideIntent.SHOW, update.intent)
        assertEquals(BottomBarScrollHideState(accumulatedY = 0f), update.state)
    }

    private fun assertFeedScroll(delta: Float, expected: BottomBarScrollHideIntent) {
        val state = mutableStateOf(BottomBarScrollHideState())
        val events = mutableListOf<BottomBarScrollHideIntent>()
        var active = false
        val connection = BottomBarScrollHideConnection(
            chromeScrollOffset = mutableFloatStateOf(0f),
            autoHideEnabled = { true },
            isAtTop = { false },
            isActivePage = { active },
            onVisibilityIntent = { events += it },
            hideState = state,
        )
        fun scroll() = connection.onPreScroll(Offset(0f, delta), NestedScrollSource.UserInput)
        scroll()
        assertEquals(BottomBarScrollHideState(), state.value)
        active = true
        repeat(4) { assertEquals(Offset.Zero, scroll()) }
        assertEquals(listOf(expected), events)
        assertEquals(delta, state.value.accumulatedY)
    }

    @Test
    fun `sustained downward deltas hide bottom bar`() {
        assertFeedScroll(-20f, BottomBarScrollHideIntent.HIDE)
    }

    @Test
    fun `sustained upward deltas show bottom bar`() {
        assertFeedScroll(20f, BottomBarScrollHideIntent.SHOW)
    }

    @Test
    fun `small deltas under threshold do not toggle`() {
        val update = reduceBottomBarScrollHideDelta(
            previousState = BottomBarScrollHideState(accumulatedY = -30f),
            deltaY = -10f,
            isAtTop = false,
            thresholdPx = 48f,
        )

        assertNull(update.intent)
        assertEquals(BottomBarScrollHideState(accumulatedY = -40f), update.state)
    }

    @Test
    fun `direction reverse restarts accumulation`() {
        val reversed = reduceBottomBarScrollHideDelta(
            previousState = BottomBarScrollHideState(accumulatedY = -40f),
            deltaY = 15f,
            isAtTop = false,
            thresholdPx = 48f,
        )

        assertNull(reversed.intent)
        assertEquals(BottomBarScrollHideState(accumulatedY = 15f), reversed.state)
    }

    @Test
    fun `zero delta keeps prior state`() {
        val previous = BottomBarScrollHideState(accumulatedY = -12f)
        val update = reduceBottomBarScrollHideDelta(
            previousState = previous,
            deltaY = 0f,
            isAtTop = false,
        )

        assertNull(update.intent)
        assertEquals(previous, update.state)
    }
}
