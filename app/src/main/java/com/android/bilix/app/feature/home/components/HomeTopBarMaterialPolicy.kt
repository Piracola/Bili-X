package com.android.bilix.app.feature.home.components

import androidx.compose.ui.graphics.Color

/**
 * 首页顶栏背景材质（2026-12-09 新口径）。
 *
 * 磨砂施于整个顶栏背景：状态栏 + 搜索行 + 分栏行合成一块连续衬底，
 * 材质跟随全局三种质感（液态玻璃 / 磨砂 / 纯色），不再写死成磨砂。
 */
internal fun resolveHomeTopBarBackgroundRenderMode(
    materialMode: TopTabMaterialMode,
    isGlassSupported: Boolean,
    hasBackdrop: Boolean,
    hasHazeState: Boolean,
    allowHazeLiquidGlassFallback: Boolean = true,
): HomeTopChromeRenderMode = when (materialMode) {
    TopTabMaterialMode.LIQUID_GLASS -> resolveHomeTopChromeRenderMode(
        materialMode = materialMode,
        isGlassSupported = isGlassSupported,
        hasBackdrop = hasBackdrop,
        hasHazeState = hasHazeState,
        allowHazeLiquidGlassFallback = allowHazeLiquidGlassFallback,
    )
    TopTabMaterialMode.BLUR -> HomeTopChromeRenderMode.BLUR
    TopTabMaterialMode.PLAIN -> HomeTopChromeRenderMode.PLAIN
}

/**
 * 顶栏背景遮色：只有真磨砂才叠半透明磨砂遮色。
 *
 * 纯色档必须不透明，否则正文会从顶栏透出（首页下滑透出的老问题）；
 * 液态玻璃档不叠遮色，玻璃外壳自己负责折射与高光。
 */
internal fun resolveHomeTopBarBackgroundSurfaceColor(
    baseColor: Color,
    renderMode: HomeTopChromeRenderMode,
    blurAvailable: Boolean,
): Color = when (renderMode) {
    HomeTopChromeRenderMode.BLUR -> resolveTopChromeSlabSurfaceColor(
        baseColor = baseColor,
        blurAvailable = blurAvailable,
    )
    HomeTopChromeRenderMode.PLAIN -> resolveTopChromeSlabSurfaceColor(
        baseColor = baseColor,
        blurAvailable = false,
    )
    HomeTopChromeRenderMode.LIQUID_GLASS_BACKDROP,
    HomeTopChromeRenderMode.LIQUID_GLASS_HAZE -> Color.Transparent
}

/**
 * 分栏底板是否自己采样背景。
 *
 * 只有液态玻璃档允许：磨砂档的顶栏背景已经磨砂，分栏再采一层会叠成双层磨砂，
 * 分栏就浮不起来；纯色档没有背景可采。
 */
internal fun shouldHomeTopTabDockSampleBackdrop(
    materialMode: TopTabMaterialMode,
): Boolean = materialMode == TopTabMaterialMode.LIQUID_GLASS
