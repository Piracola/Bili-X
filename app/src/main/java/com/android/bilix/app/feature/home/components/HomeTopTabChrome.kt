package com.android.bilix.app.feature.home.components

import com.android.bilix.app.core.ui.AppContentColors

import com.android.bilix.app.core.ui.AppSpacingTokens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.android.bilix.app.feature.home.HomeTopTabGestureAction
import com.android.bilix.app.feature.home.resolveHomeTopTabGestureAction
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.ContainerLevel

@Composable
internal fun HomeTopTabChrome(
    tabHeightState: State<Dp>,
    tabAlphaState: State<Float>,
    tabContentAlphaState: State<Float>,
    containerZIndex: Float = -1f,
    tabHorizontalPadding: Dp,
    tabVerticalPadding: Dp,
    tabVerticalOffset: Dp,
    isTabFloating: Boolean,
    gestureEnabled: Boolean = false,
    isTabsCollapsed: Boolean = false,
    onTabsCollapsedChange: ((Boolean) -> Unit)? = null,
    /**
     * When true, the floating dock shell shrinks to tab content width (icon/text density ×
     * count) and centers in the padded track — no full-bleed empty glass on the right.
     */
    wrapDockWidth: Boolean = false,
    dockCategoryCount: Int = 0,
    dockLabelMode: Int = 2,
    /**
     * Cap on the dock width so the tab strip never exceeds the top controls'
     * combined width (avatar + search pill + settings) — keeps left/right edges
     * aligned with the search row. [Dp.Infinity] keeps legacy full-bleed docks.
     */
    maxDockWidth: Dp = Dp.Infinity,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val gestureThresholdPx = with(density) {
        (AppSpacingTokens.DoubleExtraLarge + AppSpacingTokens.Small).toPx()
    }
    val showCollapsedHandle = gestureEnabled && isTabsCollapsed
    val showTabContent by remember(tabAlphaState, tabContentAlphaState) {
        derivedStateOf(structuralEqualityPolicy()) { tabAlphaState.value > 0f && tabContentAlphaState.value > 0f }
    }
    val safeTabHorizontalPadding = tabHorizontalPadding.coerceAtLeast(AppSpacingTokens.None)
    val safeTabVerticalPadding = tabVerticalPadding.coerceAtLeast(AppSpacingTokens.None)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(containerZIndex)
            .homeHeaderDeferredHeight { tabHeightState.value }
            .graphicsLayer {
                alpha = if (showCollapsedHandle) {
                    tabAlphaState.value
                } else {
                    tabAlphaState.value * tabContentAlphaState.value
                }
            }
            .offset { IntOffset(x = 0, y = tabVerticalOffset.roundToPx()) }
            .then(
                if (gestureEnabled && onTabsCollapsedChange != null) {
                    Modifier.pointerInput(isTabsCollapsed, gestureThresholdPx) {
                        var accumulatedDragY = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                accumulatedDragY += dragAmount
                            },
                            onDragCancel = {
                                accumulatedDragY = 0f
                            },
                            onDragEnd = {
                                when (
                                    resolveHomeTopTabGestureAction(
                                        dragDeltaPx = accumulatedDragY,
                                        isCollapsed = isTabsCollapsed,
                                        thresholdPx = gestureThresholdPx
                                    )
                                ) {
                                    HomeTopTabGestureAction.COLLAPSE -> onTabsCollapsedChange(true)
                                    HomeTopTabGestureAction.EXPAND -> onTabsCollapsedChange(false)
                                    HomeTopTabGestureAction.NONE -> Unit
                                }
                                accumulatedDragY = 0f
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        if (showTabContent) BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = safeTabHorizontalPadding, vertical = safeTabVerticalPadding)
        ) {
            val shouldWrap = wrapDockWidth &&
                dockCategoryCount > 0 &&
                maxWidth > AppSpacingTokens.None
            // 分栏 dock 宽度封顶于顶部三控件合计宽度；竖向折痕（Book 姿态）下收束到单侧半屏避免跨折痕。
            val adaptiveInfo = com.android.bilix.app.core.util.LocalAppWindowAdaptiveInfo.current
            val verticalDockPlacement = LocalVerticalPhoneDockSpace.current?.placement
            val hingeBounds = adaptiveInfo.foldingFeature.hingeBounds
            val hingeSlot = resolveHomeTopTabHingeSafeSlot(
                containerWidthDp = maxWidth.value,
                maxDockWidthDp = maxDockWidth.value,
                shouldAvoidHinge = adaptiveInfo.shouldAvoidHinge,
                hingeOrientation = adaptiveInfo.foldingFeature.hingeOrientation,
                hingeLeftDp = hingeBounds?.let { with(density) { it.left.toDp().value } },
                hingeRightDp = hingeBounds?.let { with(density) { it.right.toDp().value } },
                verticalDockPlacement = verticalDockPlacement,
            )
            val cappedMaxWidth = hingeSlot.maxWidthDp
            val dockWidth = if (shouldWrap) {
                if (isTabFloating) {
                    resolveHomeTopTabFloatingDockWidth(
                        containerWidth = cappedMaxWidth.dp,
                        itemCount = dockCategoryCount,
                        labelMode = dockLabelMode,
                        shellHeight = resolveHomeTopDockShellHeight(isFloatingStyle = isTabFloating),
                    )
                } else {
                    val preferredItem = resolveTopTabWrapItemWidthDp(
                        labelMode = dockLabelMode,
                        isFloatingStyle = false
                    )
                    resolveTopTabDockWrapWidthDp(
                        itemWidthDp = preferredItem,
                        categoryCount = dockCategoryCount,
                        maxWidthDp = cappedMaxWidth,
                        contentPaddingHorizontalDp = resolveTopTabDockEndInsetDp(
                            wrapContent = true,
                            isFloatingStyle = false
                        )
                    ).dp
                }
            } else {
                cappedMaxWidth.dp
            }
            val dockAlignment = hingeSlot.alignment
            val dockModifier = Modifier
                .align(dockAlignment)
                .width(dockWidth)
                .widthIn(max = cappedMaxWidth.dp)
                .fillMaxHeight()

            // Do not clip: liquid capsule drag-scale should slightly overflow the dock like bottom bar.
            Box(
                modifier = dockModifier
                    .graphicsLayer {
                        alpha = tabContentAlphaState.value
                        clip = false
                    },
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }

        if (showCollapsedHandle) {
            CollapsedTopTabHandle()
        }
    }
}

@Composable
private fun BoxScope.CollapsedTopTabHandle() {
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .size(width = AppSpacingTokens.DoubleExtraLarge + AppSpacingTokens.Micro, height = AppSpacingTokens.ExtraSmall)
            .clip(AppShapes.container(ContainerLevel.Pill))
            .background(AppContentColors.primaryText().copy(alpha = 0.28f))
    )
}
