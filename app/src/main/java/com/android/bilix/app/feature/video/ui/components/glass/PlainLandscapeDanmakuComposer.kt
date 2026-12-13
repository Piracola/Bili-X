package com.android.bilix.app.feature.video.ui.components.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal fun PlainLandscapeDanmakuComposer(
    visible: Boolean,
    onDismiss: () -> Unit,
    onSend: (message: String, color: Int, mode: Int, fontSize: Int, attentionCommand: Boolean) -> Unit,
    isSending: Boolean,
    initialColor: Int,
    initialMode: Int,
    initialFontSize: Int,
    initialText: String,
    initialAttentionCommand: Boolean,
    onDraftChange: (String, Boolean) -> Unit,
    onSelectionChange: (color: Int, mode: Int, fontSize: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    com.android.bilix.app.feature.video.ui.components.PlainLandscapeDanmakuComposer(
        visible = visible,
        onDismiss = onDismiss,
        onSend = onSend,
        isSending = isSending,
        initialColor = initialColor,
        initialMode = initialMode,
        initialFontSize = initialFontSize,
        initialText = initialText,
        initialAttentionCommand = initialAttentionCommand,
        onDraftChange = onDraftChange,
        onSelectionChange = onSelectionChange,
        modifier = modifier,
        glassLayout = true,
    )
}
