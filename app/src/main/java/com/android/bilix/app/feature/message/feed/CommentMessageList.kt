package com.android.bilix.app.feature.message.feed

import com.android.bilix.app.core.ui.AppContentColors
import com.android.bilix.app.core.ui.components.appCombinedClickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.android.bilix.app.feature.message.MessageConfirmDialog
import com.android.bilix.app.feature.message.messageSecondaryClick
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import com.android.bilix.app.core.ui.components.AppLazyColumn as LazyColumn
import com.android.bilix.app.core.util.responsiveContentWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import com.android.bilix.app.core.ui.components.AppText
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.bilix.app.feature.message.MessageAppScaffold as AppScaffold
import com.android.bilix.app.core.ui.AdaptivePullToRefreshBox
import com.android.bilix.app.core.ui.components.LocalAppBulletinController
import com.android.bilix.app.core.ui.components.showOrToast
import com.android.bilix.app.data.model.response.MessageFeedUser
import kotlinx.collections.immutable.ImmutableList

internal class CommentMessageSection<T : Any>(
    val keyPrefix: String,
    val title: String,
    val items: (CommentMessageState<T>) -> ImmutableList<T>,
    val card: @Composable (T, Modifier) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T : Any> CommentMessageList(
    feed: CommentMessageFeed<T>,
    keyPrefix: String,
    emptyText: String,
    topBar: @Composable () -> Unit,
    sections: List<CommentMessageSection<T>>? = null,
    contentVerticalPadding: Dp = 12.dp,
    skeleton: @Composable (Int, Modifier) -> Unit = { index, modifier ->
        MessageFeedCardSkeleton(slotIndex = index, modifier = modifier)
    },
    card: @Composable (T, Modifier) -> Unit,
) {
    val context = LocalContext.current
    val bulletinController = LocalAppBulletinController.current
    val uiState by feed.uiState.collectAsStateWithLifecycle()
    val contentEmpty = if (sections == null) uiState.items.isEmpty() else sections.all { it.items(uiState).isEmpty() }
    LaunchedEffect(feed, context, bulletinController) {
        feed.events.collect { message ->
            bulletinController.showOrToast(context = context, message = message)
        }
    }

    AppScaffold(blurContentReady = !uiState.isLoading, topBar = topBar) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // 骨架与真实卡片共用同一个 LazyColumn 与同一个 contentType：数据到达时
            // LazyList 在原地替换 item（配合 animateItem 交叉淡入），不再整棵子树重建。
            AdaptivePullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = feed::refresh,
                indicatorTopInset = paddingValues.calculateTopPadding(),
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().responsiveContentWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = paddingValues.calculateTopPadding() + contentVerticalPadding,
                        bottom = paddingValues.calculateBottomPadding() + contentVerticalPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when {
                        uiState.isLoading -> {
                            items(
                                count = MESSAGE_FEED_SKELETON_ITEM_COUNT,
                                key = { index -> "${keyPrefix}_skeleton_$index" },
                                contentType = { MESSAGE_FEED_CARD_CONTENT_TYPE }
                            ) { index ->
                                skeleton(index, Modifier.animateItem())
                            }
                        }

                        uiState.error != null -> {
                            item(key = "${keyPrefix}_error") {
                                MessageFeedError(
                                    text = uiState.error ?: "加载失败",
                                    onRetry = feed::loadInitial,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f)
                                )
                            }
                        }

                        contentEmpty -> {
                            item(key = "${keyPrefix}_empty") {
                                MessageFeedEmpty(
                                    text = emptyText,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f)
                                )
                            }
                        }

                        else -> {
                            if (sections != null) {
                                sections.forEach { section ->
                                    val sectionItems = section.items(uiState)
                                    if (sectionItems.isNotEmpty()) {
                                        item(key = "${keyPrefix}_${section.keyPrefix}_header") {
                                            MessageFeedSectionHeader(
                                                text = section.title,
                                                modifier = Modifier.padding(vertical = 6.dp)
                                            )
                                        }
                                        items(
                                            items = sectionItems,
                                            key = { item -> "${section.keyPrefix}_${feed.itemId(item)}" },
                                            contentType = { MESSAGE_FEED_CARD_CONTENT_TYPE }
                                        ) { item ->
                                            section.card(item, Modifier.animateItem())
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = uiState.items,
                                    key = feed.itemId,
                                    contentType = { MESSAGE_FEED_CARD_CONTENT_TYPE }
                                ) { item ->
                                    card(item, Modifier.animateItem())
                                }
                            }
                        }
                    }

                    if (uiState.hasMore || uiState.isLoadingMore) {
                        item(key = "${keyPrefix}_load_more") {
                            LaunchedEffect(uiState.cursor, uiState.loadMoreError) {
                                if (uiState.loadMoreError == null) feed.loadMore()
                            }
                            uiState.loadMoreError?.let { AppText(it) }
                            MessageFeedLoadMore(
                                isLoadingMore = uiState.isLoadingMore,
                                hasMore = uiState.hasMore,
                                onLoadMore = feed::loadMore
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CommentMessageCard(
    modifier: Modifier,
    id: Long,
    user: MessageFeedUser?,
    title: String,
    content: String?,
    timestamp: Int,
    quote: String? = null,
    onClick: () -> Unit,
    onOpenSpace: (Long) -> Unit,
    onRemove: () -> Unit,
) {
    var confirmDelete by remember(id) { mutableStateOf(false) }
    if (confirmDelete) {
        MessageConfirmDialog("删除通知", "确定删除该通知？", onDismiss = { confirmDelete = false }) {
            confirmDelete = false
            onRemove()
        }
    }
    MessageFeedCard(
        modifier = modifier
            .fillMaxWidth()
            .appCombinedClickable(onClick = onClick, onLongClick = { confirmDelete = true })
            .messageSecondaryClick { confirmDelete = true }
    ) {
        Row(modifier = Modifier.padding(14.dp)) {
            MessageFeedUserAvatar(
                avatarUrl = user?.avatar.orEmpty(),
                mid = user?.mid,
                onClick = { user?.mid?.takeIf { it > 0 }?.let(onOpenSpace) },
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                content?.takeIf { it.isNotBlank() }?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    AppText(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                quote?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    AppText(
                        text = "| $it",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.secondaryText(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppText(
                        text = formatMessageFeedTime(timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.secondaryText()
                    )
                }
            }
        }
    }
}
