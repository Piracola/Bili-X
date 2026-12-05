package com.android.bilix.app.feature.video.viewmodel

internal fun shouldRebindVideoDomain(
    current: VideoSubjectSnapshot?,
    next: VideoSubjectSnapshot
): Boolean = current?.generation != next.generation
