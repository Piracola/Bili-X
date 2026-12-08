package com.android.bilix.app.feature.home.components

internal enum class HomeSelectionIndicatorStyle {
    CAPSULE,
    MD3_UNDERLINE,
}

internal fun resolveHomeSelectionIndicatorStyle(
    liquidGlassEnabled: Boolean,
    forceMaterialUnderline: Boolean = false,
): HomeSelectionIndicatorStyle = when {
    liquidGlassEnabled -> HomeSelectionIndicatorStyle.CAPSULE
    forceMaterialUnderline -> HomeSelectionIndicatorStyle.MD3_UNDERLINE
    else -> HomeSelectionIndicatorStyle.CAPSULE
}
