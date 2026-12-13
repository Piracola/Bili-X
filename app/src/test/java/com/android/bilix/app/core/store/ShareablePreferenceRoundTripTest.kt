package com.android.bilix.app.core.store

import android.app.Application
import androidx.datastore.preferences.core.edit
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
class ShareablePreferenceRoundTripTest {
    @Test
    fun invalidValuesLeaveTypedEntriesIntactAndUnknownKeysAreSkipped() = runTest {
        val context = RuntimeEnvironment.getApplication()
        context.settingsDataStore.edit { it.clear() }
        val expected = linkedMapOf(
            "show_fullscreen_time" to JsonPrimitive(false),
            "dark_theme_schedule_start_minute" to JsonPrimitive(960),
            "gesture_sensitivity" to JsonPrimitive(1.5f),
            "theme_light_primary_text" to JsonPrimitive("#2468AC"),
        )
        val initial = SettingsManager.applyShareableSettingsSnapshot(context, expected)
        assertEquals(expected.keys.toList(), initial.appliedKeys)
        assertEquals(emptyList<String>(), initial.skippedKeys)
        val invalid = linkedMapOf(
            "show_fullscreen_time" to JsonPrimitive("invalid"),
            "dark_theme_schedule_start_minute" to JsonPrimitive("1.5"),
            "gesture_sensitivity" to JsonPrimitive("not a number"),
            "unrecognized_key" to JsonPrimitive(true),
        )
        val result = SettingsManager.applyShareableSettingsSnapshot(context, invalid)
        assertEquals(emptyList<String>(), result.appliedKeys)
        assertEquals(invalid.keys.toList(), result.skippedKeys)
        val exported = SettingsManager.exportShareableSettingsSnapshot(context)
        assertEquals(expected, exported.filterKeys { it in expected })
        assertEquals(false, "unrecognized_key" in exported)
    }
}
