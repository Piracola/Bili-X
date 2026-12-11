package com.android.bilix.app.feature.video.ambient

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** Hosts the frame sampler outside player clipping/shared bounds. */
@Composable
internal fun PlayerAmbientLayout(
    playerModifier: Modifier,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    // Reuse a surrounding host when the tablet player delegates to the phone player slot.
    if (LocalAmbientPresentation.current != null) {
        Box(modifier = modifier.then(playerModifier), content = content)
        return
    }
    val presentation = remember { AmbientPresentation() }
    val controller = remember(presentation) { AmbientFrameController(presentation) }
    CompositionLocalProvider(
        LocalAmbientPresentation provides presentation,
        LocalAmbientController provides controller,
    ) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = playerModifier,
                    content = content,
                )
            }
        }
    }
}
