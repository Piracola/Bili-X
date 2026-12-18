package com.android.bilix.app.feature.profile

import com.android.bilix.app.core.util.normalizeImageUrlProtocol
import com.android.bilix.app.data.model.response.SplashItem

internal const val ALPINE_PAGE_WALLPAPER_URI = "file:///android_asset/wallpapers/alpine_daylight.jpg"

enum class WallpaperPickerTarget {
    SPLASH,
    HOME,
    SUBSCRIPTION_ARTICLE
}

internal fun normalizeSplashWallpaperUrl(url: String?): String {
    if (url.isNullOrBlank()) return ""
    return normalizeImageUrlProtocol(url.trim())
}

internal fun isUserSelectedSplashWallpaperUri(uri: String?): Boolean {
    if (uri.isNullOrBlank()) return false
    val normalized = uri.trim()
    return normalized.startsWith("content://") ||
        (normalized.startsWith("file://") && !normalized.startsWith("file:///android_asset/"))
}

internal fun resolveVisibleSplashWallpaperPool(items: List<SplashItem>): List<String> {
    return items
        .asSequence()
        .map { item ->
            val raw = item.thumb.ifEmpty { item.image }
            normalizeSplashWallpaperUrl(raw)
        }
        .filter { it.isNotEmpty() }
        .distinct()
        .toList()
}
