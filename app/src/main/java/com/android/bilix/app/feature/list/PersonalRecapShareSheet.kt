package com.android.bilix.app.feature.list

import androidx.compose.runtime.Composable
import com.android.bilix.app.core.ui.isAppInDarkTheme
import com.android.bilix.app.feature.share.CardImageShareSheet

@Composable
internal fun PersonalRecapShareSheet(
    payload: PersonalRecapCardPayload,
    onDismiss: () -> Unit,
) {
    CardImageShareSheet<PersonalRecapCardTheme>(
        title = "时光纪念卡片",
        savedToast = "时光卡片已保存到相册",
        renderKey = payload,
        stateKey = payload,
        themeKey = payload.windowLabel,
        themes = PersonalRecapCardTheme.entries,
        initialTheme = if (isAppInDarkTheme()) PersonalRecapCardTheme.NIGHT_GLOW else PersonalRecapCardTheme.WARM_PAPER,
        themeLabel = { it.label },
        render = { renderPersonalRecapCardBitmap(payload, it) },
        imageSpec = RECAP_CARD_IMAGE_SPEC,
        onDismiss = onDismiss,
    )
}
