package com.android.bilix.app.feature.cast

import android.media.MediaRoute2Info
import android.media.MediaRoute2ProviderService
import android.os.Build
import java.io.IOException

internal const val FEATURE_BILIPAI_DLNA_CAST = "com.android.bilix.app.route.FEATURE_DLNA_CAST"

internal const val ROUTE_ID_PREFIX_DLNA = "dlna:"

internal sealed interface OutputSwitcherRouteTarget {
    data class Dlna(
        val usn: String,
        val location: String,
        val friendlyName: String,
    ) : OutputSwitcherRouteTarget
}

internal fun buildDlnaRouteId(usn: String): String = "$ROUTE_ID_PREFIX_DLNA${usn.trim()}"

internal fun parseOutputSwitcherRouteId(
    routeId: String,
    dlnaLookup: (usn: String) -> OutputSwitcherRouteTarget.Dlna?,
): OutputSwitcherRouteTarget? = when {
    routeId.startsWith(ROUTE_ID_PREFIX_DLNA) -> dlnaLookup(routeId.removePrefix(ROUTE_ID_PREFIX_DLNA))
    else -> null
}

internal fun shouldDiscoverOutputSwitcherRoutes(
    preferredFeatures: Collection<String>,
    hasLocalNetworkPermission: Boolean,
): Boolean {
    if (!hasLocalNetworkPermission) return false
    if (preferredFeatures.isEmpty()) return false
    return preferredFeatures.any { feature ->
        feature == FEATURE_BILIPAI_DLNA_CAST ||
            feature == MediaRoute2Info.FEATURE_REMOTE_PLAYBACK ||
            feature == MediaRoute2Info.FEATURE_REMOTE_AUDIO_PLAYBACK ||
            feature == MediaRoute2Info.FEATURE_REMOTE_VIDEO_PLAYBACK
    }
}

internal fun resolveOutputSwitcherFailureReason(
    error: Throwable?,
    sdkInt: Int = Build.VERSION.SDK_INT,
): Int {
    if (sdkInt < Build.VERSION_CODES.R) return 0
    return when (error) {
        is NoSuchElementException -> MediaRoute2ProviderService.REASON_ROUTE_NOT_AVAILABLE
        is IOException -> MediaRoute2ProviderService.REASON_NETWORK_ERROR
        else -> MediaRoute2ProviderService.REASON_REJECTED
    }
}
