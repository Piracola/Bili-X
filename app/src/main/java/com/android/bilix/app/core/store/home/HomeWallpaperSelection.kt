package com.android.bilix.app.core.store.home

import com.android.bilix.app.core.ui.wallpaper.WallpaperTransform

/** URI and both device transforms are published as one persisted selection. */
data class HomeWallpaperSelection(
    val uri: String = "",
    val mobileTransform: WallpaperTransform = WallpaperTransform(),
    val tabletTransform: WallpaperTransform = WallpaperTransform(),
)
