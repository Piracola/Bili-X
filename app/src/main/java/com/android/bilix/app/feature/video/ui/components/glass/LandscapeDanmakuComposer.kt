package com.android.bilix.app.feature.video.ui.components.glass

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

private val LandscapeDanmakuSurfaceColor = Color(0xFF0B0B0B)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun GlassLandscapeDanmakuComposer(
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
    var nativeClosing by remember { mutableStateOf(false) }
    val latestVisible by rememberUpdatedState(visible)
    val latestDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(visible) {
        nativeClosing = false
    }
    com.android.bilix.app.core.ui.AppModalBottomSheet(
        visible = visible,
        onDismissStarted = { nativeClosing = true },
        onDismissRequest = { if (latestVisible) latestDismiss() },
        modifier = modifier,
        // The host owns the handle and IME padding outside the dark editor.
        containerColor = LandscapeDanmakuSurfaceColor,
        dragHandle = null,
        presentationOverride = com.android.bilix.app.core.ui.AppModalPresentation.BottomSheet,
        sheetSurfaceModifier = Modifier.imePadding(),
    ) {
        LandscapeDanmakuComposerEditor(
            visible = visible && !nativeClosing,
            onSend = { message, color, mode, size, attention ->
                if (visible && !nativeClosing) onSend(message, color, mode, size, attention)
            },
            isSending = isSending,
            initialColor = initialColor,
            initialMode = initialMode,
            initialFontSize = initialFontSize,
            initialText = initialText,
            initialAttentionCommand = initialAttentionCommand,
            onDraftChange = onDraftChange,
            onSelectionChange = onSelectionChange,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun LandscapeDanmakuComposer(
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
    // Only the glass editor changes; native keeps its existing dialog, insets, and defaults.
    if (com.android.bilix.app.core.ui.LocalAppThemeConfig.current.liquidGlassEnabled) {
        GlassLandscapeDanmakuComposer(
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
        )
    } else {
        PlainLandscapeDanmakuComposer(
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
        )
    }
}

/** Shared editor; glass and native retain their own modal hosts. */
@Composable
internal fun LandscapeDanmakuComposerEditor(
    visible: Boolean,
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
    com.android.bilix.app.feature.video.ui.components.LandscapeDanmakuComposerEditor(
        visible = visible,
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
