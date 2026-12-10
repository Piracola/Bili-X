package com.android.bilix.app.feature.home.components


import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 分栏外壳是否由顶栏自绘。
 *
 * 2026-12-10（①a）：首页分栏不再渲染内层浮动胶囊外壳（FloatingBottomBar），
 * 三档外壳统一由顶栏自绘，因此只剩「是否画外壳」一个判断。
 */
internal fun shouldHomeTopTabChromeDrawOuterShell(
    drawOuterChrome: Boolean,
): Boolean = drawOuterChrome

internal fun shouldUseOfficialMiuixHomeTopTabs(
    liquidGlassEnabled: Boolean,
): Boolean = !liquidGlassEnabled

internal data class HomeTopTabHingeSafeSlot(
    val maxWidthDp: Float,
    val alignment: Alignment,
)

/**
 * 竖向分离折痕（Book 姿态）下把顶部标签胶囊收束到单侧半屏，避免被中线折痕劈成两半；
 * 启用左右侧悬浮竖栏时与竖栏同侧落位，否则靠起始侧（与底栏 Book 姿态一致）。
 */
internal fun resolveHomeTopTabHingeSafeSlot(
    containerWidthDp: Float,
    maxDockWidthDp: Float,
    shouldAvoidHinge: Boolean,
    hingeOrientation: com.android.bilix.app.core.util.AppHingeOrientation,
    hingeLeftDp: Float? = null,
    hingeRightDp: Float? = null,
    verticalDockPlacement: com.android.bilix.app.core.store.navigation.PhoneDockPlacement? = null,
    hingeClearanceDp: Float = 12f,
): HomeTopTabHingeSafeSlot {
    val baseMax = minOf(containerWidthDp, maxDockWidthDp).coerceAtLeast(0f)
    if (!shouldAvoidHinge ||
        hingeOrientation != com.android.bilix.app.core.util.AppHingeOrientation.Vertical ||
        containerWidthDp <= 0f
    ) {
        return HomeTopTabHingeSafeSlot(maxWidthDp = baseMax, alignment = Alignment.Center)
    }
    val alignEnd = verticalDockPlacement == com.android.bilix.app.core.store.navigation.PhoneDockPlacement.Right
    val halfWidthDp = if (hingeLeftDp != null && hingeRightDp != null && hingeRightDp >= hingeLeftDp) {
        if (alignEnd) {
            (containerWidthDp - hingeRightDp - hingeClearanceDp).coerceAtLeast(0f)
        } else {
            (hingeLeftDp - hingeClearanceDp).coerceAtLeast(0f)
        }
    } else {
        (containerWidthDp * 0.5f - hingeClearanceDp).coerceAtLeast(0f)
    }
    if (halfWidthDp < 160f) {
        return HomeTopTabHingeSafeSlot(maxWidthDp = baseMax, alignment = Alignment.Center)
    }
    return HomeTopTabHingeSafeSlot(
        maxWidthDp = minOf(baseMax, halfWidthDp),
        alignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
    )
}

/** Uses shared dock width policy with the top shell's own corner geometry. */
internal fun resolveHomeTopTabFloatingDockWidth(
    containerWidth: Dp,
    itemCount: Int,
    labelMode: Int,
    shellHeight: Dp = resolveHomeTopDockShellHeight(isFloatingStyle = true),
): Dp = resolveBiliPaiFloatingBottomBarWidth(
    containerWidth = containerWidth,
    itemCount = itemCount,
    minEdgePadding = resolveAndroidNativeBottomBarTuning(
        blurEnabled = true,
        darkTheme = false,
    ).outerHorizontalPaddingDp.dp,
    labelMode = labelMode,
    cornerRadius = shellHeight / 2,
)

/** Glass reserves a horizontal capsule before fitting tabs; native slots retain their own sizing. */
internal fun resolveHomeTopDockMinimumSlotWidth(
    shellHeight: Dp,
    contentMinWidth: Dp,
    liquidGlassEnabled: Boolean,
): Dp = if (liquidGlassEnabled) {
    maxOf(contentMinWidth, resolveBiliPaiBottomBarIndicatorHeight(shellHeight) * FLOATING_DOCK_MIN_INDICATOR_ASPECT)
} else contentMinWidth