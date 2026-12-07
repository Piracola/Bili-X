package com.android.bilix.app.feature.settings.share

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.android.bilix.app.core.store.ContentDisplayPreferences
import com.android.bilix.app.core.store.KEY_THEME_SELECTION
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.store.UpdateHighlightsStore
import com.android.bilix.app.core.store.ensureThemeSelectionMigrated
import com.android.bilix.app.core.store.navigation.NavigationSettingsStore
import com.android.bilix.app.core.store.settingsDataStore
import com.android.bilix.app.core.theme.AppUiStyle
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 首启档案门控：只有「启动期迁移键」的存储仍算全新安装；
 * 用户改过任何设置、或在档案写入前落了选择，档案都必须整体跳过。
 * 设置库是进程级单例，与其它测试类共用同一个文件：用库的用例开头先 clear()。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class BundledDefaultFreshStoreTest {

    private val profileJson: String by lazy {
        sequenceOf(
            File("src/main/assets/default_settings_profile.json"),
            File("app/src/main/assets/default_settings_profile.json"),
        ).first { it.isFile }.readText()
    }

    private val profileSettings: Map<String, JsonElement> by lazy {
        flattenSettingsShareSections(
            Json.decodeFromString(SettingsShareProfile.serializer(), profileJson).sections
        )
    }

    @Test
    fun emptyStore_isFresh() {
        assertTrue(isFreshSettingsStore(mutablePreferencesOf(), profileSettings))
    }

    @Test
    fun startupMigrationKeysOnly_isStillFresh() {
        val preferences = mutablePreferencesOf(
            KEY_THEME_SELECTION to AppUiStyle.MATERIAL3.name,
            booleanPreferencesKey("listen_video_bottom_tab_migration_complete") to true,
        )

        assertTrue(isFreshSettingsStore(preferences, profileSettings))
    }

    @Test
    fun themeChangedByUser_isNotFresh() {
        val preferences = mutablePreferencesOf(KEY_THEME_SELECTION to AppUiStyle.MIUIX.name)

        assertFalse(isFreshSettingsStore(preferences, profileSettings))
    }

    @Test
    fun anyUserSetting_isNotFresh() {
        val preferences = mutablePreferencesOf(booleanPreferencesKey("bottom_bar_floating") to true)

        assertFalse(isFreshSettingsStore(preferences, profileSettings))
    }

    /** 漂移守卫：真实的两个启动期迁移跑在空存储上，写出的键必须仍被门控当成新装。 */
    @Test
    fun realStartupMigrationsOnEmptyStore_stayWithinWhitelist() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        ensureThemeSelectionMigrated(
            context,
            intPreferencesKey("ui_preset"),
            intPreferencesKey("android_native_variant_v1"),
        )
        NavigationSettingsStore.ensureListenVideoBottomTabMigration(context)
        ContentDisplayPreferences.keepRecommend(context).first()
        UpdateHighlightsStore.prepare(context, currentVersion = 1, existingInstall = false)

        val preferences = context.settingsDataStore.data.first()
        assertTrue(
            "启动期迁移写出了门控不认识的键：${preferences.asMap().keys.map { it.name }}",
            isFreshSettingsStore(preferences, profileSettings)
        )
    }

    @Test
    fun guardRejects_nothingIsWritten() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        val result = SettingsManager.applyShareableSettingsSnapshot(
            context = context,
            settings = profileSettings,
            applyOnlyIf = { false },
        )

        assertTrue(result.appliedKeys.isEmpty())
        assertTrue(context.settingsDataStore.data.first().asMap().isEmpty())
    }

    @Test
    fun userChoiceBeforeApply_isPreserved() = runTest {
        val context = testContext()
        context.settingsDataStore.edit {
            it.clear()
            it[booleanPreferencesKey("bottom_bar_floating")] = true
        }

        var freshInstall = false
        SettingsManager.applyShareableSettingsSnapshot(
            context = context,
            settings = profileSettings,
            applyOnlyIf = { preferences ->
                freshInstall = isFreshSettingsStore(preferences, profileSettings)
                freshInstall
            },
        )

        assertFalse(freshInstall)
        val preferences = context.settingsDataStore.data.first()
        assertEquals(true, preferences[booleanPreferencesKey("bottom_bar_floating")])
        assertNull(preferences[booleanPreferencesKey("android_native_liquid_glass_enabled")])
    }

    @Test
    fun freshStore_appliesProfileInsideTransaction() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }

        var freshInstall = false
        SettingsManager.applyShareableSettingsSnapshot(
            context = context,
            settings = profileSettings,
            applyOnlyIf = { preferences ->
                freshInstall = isFreshSettingsStore(preferences, profileSettings)
                freshInstall
            },
        )

        assertTrue(freshInstall)
        val preferences = context.settingsDataStore.data.first()
        assertEquals(false, preferences[booleanPreferencesKey("android_native_liquid_glass_enabled")])
        assertEquals(AppUiStyle.MATERIAL3.name, preferences[KEY_THEME_SELECTION])

        // 反过来的顺序：档案先落、启动期迁移后跑，迁移不能覆盖档案写下的值。
        ensureThemeSelectionMigrated(
            context,
            intPreferencesKey("ui_preset"),
            intPreferencesKey("android_native_variant_v1"),
        )
        NavigationSettingsStore.ensureListenVideoBottomTabMigration(context)

        val afterMigrations = context.settingsDataStore.data.first()
        assertEquals(AppUiStyle.MATERIAL3.name, afterMigrations[KEY_THEME_SELECTION])
        assertEquals(
            "HOME,DYNAMIC,HISTORY,LISTEN_VIDEO,PROFILE",
            afterMigrations[stringPreferencesKey("bottom_bar_order")]
        )
        assertEquals(
            "HOME,DYNAMIC,HISTORY,LISTEN_VIDEO,PROFILE",
            afterMigrations[stringPreferencesKey("bottom_bar_visible_tabs")]
        )
    }

    /** 一次性标记：档案被跳过时也要写，否则每次启动都会重跑一遍判定。 */
    @Test
    fun userSettingsPresent_skipsBundledDefault_butStillWritesMarker() = runTest {
        val context = testContext()
        context.settingsDataStore.edit {
            it.clear()
            it[booleanPreferencesKey("bottom_bar_floating")] = true
        }
        clearBundledDefaultMarker(context)

        val applied = SettingsShareService(context) { profileJson }
            .applyBundledDefaultIfNeeded()
            .getOrThrow()

        assertFalse(applied)
        assertTrue(SettingsShareService.hasBundledDefaultMarker(context))
        val preferences = context.settingsDataStore.data.first()
        assertEquals(true, preferences[booleanPreferencesKey("bottom_bar_floating")])
        assertNull(preferences[booleanPreferencesKey("android_native_liquid_glass_enabled")])
    }

    @Test
    fun freshStore_appliesBundledDefault_andWritesMarker() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }
        clearBundledDefaultMarker(context)

        val applied = SettingsShareService(context) { profileJson }
            .applyBundledDefaultIfNeeded()
            .getOrThrow()

        assertTrue(applied)
        assertTrue(SettingsShareService.hasBundledDefaultMarker(context))
        val preferences = context.settingsDataStore.data.first()
        assertEquals(false, preferences[booleanPreferencesKey("android_native_liquid_glass_enabled")])
        assertEquals(AppUiStyle.MATERIAL3.name, preferences[KEY_THEME_SELECTION])
    }

    @Test
    fun markerAlreadySet_skipsWithoutReadingProfile() = runTest {
        val context = testContext()
        context.settingsDataStore.edit { it.clear() }
        context.getSharedPreferences(MARKER_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(MARKER_KEY, true).commit()

        val applied = SettingsShareService(context) { error("标记已存在时不应再读档案") }
            .applyBundledDefaultIfNeeded()
            .getOrThrow()

        assertFalse(applied)
        assertTrue(context.settingsDataStore.data.first().asMap().isEmpty())
    }

    companion object {
        // SettingsShareService 里的同名常量是文件私有的，测试只能按名字访问。
        private const val MARKER_PREFS = "settings_profile_defaults"
        private const val MARKER_KEY = "bundled_default_applied_v1"

        private val testFilesDir: File by lazy { Files.createTempDirectory("bundled-default-fresh").toFile() }

        private fun testContext(): Context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = testFilesDir
        }

        private fun clearBundledDefaultMarker(context: Context) {
            context.getSharedPreferences(MARKER_PREFS, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }
}
