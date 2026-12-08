package com.android.bilix.app.feature.video.ui.overlay.glass

internal fun shouldShowEpisodeEntryFromVideoData(
    relatedVideosCount: Int,
    hasSeasonEpisodes: Boolean,
    pagesCount: Int,
    hasExternalPlaylist: Boolean = false
): Boolean {
    return pagesCount > 1 || hasSeasonEpisodes || hasExternalPlaylist
}
