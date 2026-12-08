package com.android.bilix.app.feature.search

internal enum class TopicParticipateChrome {
    MIUIX_COMPACT_BUTTON,
    LIQUID_GLASS_DOCK,
}

internal const val TOPIC_PARTICIPATE_BUTTON_WIDTH_DP = 148
internal const val TOPIC_SORT_ITEM_WIDTH_DP = 72
internal const val TOPIC_TAG_CAPSULE_SIZE_DP = 54
internal const val TOPIC_TAG_CAPSULE_ICON_SIZE_DP = 28

internal fun resolveTopicParticipateChrome(
    liquidGlassEnabled: Boolean,
): TopicParticipateChrome = if (liquidGlassEnabled) {
    TopicParticipateChrome.LIQUID_GLASS_DOCK
} else {
    TopicParticipateChrome.MIUIX_COMPACT_BUTTON
}

internal fun resolveTopicSortControlWidthDp(optionCount: Int): Int =
    TOPIC_SORT_ITEM_WIDTH_DP * optionCount.coerceIn(1, 4)

internal fun shouldShowTopicInitialSkeleton(
    isLoading: Boolean,
    hasDetails: Boolean,
    itemCount: Int,
): Boolean = isLoading && !hasDetails && itemCount == 0
