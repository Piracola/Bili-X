package com.android.bilix.app.feature.home.components

import kotlin.math.roundToInt

/** Shared alpha handoff for the overlapping glass navigation and compact button. */
internal fun resolveLinkedDockGlassHandoffProgress(mergeProgress: Float): Float {
    val progress = (mergeProgress / 0.34f).coerceIn(0f, 1f)
    return progress * progress * progress
}

/** 搜索图标内置于底栏时，收起/进入搜索后从胶囊右端平滑浮现为独立圆形按钮。 */
internal fun resolveLinkedDockDetachedSearchAlpha(
    mergeProgress: Float,
    searchProgress: Float,
    searchInsideDock: Boolean,
): Float {
    if (!searchInsideDock) return 1f
    val raw = maxOf(mergeProgress, searchProgress)
    val t = ((raw - 0.08f) / 0.28f).coerceIn(0f, 1f)
    val inv = 1f - t
    return 1f - inv * inv * inv
}

enum class LinkedDockPhase { Expanded, Compact, Search }

/** Accumulate one direction before changing chrome; tiny reversals must not cause flicker. */
internal fun accumulateDockScroll(previous: Float, delta: Float): Float =
    if (previous * delta < 0f) delta else previous + delta

/** 搜索合体期间底栏自身收起，交给紧凑态接管。 */
internal fun shouldUseScrollCompactNavigation(
    enabled: Boolean,
    searchMergeEnabled: Boolean = false,
): Boolean = enabled && !searchMergeEnabled

/** Positive offset browses down; a full opposite-direction threshold expands again. */
internal fun resolveScrollCompactIntent(accumulatedPx: Float, thresholdPx: Float): Boolean? = when {
    accumulatedPx >= thresholdPx -> true
    accumulatedPx <= -thresholdPx -> false
    else -> null
}

/** 下滑合体由功能开关决定，上滑仍可恢复；搜索输入态由调用方保持。 */
internal fun resolveLinkedDockScrollPhase(
    accumulatedPx: Float,
    thresholdPx: Float,
    searchEnabled: Boolean,
    mergeOnScrollDownEnabled: Boolean,
): LinkedDockPhase? = when {
    accumulatedPx <= -thresholdPx -> LinkedDockPhase.Expanded
    accumulatedPx >= thresholdPx && mergeOnScrollDownEnabled && searchEnabled ->
        resolveLinkedDockRestingPhase(true, searchEnabled)
    else -> null
}

internal fun resolveLinkedDockRestingPhase(
    collapseRequested: Boolean,
    searchMergeEnabled: Boolean = false,
): LinkedDockPhase = when {
    !collapseRequested -> LinkedDockPhase.Expanded
    // 搜索合体拥有独立的紧凑态，不触发键盘或占用输入焦点。
    searchMergeEnabled -> LinkedDockPhase.Compact
    else -> LinkedDockPhase.Expanded
}

/** 紧凑相位只在搜索合体期间成立，合体关闭后回到展开态。 */
internal fun resolveLinkedDockPhaseOnSearchMergeChange(
    phase: LinkedDockPhase,
    searchMergeEnabled: Boolean,
): LinkedDockPhase = when {
    phase == LinkedDockPhase.Compact && !searchMergeEnabled -> LinkedDockPhase.Expanded
    else -> phase
}

internal fun resolveLinkedDockInitialPhase(
    currentItem: BottomNavItem,
    collapseRequested: Boolean,
    savedPhase: LinkedDockPhase? = null,
    searchMergeEnabled: Boolean = false,
): LinkedDockPhase {
    if (savedPhase != null) {
        return resolveLinkedDockPhaseOnSearchMergeChange(savedPhase, searchMergeEnabled)
    }
    return if (currentItem == BottomNavItem.HOME) {
        LinkedDockPhase.Expanded
    } else {
        resolveLinkedDockRestingPhase(collapseRequested, searchMergeEnabled)
    }
}

fun shouldEnableLinkedDockBackHandler(
    phase: LinkedDockPhase,
    isTopLevelDestination: Boolean,
): Boolean = isTopLevelDestination && phase == LinkedDockPhase.Search

internal fun resolveLinkedDockPhaseOnSearchDismiss(
    previousPhase: LinkedDockPhase = LinkedDockPhase.Expanded,
    searchMergeEnabled: Boolean = false,
): LinkedDockPhase = resolveLinkedDockPhaseOnSearchMergeChange(previousPhase, searchMergeEnabled)

/** 离开搜索展开态（收起/退回其它相位）时清空底栏搜索词，避免下次展开残留。 */
internal fun shouldResetLinkedDockSearchQuery(
    phase: LinkedDockPhase,
): Boolean = phase != LinkedDockPhase.Search

internal data class LinkedDockGeometry(
    val searchWidth: Int,
    val top: Int,
    val height: Int,
)

internal fun resolveLinkedDockNavigationX(
    maximumWidth: Int,
    navigationWidth: Int,
    button: Int,
    gap: Int,
    searchEnabled: Boolean,
    searchInsideDock: Boolean = false,
): Int {
    val safeMaximumWidth = maximumWidth.coerceAtLeast(0)
    val searchReservation = if (searchEnabled && !searchInsideDock) {
        button.coerceAtLeast(0) + gap.coerceAtLeast(0)
    } else {
        0
    }
    val clusterWidth = (navigationWidth.coerceAtLeast(0) + searchReservation)
        .coerceAtMost(safeMaximumWidth)
    return ((safeMaximumWidth - clusterWidth) / 2).coerceAtLeast(0)
}

internal fun resolveLinkedDockSearchX(
    maximumWidth: Int,
    navigationWidth: Int,
    searchWidth: Int,
    button: Int,
    gap: Int,
    mergeProgress: Float,
    searchProgress: Float,
    searchInsideDock: Boolean = false,
): Int {
    val navX = resolveLinkedDockNavigationX(
        maximumWidth = maximumWidth,
        navigationWidth = navigationWidth,
        button = button,
        gap = gap,
        searchEnabled = true,
        searchInsideDock = searchInsideDock,
    )
    val startX = if (searchInsideDock) {
        (navX + navigationWidth.coerceAtLeast(0) - button.coerceAtLeast(0)).coerceAtLeast(0)
    } else {
        navX + navigationWidth.coerceAtLeast(0) + gap.coerceAtLeast(0)
    }
    val endX = (maximumWidth - searchWidth).coerceAtLeast(0)
    val expansionProgress = maxOf(mergeProgress, searchProgress).coerceIn(0f, 1f)
    return (startX + (endX - startX) * expansionProgress)
        .roundToInt()
}

internal fun resolveLinkedDockGeometry(
    width: Int,
    button: Int,
    barHeight: Int,
    gap: Int,
    searchEnabled: Boolean,
    searchProgress: Float,
): LinkedDockGeometry {
    val search = searchProgress.coerceIn(0f, 1f)
    val top = 0
    val searchWidth = if (!searchEnabled) 0 else (
        button + (width - button * 2 - gap) * search
    ).roundToInt().coerceAtLeast(button).coerceAtMost((width - button).coerceAtLeast(0))
    return LinkedDockGeometry(
        searchWidth = searchWidth,
        top = top,
        height = top + barHeight,
    )
}

/** 其他搜索页的键盘不属于首页 dock，返回时不能推动它的落点。 */
internal fun shouldLinkedDockAvoidIme(phase: LinkedDockPhase, isTopLevelDestination: Boolean): Boolean =
    isTopLevelDestination && phase == LinkedDockPhase.Search
