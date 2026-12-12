package com.android.bilix.app.core.store

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 升级迁移收窄：ensureHomeVisualDefaults 只推进版本标记，
 * 不再替用户把从没写过的键写成旧的 true；显式选过的值原样保留。
 * 设置库是进程级单例，与其它测试类共用同一个文件：用库的用例开头先 clear()。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class HomeVisualDefaultsMigrationTest {

    @Test
    fun legacyStore_doesNotForceOldTrueValues() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        SettingsManager.ensureHomeVisualDefaults(context)

        val preferences = context.settingsDataStore.data.first()
        listOf(
            "bottom_bar_floating",
            "liquid_glass_enabled",
            "bottom_bar_liquid_glass_enabled",
            "top_bar_liquid_glass_enabled",
            "home_search_liquid_glass_enabled",
            "header_blur_enabled",
            "bottom_bar_order",
            "bottom_bar_visible_tabs",
        ).forEach { name ->
            assertFalse(
                "不该替用户写入 $name",
                preferences.asMap().keys.any { it.name == name }
            )
        }
        assertEquals(4, preferences[intPreferencesKey("home_visual_defaults_version")])
        assertEquals(true, preferences[booleanPreferencesKey("navigation_icon_cross_scale_enabled")])
        // 材质并轨：旧键清空，空库推导出无特效节能并落盘。
        assertEquals(
            AppChromeMaterialSetting.SOLID.value,
            preferences[intPreferencesKey("app_chrome_material")]
        )
    }

    /**
     * 预置值必须与被删掉的强制写入值相反，否则把强制写回 ensureHomeVisualDefaults 也测不出来。
     */
    @Test
    fun explicitUserChoices_arePreserved() = runTest {
        val context = testContext()
        context.settingsDataStore.edit {
            it.clear()
            it[booleanPreferencesKey("bottom_bar_floating")] = false
            it[booleanPreferencesKey("liquid_glass_enabled")] = false
            it[booleanPreferencesKey("bottom_bar_liquid_glass_enabled")] = false
            it[booleanPreferencesKey("top_bar_liquid_glass_enabled")] = false
            it[booleanPreferencesKey("home_search_liquid_glass_enabled")] = false
            it[booleanPreferencesKey("header_blur_enabled")] = false
            it[stringPreferencesKey("bottom_bar_order")] = "PROFILE,HOME,DYNAMIC,HISTORY,LISTEN_VIDEO"
            it[stringPreferencesKey("bottom_bar_visible_tabs")] = "HOME,DYNAMIC"
            it[booleanPreferencesKey("android_native_liquid_glass_enabled")] = true
        }

        SettingsManager.ensureHomeVisualDefaults(context)

        val preferences = context.settingsDataStore.data.first()
        assertEquals(false, preferences[booleanPreferencesKey("bottom_bar_floating")])
        // 分区玻璃键已删：写入旧库的值应保持原样，不得被迁移回写。
        assertEquals(false, preferences[booleanPreferencesKey("liquid_glass_enabled")])
        assertEquals(false, preferences[booleanPreferencesKey("bottom_bar_liquid_glass_enabled")])
        assertEquals(false, preferences[booleanPreferencesKey("top_bar_liquid_glass_enabled")])
        assertEquals(false, preferences[booleanPreferencesKey("home_search_liquid_glass_enabled")])

        // 旧材质键已并入统一档位：迁移后清空，档位按旧的全局液态玻璃选择落盘。
        assertNull(preferences[booleanPreferencesKey("header_blur_enabled")])
        assertNull(preferences[booleanPreferencesKey("android_native_liquid_glass_enabled")])
        assertEquals(
            AppChromeMaterialSetting.LIQUID_GLASS.value,
            preferences[intPreferencesKey("app_chrome_material")]
        )
        assertEquals(
            "PROFILE,HOME,DYNAMIC,HISTORY,LISTEN_VIDEO",
            preferences[stringPreferencesKey("bottom_bar_order")],
        )
        assertEquals("HOME,DYNAMIC", preferences[stringPreferencesKey("bottom_bar_visible_tabs")])
    }

    @Test
    fun alreadyMigratedStore_isNotTouched() = runTest {
        val context = testContext()
        context.settingsDataStore.edit {
            it.clear()
            it[intPreferencesKey("home_visual_defaults_version")] = 4
        }

        SettingsManager.ensureHomeVisualDefaults(context)

        val preferences = context.settingsDataStore.data.first()
        assertNull(preferences[booleanPreferencesKey("navigation_icon_cross_scale_enabled")])
        assertEquals(4, preferences[intPreferencesKey("home_visual_defaults_version")])
    }

    /** 首帧兜底必须与实际读取一致：迁移不再强制写 header_blur_enabled 之后，首屏不能先模糊再跳回平面。 */
    @Test
    fun firstFrameFallback_matchesResolvedHeaderBlur() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        SettingsManager.ensureHomeVisualDefaults(context)

        assertEquals(
            "首帧兜底与实际读取不一致",
            SettingsManager.DEFAULT_INITIAL_APP_THEME_CONFIG.headerBlurEnabled,
            SettingsManager.getAppThemeConfig(context).first().headerBlurEnabled,
        )
    }

    companion object {
        private val testFilesDir: File by lazy { Files.createTempDirectory("home-visual-defaults").toFile() }

        private fun testContext(): Context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = testFilesDir
        }
    }
}
