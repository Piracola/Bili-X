package com.android.bilix.app.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.android.bilix.app.core.ui.renderer.miuix.AppMiuixCircularProgressIndicator
import com.android.bilix.app.core.ui.renderer.miuix.AppMiuixLinearProgressIndicator

@Composable
fun AppCircularProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    strokeWidth: Dp = Dp.Unspecified,
    trackColor: Color = Color.Unspecified,
) = AppMiuixCircularProgressIndicator(
    progress = progress,
    modifier = modifier,
    color = color,
    strokeWidth = strokeWidth,
    trackColor = trackColor,
)

@Composable
fun AppCircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    strokeWidth: Dp = Dp.Unspecified,
    trackColor: Color = Color.Unspecified,
) {
    val animationGate = com.android.bilix.app.core.ui.rememberDecorativeAnimationGate()
    val gatedModifier = modifier.then(animationGate.modifier)
    if (!animationGate.active) {
        AppCircularProgressIndicator(
            progress = { 0.72f },
            modifier = gatedModifier,
            color = color,
            strokeWidth = strokeWidth,
            trackColor = trackColor,
        )
        return
    }
    AppMiuixCircularProgressIndicator(
        modifier = gatedModifier,
        color = color,
        strokeWidth = strokeWidth,
        trackColor = trackColor,
    )
}

@Composable
fun AppLinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
) {
    val animationGate = com.android.bilix.app.core.ui.rememberDecorativeAnimationGate()
    val gatedModifier = modifier.then(animationGate.modifier)
    if (!animationGate.active) {
        AppLinearProgressIndicator(
            progress = { 0.38f },
            modifier = gatedModifier,
            color = color,
            trackColor = trackColor,
        )
        return
    }
    AppMiuixLinearProgressIndicator(
        modifier = gatedModifier,
        color = color,
        trackColor = trackColor,
    )
}

@Composable
fun AppLinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
) = AppMiuixLinearProgressIndicator(
    progress = progress,
    modifier = modifier,
    color = color,
    trackColor = trackColor,
)
