package com.android.bilix.app.feature.list

import com.android.bilix.app.data.model.resolveVideoDisplayProgressState
import androidx.compose.foundation.layout.Arrangement
import com.android.bilix.app.core.ui.components.VideoStatusBadges
import com.android.bilix.app.core.ui.AppContentColors

import coil3.request.crossfade

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.android.bilix.app.core.ui.transition.videoCardSourceBoundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.android.bilix.app.core.ui.components.PageAwareAsyncImage
import coil3.request.ImageRequest
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.videoCardTitleMaxLines
import com.android.bilix.app.core.ui.videoCardTitleOverflow
import com.android.bilix.app.core.ui.AppSpacingTokens
import com.android.bilix.app.core.ui.ContainerLevel
import com.android.bilix.app.core.ui.LocalAnimatedVisibilityScope
import com.android.bilix.app.core.ui.LocalSharedTransitionScope
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppIconButton
import com.android.bilix.app.core.ui.components.AppLinearProgressIndicator
import com.android.bilix.app.core.ui.components.AppText
import com.android.bilix.app.core.ui.components.UpBadgeName
import com.android.bilix.app.core.ui.transition.LocalVideoCardSharedElementSourceRoute
import com.android.bilix.app.core.ui.transition.LocalVideoSharedTransitionSpeedSettings
import com.android.bilix.app.core.ui.transition.VideoCardSourceChromeSnapshot
import com.android.bilix.app.core.ui.transition.VideoCardSourceCoverPresentation
import com.android.bilix.app.core.ui.transition.VideoCardSourceLayout
import com.android.bilix.app.core.ui.transition.rememberNativeVideoCardSnapshotController
import com.android.bilix.app.core.ui.transition.resolveVideoCardSharedTransitionMotionSpec
import com.android.bilix.app.core.ui.transition.shouldUseVideoCardShellSharedBounds
import com.android.bilix.app.core.ui.transition.withMeasuredCoverDecodeSize
import com.android.bilix.app.core.util.CardPositionManager
import com.android.bilix.app.core.util.FormatUtils
import com.android.bilix.app.data.model.response.VideoItem
import com.android.bilix.app.feature.personal.PersonalCardSelectMask
import com.android.bilix.app.feature.plugin.rememberSponsorFeedBadgeLabel
import com.android.bilix.app.feature.personal.rememberPersonalCardVideoTransition
import com.android.bilix.app.feature.personal.PersonalMediaCardFrame
import com.android.bilix.app.feature.home.components.cards.HorizontalVideoStatRow
import com.android.bilix.app.feature.home.components.cards.VideoCardCoverDurationText
import kotlin.math.roundToInt

