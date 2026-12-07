package com.android.bilix.app.core.store

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 玻璃总开关默认值：空存储时首页映射、设置页读取、主题层、首帧兜底四处都必须是平面；
 * 显式存过 true 的用户不受影响。
 * 设置库是进程级单例，与其它测试类共用同一个文件：用库的用例开头先 clear()。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class LiquidGlassMasterDefaultTest {

    @Test
    fun emptyStore_resolvesToFlatEverywhere() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        assertFalse(mapHomeSettingsFromPreferences(mutablePreferencesOf()).androidNativeLiquidGlassEnabled)
        assertFalse(SettingsManager.getAndroidNativeLiquidGlassEnabled(context).first())
        assertFalse(SettingsManager.getAppThemeConfig(context).first().liquidGlassEnabled)
        assertFalse(SettingsManager.DEFAULT_INITIAL_APP_THEME_CONFIG.liquidGlassEnabled)
    }

    @Test
    fun explicitTrue_staysGlassEverywhere() = runTest {
        val context = testContext()
        val masterKey = booleanPreferencesKey("android_native_liquid_glass_enabled")
        context.settingsDataStore.edit {
            it.clear()
            it[masterKey] = true
        }

        assertTrue(
            mapHomeSettingsFromPreferences(mutablePreferencesOf(masterKey to true))
                .androidNativeLiquidGlassEnabled
        )
        assertTrue(SettingsManager.getAndroidNativeLiquidGlassEnabled(context).first())
        assertTrue(SettingsManager.getAppThemeConfig(context).first().liquidGlassEnabled)
    }

    /** 老用户从没碰过总开关：库里有别的键，首页映射 / getter / 主题层也必须是平面（玻璃从开变关是本批的可见变化）。 */
    @Test
    fun legacyStoreWithoutMasterKey_resolvesToFlat() = runTest {
        val context = testContext()
        context.settingsDataStore.edit {
            it.clear()
            it[booleanPreferencesKey("bottom_bar_floating")] = true
            it[booleanPreferencesKey("header_blur_enabled")] = true
            it[intPreferencesKey("home_visual_defaults_version")] = 4
        }

        val preferences = context.settingsDataStore.data.first()
        assertFalse(mapHomeSettingsFromPreferences(preferences).androidNativeLiquidGlassEnabled)
        assertFalse(SettingsManager.getAndroidNativeLiquidGlassEnabled(context).first())
        assertFalse(SettingsManager.getAppThemeConfig(context).first().liquidGlassEnabled)
    }

    companion object {
        private val testFilesDir: File by lazy { Files.createTempDirectory("liquid-glass-default").toFile() }

        private fun testContext(): Context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = testFilesDir
        }
    }
}
