package com.android.bilix.app.feature.home

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.android.bilix.app.core.ui.AdaptivePullToRefreshBox

/**
 * 顶部间距只在刷新容器的重启作用域读取，避免顶栏折叠使 Pager 页面重新执行。
 * 列表内容保持独立的稳定插槽。
 */
@Composable
internal fun HomeFeedPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    indicatorTopInset: State<Dp>,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val topInset = indicatorTopInset.value
    AdaptivePullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        indicatorTopInset = topInset,
        modifier = modifier,
        content = content,
    )
}
