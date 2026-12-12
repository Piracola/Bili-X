package com.android.bilix.app.feature.settings

/**
 * 顶栏渐进模糊只决定磨砂档的呈现方式。
 *
 * 旧版这里还会顺手改写顶栏磨砂开关，两者互相覆盖；
 * 顶栏与底栏的材质已经并到同一处档位，渐进模糊不再改写它。
 */
internal data class ProgressiveTopBlurToggleState(
    val progressiveTopBlurEnabled: Boolean
)

internal fun resolveProgressiveTopBlurToggleState(
    enableProgressiveTopBlur: Boolean
): ProgressiveTopBlurToggleState =
    ProgressiveTopBlurToggleState(progressiveTopBlurEnabled = enableProgressiveTopBlur)
