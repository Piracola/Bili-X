package com.android.bilix.app.feature.message.feed

import com.android.bilix.app.core.ui.AppContentColors
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.bilix.app.core.coroutines.AccountScopedRequests
import com.android.bilix.app.core.store.TokenManager
import com.android.bilix.app.core.ui.AppTopBar
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppIconButton
import com.android.bilix.app.core.ui.components.AppText
import com.android.bilix.app.core.ui.components.appCombinedClickable
import com.android.bilix.app.core.ui.rememberAppBackIcon
import com.android.bilix.app.data.model.response.MessageFeedLikeItem
import com.android.bilix.app.data.repository.MessageRepository
import com.android.bilix.app.feature.message.MessageAction
import com.android.bilix.app.feature.message.MessageActionDialog
import com.android.bilix.app.feature.message.MessageConfirmDialog
import com.android.bilix.app.feature.message.messageSecondaryClick

class LikeMeViewModel : ViewModel() {
    internal val feed = CommentMessageFeed<MessageFeedLikeItem>(
        requests = AccountScopedRequests(viewModelScope),
        itemId = MessageFeedLikeItem::id,
        fetch = { id, time ->
            MessageRepository.getLikeFeed(cursor = id, cursorTime = time)
                .map { data ->
                    CommentMessagePage(
                        cursor = data.total?.cursor,
                        items = data.total?.items,
                        secondaryItems = data.latest?.items,
                    )
                }
        },
        delete = { id -> MessageRepository.deleteFeedItem(type = 0, id = id) },
        updateItemAction = { item ->
            val enableNotifications = item.noticeState == 1
            MessageRepository.setLikeFeedNotice(id = item.id, enabled = enableNotifications)
                .map { item.copy(noticeState = if (enableNotifications) 0 else 1) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LikeMeScreen(
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenSpace: (Long) -> Unit,
    viewModel: LikeMeViewModel = viewModel(key = "message_LikeMe_" + TokenManager.accountIdentity.collectAsStateWithLifecycle().value)
) {
    val account by TokenManager.accountIdentity.collectAsStateWithLifecycle()
    var detailId by rememberSaveable(account) { mutableLongStateOf(0L) }
    var detailLink by rememberSaveable(account) { mutableStateOf("") }
    if (detailId > 0L) {
        LikeDetailScreen(cardId = detailId, contentLink = detailLink,
            onBack = { detailId = 0L }, onOpenLink = onOpenLink, onOpenSpace = onOpenSpace)
        return
    }
    val feed = viewModel.feed
    CommentMessageList(
        feed = feed,
        keyPrefix = "like_me",
        emptyText = "暂无点赞消息",
        topBar = {
            AppTopBar(
                title = "收到的赞",
                navigationIcon = {
                    AppIconButton(onClick = onBack) {
                        AppIcon(rememberAppBackIcon(), contentDescription = "返回")
                    }
                }
            )
        },
        sections = listOf(
            CommentMessageSection(
                keyPrefix = "latest",
                title = "最新",
                items = { it.secondaryItems },
                card = { item, modifier ->
                    LikeMeCard(
                        item = item,
                        modifier = modifier,
                        onClick = {
                            if (item.counts > 1) {
                                detailId = item.id
                                detailLink = item.item?.nativeUri?.takeIf { it.contains("://") } ?: item.item?.uri.orEmpty()
                            } else {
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
                            }
                        },
                        onUserClick = {
                            item.users?.firstOrNull()?.mid?.takeIf { it > 0 }?.let(onOpenSpace)
                        },
                        onToggleNotice = { feed.updateItem(item) },
                        onRemove = { feed.remove(item.id, secondary = true) }
                    )
                }
            ),
            CommentMessageSection(
                keyPrefix = "total",
                title = "累计",
                items = { it.items },
                card = { item, modifier ->
                    LikeMeCard(
                        item = item,
                        modifier = modifier,
                        onClick = {
                            if (item.counts > 1) {
                                detailId = item.id
                                detailLink = item.item?.nativeUri?.takeIf { it.contains("://") } ?: item.item?.uri.orEmpty()
                            } else {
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
                            }
                        },
                        onUserClick = {
                            item.users?.firstOrNull()?.mid?.takeIf { it > 0 }?.let(onOpenSpace)
                        },
                        onToggleNotice = { feed.updateItem(item) },
                        onRemove = { feed.remove(item.id) }
                    )
                }
            )
        ),
        contentVerticalPadding = 10.dp,
        card = { _, _ -> }
    )
}

@Composable
private fun LikeMeCard(
    item: MessageFeedLikeItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onUserClick: () -> Unit,
    onToggleNotice: () -> Unit,
    onRemove: () -> Unit
) {
    val firstUser = item.users?.firstOrNull()
    var showMenu by remember(item.id) { mutableStateOf(false) }
    var confirmation by remember(item.id) { mutableStateOf<String?>(null) }
    if (showMenu) MessageActionDialog(
        actions = listOf(
            MessageAction("删除") { confirmation = "delete" },
            MessageAction(if (item.noticeState == 1) "接收通知" else "不再通知") { if (item.noticeState == 1) onToggleNotice() else confirmation = "notice" },
        ), onDismiss = { showMenu = false },
    )
    confirmation?.let { action -> MessageConfirmDialog(
        if (action == "delete") "删除" else "不再通知",
        if (action == "delete") "该条通知删除后，当有新点赞时会重新出现在列表，是否继续？" else "这条内容的点赞将不再通知，但仍可在列表内查看，是否继续？",
        onDismiss = { confirmation = null },
    ) { confirmation = null; if (action == "delete") onRemove() else onToggleNotice() } }
    MessageFeedCard(
        modifier = modifier
            .fillMaxWidth()
            .appCombinedClickable(onClick = onClick, onLongClick = { showMenu = true })
            .messageSecondaryClick { showMenu = true }
    ) {
        Row(modifier = Modifier.padding(14.dp)) {
            MessageFeedUserAvatar(
                avatarUrl = firstUser?.avatar.orEmpty(),
                mid = firstUser?.mid,
                onClick = onUserClick,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = buildString {
                        append(firstUser?.nickname.orEmpty().ifBlank { "用户" })
                        if (item.counts > 1) append(" 等${item.counts}人")
                        append(" 赞了我的")
                        append(item.item?.business.orEmpty().ifBlank { "内容" })
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                item.item?.title?.takeIf { it.isNotBlank() }?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    AppText(text = it, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppText(
                        text = formatMessageFeedTime(item.likeTime),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppContentColors.secondaryText()
                    )

                }
            }
        }
    }
}
