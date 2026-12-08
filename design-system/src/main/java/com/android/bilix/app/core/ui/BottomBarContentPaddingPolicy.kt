package com.android.bilix.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class BottomBarContentPaddingSpec(
    val floatingBodyHeight: Dp,
    val dockedBodyHeight: Dp,
    val floatingInset: Dp,
    val contentGap: Dp,
)

/** These are the actual shell extents used by the renderers. Label mode changes item
 *  content, but it does not change the navigation shell's occupied height. */
fun resolveBottomBarContentPaddingSpec(
    hasUiSkinDecoration: Boolean,
): BottomBarContentPaddingSpec {
    val bodyHeight = if (hasUiSkinDecoration) 88.dp else 64.dp
    return BottomBarContentPaddingSpec(
        floatingBodyHeight = bodyHeight,
        dockedBodyHeight = bodyHeight,
        floatingInset = 12.dp,
        contentGap = AppSpacingTokens.Medium,
    )
}

fun resolveBottomBarContentPadding(
    navigationBarsBottom: Dp,
    reserveBottomBar: Boolean,
    isBottomBarFloating: Boolean,
    hasUiSkinDecoration: Boolean,
    extraContentPadding: Dp = AppSpacingTokens.Small,
    isVerticalDock: Boolean = false,
): Dp = calculateBottomBarContentPadding(
    navigationBarsBottom = navigationBarsBottom,
    reserveBottomBar = reserveBottomBar,
    isBottomBarFloating = isBottomBarFloating,
    spec = resolveBottomBarContentPaddingSpec(hasUiSkinDecoration = hasUiSkinDecoration),
    extraContentPadding = extraContentPadding,
    isVerticalDock = isVerticalDock,
)

@Composable
fun rememberAppBottomBarContentPadding(
    navigationBarsBottom: Dp,
    reserveBottomBar: Boolean,
    isBottomBarFloating: Boolean,
    hasUiSkinDecoration: Boolean,
    extraContentPadding: Dp = AppSpacingTokens.Small,
    isVerticalDock: Boolean = false,
): Dp = resolveBottomBarContentPadding(
    navigationBarsBottom = navigationBarsBottom,
    reserveBottomBar = reserveBottomBar,
    isBottomBarFloating = isBottomBarFloating,
    hasUiSkinDecoration = hasUiSkinDecoration,
    extraContentPadding = extraContentPadding,
    isVerticalDock = isVerticalDock,
)

private fun calculateBottomBarContentPadding(
    navigationBarsBottom: Dp,
    reserveBottomBar: Boolean,
    isBottomBarFloating: Boolean,
    spec: BottomBarContentPaddingSpec,
    extraContentPadding: Dp,
    isVerticalDock: Boolean,
): Dp {
    val safeNavigationBarsBottom = navigationBarsBottom.coerceAtLeast(0.dp)
    val safeExtraContentPadding = extraContentPadding.coerceAtLeast(0.dp)
    if (!reserveBottomBar || isVerticalDock) {
        return safeNavigationBarsBottom + safeExtraContentPadding
    }

    val barExtent = if (isBottomBarFloating) {
        spec.floatingBodyHeight + spec.floatingInset
    } else {
        spec.dockedBodyHeight
    }
    return safeNavigationBarsBottom + barExtent + spec.contentGap + safeExtraContentPadding
}
