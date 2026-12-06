package com.android.bilix.app.feature.video.ui.overlay

import androidx.compose.foundation.layout.size
import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.filled.Pause
import com.android.bilix.app.core.ui.icons.filled.PlayArrow
import com.android.bilix.app.core.ui.components.AppIcon
import com.android.bilix.app.core.ui.components.AppIconButton
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

@Composable
internal fun OverlayPlaybackButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    outerSize: Dp,
    glyphSize: Dp,
    modifier: Modifier = Modifier
) {
    AppIconButton(
        onClick = onClick,
        modifier = modifier.size(outerSize)
    ) {
        AppIcon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) "暂停" else "播放",
            tint = Color.White,
            modifier = Modifier.size(glyphSize)
        )
    }
}
