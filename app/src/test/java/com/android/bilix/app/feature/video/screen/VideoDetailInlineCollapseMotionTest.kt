package com.android.bilix.app.feature.video.screen

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.android.bilix.app.feature.video.policy.VideoDetailScrollUpdate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VideoDetailInlineCollapseMotionTest {
    @Test
    fun dragUpdatesViewportImmediatelyWithoutWaitingForAnimationFrame() = runTest {
        withMotion { state, motion, _ ->
            state.updateOffset(-120f)
            assertEquals(180.dp, motion.viewportHeight.value)
            assertEquals(0.5f, motion.progress.value, 0.001f)
            state.updateOffset(-240f)
            assertEquals(60.dp, motion.viewportHeight.value)
            assertEquals(1f, motion.progress.value, 0.001f)
        }
    }

    @Test
    fun restoreAnimatesFromCollapsedViewportAndNewDragImmediatelyTakesOver() = runTest {
        withMotion { state, motion, clock ->
            state.updateOffset(-240f)
            Snapshot.sendApplyNotifications()
            runCurrent()
            state.restore()
            Snapshot.sendApplyNotifications()
            runCurrent()
            assertEquals(60.dp, motion.viewportHeight.value)
            // 恢复动画从折叠高度起步：首帧确定起点，后续帧把它推回展开高度。
            // 每帧前先跑一次调度，让动画协程先进入等待帧的状态，避免首帧被丢掉。
            repeat(3) { frame ->
                runCurrent()
                clock.sendFrame(frame * 100_000_000L)
                runCurrent()
            }
            assertTrue(motion.viewportHeight.value > 60.dp)
            assertTrue(motion.viewportHeight.value < 300.dp)

            // 动画跑满 300ms 后必须精确停在展开高度：目标高度被写错时这里会红。
            clock.sendFrame(300_000_000L)
            runCurrent()
            clock.sendFrame(400_000_000L)
            runCurrent()
            assertEquals(300.dp, motion.viewportHeight.value)

            state.consumeScroll(VideoDetailScrollUpdate(nextOffsetPx = -48f, consumedDeltaPx = -48f))
            assertEquals(252.dp, motion.viewportHeight.value)
            assertEquals(0.2f, motion.progress.value, 0.001f)
            Snapshot.sendApplyNotifications()
            runCurrent()
            clock.sendFrame(400_000_000L)
            runCurrent()
            assertEquals(252.dp, motion.viewportHeight.value)
        }
    }

    private suspend fun TestScope.withMotion(
        block: suspend (InlinePortraitPlayerCollapseState, InlinePlayerCollapseMotion, BroadcastFrameClock) -> Unit,
    ) {
        val recomposer = Recomposer(coroutineContext)
        val composition = Composition(UnitApplier(), recomposer)
        // Recomposer 内部自建 BroadcastFrameClock 并挂进 effectCoroutineContext，外部传进去的时钟
        // 会被同键替换掉，所以要取它自己挂上去的那一个。
        val clock = recomposer.effectCoroutineContext[MonotonicFrameClock] as BroadcastFrameClock
        val state = InlinePortraitPlayerCollapseState()
        lateinit var motion: InlinePlayerCollapseMotion
        try {
            composition.setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    motion = rememberInlinePlayerCollapseMotion(
                        collapseState = state,
                        expandedHeight = 300.dp,
                        collapseRangePx = 240f,
                        compactForCommentTab = false,
                        hidePausedPlayerForComments = false,
                        isPortraitFullscreen = false,
                        expandForSharedReturn = false,
                        durationMillis = 300,
                    )
                }
            }
            runCurrent()
            block(state, motion, clock)
        } finally {
            composition.dispose()
            recomposer.cancel()
        }
    }

    private class UnitApplier : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) = Unit
        override fun insertBottomUp(index: Int, instance: Unit) = Unit
        override fun remove(index: Int, count: Int) = Unit
        override fun move(from: Int, to: Int, count: Int) = Unit
        override fun onClear() = Unit
    }
}
