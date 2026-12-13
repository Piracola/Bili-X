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
import com.android.bilix.app.data.model.response.MessageFeedAtItem
import com.android.bilix.app.data.repository.MessageRepository
import com.android.bilix.app.core.coroutines.AccountScopedRequests
import com.android.bilix.app.core.store.TokenManager

class AtMeViewModel : ViewModel() {
    internal val feed = CommentMessageFeed(
        requests = AccountScopedRequests(viewModelScope),
        itemId = MessageFeedAtItem::id,
        fetch = { id, time ->
            MessageRepository.getAtFeed(cursor = id, cursorTime = time)
                .map { CommentMessagePage(it.cursor, it.items) }
        },
        delete = { id -> MessageRepository.deleteFeedItem(type = 2, id = id) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtMeScreen(
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenSpace: (Long) -> Unit,
    viewModel: AtMeViewModel = viewModel(key = "message_AtMe_" + TokenManager.accountIdentity.collectAsStateWithLifecycle().value)
) {
    CommentMessageList(
        feed = viewModel.feed,
        keyPrefix = "at_me",
        emptyText = "暂无@我消息",
        topBar = {
            AppTopBar(
                title = "@我",
                navigationIcon = {
                    AppIconButton(onClick = onBack) {
                        AppIcon(rememberAppBackIcon(), contentDescription = "返回")
                    }
                }
            )
        },
    ) { item, modifier ->
        CommentMessageCard(
            modifier = modifier,
            id = item.id,
            user = item.user,
            title = "${item.user?.nickname.orEmpty().ifBlank { "用户" }} 在${item.item?.business.orEmpty().ifBlank { "内容" }}中@了我",
            content = item.item?.sourceContent,
            timestamp = item.atTime.toInt(),
            onClick = {
                item.item?.let { content ->
                    buildMessageFeedCommentNavigationLink(
                        nativeUri = content.nativeUri,
                        uri = content.uri,
                        businessId = content.businessId.toInt(),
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
