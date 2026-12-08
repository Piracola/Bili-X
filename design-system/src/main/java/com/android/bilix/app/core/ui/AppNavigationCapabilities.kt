package com.android.bilix.app.core.ui

import androidx.compose.runtime.Composable

data class AppNavigationCapabilities(
    val usePlatformSideRail: Boolean,
)

/** 侧栏只有一套原生实现。 */
@Composable
fun rememberAppNavigationCapabilities(): AppNavigationCapabilities =
    AppNavigationCapabilities(usePlatformSideRail = true)
