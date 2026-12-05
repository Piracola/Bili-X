package com.android.bilix.app.feature.home

import com.android.bilix.app.data.model.response.VideoItem

internal fun resolveWatchLaterAid(video: VideoItem): Long {
    return video.aid.takeIf { it > 0 } ?: video.id
}

