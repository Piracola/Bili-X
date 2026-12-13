package com.android.bilix.app.core.store

import android.app.Application
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class BooleanSettingAccessTest {
    @Test
    fun switchesKeepExistingKeysDefaultsAndIndependentValues() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val store = context.settingsDataStore
        store.edit { it.clear() }
        val time = SettingsManager.getShowFullscreenTime(context)
        val badges = SettingsManager.getHomeUpBadgesVisible(context)
        val decorations = SettingsManager.getCommentMemberDecorationsEnabled(context)
        val summary = SettingsManager.getVideoAiSummaryEntryEnabled(context)
        assertEquals(true, time.first())
        assertEquals(false, badges.first())
        assertEquals(false, decorations.first())
        assertEquals(true, summary.first())

        SettingsManager.setShowFullscreenTime(context, enabled = false)
        SettingsManager.setHomeUpBadgesVisible(context, value = true)
        SettingsManager.setCommentMemberDecorationsEnabled(context, enabled = true)
        SettingsManager.setVideoAiSummaryEntryEnabled(context, enabled = false)
        val written = store.data.first()
        assertEquals(false, written[booleanPreferencesKey("show_fullscreen_time")])
        assertEquals(true, written[booleanPreferencesKey("home_up_badges_visible")])
        assertEquals(true, written[booleanPreferencesKey("comment_member_decorations_enabled")])
        assertEquals(false, written[booleanPreferencesKey("video_ai_summary_entry_enabled")])
        assertEquals(false, time.first())
        assertEquals(true, badges.first())
        assertEquals(true, decorations.first())
        assertEquals(false, summary.first())
        assertEquals(true, SettingsManager.getShowFullscreenBatteryLevel(context).first())
    }
}
