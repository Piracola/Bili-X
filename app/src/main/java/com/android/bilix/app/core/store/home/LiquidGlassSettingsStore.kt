package com.android.bilix.app.core.store.home

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.android.bilix.app.core.store.settingsDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal val progressiveBlurRendererPreferencesKey = intPreferencesKey("progressive_blur_renderer")

object LiquidGlassSettingsStore {
    fun observeProgressiveBlurRenderer(context: Context): Flow<ProgressiveBlurRenderer> =
        context.settingsDataStore.data.map {
            ProgressiveBlurRenderer.fromValue(it[progressiveBlurRendererPreferencesKey] ?: 0)
        }.distinctUntilChanged()

    suspend fun setProgressiveBlurRenderer(context: Context, renderer: ProgressiveBlurRenderer) {
        context.settingsDataStore.edit { it[progressiveBlurRendererPreferencesKey] = renderer.value }
    }
}
