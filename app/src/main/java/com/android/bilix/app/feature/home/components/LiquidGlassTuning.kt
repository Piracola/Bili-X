package com.android.bilix.app.feature.home.components

import com.android.bilix.app.core.store.LiquidGlassMode

data class LiquidGlassTuning(
    val mode: LiquidGlassMode,
    val progress: Float,
    val strength: Float,
    val backdropBlurRadius: Float,
    val progressiveBlurRadius: Float,
    val progressiveBlurStartFraction: Float = BILIPAI_PROGRESSIVE_TOP_BLUR_START_FRACTION,
    val progressiveBlurEndFraction: Float,
    val progressiveBlurCurve: Float,
    val surfaceAlpha: Float,
    val whiteOverlayAlpha: Float,
    val saturation: Float,
    val refractionAmount: Float,
    val refractionHeight: Float,
    val indicatorTintAlpha: Float,
    val indicatorLensBoost: Float,
    val indicatorEdgeWarpBoost: Float,
    val indicatorChromaticBoost: Float,
    val contentReadabilityBoost: Float,
    val contentReadabilityScrimAlpha: Float,
    val contentDistortionScale: Float,
    val shellChromaticAberrationAmount: Float,
    val indicatorChromaticAberrationAmount: Float,
    val scrollCoupledRefractionAmount: Float,
    val fixedResolutionBlur: Boolean = false,
)

private const val UPSTREAM_INDICATOR_CHROMATIC_ABERRATION = 0.5f
internal const val LIQUID_GLASS_BALANCED_BACKDROP_BLUR_RADIUS_DP = 4f

/**
 * 玻璃材质固定为默认档：材质进度 0.5、平衡预设（渐进模糊强度 0.40、覆盖 1.0、曲线 0.55、
 * 可读性 0.62、彩光 0.56、形变 0.45）与稳定可读性。对应设置入口已删除，这里只保留结果常量。
 */
private val DefaultLiquidGlassTuning = LiquidGlassTuning(
    mode = LiquidGlassMode.BALANCED,
    progress = 0.5f,
    strength = 0.5f,
    backdropBlurRadius = LIQUID_GLASS_BALANCED_BACKDROP_BLUR_RADIUS_DP,
    progressiveBlurRadius = 16f,
    progressiveBlurEndFraction = 1f,
    progressiveBlurCurve = 1.2575f,
    surfaceAlpha = 0.40f,
    whiteOverlayAlpha = 0.04f,
    saturation = 1.5f,
    refractionAmount = 24f,
    refractionHeight = 24f,
    indicatorTintAlpha = 0.28f,
    indicatorLensBoost = 1f,
    indicatorEdgeWarpBoost = 1f,
    indicatorChromaticBoost = 1f,
    contentReadabilityBoost = 0.372f,
    contentReadabilityScrimAlpha = 0.12648f,
    contentDistortionScale = 1f,
    shellChromaticAberrationAmount = 0f,
    indicatorChromaticAberrationAmount = 0.5f,
    scrollCoupledRefractionAmount = 0f,
    fixedResolutionBlur = false,
)

internal fun resolveLiquidGlassTuning(): LiquidGlassTuning = DefaultLiquidGlassTuning

internal fun resolveLiquidGlassIndicatorChromaticAberration(
    tuning: LiquidGlassTuning,
): Float = if (tuning.indicatorChromaticAberrationAmount > 0.01f) {
    (tuning.indicatorChromaticAberrationAmount * tuning.indicatorChromaticBoost)
        .coerceIn(0f, UPSTREAM_INDICATOR_CHROMATIC_ABERRATION)
} else {
    0f
}
