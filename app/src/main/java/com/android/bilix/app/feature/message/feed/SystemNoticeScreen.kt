package com.android.bilix.app.feature.message.feed

import com.android.bilix.app.core.ui.AppContentColors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.android.bilix.app.core.ui.components.AppLazyColumn as LazyColumn
import com.android.bilix.app.core.util.responsiveContentWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.ExperimentalMaterial3Api
import com.android.bilix.app.core.ui.components.AppIcon
import androidx.compose.material3.MaterialTheme
import com.android.bilix.app.core.ui.components.AppText
import com.android.bilix.app.core.ui.components.appCombinedClickable
import androidx.compose.runtime.*
import com.android.bilix.app.feature.message.*
import com.android.bilix.app.data.repository.MessageManagementRepository
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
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
import com.android.bilix.app.data.model.response.MessageFeedCursor
import com.android.bilix.app.data.model.response.SystemNoticeItem
import com.android.bilix.app.data.repository.MessageRepository
import com.android.bilix.app.core.coroutines.AccountScopedRequests
import com.android.bilix.app.core.store.TokenManager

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemNoticeScreen(
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    viewModel: SystemNoticeViewModel = viewModel(key = "message_SystemNotice_" + TokenManager.accountIdentity.collectAsStateWithLifecycle().value)
) {
    val context = LocalContext.current
    val bulletinController = com.android.bilix.app.core.ui.components.LocalAppBulletinController.current
    val uiState by viewModel.feed.uiState.collectAsStateWithLifecycle()
    var pendingDelete by remember(TokenManager.accountIdentity.collectAsStateWithLifecycle().value) { mutableStateOf<Int?>(null) }
    pendingDelete?.let { id -> MessageConfirmDialog("删除通知", "确定删除该通知？", onDismiss = { pendingDelete = null }) { pendingDelete = null; viewModel.feed.remove(id.toLong()) } }
    LaunchedEffect(viewModel, context, bulletinController) {
        viewModel.feed.events.collect { message ->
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
                title = "系统通知",
                navigationIcon = {
                    AppIconButton(onClick = onBack) {
                        AppIcon(rememberAppBackIcon(), contentDescription = "返回")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // 骨架与真实卡片共用同一个 LazyColumn 与同一个 contentType：数据到达时
            // LazyList 在原地替换 item（配合 animateItem 交叉淡入），不再整棵子树重建。
            // Scaffold body already below topBar.
            AdaptivePullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = viewModel.feed::refresh,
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
                                key = { index -> "system_notice_skeleton_$index" },
                                contentType = { MESSAGE_FEED_CARD_CONTENT_TYPE }
                            ) { index ->
                                MessageFeedNoticeSkeleton(
                                    slotIndex = index,
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }

                        uiState.error != null -> {
                            item(key = "system_notice_error") {
                                MessageFeedError(
                                    text = uiState.error ?: "加载失败",
                                    onRetry = viewModel.feed::loadInitial,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillParentMaxHeight(0.6f)
                                )
                            }
                        }

                        uiState.items.isEmpty() -> {
                            item(key = "system_notice_empty") {
                                MessageFeedEmpty(
                                    text = "暂无系统通知",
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
                                val annotatedContent = rememberSystemNoticeAnnotatedContent(item.content)
                                MessageFeedCard(modifier = Modifier.fillMaxWidth().animateItem()
                                    .appCombinedClickable(onClick = {}, onLongClick = { pendingDelete = item.id })
                                    .messageSecondaryClick { pendingDelete = item.id }) {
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
                    }

                    if (uiState.hasMore || uiState.isLoadingMore) {
                        item(key = "system_notice_load_more") {
                            LaunchedEffect(uiState.cursor, uiState.loadMoreError) {
                                if (uiState.loadMoreError == null) viewModel.feed.loadMore()
                            }
                            uiState.loadMoreError?.let { AppText(it) }
                            MessageFeedLoadMore(
                                isLoadingMore = uiState.isLoadingMore,
                                hasMore = uiState.hasMore,
                                onLoadMore = viewModel.feed::loadMore
                            )
                        }
                    }
                }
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
