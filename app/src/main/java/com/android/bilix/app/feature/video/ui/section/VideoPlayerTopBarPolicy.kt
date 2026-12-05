package com.android.bilix.app.feature.video.ui.section

internal fun resolveVideoPlayerOverlayHomeClick(
    onBack: () -> Unit,
    onHomeClick: (() -> Unit)?
): () -> Unit {
    return onHomeClick ?: onBack
}
