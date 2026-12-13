package com.android.bilix.app.core.store

import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class LongPressSlideSettingsTest {
    @Test
    fun legacyImportDoesNotOverrideExplicitModeOrChangeTheExportedFlag() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val flag = "long_press_speed_slide_adjust_enabled"
        val mode = stringPreferencesKey("long_press_speed_slide_mode")
        context.settingsDataStore.edit { it.clear() }

        suspend fun assertMode(expected: LongPressSpeedSlideMode) {
            val settings = SettingsManager.getPlayerInteractionSettings(context).first()
            assertEquals(expected, settings.longPressSpeedSlideMode)
            assertEquals(expected != LongPressSpeedSlideMode.OFF, settings.longPressSpeedSlideAdjustEnabled)
            assertEquals(expected, SettingsManager.getLongPressSpeedSlideMode(context).first())
        }

        assertMode(LongPressSpeedSlideMode.PRESETS)
        SettingsManager.setLongPressSpeedSlideMode(context, LongPressSpeedSlideMode.CONTINUOUS)
        SettingsManager.applyShareableSettingsSnapshot(context, mapOf(flag to JsonPrimitive(false)))
        assertMode(LongPressSpeedSlideMode.CONTINUOUS)
        assertEquals(JsonPrimitive(false), SettingsManager.exportShareableSettingsSnapshot(context)[flag])

        context.settingsDataStore.edit { it[mode] = "unknown" }
        assertMode(LongPressSpeedSlideMode.OFF)
        SettingsManager.setLongPressSpeedSlideAdjustEnabled(context, true)
        assertMode(LongPressSpeedSlideMode.PRESETS)
        assertEquals("presets", context.settingsDataStore.data.first()[mode])
        assertEquals(JsonPrimitive(true), SettingsManager.exportShareableSettingsSnapshot(context)[flag])
    }
}
