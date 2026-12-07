package com.android.bilix.app.feature.home.components.cards

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.android.bilix.app.core.ui.MediaContrastPalette
import com.android.bilix.app.core.ui.components.AppText

/** Cover duration: white text + soft shadow + capped size, matching home feed overlay (no black capsule). */
@Composable
internal fun VideoCardCoverDurationText(
    text: String,
    modifier: Modifier = Modifier,
) {
    AppText(
        text = text,
        color = MediaContrastPalette.Foreground,
        style = rememberCoverOverlayTextStyle(),
        maxLines = 1,
        tapToCopyEnabled = false,
        modifier = modifier,
    )
}
