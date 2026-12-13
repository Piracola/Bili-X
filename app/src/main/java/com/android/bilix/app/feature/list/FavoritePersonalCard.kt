package com.android.bilix.app.feature.list

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.AppSpacingTokens
import com.android.bilix.app.core.ui.ContainerLevel
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppIconButton
import com.android.bilix.app.core.ui.components.AppText
import com.android.bilix.app.core.ui.components.UpBadgeName
import com.android.bilix.app.core.ui.components.VideoStatusBadges
import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.rounded.Close
import com.android.bilix.app.core.ui.transition.videoCardSourceBoundsInRoot
import com.android.bilix.app.core.ui.videoCardTitleMaxLines
import com.android.bilix.app.core.ui.videoCardTitleOverflow
import com.android.bilix.app.core.util.FormatUtils
import com.android.bilix.app.data.model.response.VideoItem
import com.android.bilix.app.feature.home.components.cards.HorizontalVideoStatRow
import com.android.bilix.app.feature.home.components.cards.VideoCardCoverDurationText
import com.android.bilix.app.feature.personal.PersonalMediaCardFrame
import com.android.bilix.app.feature.personal.rememberPersonalCardVideoTransition
import com.android.bilix.app.feature.plugin.rememberSponsorFeedBadgeLabel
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
    val sponsorStatusLabel = rememberSponsorFeedBadgeLabel(item.bvid)
    val cardShape = AppShapes.container(ContainerLevel.Card)
    val transition = rememberPersonalCardVideoTransition(
        bvid = item.bvid,
        transitionEnabled = transitionEnabled,
        clipShape = cardShape,
        stacked = stacked,
    )
    val progressState = item.rememberDisplayProgress(item.progress)
    val stationaryCoverUrl = remember(item.pic) { FormatUtils.fixImageUrl(item.pic) }
    val stationaryCoverRequest = rememberPersonalCoverRequest(stationaryCoverUrl)
    val cardCornerRadiusDp = AppShapes.containerCornerDp(ContainerLevel.Card).value.roundToInt()
    val triggerClick = {
        if (!batchMode) {
            transition.recordVideo(
                video = item,
                stacked = stacked,
                cornerDp = cardCornerRadiusDp,
                owner = item.owner.name.ifBlank { "未知UP主" },
                date = resolveFavoriteDateLabel(item.view_at),
                showStats = true,
                showMenu = canRemove && onRemove != null,
                progress = progressState,
                coverUrl = stationaryCoverUrl,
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
            PersonalVideoCover(stationaryCoverRequest, item.title)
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
            PersonalVideoProgress(progressState, selected)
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
