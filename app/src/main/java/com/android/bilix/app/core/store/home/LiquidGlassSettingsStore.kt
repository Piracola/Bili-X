package com.android.bilix.app.core.store.home

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.android.bilix.app.core.store.LiquidGlassReadabilityMode
import com.android.bilix.app.core.store.settingsDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal val liquidGlassReadabilityModePreferencesKey =
    intPreferencesKey("liquid_glass_readability_mode")

internal val progressiveBlurRendererPreferencesKey = intPreferencesKey("progressive_blur_renderer")

object LiquidGlassSettingsStore {
    fun observeProgressiveBlurRenderer(context: Context): Flow<ProgressiveBlurRenderer> =
        context.settingsDataStore.data.map {
            ProgressiveBlurRenderer.fromValue(it[progressiveBlurRendererPreferencesKey] ?: 0)
        }.distinctUntilChanged()

    suspend fun setProgressiveBlurRenderer(context: Context, renderer: ProgressiveBlurRenderer) {
        context.settingsDataStore.edit { it[progressiveBlurRendererPreferencesKey] = renderer.value }
    }

    fun observeReadabilityMode(context: Context): Flow<LiquidGlassReadabilityMode> =
        context.settingsDataStore.data
            .map { preferences ->
                LiquidGlassReadabilityMode.fromValue(
                    preferences[liquidGlassReadabilityModePreferencesKey]
                        ?: LiquidGlassReadabilityMode.STABLE.value
                )
            }
            .distinctUntilChanged()

    suspend fun setReadabilityMode(
        context: Context,
        mode: LiquidGlassReadabilityMode,
    ) {
        context.settingsDataStore.edit { preferences ->
            preferences[liquidGlassReadabilityModePreferencesKey] = mode.value
        }
    }
}
