package com.android.bilix.app.feature.personal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.android.bilix.app.core.ui.isAppInDarkTheme
import com.android.bilix.app.feature.share.CardImageShareSheet

@Composable
internal fun CompletionKeepsakeShareSheet(
    record: CompletionKeepsakeRecord,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val payload = remember(record) { buildCompletionKeepsakeCardPayload(record) }
    CardImageShareSheet<CompletionKeepsakeCardTheme>(
        title = "完结纪念卡片",
        savedToast = "完结纪念卡已保存到相册",
        renderKey = payload,
        stateKey = record.id,
        themeKey = record.id,
        themes = CompletionKeepsakeCardTheme.entries,
        initialTheme = if (isAppInDarkTheme()) CompletionKeepsakeCardTheme.NIGHT_FILM else CompletionKeepsakeCardTheme.WARM_PAPER,
        themeLabel = { it.label },
        render = { renderCompletionKeepsakeCardBitmap(context, payload, it) },
        writeShareFile = { writeCompletionKeepsakeShareFile(context, it) },
        saveToGallery = { saveCompletionKeepsakeCardToGallery(context, it) },
        onDismiss = onDismiss,
    )
}
