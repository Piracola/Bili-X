package com.android.bilix.app.feature.video.screen

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.feature.video.ui.components.CommentInputDialog
import com.android.bilix.app.feature.video.ui.components.DanmakuSendDialog
import com.android.bilix.app.feature.video.ui.components.shouldUseInlineDanmakuComposer
import com.android.bilix.app.feature.video.viewmodel.CommentComposerDraft
import com.android.bilix.app.feature.video.viewmodel.CommentUiState
import com.android.bilix.app.feature.video.viewmodel.VideoComposerDraftState
import com.android.bilix.app.feature.video.viewmodel.VideoPlaybackViewModel
import com.android.bilix.app.feature.video.viewmodel.commentComposerDraftKey
import kotlinx.coroutines.launch

@androidx.compose.runtime.Stable
internal data class VideoDetailInputOverlayLayoutInfo(
    val screenHeightPx: Int,
    val topReservedPx: State<Int>,
)

@Immutable
private data class DanmakuInputSnapshot(
    val visible: Boolean,
    val isSending: Boolean,
    val vipColorAvailable: Boolean,
    val initialColor: Int,
    val initialMode: Int,
    val initialFontSize: Int,
    val initialText: String,
    val initialAttentionCommand: Boolean,
)

@Immutable
private data class DanmakuInputActions(
    val dismiss: () -> Unit,
    val send: (String, Int, Int, Int, Boolean) -> Unit,
    val updateDraft: (String, Boolean) -> Unit,
    val updateSelection: (Int, Int, Int) -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VideoDetailInputOverlayAdapter(
    context: Context,
    configuration: Configuration,
    viewModel: VideoPlaybackViewModel,
    commentStateHandle: State<CommentUiState>,
    showCommentInput: Boolean,
    isLandscape: Boolean,
    isFullscreenMode: Boolean,
    isPortraitFullscreen: Boolean,
    videoPlayerRootBottomPx: State<Int>,
    hideStatusBars: Boolean,
    immersiveStatusBarBackdropEnabled: Boolean,
    currentVideoPositionMsProvider: () -> Long,
): VideoDetailInputOverlayLayoutInfo {
    val showDanmakuDialog by viewModel.showDanmakuDialog.collectAsStateWithLifecycle()
    val isSendingDanmaku by viewModel.isSendingDanmaku.collectAsStateWithLifecycle()
    val composerDrafts by viewModel.composerDrafts.collectAsStateWithLifecycle()
    val playbackState by viewModel.uiState.collectAsStateWithLifecycle()
    val rememberedDanmakuSendColor by SettingsManager.getDanmakuSendColor(context)
        .collectAsStateWithLifecycle(initialValue = 16_777_215)
    val rememberedDanmakuSendMode by SettingsManager.getDanmakuSendMode(context)
        .collectAsStateWithLifecycle(initialValue = 1)
    val rememberedDanmakuSendFontSize by SettingsManager.getDanmakuSendFontSize(context)
        .collectAsStateWithLifecycle(initialValue = 25)
    val preferenceScope = rememberCoroutineScope()
    val fallbackPlayerBottomPx = with(LocalDensity.current) {
        val playerHeight = configuration.screenWidthDp.dp * 9f / 16f
        val stableStatusBar = resolveVideoDetailStableStatusBarHeightDp(
            visibleStatusBarHeightDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().value,
            statusBarIgnoringVisibilityHeightDp = WindowInsets.statusBarsIgnoringVisibility
                .asPaddingValues().calculateTopPadding().value,
            hideStatusBars = hideStatusBars,
        )
        val playerTopInset = resolveVideoDetailPortraitPlayerTopInsetDp(
            stableStatusBarHeightDp = stableStatusBar,
            hideStatusBars = hideStatusBars,
            immersiveStatusBarBackdropEnabled = immersiveStatusBarBackdropEnabled,
        ).dp
        (playerHeight + playerTopInset).toPx().toInt()
    }
    val topReservedPx = remember(
        isLandscape,
        isFullscreenMode,
        isPortraitFullscreen,
        videoPlayerRootBottomPx,
        fallbackPlayerBottomPx,
    ) {
        derivedStateOf(structuralEqualityPolicy()) {
            resolveDanmakuDialogTopReservePx(
                isLandscape = isLandscape,
                isFullscreenMode = isFullscreenMode,
                isPortraitFullscreen = isPortraitFullscreen,
                playerBottomPx = videoPlayerRootBottomPx.value.takeIf { it > 0 },
                fallbackPlayerBottomPx = fallbackPlayerBottomPx,
            )
        }
    }

    VideoDetailDanmakuInputOverlayContent(
        snapshot = DanmakuInputSnapshot(
            visible = showDanmakuDialog && !shouldUseInlineDanmakuComposer(isFullscreenMode),
            isSending = isSendingDanmaku,
            vipColorAvailable = (playbackState as? com.android.bilix.app.feature.video.viewmodel.VideoPlaybackUiState.Success)?.isVip == true,
            initialColor = rememberedDanmakuSendColor,
            initialMode = rememberedDanmakuSendMode,
            initialFontSize = rememberedDanmakuSendFontSize,
            initialText = composerDrafts.danmaku.text,
            initialAttentionCommand = composerDrafts.danmaku.attentionCommand,
        ),
        actions = DanmakuInputActions(
            dismiss = viewModel::hideDanmakuSendDialog,
            send = viewModel::sendDanmaku,
            updateDraft = viewModel::updateDanmakuDraft,
            updateSelection = { color, mode, fontSize ->
                preferenceScope.launch {
                    SettingsManager.setDanmakuSendColor(context, color)
                    SettingsManager.setDanmakuSendMode(context, mode)
                    SettingsManager.setDanmakuSendFontSize(context, fontSize)
                }
            },
        ),
        topReservedPx = topReservedPx,
    )

    VideoCommentComposer(
        viewModel = viewModel,
        composerDrafts = composerDrafts,
        commentStateHandle = commentStateHandle,
        visible = showCommentInput && !isPortraitFullscreen,
        currentVideoPositionMsProvider = currentVideoPositionMsProvider,
    )
    val screenHeightPx = with(LocalDensity.current) { configuration.screenHeightDp.dp.roundToPx() }
    return VideoDetailInputOverlayLayoutInfo(screenHeightPx, topReservedPx)
}

@Composable
private fun VideoDetailDanmakuInputOverlayContent(
    snapshot: DanmakuInputSnapshot,
    actions: DanmakuInputActions,
    topReservedPx: State<Int>,
) {
    DanmakuSendDialog(
        visible = snapshot.visible,
        onDismiss = actions.dismiss,
        onSend = actions.send,
        isSending = snapshot.isSending,
        vipColorAvailable = snapshot.vipColorAvailable,
        initialColor = snapshot.initialColor,
        initialMode = snapshot.initialMode,
        initialFontSize = snapshot.initialFontSize,
        initialText = snapshot.initialText,
        initialAttentionCommand = snapshot.initialAttentionCommand,
        onDraftChange = actions.updateDraft,
        onSelectionChange = actions.updateSelection,
        topReservedSpace = with(LocalDensity.current) { topReservedPx.value.toDp() },
    )
}

@Composable
internal fun VideoCommentComposer(
    viewModel: VideoPlaybackViewModel,
    composerDrafts: VideoComposerDraftState,
    commentStateHandle: State<CommentUiState>,
    visible: Boolean,
    targetAid: Long? = null,
    currentVideoPositionMsProvider: () -> Long,
) {
    val isSendingComment by viewModel.isSendingComment.collectAsStateWithLifecycle()
    val replyingToComment by viewModel.replyingToComment.collectAsStateWithLifecycle()
    val emotePackages by viewModel.emotePackages.collectAsStateWithLifecycle()
    val mentionSearchState by viewModel.commentMentionSearchState.collectAsStateWithLifecycle()
    val draftVideoId = composerDrafts.videoId
    val draftSessionId = composerDrafts.comments.sessionId
    val draftReplyRpid = replyingToComment?.rpid
    val draftKey = remember(draftVideoId, draftSessionId, draftReplyRpid) {
        "$draftVideoId:$draftReplyRpid:$draftSessionId"
    }
    val commentDraft = composerDrafts.comments.drafts[commentComposerDraftKey(draftReplyRpid)]
        ?: CommentComposerDraft()
    val commentInputAvailability by remember(commentStateHandle, draftReplyRpid) {
        derivedStateOf(structuralEqualityPolicy()) {
            val state = commentStateHandle.value
            val hint = if (draftReplyRpid != null) state.childInputHint else state.rootInputHint
            hint to state.canInputComment
        }
    }
    val (commentInputHint, canInputComment) = commentInputAvailability

    CommentInputDialog(
        visible = visible,
        draftKey = draftKey,
        onDismiss = {
            val current = viewModel.composerDrafts.value
            if (current.videoId == draftVideoId && current.comments.sessionId == draftSessionId) {
                viewModel.hideCommentInputDialog()
            }
        },
        isSending = isSendingComment,
        replyToName = replyingToComment?.member?.uname,
        inputHint = commentInputHint,
        canInputComment = canInputComment,
        emotePackages = emotePackages,
        mentionUsers = mentionSearchState.users,
        isMentionSearching = mentionSearchState.isLoading,
        mentionSearchError = mentionSearchState.errorMessage,
        onMentionSearchQueryChange = viewModel::searchCommentMentionUsers,
        initialText = commentDraft.text,
        initialImageUris = commentDraft.imageUris,
        initialSyncToDynamic = commentDraft.syncToDynamic,
        onDraftChange = { text, images, sync ->
            viewModel.updateCommentDraft(draftVideoId, draftSessionId, draftReplyRpid, text, images, sync)
        },
        currentVideoPositionMsProvider = currentVideoPositionMsProvider,
        onSend = { message, imageUris, syncToDynamic ->
            val current = viewModel.composerDrafts.value
            if (current.videoId == draftVideoId && current.comments.sessionId == draftSessionId &&
                viewModel.replyingToComment.value?.rpid == draftReplyRpid &&
                viewModel.showCommentDialog.value
            ) {
                viewModel.sendComment(
                    inputMessage = message,
                    imageUris = imageUris,
                    syncToDynamic = syncToDynamic,
                    targetAid = targetAid
                )
            }
        }
    )
}
