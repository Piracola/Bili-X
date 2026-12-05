package com.android.bilix.app.feature.video.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.android.bilix.app.feature.video.ui.components.CommentFraudFeedbackHost
import com.android.bilix.app.feature.video.viewmodel.VideoCommentViewModel
import com.android.bilix.app.feature.video.viewmodel.VideoPlaybackViewModel

@Composable
internal fun VideoDetailCommentFraudOverlayAdapter(
    playbackViewModel: VideoPlaybackViewModel,
    commentViewModel: VideoCommentViewModel,
    aid: Long?,
) {
    LaunchedEffect(playbackViewModel, commentViewModel, aid) {
        if (aid == null) return@LaunchedEffect
        playbackViewModel.commentSentEvent.collect { event ->
            commentViewModel.onExternalCommentSent(
                aid = event.aid,
                newReply = event.reply,
                senderAccount = event.account,
            )
        }
    }

    CommentFraudFeedbackHost(commentViewModel = commentViewModel)
}