internal fun resolveFavoriteDateLabel(
    timestampSeconds: Long,
    nowMs: Long = System.currentTimeMillis(),
): String =
    FormatUtils.formatPublishTime(timestampSeconds, nowMs).takeIf { it.isNotBlank() }
        ?.let { "${it}收藏" }
        .orEmpty()

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun FavoritePersonalCard(
    item: VideoItem,
    stacked: Boolean = false,
    transitionEnabled: Boolean,
    batchMode: Boolean,
    selected: Boolean,
    canRemove: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val sponsorStatusLabel = rememberSponsorFeedBadgeLabel(item.bvid)
    val cardShape = AppShapes.container(ContainerLevel.Card)
    val transition = rememberPersonalCardVideoTransition(
        bvid = item.bvid,
        transitionEnabled = transitionEnabled,
        clipShape = cardShape,
        stacked = stacked,
    )
    val progressState = remember(item.progress, item.duration, item.view_at) {
        resolveVideoDisplayProgressState(
            serverProgressSec = item.progress,
            durationSec = item.duration,
            viewAt = item.view_at,
        )
    }
    val stationaryCoverUrl = remember(item.pic) { FormatUtils.fixImageUrl(item.pic) }
    val stationaryCoverRequest = remember(stationaryCoverUrl) {
        ImageRequest.Builder(context)
            .data(stationaryCoverUrl)
            .crossfade(false)
            .memoryCacheKey(stationaryCoverUrl)
            .diskCacheKey(stationaryCoverUrl)
            .build()
    }
    val cardCornerRadiusDp = AppShapes.containerCornerDp(ContainerLevel.Card).value.roundToInt()
    val triggerClick = {
        if (!batchMode) {
            transition.recordPosition(
                bvid = item.bvid,
                stacked = stacked,
                sourceCornerDp = cardCornerRadiusDp,
                chrome = VideoCardSourceChromeSnapshot(
                    title = item.title,
                    ownerName = item.owner.name.ifBlank { "未知UP主" },
                    ownerFaceUrl = item.owner.face,
                    viewText = FormatUtils.formatStat(item.stat.view.toLong()),
                    danmakuText = FormatUtils.formatStat(item.stat.danmaku.toLong()),
                    durationText = FormatUtils.formatDuration(item.duration),
                    infoPresentation = com.android.bilix.app.core.ui.transition
                        .resolveVideoCardSourceInfoPresentation(
                            publishTimeText = resolveFavoriteDateLabel(item.view_at),
                            showStatsInInfo = true,
                            ownerBeforePublish = true,
                            showOverflowMenu = !batchMode && canRemove && onRemove != null,
                        ),
                    coverPresentation = VideoCardSourceCoverPresentation(
                        showDurationOnCover = true,
                        showHistoryProgressBar = progressState.showProgressBar,
                        historyProgressFraction = progressState.progressFraction,
                    ),
                    coverUrl = stationaryCoverUrl,
                    coverCacheKey = stationaryCoverUrl,
                ),
                onClick = onClick,
            )
        } else {
            onClick()
        }
    }

    PersonalMediaCardFrame(
        stacked = stacked,
        horizontalCoverMaxWidthDp = com.android.bilix.app.feature.home.components.cards.WIDE_LIST_COVER_MAX_WIDTH_DP,
        coverModifier = Modifier.onGloballyPositioned {
            transition.bounds.coverBounds = it.videoCardSourceBoundsInRoot()
        },
        modifier = modifier
            .then(transition.shellModifier)
            .onGloballyPositioned { transition.bounds.cardBounds = it.videoCardSourceBoundsInRoot() },
        nativeSnapshotModifier = transition.nativeCardSnapshot.modifier,
        coverOverlayModifier = transition.nativeCardSnapshot.coverOverlayModifier,
        headlineContent = {
            AppText(
                text = item.title,
                style = com.android.bilix.app.feature.home.components.cards.horizontalVideoCardTypography().title,
                maxLines = videoCardTitleMaxLines(),
                overflow = videoCardTitleOverflow(),
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacingTokens.ExtraSmall)) {
                UpBadgeName(
                    name = item.owner.name.ifBlank { "未知UP主" },
                    nameStyle = com.android.bilix.app.feature.home.components.cards.horizontalVideoCardTypography().author,
                    nameColor = AppContentColors.secondaryText(),
                    overflow = TextOverflow.Visible,
                )
                val dateLabel = resolveFavoriteDateLabel(item.view_at)
                if (dateLabel.isNotBlank()) {
                    AppText(
                        text = dateLabel,
                        style = com.android.bilix.app.feature.home.components.cards.horizontalVideoCardTypography().statistic,
                        color = AppContentColors.secondaryText(),
                        overflow = TextOverflow.Visible,
                    )
                }
                HorizontalVideoStatRow(
                    playText = FormatUtils.formatStat(item.stat.view.toLong()),
                    danmakuText = FormatUtils.formatStat(item.stat.danmaku.toLong()),
                )
            }
        },
        coverContent = {
            PageAwareAsyncImage(
                dimInDarkTheme = true,
                model = stationaryCoverRequest,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        },
        coverOverlayContent = {
            VideoStatusBadges(
                labels = item.statusLabels + listOfNotNull(sponsorStatusLabel),
                modifier = Modifier.align(Alignment.TopEnd).padding(AppSpacingTokens.ExtraSmall),
            )
            VideoCardCoverDurationText(
                text = if (progressState.progressSec > 0 || progressState.progressSec == -1) {
                    resolveHistoryProgressLabel(progressState.progressSec, item.duration)
                } else {
                    FormatUtils.formatDuration(item.duration)
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(AppSpacingTokens.ExtraSmall),
            )
            if (progressState.showProgressBar) {
                AppLinearProgressIndicator(
                    progress = { progressState.progressFraction },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                )
            }
            PersonalCardSelectMask(selected = selected)
        },
        selected = selected,
        trailingContent = if (!batchMode && canRemove && onRemove != null) {
            {
                AppIconButton(
                    onClick = onRemove,
                ) {
                    if (stacked) {
                        // 堆叠卡：字形对齐锚点右下，落在日期行上；48dp 触控区不变。
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            AppIcon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "移出收藏夹",
                                tint = AppContentColors.secondaryText(),
                            )
                        }
                    } else {
                        AppIcon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "移出收藏夹",
                            tint = AppContentColors.secondaryText(),
                        )
                    }
                }
            }
        } else null,
        onClick = triggerClick,
        onLongClick = onLongClick,
    )
}
