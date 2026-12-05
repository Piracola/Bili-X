package com.android.bilix.app.core.ui.wallpaper

import androidx.compose.runtime.compositionLocalOf
import com.android.bilix.app.core.store.home.HomeWallpaperSelection

/** One atomic selection shared by the app root, home, chat and wallpaper surfaces. */
internal val LocalHomeWallpaperSelection = compositionLocalOf { HomeWallpaperSelection() }
