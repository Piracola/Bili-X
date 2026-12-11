package com.android.bilix.app.feature.video.playback.policy

import androidx.media3.common.C
import com.android.bilix.app.core.store.SettingsManager

/** 播放时的保活方式：画中画要连着网络，其余按本地保活。 */
internal fun resolvePlaybackWakeMode(
    miniPlayerMode: SettingsManager.MiniPlayerMode
): Int = when (miniPlayerMode) {
    SettingsManager.MiniPlayerMode.SYSTEM_PIP,
    SettingsManager.MiniPlayerMode.IN_APP_AND_SYSTEM_PIP -> C.WAKE_MODE_NETWORK
    SettingsManager.MiniPlayerMode.OFF,
    SettingsManager.MiniPlayerMode.IN_APP_ONLY -> C.WAKE_MODE_LOCAL
}
