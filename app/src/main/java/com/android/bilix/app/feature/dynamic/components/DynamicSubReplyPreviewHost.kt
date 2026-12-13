package com.android.bilix.app.feature.dynamic.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.android.bilix.app.data.model.response.ReplyItem
import com.android.bilix.app.feature.dynamic.resolveDynamicThreadReactionIds
import com.android.bilix.app.feature.video.ui.components.ReplyMenuCallbacks
import com.android.bilix.app.feature.video.ui.components.SubReplySheet
import com.android.bilix.app.feature.video.viewmodel.SubReplySortMode
import com.android.bilix.app.feature.video.viewmodel.SubReplyUiState

@Composable
fun DynamicSubReplyPreviewHost(
    state: SubReplyUiState,
    onDismiss: () -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onSortModeChange: (SubReplySortMode) -> Unit,
    onUserClick: (Long) -> Unit,
    onReplyClick: ((ReplyItem) -> Unit)? = null,
    onCommentLike: ((Long) -> Unit)? = null,
    onCommentHate: ((Long) -> Unit)? = null,
    currentMid: Long = 0L,
    onDeleteComment: ((Long) -> Unit)? = null,
    onUrlClick: ((String) -> Unit)? = null,
    pinnedReplyIds: Set<Long> = emptySet(),
    menuCallbacks: ReplyMenuCallbacks? = null,
    onCoveredBlurProgressChange: ((Float) -> Unit)? = null,
) {
    val emoteCatalogSessionKey = DynamicEmoteCatalog.currentSessionKey()
    var emoteMap by remember(emoteCatalogSessionKey) {
        mutableStateOf(DynamicEmoteCatalog.snapshot())
    }
    LaunchedEffect(emoteCatalogSessionKey) {
        emoteMap = DynamicEmoteCatalog.ensureLoaded()
    }
    val commentPreview = remember { CommentImagePreview() }
    val previewPageMotion = remember { ImagePreviewPageMotion() }

    commentPreview.Host(useSourceKey = true, pageMotion = previewPageMotion)

    val likedComments = remember(state.rootReply, state.items) {
        resolveDynamicThreadReactionIds(state, action = 1)
    }
    val hatedComments = remember(state.rootReply, state.items) {
        resolveDynamicThreadReactionIds(state, action = 2)
    }

    SubReplySheet(
        state = state,
        sheetSurfaceModifier = previewPageMotion.backdropModifier,
        emoteMap = emoteMap,
        onDismiss = onDismiss,
        onLoadMore = onLoadMore,
        onRefresh = onRefresh,
        onSortModeChange = onSortModeChange,
        onAvatarClick = { mid ->
            val parsedMid = mid.toLongOrNull() ?: return@SubReplySheet
            onDismiss()
            onUserClick(parsedMid)
        },
        onReplyClick = onReplyClick,
        onUrlClick = onUrlClick,
        onCommentLike = onCommentLike,
        likedComments = likedComments,
        onCommentHate = onCommentHate,
        hatedComments = hatedComments,
        currentMid = currentMid,
        onDeleteComment = onDeleteComment,
        pinnedReplyIds = pinnedReplyIds,
        menuCallbacks = menuCallbacks,
        onImagePreview = commentPreview::show,
        onCoveredBlurProgressChange = onCoveredBlurProgressChange,
    )
}
