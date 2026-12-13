package com.android.bilix.app.feature.video.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.components.AppLazyColumn
import com.android.bilix.app.core.ui.transition.LocalVideoCardSharedElementSourceRoute
import com.android.bilix.app.data.model.response.RelatedVideo
import com.android.bilix.app.feature.common.resolveIndexedVideoLazyKey
import com.android.bilix.app.feature.home.HomeFeedCardLayout
import com.android.bilix.app.feature.video.screen.buildVideoNavigationOptions

internal fun LazyListScope.relatedVideoRows(
    rows: List<List<RelatedVideo>>,
    namespace: String,
    hostBvid: String,
    cardLayout: HomeFeedCardLayout,
    cardPresentation: RelatedVideoCardLayout,
    followingMids: Set<Long>,
    showUpBadge: Boolean,
    onRelatedVideoClick: (String, android.os.Bundle?) -> Unit,
    onUpClick: (Long) -> Unit,
    contentReady: Boolean = true,
    rowContentType: String? = null,
) {
    itemsIndexed(
        items = rows,
        key = { rowIndex, row ->
            val first = row.firstOrNull()
            resolveIndexedVideoLazyKey(
                namespace = namespace,
                index = rowIndex,
                bvid = first?.bvid.orEmpty(),
                aid = first?.aid ?: 0L,
                cid = first?.cid ?: 0L
            )
        },
        contentType = { _, _ -> rowContentType },
    ) { _, row ->
        if (!contentReady) {
            RelatedVideoGridRowSkeleton(
                cardLayout = cardLayout,
                cardPresentation = cardPresentation,
            )
        } else CompositionLocalProvider(
            LocalVideoCardSharedElementSourceRoute provides
                resolveRelatedVideoCardHostRoute(
                    LocalVideoCardSharedElementSourceRoute.current, hostBvid,
                )
        ) {
            RelatedVideoGridRow(
                videos = row,
                cardLayout = cardLayout,
                cardPresentation = cardPresentation,
                followingMids = followingMids,
                showUpBadge = showUpBadge,
                onVideoClick = { video ->
                    val navOptions = buildVideoNavigationOptions(
                        targetCid = video.cid,
                        coverUrl = video.pic,
                        fromRecommendation = true,
                    )
                    onRelatedVideoClick(video.bvid, navOptions)
                },
                onUpClick = onUpClick,
            )
        }
    }
}

/** Resolve the real pane width once for all rows in glass, MD3 and Miuix layouts. */
@Composable
internal fun RelatedVideoList(
    cardLayout: HomeFeedCardLayout,
    state: LazyListState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: LazyListScope.(RelatedVideoCardLayout) -> Unit,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    BoxWithConstraints(modifier = modifier, propagateMinConstraints = true) {
        val cardPresentation = with(density) {
            // Match lazy content padding and row padding rounding independently in pixels.
            resolveRelatedVideoListCardLayout(
                viewportWidthPx = constraints.maxWidth,
                horizontalContentPaddingPx = contentPadding.calculateLeftPadding(layoutDirection).roundToPx() +
                    contentPadding.calculateRightPadding(layoutDirection).roundToPx(),
                cardHorizontalPaddingPx = cardLayout.outerPaddingDp.dp.roundToPx(),
                density = density.density,
            )
        }
        AppLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state,
            contentPadding = contentPadding,
        ) {
            content(cardPresentation)
        }
    }
}
