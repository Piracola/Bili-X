package com.android.bilix.app.feature.message.feed

import com.android.bilix.app.core.ui.AppContentColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.coroutines.AccountScopedRequests
import com.android.bilix.app.core.store.TokenManager
import com.android.bilix.app.core.ui.AppTopBar
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppIconButton
import com.android.bilix.app.core.ui.components.AppText
import com.android.bilix.app.core.ui.components.appCombinedClickable
import com.android.bilix.app.core.ui.rememberAppBackIcon
import com.android.bilix.app.data.model.response.MessageFeedCursor
import com.android.bilix.app.data.model.response.SystemNoticeItem
import com.android.bilix.app.data.repository.MessageManagementRepository
import com.android.bilix.app.data.repository.MessageRepository
import com.android.bilix.app.feature.message.MessageConfirmDialog
import com.android.bilix.app.feature.message.messageSecondaryClick

class SystemNoticeViewModel : ViewModel() {
    private val requests = AccountScopedRequests(viewModelScope)
    internal val feed = CommentMessageFeed<SystemNoticeItem>(
        requests = requests,
        itemId = { it.id.toLong() },
        fetch = { id, _ ->
            MessageRepository.getSystemNotices(cursor = id).map { items ->
                CommentMessagePage(
                    cursor = (items.lastOrNull()?.cursor ?: id)?.let { MessageFeedCursor(id = it) },
                    items = items,
                )
            }
        },
        delete = { id -> MessageManagementRepository.deleteSystemNotice(id) },
        deleteFailureText = "删除通知失败",
        onFirstPageLoaded = { items ->
            items.firstOrNull()?.cursor?.takeIf { it > 0 }?.let {
                MessageRepository.updateSystemNoticeCursor(it, requests.identity)
            }
        },
    )
}

@Composable
fun SystemNoticeScreen(
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    viewModel: SystemNoticeViewModel = viewModel(key = "message_SystemNotice_" + TokenManager.accountIdentity.collectAsStateWithLifecycle().value)
) {
    var pendingDelete by remember(TokenManager.accountIdentity.collectAsStateWithLifecycle().value) { mutableStateOf<Int?>(null) }
    pendingDelete?.let { id ->
        MessageConfirmDialog("删除通知", "确定删除该通知？", onDismiss = { pendingDelete = null }) {
            pendingDelete = null
            viewModel.feed.remove(id.toLong())
        }
    }
    CommentMessageList(
        feed = viewModel.feed,
        keyPrefix = "system_notice",
        emptyText = "暂无系统通知",
        topBar = {
            AppTopBar(
                title = "系统通知",
                navigationIcon = {
                    AppIconButton(onClick = onBack) {
                        AppIcon(rememberAppBackIcon(), contentDescription = "返回")
                    }
                }
            )
        },
        skeleton = { index, modifier ->
            MessageFeedNoticeSkeleton(
                slotIndex = index,
                modifier = modifier,
            )
        },
    ) { item, modifier ->
        val annotatedContent = rememberSystemNoticeAnnotatedContent(item.content)
        MessageFeedCard(
            modifier = modifier.fillMaxWidth()
                .appCombinedClickable(onClick = {}, onLongClick = { pendingDelete = item.id })
                .messageSecondaryClick { pendingDelete = item.id }
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppText(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                ClickableText(
                    text = annotatedContent,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = AppContentColors.secondaryText()
                    ),
                    onClick = { offset ->
                        annotatedContent
                            .getStringAnnotations(tag = "link", start = offset, end = offset)
                            .firstOrNull()
                            ?.item
                            ?.let(onOpenLink)
                    }
                )
                AppText(
                    text = item.timeAt,
                    modifier = Modifier
                        .align(Alignment.End),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppContentColors.secondaryText()
                )
            }
        }
    }
}

@Composable
private fun rememberSystemNoticeAnnotatedContent(content: String): AnnotatedString {
    val primaryColor = AppContentColors.accent()
    return remember(content, primaryColor) {
        buildAnnotatedString {
            parseSystemNoticeContentSegments(content).forEach { segment ->
                val link = segment.link
                if (link == null) {
                    append(segment.text)
                } else {
                    pushStringAnnotation(tag = "link", annotation = link)
                    withStyle(SpanStyle(color = primaryColor)) {
                        append(segment.text)
                    }
                    pop()
                }
            }
        }
    }
}
