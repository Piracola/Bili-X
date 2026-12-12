package com.android.bilix.app.feature.settings.share

import com.android.bilix.app.core.store.HomeHeaderCollapseMode
import com.android.bilix.app.core.store.SettingsManager
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BundledDefaultSettingsProfileTest {
    private fun readProfile(): SettingsShareProfile {
        val asset = sequenceOf(
            File("src/main/assets/default_settings_profile.json"),
            File("app/src/main/assets/default_settings_profile.json"),
        ).first { it.isFile }
        return Json.decodeFromString(SettingsShareProfile.serializer(), asset.readText())
    }

    @Test
    fun bundledProfileHasNoSilentlySkippedSettings() {
        val profile = readProfile()
        val preview = resolveSettingsShareImportPreview(
            profile = profile,
            definitions = SettingsManager.getShareableSettingsEntryDefinitions(),
        )
        assertTrue(preview.skippedKeys.isEmpty(), "Unrecognized defaults: ${preview.skippedKeys}")
    }

    @Test
    fun bundledProfileUsesARegisteredHomeHeaderCollapseMode() {
        val raw = readProfile().sections.navigation["home_header_collapse_mode"]
        val value = (raw as? JsonPrimitive)?.content?.toIntOrNull()
        assertTrue(
            value == HomeHeaderCollapseMode.BOTH.value,
            "首装默认档案必须写入已登记的收起模式值，实际写入 $value",
        )
    }
}
