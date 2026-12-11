package com.android.bilix.app.feature.video.ui.components

import android.app.Application
import androidx.datastore.preferences.core.clear
import androidx.datastore.preferences.core.edit
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.store.settingsDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 「视频内互动提示」开关的落库行为。
 *
 * 开关显示的是「互动提示是否显示」，存储的是「是否隐藏互动提示」，两者方向相反；
 * 面板自己落库（宿主回调没接上时开关曾变成哑开关），因此拨动后存储必须立刻能读回。
 * 设置库是进程级单例，与其它测试类共用同一个文件：用例开头先 clear()。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class DanmakuHideInteractiveCommandsToggleTest {

    private val context get() = RuntimeEnvironment.getApplication()

    private val toggle: DanmakuHideInteractiveCommandsToggle by lazy {
        DanmakuHideInteractiveCommandsToggle(context)
    }

    @Before
    fun clearStore() {
        runBlocking {
            context.settingsDataStore.edit { it.clear() }
        }
    }

    @Test
    fun toggleChecked_mapsToHiddenValueInOppositeDirection() {
        assertEquals(true, toggle.resolveHideValue(false))
        assertEquals(false, toggle.resolveHideValue(true))
    }

    @Test
    fun hiddenValue_mapsBackToToggleChecked() {
        assertEquals(true, toggle.resolveChecked(false))
        assertEquals(false, toggle.resolveChecked(true))
    }

    @Test
    fun persist_writesHiddenValueReadableByDanmakuSettings() = runTest {
        toggle.persist(false)

        val hidden = SettingsManager.getDanmakuSettings(context).first().hideInteractiveCommands
        assertTrue(hidden)
        assertFalse(toggle.resolveChecked(hidden))

        toggle.persist(true)

        val shown = SettingsManager.getDanmakuSettings(context).first().hideInteractiveCommands
        assertFalse(shown)
        assertTrue(toggle.resolveChecked(shown))
    }
}
