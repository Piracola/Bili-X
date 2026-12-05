package com.android.bilix.app.core.ui.wallpaper

import com.android.bilix.app.core.ui.adaptive.toAdaptiveWidthClass
import com.android.bilix.app.core.ui.wallpaper.resolveProfileWallpaperLayout as resolveSharedProfileWallpaperLayout
import com.android.bilix.app.core.ui.wallpaper.resolveSplashWallpaperLayout as resolveSharedSplashWallpaperLayout
import com.android.bilix.app.core.util.WindowWidthSizeClass

fun resolveSplashWallpaperLayout(
    widthSizeClass: WindowWidthSizeClass,
    imageAspectRatio: Float? = null,
    screenAspectRatio: Float = 9f / 16f,
    compactAspectMismatchThreshold: Float = 0.08f,
): SplashWallpaperLayout = resolveSharedSplashWallpaperLayout(
    widthClass = widthSizeClass.toAdaptiveWidthClass(),
    imageAspectRatio = imageAspectRatio,
    screenAspectRatio = screenAspectRatio,
    compactAspectMismatchThreshold = compactAspectMismatchThreshold,
)

fun resolveProfileWallpaperLayout(
    widthSizeClass: WindowWidthSizeClass,
): ProfileWallpaperLayout = resolveSharedProfileWallpaperLayout(
    widthClass = widthSizeClass.toAdaptiveWidthClass(),
)
