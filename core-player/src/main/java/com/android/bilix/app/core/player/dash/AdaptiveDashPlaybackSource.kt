package com.android.bilix.app.core.player.dash

import com.android.bilix.app.data.model.response.DashAudio
import com.android.bilix.app.data.model.response.DashVideo
import com.android.bilix.app.core.player.policy.PlaybackQualityMode

data class AdaptiveDashPlaybackSource(
    val manifest: String,
    val videoTracks: List<DashVideo>,
    val audioTracks: List<DashAudio>,
    val playbackQualityMode: PlaybackQualityMode
)
