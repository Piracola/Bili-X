package com.android.bilix.app.core.util

internal fun normalizeImageUrlProtocol(url: String): String = when {
    url.startsWith("//") -> "https:$url"
    url.startsWith("http://") -> "https://${url.removePrefix("http://")}"
    else -> url
}
