package com.android.bilix.app.feature.message.feed

import com.android.bilix.app.core.ui.AppContentColors

import com.android.bilix.app.core.ui.components.appCombinedClickable
import androidx.compose.runtime.*
import com.android.bilix.app.feature.message.*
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
import androidx.compose.material3.ExperimentalMaterial3Api
import com.android.bilix.app.core.ui.components.AppIcon
import androidx.compose.material3.MaterialTheme
import com.android.bilix.app.core.ui.components.AppText
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import android.widget.Toast
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.bilix.app.feature.message.MessageAppScaffold as AppScaffold
import com.android.bilix.app.core.ui.AppTopBar
import com.android.bilix.app.core.ui.AdaptivePullToRefreshBox
import com.android.bilix.app.core.ui.rememberAppBackIcon
import com.android.bilix.app.core.ui.components.AppIconButton
import com.android.bilix.app.core.ui.components.LocalAppBulletinController
import com.android.bilix.app.core.ui.components.showOrToast
import com.android.bilix.app.data.model.response.MessageFeedReplyItem
import com.android.bilix.app.data.repository.MessageRepository
import com.android.bilix.app.core.coroutines.AccountScopedRequests
import com.android.bilix.app.core.store.TokenManager

class ReplyMeViewModel : ViewModel() {
    internal val feed = CommentMessageFeed(
        requests = AccountScopedRequests(viewModelScope),
        itemId = MessageFeedReplyItem::id,
        fetch = { id, time ->
            MessageRepository.getReplyFeed(cursor = id, cursorTime = time)
                .map { CommentMessagePage(it.cursor, it.items) }
        },
        delete = { id -> MessageRepository.deleteFeedItem(type = 1, id = id) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReplyMeScreen(
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenSpace: (Long) -> Unit,
    viewModel: ReplyMeViewModel = viewModel(key = "message_ReplyMe_" + TokenManager.accountIdentity.collectAsStateWithLifecycle().value)
) {
    val feed = viewModel.feed
    val context = LocalContext.current
    val bulletinController = com.android.bilix.app.core.ui.components.LocalAppBulletinController.current
    val uiState by feed.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, context, bulletinController) {
        feed.events.collect { message ->
            bulletinController.showOrToast(
                context = context,
                message = message,
            )
        }
    }

    AppScaffold(
        blurContentReady = !uiState.isLoading,
        topBar = {
            AppTopBar(
                title = "回复我的",
                navigationIcon = {
                    AppIconButton(onClick = onBack) {
                        AppIcon(rememberAppBackIcon(), contentDescription = "返回")
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    scrolledContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
            )
        }
    ) { paddingValues ->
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
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = paddingValues.calculateTopPadding() + 12.dp, bottom = paddingValues.calculateBottomPadding() + 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when {
                        uiState.isLoading -> {
                            items(
                                count = MESSAGE_FEED_SKELETON_ITEM_COUNT,
                                key = { index -> "reply_me_skeleton_$index" },
                                contentType = { MESSAGE_FEED_CARD_CONTENT_TYPE }
                            ) { index ->
                                MessageFeedCardSkeleton(
                                    slotIndex = index,
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }

                        uiState.error != null -> {
                            item(key = "reply_me_error") {
                                MessageFeedError(
                                    text = uiState.error ?: "加载失败",
                                    onRetry = feed::loadInitial,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f)
                                )
                            }
                        }

                        uiState.items.isEmpty() -> {
                            item(key = "reply_me_empty") {
                                MessageFeedEmpty(
                                    text = "暂无回复消息",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f)
                                )
                            }
                        }

                        else -> {
                            items(
                                items = uiState.items,
                                key = { it.id },
                                contentType = { MESSAGE_FEED_CARD_CONTENT_TYPE }
                            ) { item ->
                                ReplyMeCard(
                                    modifier = Modifier.animateItem(),
                                    item = item,
                                    onClick = {
                                        item.item?.let { content ->
                                            buildMessageFeedCommentNavigationLink(
                                                nativeUri = content.nativeUri,
                                                uri = content.uri,
                                                businessId = content.businessId,
                                                subjectId = content.subjectId,
                                                rootId = content.rootId,
                                                sourceId = content.sourceId,
                                                targetId = content.targetId,
                                                business = content.business
                                            )?.let(onOpenLink)
                                        }
                                    },
                                    onUserClick = {
                                        item.user?.mid?.takeIf { it > 0 }?.let(onOpenSpace)
                                    },
                                    onRemove = { feed.remove(item.id) }
                                )
                            }
                        }
                    }

                    if (uiState.hasMore || uiState.isLoadingMore) {
                        item(key = "reply_me_load_more") {
                            LaunchedEffect(uiState.cursor?.id, uiState.loadMoreError) {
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
private fun ReplyMeCard(
    item: MessageFeedReplyItem,
    onClick: () -> Unit,
    onUserClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmDelete by remember(item.id) { mutableStateOf(false) }
    if (confirmDelete) MessageConfirmDialog("删除通知", "确定删除该通知？", onDismiss = { confirmDelete = false }) { confirmDelete = false; onRemove() }
    MessageFeedCard(
        modifier = modifier
            .fillMaxWidth()
            .appCombinedClickable(onClick = onClick, onLongClick = { confirmDelete = true })
            .messageSecondaryClick { confirmDelete = true }
    ) {
        Row(modifier = Modifier.padding(14.dp)) {
            MessageFeedUserAvatar(
                avatarUrl = item.user?.avatar.orEmpty(),
                mid = item.user?.mid,
                onClick = onUserClick,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = buildString {
                        append(item.user?.nickname.orEmpty().ifBlank { "用户" })
                        append(if (item.isMulti == 1) " 等人" else "")
                        append(" 回复了你的")
                        append(item.item?.business.orEmpty().ifBlank { "内容" })
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                item.item?.sourceContent?.takeIf { it.isNotBlank() }?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    AppText(text = it, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                firstNonBlank(item.item?.targetReplyContent, item.item?.rootReplyContent)?.let {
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
                        text = formatMessageFeedTime(item.replyTime),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.secondaryText()
                    )

                }
            }
        }
    }
}
