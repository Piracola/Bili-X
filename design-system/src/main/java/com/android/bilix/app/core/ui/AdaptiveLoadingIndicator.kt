package com.android.bilix.app.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator as MiuixCircularProgressIndicator
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator as MiuixInfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults as MiuixProgressIndicatorDefaults

/**
 * Indeterminate loading indicator.
 *
 * [AdaptiveLoadingDensity.PAGE] uses the official Miuix infinite (orbiting dots) indicator;
 * [AdaptiveLoadingDensity.COMPACT] uses the Miuix circular one. Both are tinted with the
 * theme primary so a theme switch stays consistent.
 *
 * @param size optional visual size. When omitted, each native component uses its own default.
 *   Sizes ≤ [AdaptiveLoadingCompactSizeThresholdDp] select the compact density.
 * @param color optional tint. [Color.Unspecified] keeps the Miuix primary default.
 * @param strokeWidth only applied to the stroke-based circular variant.
 * @param density force [AdaptiveLoadingDensity.PAGE] or [AdaptiveLoadingDensity.COMPACT];
 *   when null, inferred from [size].
 */
@Composable
fun AdaptiveLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp? = null,
    color: Color = Color.Unspecified,
    strokeWidth: Dp = 2.dp,
    density: AdaptiveLoadingDensity? = null,
) {
    val resolvedDensity = density
        ?: resolveAdaptiveLoadingDensity(size?.value)
    val resolvedColor = if (color == Color.Unspecified) {
        AppSurfaceTokens.primary()
    } else {
        color
    }

    val animationGate = rememberDecorativeAnimationGate()
    // Both densities share the stop condition; retain the native size while hidden or
    // motion is disabled, without leaving an indeterminate animation mounted.
    Box(modifier.then(animationGate.modifier), propagateMinConstraints = true) {
        val indicatorModifier = Modifier
        if (!animationGate.active) {
            val indicatorSize = size ?: when (resolvedDensity) {
                AdaptiveLoadingDensity.PAGE ->
                    MiuixProgressIndicatorDefaults.DefaultInfiniteProgressIndicatorSize * 1.6f
                AdaptiveLoadingDensity.COMPACT ->
                    MiuixProgressIndicatorDefaults.DefaultCircularProgressIndicatorSize
            }
            androidx.compose.foundation.Canvas(indicatorModifier.size(indicatorSize)
                .semantics { contentDescription = "加载中" }) {
                val stroke = strokeWidth.toPx()
                drawArc(
                    color = resolvedColor,
                    startAngle = -90f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                    size = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
                )
            }
            return@Box
        }
        when (resolvedDensity) {
            AdaptiveLoadingDensity.PAGE -> {
                val indicatorSize = size
                    ?: MiuixProgressIndicatorDefaults.DefaultInfiniteProgressIndicatorSize * 1.6f
                MiuixInfiniteProgressIndicator(
                    modifier = indicatorModifier,
                    color = resolvedColor,
                    size = indicatorSize,
                )
            }

            AdaptiveLoadingDensity.COMPACT -> {
                val indicatorSize = size
                    ?: MiuixProgressIndicatorDefaults.DefaultCircularProgressIndicatorSize
                MiuixCircularProgressIndicator(
                    modifier = indicatorModifier,
                    progress = null,
                    colors = MiuixProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = resolvedColor,
                    ),
                    strokeWidth = strokeWidth.coerceAtLeast(
                        MiuixProgressIndicatorDefaults.DefaultCircularProgressIndicatorStrokeWidth * 0.5f
                    ),
                    size = indicatorSize,
                )
            }
        }
    }
}
