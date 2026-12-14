package com.android.bilix.app.feature.video.ui.section

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.mohamedrejeb.richeditor.model.RichTextState

/**
 * 格式工具栏接线：视频与文章两处笔记编辑器共用。
 * 开关状态读自同一个 [richTextState]，回调直接作用于它，撤销/重做共用它的历史。
 * 时间戳按钮是视频特化能力，默认不显示。
 */
@Composable
internal fun RichNoteToolbar(
    richTextState: RichTextState,
    previewMode: Boolean,
    onPreviewToggle: () -> Unit,
    showTimestampButton: Boolean = false,
    onTimestampClick: () -> Unit = {},
) {
    val spanStyle = richTextState.currentSpanStyle
    VideoNoteEditorToolbar(
        isBold = spanStyle.fontWeight == FontWeight.Bold,
        isItalic = spanStyle.fontStyle == FontStyle.Italic,
        isUnderline = spanStyle.textDecoration?.contains(TextDecoration.Underline) == true,
        isStrikethrough = spanStyle.textDecoration?.contains(TextDecoration.LineThrough) == true,
        isHighlighted = spanStyle.background == VideoNoteHighlightColor,
        isBulletList = richTextState.isUnorderedList,
        previewMode = previewMode,
        onPreviewToggle = onPreviewToggle,
        showTimestampButton = showTimestampButton,
        onBoldClick = { richTextState.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold)) },
        onItalicClick = { richTextState.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic)) },
        onUnderlineClick = { richTextState.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline)) },
        onStrikethroughClick = { richTextState.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) },
        onHighlightClick = { richTextState.toggleSpanStyle(SpanStyle(background = VideoNoteHighlightColor)) },
        onBulletClick = { richTextState.toggleUnorderedList() },
        onTimestampClick = onTimestampClick,
        onUndoClick = { richTextState.history.undo() },
        onRedoClick = { richTextState.history.redo() },
    )
}

/**
 * 编辑区与预览的排布：宽屏左编辑右面板，窄屏按预览开关二选一。
 * [wideSidePane] 只在宽屏出现（视频传时间戳/预览面板，文章传纯预览），占满剩余高度。
 */
@Composable
internal fun ColumnScope.RichNoteEditorBody(
    richTextState: RichTextState,
    isWideEditor: Boolean,
    previewMode: Boolean,
    wideSidePane: @Composable (Modifier) -> Unit,
) {
    if (isWideEditor) {
        Row(modifier = Modifier.weight(1f)) {
            VideoNoteEditorField(
                richTextState = richTextState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            Spacer(modifier = Modifier.width(12.dp))
            wideSidePane(Modifier.width(260.dp).fillMaxHeight())
        }
    } else if (previewMode) {
        VideoNotePreviewPane(
            richTextState = richTextState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    } else {
        VideoNoteEditorField(
            richTextState = richTextState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}
