package com.android.bilix.app.navigation

import com.android.bilix.app.core.util.AppFoldPosture
import com.android.bilix.app.core.util.VideoDetailPresentationInput
import com.android.bilix.app.core.util.VideoDetailPresentationMode
import com.android.bilix.app.core.util.WindowHeightSizeClass
import com.android.bilix.app.core.util.WindowSizeClass
import com.android.bilix.app.core.util.resolveVideoDetailPresentation
import com.android.bilix.app.feature.audio.screen.isAudioNowPlayingPlayerDestination
import com.android.bilix.app.navigation3.BiliPaiNavKey
import com.android.bilix.app.navigation3.toLegacyRoute

internal fun isPlayerDestinationKey(key: BiliPaiNavKey?): Boolean = when (key) {
    is BiliPaiNavKey.VideoDetail,
    is BiliPaiNavKey.BangumiPlayer,
    is BiliPaiNavKey.Live,
    is BiliPaiNavKey.Story,
    is BiliPaiNavKey.AudioMode,
    is BiliPaiNavKey.OfflineVideoPlayer,
    is BiliPaiNavKey.NativeMusic -> true
    else -> isAudioNowPlayingPlayerDestination(key?.toLegacyRoute())
}

/** 列表、搜索和空间等来源共用资格；播放器内继续沿用原有导航。 */
internal fun shouldOpenVideoCompanion(
    key: BiliPaiNavKey,
    origin: BiliPaiNavKey?,
    enabled: Boolean,
    window: WindowSizeClass,
    posture: AppFoldPosture,
    shouldAvoidHinge: Boolean,
): Boolean {
    if (!enabled || key !is BiliPaiNavKey.VideoDetail || isPlayerDestinationKey(origin)) {
        return false
    }
    return resolveVideoDetailPresentation(
        VideoDetailPresentationInput(
            isExpandedWindow = window.isExpandedScreen && window.heightSizeClass != WindowHeightSizeClass.Compact,
            foldPosture = posture,
            isVerticalVideo = key.initialVertical || key.directPortraitEntry,
            requestsLandscapeFullscreen = key.fullscreen,
            shouldAvoidHinge = shouldAvoidHinge,
            isStartingAudio = key.startAudio,
        ),
    ) == VideoDetailPresentationMode.COMPANION_PANE
}
