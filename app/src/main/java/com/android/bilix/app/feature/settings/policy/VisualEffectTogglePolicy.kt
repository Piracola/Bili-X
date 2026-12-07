package com.android.bilix.app.feature.settings

internal data class TopBarVisualEffectState(
    val headerBlurEnabled: Boolean,
    val progressiveTopBlurEnabled: Boolean
)

internal data class BottomBarVisualEffectState(
    val bottomBarBlurEnabled: Boolean
)

internal fun resolveTopBarBlurToggleState(
    enableHeaderBlur: Boolean,
    currentProgressiveTopBlurEnabled: Boolean = false
): TopBarVisualEffectState {
    return TopBarVisualEffectState(
        headerBlurEnabled = enableHeaderBlur,
        progressiveTopBlurEnabled = if (enableHeaderBlur) false else currentProgressiveTopBlurEnabled
    )
}

internal fun resolveProgressiveTopBlurToggleState(
    enableProgressiveTopBlur: Boolean,
    currentHeaderBlurEnabled: Boolean = false
): TopBarVisualEffectState {
    return TopBarVisualEffectState(
        headerBlurEnabled = if (enableProgressiveTopBlur) false else currentHeaderBlurEnabled,
        progressiveTopBlurEnabled = enableProgressiveTopBlur
    )
}

internal fun resolveBottomBarBlurToggleState(
    enableBottomBarBlur: Boolean
): BottomBarVisualEffectState =
    BottomBarVisualEffectState(bottomBarBlurEnabled = enableBottomBarBlur)
