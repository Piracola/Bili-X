package com.android.bilix.app.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.AdaptiveLoadingDensity
import com.android.bilix.app.core.ui.AdaptiveLoadingIndicator
import com.android.bilix.app.core.ui.renderer.miuix.AppMiuixCircularProgressIndicator
import com.android.bilix.app.core.ui.renderer.miuix.AppMiuixLinearProgressIndicator

/**
 * 已知进度的环形进度（定态，progress 取 0..1）。
 * 不确定进度不要用它，走 [AdaptiveLoadingIndicator] 或下面的兼容重载。
 */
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

/**
 * 不确定进度（转圈）的兼容入口。它不再自己画环，直接委托 [AdaptiveLoadingIndicator]
 * 的 COMPACT 密度，因此「转圈」在全仓只有一套实现、一套减弱动效降级。
 * 新代码请直接使用 [AdaptiveLoadingIndicator]。
 */
@Composable
fun AppCircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    strokeWidth: Dp = 2.dp,
    size: Dp? = null,
) = AdaptiveLoadingIndicator(
    modifier = modifier,
    size = size,
    color = color,
    strokeWidth = strokeWidth,
    density = AdaptiveLoadingDensity.COMPACT,
)

/**
 * 不确定进度的条形指示。只用于必须是横条的位置（卡片进度条、行内加载条），
 * 它不是「转圈」的第二入口。
 */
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

/**
 * 已知进度的条形指示。
 */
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
