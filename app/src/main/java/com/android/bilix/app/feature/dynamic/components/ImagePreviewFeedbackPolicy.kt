package com.android.bilix.app.feature.dynamic.components

import com.android.bilix.app.core.util.HapticType

internal fun resolveImagePreviewLongPressSaveStartFeedback(): HapticType {
    return HapticType.MEDIUM
}

internal fun resolveImagePreviewSaveFeedback(success: Boolean): HapticType {
    return if (success) HapticType.LIGHT else HapticType.HEAVY
}
