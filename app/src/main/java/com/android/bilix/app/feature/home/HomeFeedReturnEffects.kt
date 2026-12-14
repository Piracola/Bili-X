package com.android.bilix.app.feature.home

import androidx.compose.runtime.*
import com.android.bilix.app.feature.home.policy.*
import kotlinx.coroutines.yield

internal fun HomeFeedGridState.captureReturnAnchor(
    category: HomeCategory,
    popularSubCategory: PopularSubCategory,
    header: HomeHeaderScrollState,
) = captureHomeFeedScrollAnchor(
    category = category,
    popularSubCategory = popularSubCategory,
    firstVisibleItemIndex = firstVisibleItemIndex,
    firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
    headerOffsetPx = header.offsetPx,
    regularGrid = regularLayout,
)

@Composable
internal fun HomeFeedReturnEffects(
    state: HomeReturnState,
    pagerCoordinator: HomePagerCoordinator,
    headerScrollState: HomeHeaderScrollState,
    isTopLevelActive: Boolean,
    useRegularHomeGrid: Boolean,
    currentCategory: HomeCategory,
    popularSubCategory: PopularSubCategory,
    gridFor: (HomeCategory, PopularSubCategory) -> HomeFeedGridState?,
) {
    // 详情/空间等覆盖首页期间 Pager 可能受导航过渡影响；返回后必须先由业务状态重新对齐。
    // 同时冻结 feed 滚动锚点：二级页返回后 contentPadding（底栏）与列表重测可能把视口“顶”下去一段。
    LaunchedEffect(isTopLevelActive, useRegularHomeGrid) {
        if (!isTopLevelActive) {
            // 视频点击时已记录视口，避免再取一次转场重测中的坐标。
            if (state.pendingAnchor == null) {
                gridFor(currentCategory, popularSubCategory)
                    ?.captureReturnAnchor(currentCategory, popularSubCategory, headerScrollState)
                    ?.let(state::freezeAnchorIfMissing)
            }
            pagerCoordinator.hasSynced = false
            pagerCoordinator.lastDrivenCategory = null
            pagerCoordinator.lastDrivenEntry = null
        }
    }

    val generation = state.navigationGeneration
    LaunchedEffect(
        isTopLevelActive,
        pagerCoordinator.hasSynced,
        state.pendingAnchor,
        generation,
        state.videoNavigationInProgress,
        useRegularHomeGrid,
    ) {
        if (state.videoNavigationInProgress) return@LaunchedEffect
        val anchor = state.pendingAnchor
        if (
            !shouldRestoreHomeFeedScrollAnchor(
                isTopLevelActive = isTopLevelActive,
                hasSyncedPagerWithState = pagerCoordinator.hasSynced,
                anchor = anchor
            )
        ) {
            return@LaunchedEffect
        }
        val restoreAnchor = requireNotNull(anchor)
        // 等 Pager snap / 底栏 padding 落定后再校正，避免用过渡中的中间布局写回错误 offset。
        yield()
        if (!state.canRestore(restoreAnchor, generation)) return@LaunchedEffect
        val gridState = gridFor(restoreAnchor.category, restoreAnchor.popularSubCategory) ?: run {
            state.consumeAnchor(restoreAnchor)
            return@LaunchedEffect
        }
        val restorePlan = resolveHomeFeedScrollRestorePlan(
            currentIndex = gridState.firstVisibleItemIndex,
            currentOffset = gridState.firstVisibleItemScrollOffset,
            currentHeaderOffsetPx = headerScrollState.offsetPx,
            anchor = restoreAnchor,
            currentRegularGrid = gridState.regularLayout,
        )
        if (restorePlan.restoreGrid) {
            gridState.scrollToItem(
                restoreAnchor.firstVisibleItemIndex,
                restoreAnchor.firstVisibleItemScrollOffset
            )
        }
        if (!state.canRestore(restoreAnchor, generation)) return@LaunchedEffect
        if (restorePlan.restoreHeader) {
            headerScrollState.setOffsetImmediately(restoreAnchor.headerOffsetPx)
        }
        state.consumeAnchor(restoreAnchor)
    }
}
