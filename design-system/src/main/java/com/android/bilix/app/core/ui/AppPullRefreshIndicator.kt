package com.android.bilix.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState

enum class AppPullRefreshMotionStyle { CUPERTINO, PLATFORM }

enum class AppPullRefreshIndicatorStyle {
    CUPERTINO,
    MATERIAL_DEFAULT,
    MATERIAL_SCREENSHOT_HANDLE,
    MIUIX_NATIVE,
}

data class AppPullRefreshProfile(
    val motionStyle: AppPullRefreshMotionStyle,
    val indicatorStyle: AppPullRefreshIndicatorStyle,
)

/** 唯一的刷新档案：平台动效 + 原生 Miuix 指示器。 */
val AppDefaultPullRefreshProfile = AppPullRefreshProfile(
    AppPullRefreshMotionStyle.PLATFORM,
    AppPullRefreshIndicatorStyle.MIUIX_NATIVE,
)

@Composable
fun rememberAppPullRefreshProfile(): AppPullRefreshProfile = AppDefaultPullRefreshProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPullRefreshLoadingIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    if (isRefreshing) {
        AppPullRefreshLoadingIndicator(modifier = modifier)
    } else if (state.distanceFraction > 0f) {
        PullToRefreshDefaults.Indicator(
            state = state,
            isRefreshing = false,
            modifier = modifier,
        )
    }
}

@Composable
fun AppPullRefreshLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = AppSurfaceTokens.primary(),
) {
    AdaptiveLoadingIndicator(
        modifier = modifier,
        size = AppSpacingTokens.ExtraLarge - AppSpacingTokens.Micro,
        color = color,
        strokeWidth = AppSpacingTokens.Micro,
    )
}
