package com.android.bilix.app.feature.list

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.android.bilix.app.core.ui.components.AppLinearProgressIndicator
import com.android.bilix.app.core.ui.components.PageAwareAsyncImage
import com.android.bilix.app.core.ui.transition.VideoCardSourceChromeSnapshot
import com.android.bilix.app.core.ui.transition.VideoCardSourceCoverPresentation
import com.android.bilix.app.core.ui.transition.resolveVideoCardSourceInfoPresentation
import com.android.bilix.app.core.util.FormatUtils
import com.android.bilix.app.data.model.VideoProgressDisplayState
import com.android.bilix.app.data.model.resolveVideoDisplayProgressState
import com.android.bilix.app.data.model.response.VideoItem
import com.android.bilix.app.feature.personal.PersonalCardSelectMask
import com.android.bilix.app.feature.personal.PersonalCardVideoTransition

@Composable
internal fun VideoItem.rememberDisplayProgress(serverProgress: Int) =
    remember(serverProgress, duration, view_at) {
        resolveVideoDisplayProgressState(
            serverProgressSec = serverProgress,
            durationSec = duration,
            viewAt = view_at,
        )
    }

@Composable
internal fun rememberPersonalCoverRequest(url: String): ImageRequest {
    val context = LocalContext.current
    return remember(url) {
        ImageRequest.Builder(context)
            .data(url)
            .crossfade(false)
            .memoryCacheKey(url)
            .diskCacheKey(url)
            .build()
    }
}

@Composable
internal fun PersonalVideoCover(request: ImageRequest, description: String?) {
    PageAwareAsyncImage(
        dimInDarkTheme = true,
        model = request,
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
internal fun BoxScope.PersonalVideoProgress(progress: VideoProgressDisplayState, selected: Boolean) {
    if (progress.showProgressBar) {
        AppLinearProgressIndicator(
            progress = { progress.progressFraction },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        )
    }
    PersonalCardSelectMask(selected = selected)
}

@OptIn(ExperimentalSharedTransitionApi::class)
internal fun PersonalCardVideoTransition.recordVideo(
    video: VideoItem,
    stacked: Boolean,
    cornerDp: Int,
    owner: String,
    date: String,
    showStats: Boolean,
    showMenu: Boolean,
    progress: VideoProgressDisplayState,
    coverUrl: String,
    onClick: () -> Unit,
) {
    recordPosition(
        bvid = video.bvid,
        stacked = stacked,
        sourceCornerDp = cornerDp,
        chrome = VideoCardSourceChromeSnapshot(
            title = video.title,
            ownerName = owner,
            ownerFaceUrl = video.owner.face,
            viewText = FormatUtils.formatStat(video.stat.view.toLong()),
            danmakuText = FormatUtils.formatStat(video.stat.danmaku.toLong()),
            durationText = FormatUtils.formatDuration(video.duration),
            infoPresentation = resolveVideoCardSourceInfoPresentation(
                publishTimeText = date,
                showStatsInInfo = showStats,
                ownerBeforePublish = true,
                showOverflowMenu = showMenu,
            ),
            coverPresentation = VideoCardSourceCoverPresentation(
                showDurationOnCover = true,
                showHistoryProgressBar = progress.showProgressBar,
                historyProgressFraction = progress.progressFraction,
            ),
            coverUrl = coverUrl,
            coverCacheKey = coverUrl,
        ),
        onClick = onClick,
    )
}
