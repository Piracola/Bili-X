package com.android.bilix.app.core.store

import android.content.Context
import com.android.bilix.app.core.theme.AppUiStyle

suspend fun applyOnboardingRecommendedUiStyle(context: Context) {
    SettingsManager.setUiStyle(context, AppUiStyle.MATERIAL3)
}
