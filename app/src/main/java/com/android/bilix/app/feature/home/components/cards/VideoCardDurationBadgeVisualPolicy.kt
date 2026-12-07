package com.android.bilix.app.feature.home.components.cards

internal data class VideoCardDurationBadgeVisualStyle(
    val backgroundAlpha: Float,
    val compactMinWidthDp: Float,
    val extendedMinWidthDp: Float
)

internal fun resolveVideoCardDurationBadgeVisualStyle(): VideoCardDurationBadgeVisualStyle {
    return VideoCardDurationBadgeVisualStyle(
        backgroundAlpha = 0.54f,
        compactMinWidthDp = 40f,
        extendedMinWidthDp = 52f
    )
}

/**
 * 时长角标的最小宽度：按封顶后的封面叠字字号换算（fontScale 超过 1.15 后不再增长），
 * 与统计 pill 的宽度预算共用同一个换算系数。
 */
internal fun resolveVideoCardDurationBadgeMinWidthDp(
    durationText: String,
    style: VideoCardDurationBadgeVisualStyle = resolveVideoCardDurationBadgeVisualStyle(),
    fontScale: Float = 1f
): Float {
    val baseWidthDp = if (durationText.length >= 7) {
        style.extendedMinWidthDp
    } else {
        style.compactMinWidthDp
    }
    return baseWidthDp * resolveCoverOverlayWidthScale(fontScale)
}
