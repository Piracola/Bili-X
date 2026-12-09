package com.android.bilix.app.feature.video.player

import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.ExoPlayer
import com.android.bilix.app.core.lifecycle.BackgroundManager
import com.android.bilix.app.core.store.MultiProcessPreferences
import com.android.bilix.app.testutil.ParkedDispatcher
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import java.io.File
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class BackgroundPausedReleaseTest {
    @Test
    fun pauseInBackgroundReleasesAfterGracePeriodAndClearsResumeIntent() = runTest {
        withManager { fixture ->
            fixture.pause()
            runCurrent()
            assertFalse(getField(fixture.manager, "foregroundResumeIntent") as Boolean)
            advanceTimeBy(BACKGROUND_PAUSED_RELEASE_DELAY_MS - 1)
            runCurrent()
            verify(exactly = 0) { fixture.player.stop() }
            advanceTimeBy(1)
            runCurrent()
            verify(exactly = 1) { fixture.player.stop() }
            verify(atLeast = 1) { fixture.player.clearVideoSurface() }
            verify(exactly = 0) { fixture.player.clearMediaItems() }
            verify(exactly = 0) { fixture.player.play() }
        }
    }

    @Test
    fun resumingBeforeDeadlineCancelsIdleRelease() = runTest {
        withManager { fixture ->
            fixture.pause()
            runCurrent()
            advanceTimeBy(10_000)
            fixture.wantsPlayback = true
            fixture.listener.onPlayWhenReadyChanged(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            advanceTimeBy(BACKGROUND_PAUSED_RELEASE_DELAY_MS)
            runCurrent()
            verify(exactly = 0) { fixture.player.stop() }
        }
    }

    @Test
    fun resumeAfterIdleReleasePreparesMediaAndAllowsAnotherPauseRelease() = runTest {
        withManager { fixture ->
            fixture.pause()
            runCurrent()
            advanceTimeBy(BACKGROUND_PAUSED_RELEASE_DELAY_MS)
            runCurrent()
            fixture.wantsPlayback = true
            fixture.listener.onPlayWhenReadyChanged(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            verify(exactly = 1) { fixture.player.prepare() }
            fixture.playbackState = Player.STATE_READY
            fixture.wantsPlayback = false
            fixture.pause()
            runCurrent()
            advanceTimeBy(BACKGROUND_PAUSED_RELEASE_DELAY_MS)
            runCurrent()
            verify(exactly = 2) { fixture.player.stop() }
        }
    }

    @Test
    fun returningToForegroundCancelsIdleReleaseAndStaysPaused() = runTest {
        withManager { fixture ->
            fixture.pause()
            runCurrent()
            every { BackgroundManager.isInBackground } returns false
            fixture.manager.onEnterForeground()
            advanceTimeBy(BACKGROUND_PAUSED_RELEASE_DELAY_MS)
            runCurrent()
            verify(exactly = 0) { fixture.player.stop() }
            verify(exactly = 0) { fixture.player.play() }
        }
    }

    @Test
    fun playerReplacementDoesNotStopDepartingOrNewPlayer() = runTest {
        withManager { fixture ->
            fixture.pause()
            runCurrent()
            val replacement = mockk<ExoPlayer>(relaxed = true)
            setPlayerState(fixture.manager, "_externalPlayer", replacement)
            advanceTimeBy(BACKGROUND_PAUSED_RELEASE_DELAY_MS)
            runCurrent()
            verify(exactly = 0) { fixture.player.stop() }
            verify(exactly = 0) { replacement.stop() }
        }
    }

    @Test
    fun enteringPipDuringGracePeriodPreservesPausedVideo() = runTest {
        withManager { fixture ->
            fixture.pause()
            runCurrent()
            setState(fixture.manager, "isSystemPipActive", true)
            advanceTimeBy(BACKGROUND_PAUSED_RELEASE_DELAY_MS)
            runCurrent()
            verify(exactly = 0) { fixture.player.stop() }
        }
    }

    @Test
    fun audioFocusPauseDoesNotScheduleUserIdleRelease() = runTest {
        withManager { fixture ->
            fixture.listener.onPlayWhenReadyChanged(false, Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS)
            advanceTimeBy(BACKGROUND_PAUSED_RELEASE_DELAY_MS)
            runCurrent()
            verify(exactly = 0) { fixture.player.stop() }
        }
    }

    private class Fixture(val manager: MiniPlayerManager, val player: ExoPlayer) {
        var wantsPlayback = false
        var playbackState = Player.STATE_READY
        val listener = getField(manager, "playerListener") as Player.Listener
        fun pause() = listener.onPlayWhenReadyChanged(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
    }

    private fun TestScope.withManager(block: (Fixture) -> Unit) {
        // 管理器的 scope 必须挂在同一个虚拟时间调度器上，空闲释放的延迟任务才会被 advanceTimeBy 驱动；
        // 全局隔离扩展装的是丢弃任务的停放调度器，这里按用例临时换掉。
        // try 从换掉全局之后就开始：装配段抛异常时，主线程与全局调度器也必须还原，否则会漏到后续测试类。
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        MiniPlayerManagerScope.dispatcher = testDispatcher
        var created: MiniPlayerManager? = null
        try {
            mockkStatic(ContextCompat::class)
            every { ContextCompat.registerReceiver(any(), any(), any(), any()) } returns null
            mockkStatic(AppWidgetManager::class)
            val widgetManager = mockk<AppWidgetManager>(relaxed = true)
            every { AppWidgetManager.getInstance(any()) } returns widgetManager
            every { widgetManager.getAppWidgetIds(any()) } returns intArrayOf()
            mockkObject(BackgroundManager)
            every { BackgroundManager.isInBackground } returns true
            // 真实 DataStore 在 JVM 单测里会在收尾后抛异步异常，污染同一 JVM 的下一个测试类；这里给空内存桩。
            mockkObject(MultiProcessPreferences)
            val prefsStore = mockk<DataStore<Preferences>>()
            every { prefsStore.data } returns flowOf(emptyPreferences())
            every { MultiProcessPreferences.get(any(), any(), any()) } returns prefsStore
            val context = mockk<Context>(relaxed = true)
            val filesDir = File(System.getProperty("java.io.tmpdir")
                ?: ".", "bilipai-bg-paused-release").apply { mkdirs() }
            every { context.applicationContext } returns context
            every { context.filesDir } returns filesDir
            every { context.getSystemService(Context.NOTIFICATION_SERVICE) } returns mockk<NotificationManager>(relaxed = true)
            every { context.startService(any()) } returns ComponentName("com.android.bilix.app", "PlaybackService")
            val constructor = MiniPlayerManager::class.java.getDeclaredConstructor(Context::class.java)
            constructor.isAccessible = true
            val manager = constructor.newInstance(context)
            created = manager
            // init 里的四条设置流订阅会去读真实 DataStore，而那条单例的 appContext 来自别的测试类，
            // 全量顺序下它的 filesDir 为空会直接空指针。本用例只关心空闲释放定时器，先把这些订阅取消掉；
            // 此时它们还排在这个测试调度器上没执行，取消后不会再碰存储。
            (getField(manager, "scope") as CoroutineScope).coroutineContext[Job]?.cancelChildren()
            val player = mockk<ExoPlayer>(relaxed = true)
            val fixture = Fixture(manager, player)
            every { player.playWhenReady } answers { fixture.wantsPlayback }
            every { player.isPlaying } returns false
            every { player.mediaItemCount } returns 1
            every { player.playbackState } answers { fixture.playbackState }
            every { player.stop() } answers { fixture.playbackState = Player.STATE_IDLE }
            every { player.trackSelectionParameters } returns TrackSelectionParameters.DEFAULT_WITHOUT_CONTEXT
            setPlayerState(manager, "_externalPlayer", player)
            setField(manager, "backgroundOptimizationPlayer", player)
            setField(manager, "isLowMemoryMode", true)
            setField(manager, "foregroundResumeIntent", true)
            setState(manager, "isActive", true)
            block(fixture)
        } finally {
            // 先还原全局：release() 会 cancel scope 并碰播放器单例，不能让它挡住还原这一步。
            MiniPlayerManagerScope.dispatcher = ParkedDispatcher
            created?.let { manager ->
                runCatching { manager.release() }
                runCatching { BackgroundManager.removeListener(manager) }
            }
            unmockkAll()
            Dispatchers.resetMain()
        }
    }

    companion object {
        private fun getField(manager: MiniPlayerManager, name: String): Any? =
            MiniPlayerManager::class.java.getDeclaredField(name).apply { isAccessible = true }.get(manager)

        private fun setField(manager: MiniPlayerManager, name: String, value: Any) {
            MiniPlayerManager::class.java.getDeclaredField(name).apply { isAccessible = true }.set(manager, value)
        }

        @Suppress("UNCHECKED_CAST")
        private fun setState(manager: MiniPlayerManager, name: String, value: Boolean) {
            (getField(manager, "${name}\$delegate") as MutableState<Boolean>).value = value
        }

        @Suppress("UNCHECKED_CAST")
        private fun setPlayerState(manager: MiniPlayerManager, name: String, value: ExoPlayer) {
            (getField(manager, "${name}\$delegate") as MutableState<ExoPlayer?>).value = value
        }
    }
}
