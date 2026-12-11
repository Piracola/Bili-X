package com.android.bilix.app.feature.video.playback.loader

import android.content.Context
import android.net.NetworkCapabilities
import com.android.bilix.app.core.store.SettingsManager
import com.android.bilix.app.core.store.player.PlayerSettingsStore
import com.android.bilix.app.core.util.NetworkUtils
import com.android.bilix.app.feature.video.playback.audio.resolveRequestedAudioQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** 仅在当前加载请求内复用；后续请求重新读取网络与偏好。 */
internal data class PlaybackLoadPreferences(
    val storedQuality: Int,
    val autoHighestQuality: Boolean,
    val preferredAudioQuality: Int,
    val videoCodec: String,
    val secondVideoCodec: String,
    val clickToPlay: Boolean,
    val isOnMobileNetwork: Boolean,
    val dataSaverMode: SettingsManager.DataSaverMode,
    val preferredPlaybackSpeed: Float,
)

internal suspend fun readPlaybackLoadPreferences(
    context: Context,
): PlaybackLoadPreferences =
    withContext(Dispatchers.IO) {
        val dataSaverMode = SettingsManager.getDataSaverMode(context).first()
        val network = NetworkUtils.getActiveNetworkCapabilities(context)
        val preferredAudioQuality = resolveRequestedAudioQuality(
            defaultAudioQuality = PlayerSettingsStore.getCachedDefaultAudioQuality(context),
            rememberedAudioQuality = PlayerSettingsStore.getCachedLastSelectedAudioQuality(context),
        )
        PlaybackLoadPreferences(
            storedQuality = NetworkUtils.getDefaultQualityId(
                context,
                isOnWifi = network?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
            ),
            autoHighestQuality = SettingsManager.getAutoHighestQualitySync(context),
            preferredAudioQuality = preferredAudioQuality,
            videoCodec = SettingsManager.getVideoCodecSync(context),
            secondVideoCodec = SettingsManager.getVideoSecondCodecSync(context),
            clickToPlay = SettingsManager.getClickToPlaySync(context),
            isOnMobileNetwork = network?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
            dataSaverMode = dataSaverMode,
            preferredPlaybackSpeed = SettingsManager.getPreferredPlaybackSpeedSync(context),
        )
    }
