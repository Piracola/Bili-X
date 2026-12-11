package com.android.bilix.app.feature.settings.share

import com.android.bilix.app.core.store.SettingsManager
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsSharePolicyTest {

    @Test
    fun exportProfile_onlyIncludesAllowlistedKeysInGroupedSections() {
        val profile = buildSettingsShareProfile(
            profileName = "我的设置",
            appVersion = "6.8.2",
            exportedAtIso = "2026-03-07T13:00:00Z",
            rawSettings = mapOf(
                "ui_preset" to JsonPrimitive(1),
                "android_native_variant_v1" to JsonPrimitive(1),
                "app_language_v1" to JsonPrimitive(3),
                "theme_mode_v2" to JsonPrimitive(2),
                "dark_theme_style_v1" to JsonPrimitive(1),
                "click_to_play" to JsonPrimitive(true),
                "download_path" to JsonPrimitive("/storage/emulated/0/Download/BiliX")
            ),
            definitions = listOf(
                SettingsShareEntryDefinition(
                    storageKey = "ui_preset",
                    section = SettingsShareSection.APPEARANCE
                ),
                SettingsShareEntryDefinition(
                    storageKey = "android_native_variant_v1",
                    section = SettingsShareSection.APPEARANCE
                ),
                SettingsShareEntryDefinition(
                    storageKey = "app_language_v1",
                    section = SettingsShareSection.APPEARANCE
                ),
                SettingsShareEntryDefinition(
                    storageKey = "theme_mode_v2",
                    section = SettingsShareSection.APPEARANCE
                ),
                SettingsShareEntryDefinition(
                    storageKey = "dark_theme_style_v1",
                    section = SettingsShareSection.APPEARANCE
                ),
                SettingsShareEntryDefinition(
                    storageKey = "click_to_play",
                    section = SettingsShareSection.PLAYBACK
                )
            )
        )

        assertEquals("我的设置", profile.profileName)
        assertEquals(JsonPrimitive(1), profile.sections.appearance["ui_preset"])
        assertEquals(
            JsonPrimitive(1),
            profile.sections.appearance["android_native_variant_v1"]
        )
        assertEquals(JsonPrimitive(3), profile.sections.appearance["app_language_v1"])
        assertEquals(JsonPrimitive(2), profile.sections.appearance["theme_mode_v2"])
        assertEquals(JsonPrimitive(1), profile.sections.appearance["dark_theme_style_v1"])
        assertEquals(JsonPrimitive(true), profile.sections.playback["click_to_play"])
        assertFalse(profile.sections.appearance.containsKey("download_path"))
        assertTrue(profile.sections.gesture.isEmpty())
    }

    @Test
    fun importPreview_marksNonAllowlistedKeysAsSkipped() {
        val preview = resolveSettingsShareImportPreview(
            profile = SettingsShareProfile(
                profileName = "社群推荐配置",
                appVersion = "6.8.2",
                exportedAtIso = "2026-03-07T13:00:00Z",
                sections = SettingsShareSections(
                    appearance = mapOf(
                        "theme_mode_v2" to JsonPrimitive(1),
                        "ui_preset" to JsonPrimitive(1),
                        "android_native_variant_v1" to JsonPrimitive(1)
                    ),
                    playback = mapOf("download_path" to JsonPrimitive("/secret/path"))
                )
            ),
            definitions = listOf(
                SettingsShareEntryDefinition(
                    storageKey = "theme_mode_v2",
                    section = SettingsShareSection.APPEARANCE
                ),
                SettingsShareEntryDefinition(
                    storageKey = "ui_preset",
                    section = SettingsShareSection.APPEARANCE
                ),
                SettingsShareEntryDefinition(
                    storageKey = "android_native_variant_v1",
                    section = SettingsShareSection.APPEARANCE
                )
            )
        )

        assertEquals("社群推荐配置", preview.profileName)
        assertEquals(listOf(SettingsShareSection.APPEARANCE), preview.importableSections)
        assertTrue(preview.skippedKeys.contains("download_path"))
        assertFalse(preview.skippedKeys.contains("ui_preset"))
        assertFalse(preview.skippedKeys.contains("android_native_variant_v1"))
    }

    @Test
    fun shareFileName_containsVersionAndUtcTimestamp() {
        assertEquals(
            "bilipai-settings-6.8.2-20260307-130000.json",
            buildSettingsShareFileName(
                appVersion = "6.8.2",
                epochMs = 1_772_888_400_000L
            )
        )
    }

    @Test
    fun filterSettingsShareSections_keepsOnlyRequestedKeysAcrossSections() {
        val sections = SettingsShareSections(
            appearance = mapOf(
                "liquid_glass_progress" to JsonPrimitive(0.5f),
                "theme_mode" to JsonPrimitive(2),
            ),
            playback = mapOf("click_to_play" to JsonPrimitive(true)),
            navigation = mapOf("bottom_glass" to JsonPrimitive(true)),
        )

        val filtered = filterSettingsShareSections(
            sections = sections,
            allowedKeys = setOf("liquid_glass_progress", "bottom_glass"),
        )

        assertEquals(
            mapOf("liquid_glass_progress" to JsonPrimitive(0.5f)),
            filtered.appearance,
        )
        assertEquals(mapOf("bottom_glass" to JsonPrimitive(true)), filtered.navigation)
        assertTrue(filtered.playback.isEmpty())
    }

    @Test
    fun exportProfile_canAttachDeviceDebugSnapshot() {
        val debug = buildSettingsShareDeviceDebugInfo(
            androidSdkInt = 35,
            androidRelease = "15",
            securityPatch = "2025-01-01",
            manufacturer = "vivo",
            brand = "vivo",
            model = "V200",
            device = "device",
            product = "product",
            hardware = "qcom",
            displayId = "PQ3A",
            widthPixels = 1216,
            heightPixels = 2640,
            density = 3.0f,
            densityDpi = 480,
            scaledDensity = 3.0f,
            xdpi = 480f,
            ydpi = 480f,
            widthDp = 405f,
            heightDp = 880f,
            smallestWidthDp = 405,
            fontScale = 1.0f,
            uiModeNight = true,
            appVersionName = "0.1.0",
            appVersionCode = 1L,
        )
        val profile = buildSettingsShareProfile(
            profileName = "调试包",
            appVersion = "0.1.0",
            exportedAtIso = "2026-08-05T00:00:00Z",
            rawSettings = mapOf("ui_preset" to JsonPrimitive(1)),
            definitions = listOf(
                SettingsShareEntryDefinition(
                    storageKey = "ui_preset",
                    section = SettingsShareSection.APPEARANCE,
                )
            ),
            deviceDebug = debug,
        )
        assertEquals("vivo", profile.deviceDebug?.manufacturer)
        assertEquals(1216, profile.deviceDebug?.widthPixels)
    }

    @Test
    fun shareableAppearanceKeys_excludeRetiredThemeSelectionKeys() {
        val appearanceKeys = SettingsManager.getShareableSettingsEntryDefinitions()
            .filter { it.section == SettingsShareSection.APPEARANCE }
            .mapTo(mutableSetOf()) { it.storageKey }

        // 主题选择入口已撤掉：主题键不再参与分享，避免导入时重新生成旧键。
        assertFalse("theme_selection_v1" in appearanceKeys)
        assertFalse("ui_preset" in appearanceKeys)
        assertFalse("android_native_variant_v1" in appearanceKeys)
    }

    @Test
    fun importPreview_ordersSectionsByDefinitionAndSortsSkippedKeysAcrossSections() {
        val preview = resolveSettingsShareImportPreview(
            profile = SettingsShareProfile(
                profileName = "跨分区配置",
                appVersion = "6.8.2",
                exportedAtIso = "2026-03-07T13:00:00Z",
                sections = SettingsShareSections(
                    // 故意把播放键放进外观分区、导航键放进播放分区：预览按定义表归类，不看包内摆放位置。
                    appearance = mapOf(
                        "click_to_play" to JsonPrimitive(true),
                        "z_unknown" to JsonPrimitive(1)
                    ),
                    playback = mapOf(
                        "bottom_glass" to JsonPrimitive(true),
                        "a_unknown" to JsonPrimitive(1)
                    ),
                    navigation = mapOf(
                        "theme_mode_v2" to JsonPrimitive(2),
                        "m_unknown" to JsonPrimitive(1)
                    )
                )
            ),
            definitions = listOf(
                // 定义顺序与包内分区顺序相反，并重复一个导航定义：结果应按定义顺序出现且不重复。
                SettingsShareEntryDefinition(
                    storageKey = "bottom_glass",
                    section = SettingsShareSection.NAVIGATION
                ),
                SettingsShareEntryDefinition(
                    storageKey = "click_to_play",
                    section = SettingsShareSection.PLAYBACK
                ),
                SettingsShareEntryDefinition(
                    storageKey = "theme_mode_v2",
                    section = SettingsShareSection.APPEARANCE
                ),
                SettingsShareEntryDefinition(
                    storageKey = "bottom_glass",
                    section = SettingsShareSection.NAVIGATION
                )
            )
        )

        assertEquals(
            listOf(
                SettingsShareSection.NAVIGATION,
                SettingsShareSection.PLAYBACK,
                SettingsShareSection.APPEARANCE
            ),
            preview.importableSections
        )
        assertEquals(listOf("a_unknown", "m_unknown", "z_unknown"), preview.skippedKeys)
    }
}
