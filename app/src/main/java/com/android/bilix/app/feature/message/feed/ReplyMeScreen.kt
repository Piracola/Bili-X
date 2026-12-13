package com.android.bilix.app.feature.message.feed

import androidx.compose.material3.ExperimentalMaterial3Api
import com.android.bilix.app.core.ui.components.AppIcon
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.bilix.app.core.ui.AppTopBar
import com.android.bilix.app.core.ui.rememberAppBackIcon
import com.android.bilix.app.core.ui.components.AppIconButton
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
    CommentMessageList(
        feed = viewModel.feed,
        keyPrefix = "reply_me",
        emptyText = "暂无回复消息",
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
        },
    ) { item, modifier ->
        CommentMessageCard(
            modifier = modifier,
            id = item.id,
            user = item.user,
            title = buildString {
                append(item.user?.nickname.orEmpty().ifBlank { "用户" })
                append(if (item.isMulti == 1) " 等人" else "")
                append(" 回复了你的")
                append(item.item?.business.orEmpty().ifBlank { "内容" })
            },
            content = item.item?.sourceContent,
            timestamp = item.replyTime,
            quote = firstNonBlank(item.item?.targetReplyContent, item.item?.rootReplyContent),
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
            onOpenSpace = onOpenSpace,
            onRemove = { viewModel.feed.remove(item.id) },
        )
    }
}
