package com.android.bilix.app.feature.video.ui.components

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import com.android.bilix.app.core.store.SettingsManager
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 「视频内互动提示」开关的落库行为。
 *
 * 开关显示的是「互动提示是否显示」，存储的是「是否隐藏互动提示」，两者方向相反。
 * 面板自己落库，所以拨动之后：存储里必须读回同一个值，回传给宿主的值也必须与之一致；
 * 否则播放器的本地状态和存储会各说各话，开关看起来就是「点了没反应」。
 *
 * 设置库是进程级单例，所有测试类共用同一个文件；这里每条用例都先写后读，不依赖用例先后顺序。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class DanmakuHideInteractiveCommandsToggleTest {

    private val context: Context get() = testContext()

    @Test
    fun toggleToOff_persistsHiddenValueAndHostGetsSameValue() = runTest {
        val toggleChecked = false
        // 面板把同一个值回传给宿主，也把同一个值写进存储。
        val hideValue = danmakuHideValueForToggle(toggleChecked)
        persistDanmakuHideInteractiveCommands(context, hideValue)

        assertEquals("开关拨到关 = 不显示互动提示 = 隐藏", true, hideValue)
        val stored = SettingsManager.getDanmakuSettings(context).first().hideInteractiveCommands
        assertTrue("存储里应记为隐藏互动提示", stored)
        assertEquals("落库值必须与回传宿主的值一致", hideValue, stored)
        assertFalse("存储为隐藏时开关应显示为关", danmakuToggleCheckedForHideValue(stored))
    }

    @Test
    fun toggleToOn_persistsShownValueAndHostGetsSameValue() = runTest {
        val toggleChecked = true
        val hideValue = danmakuHideValueForToggle(toggleChecked)
        persistDanmakuHideInteractiveCommands(context, hideValue)

        assertEquals("开关拨到开 = 显示互动提示 = 不隐藏", false, hideValue)
        val stored = SettingsManager.getDanmakuSettings(context).first().hideInteractiveCommands
        assertFalse("存储里应记为不隐藏互动提示", stored)
        assertEquals("落库值必须与回传宿主的值一致", hideValue, stored)
        assertTrue("存储为不隐藏时开关应显示为开", danmakuToggleCheckedForHideValue(stored))
    }

    /** 连续两次拨动后，存储与开关状态必须跟着最后一次走，不能停在中间值。 */
    @Test
    fun twoToggles_endAtLastValue() = runTest {
        persistDanmakuHideInteractiveCommands(
            context,
            danmakuHideValueForToggle(toggleChecked = false),
        )
        persistDanmakuHideInteractiveCommands(
            context,
            danmakuHideValueForToggle(toggleChecked = true),
        )

        val stored = SettingsManager.getDanmakuSettings(context).first().hideInteractiveCommands
        assertFalse("最后一次拨到开 = 不隐藏", stored)
        assertTrue(danmakuToggleCheckedForHideValue(stored))
    }

    companion object {
        private val testFilesDir: File by lazy { Files.createTempDirectory("b25-danmaku-hide").toFile() }

        private fun testContext(): Context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = testFilesDir
        }
    }
}
