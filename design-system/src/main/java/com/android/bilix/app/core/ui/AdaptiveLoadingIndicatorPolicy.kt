package com.android.bilix.app.core.ui

/**
 * Density of the loading slot.
 *
 * [PAGE] is full-screen / empty-state content loading, drawn with the Miuix orbiting dots.
 * [COMPACT] is list footers, buttons, and other tight slots (typically ≤ 32.dp), drawn with
 * the Miuix circular progress indicator.
 */
enum class AdaptiveLoadingDensity {
    PAGE,
    COMPACT,
}

/**
 * Heuristic: treat sizes at or below this as compact slots (list footers, chips, etc.).
 */
const val AdaptiveLoadingCompactSizeThresholdDp = 32f

fun resolveAdaptiveLoadingDensity(sizeDp: Float?): AdaptiveLoadingDensity {
    if (sizeDp == null) return AdaptiveLoadingDensity.PAGE
    return if (sizeDp <= AdaptiveLoadingCompactSizeThresholdDp) {
        AdaptiveLoadingDensity.COMPACT
    } else {
        AdaptiveLoadingDensity.PAGE
    }
}
