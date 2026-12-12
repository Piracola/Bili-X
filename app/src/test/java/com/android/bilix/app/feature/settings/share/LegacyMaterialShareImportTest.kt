package com.android.bilix.app.feature.settings.share

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.store.settingsDataStore
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 旧分享文件里的三个材质键换算成统一材质档位。
 *
 * 三键全关也是文件主人的明确选择（无特效节能），不能当成没带材质信息就跳过；
 * 旧键本身不再写回存储，免得下次读出来又覆盖新档位。
 * 设置库是进程级单例：每个用例开头先 clear()。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class LegacyMaterialShareImportTest {

    @Test
    fun legacyFileWithAllMaterialFlagsOff_mapsToSolidTier() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        val result = SettingsManager.applyShareableSettingsSnapshot(
            context = context,
            settings = mapOf(
                "header_blur_enabled" to JsonPrimitive(false),
                "bottom_bar_blur_enabled" to JsonPrimitive(false),
                "android_native_liquid_glass_enabled" to JsonPrimitive(false),
            ),
        )

        val preferences = context.settingsDataStore.data.first()
        assertEquals(2, preferences[intPreferencesKey("app_chrome_material")])
        assertNull(preferences[booleanPreferencesKey("header_blur_enabled")])
        assertNull(preferences[booleanPreferencesKey("bottom_bar_blur_enabled")])
        assertNull(preferences[booleanPreferencesKey("android_native_liquid_glass_enabled")])
        assertEquals(listOf("app_chrome_material"), result.appliedKeys)
    }

    @Test
    fun legacyFileWithLiquidGlassOn_mapsToLiquidGlassTier() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        SettingsManager.applyShareableSettingsSnapshot(
            context = context,
            settings = mapOf(
                "header_blur_enabled" to JsonPrimitive(false),
                "android_native_liquid_glass_enabled" to JsonPrimitive(true),
            ),
        )

        val preferences = context.settingsDataStore.data.first()
        assertEquals(1, preferences[intPreferencesKey("app_chrome_material")])
    }

    @Test
    fun legacyFileWithHeaderBlurOn_mapsToBlurTier() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        SettingsManager.applyShareableSettingsSnapshot(
            context = context,
            settings = mapOf(
                "header_blur_enabled" to JsonPrimitive(true),
            ),
        )

        val preferences = context.settingsDataStore.data.first()
        assertEquals(0, preferences[intPreferencesKey("app_chrome_material")])
    }

    @Test
    fun fileWithoutMaterialKeys_keepsLocalTier() = runTest {
        val context = testContext()
        context.settingsDataStore.edit {
            it.clear()
            it[intPreferencesKey("app_chrome_material")] = 0
        }

        SettingsManager.applyShareableSettingsSnapshot(
            context = context,
            settings = mapOf(
                "bottom_bar_floating" to JsonPrimitive(true),
            ),
        )

        val preferences = context.settingsDataStore.data.first()
        // 没有材质信息就不动本地档位。
        assertEquals(0, preferences[intPreferencesKey("app_chrome_material")])
    }

    @Test
    fun fileWithGlassTierOnSupportedDevice_keepsGlassTier() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        SettingsManager.applyShareableSettingsSnapshot(
            context = context,
            settings = mapOf("app_chrome_material" to JsonPrimitive(1)),
        )

        val preferences = context.settingsDataStore.data.first()
        assertEquals(1, preferences[intPreferencesKey("app_chrome_material")])
    }

    @Test
    fun fileWithGlassTierOnUnsupportedDevice_fallsBackToBlurTier() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        SettingsManager.applyShareableSettingsSnapshot(
            context = context,
            settings = mapOf("app_chrome_material" to JsonPrimitive(1)),
            // 机型不支持原生液态玻璃：导入时按磨砂档落盘，导入结果与实际效果一致。
            liquidGlassSupported = false,
        )

        val preferences = context.settingsDataStore.data.first()
        assertEquals(0, preferences[intPreferencesKey("app_chrome_material")])
    }

    companion object {
        private val testFilesDir: File by lazy { Files.createTempDirectory("legacy-material-share").toFile() }

        private fun testContext(): Context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = testFilesDir
        }
    }
}
