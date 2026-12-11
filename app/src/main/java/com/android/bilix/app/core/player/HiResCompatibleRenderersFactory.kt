package com.android.bilix.app.core.player

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.metadata.MetadataOutput
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.video.VideoRendererEventListener
import com.android.bilix.app.core.player.audio.AudioOutputDeviceInfo
import com.android.bilix.app.core.player.audio.RoutedAudioOutputProvider
import com.android.bilix.app.core.player.audio.adjustVideoPresentationPositionUs

/**
 * 为部分系统 FLAC 解码器预留更大的输入缓冲区，并叠加路由同步与音频后处理链路。
 */
@OptIn(UnstableApi::class)
internal open class HiResCompatibleRenderersFactory(
    context: Context
) : DefaultRenderersFactory(context) {
    private var routedAudioOwner: Any? = null
    @Volatile private var routedAudioProfileKey: String? = null

    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
    ): AudioSink = routedAudioSinkBuilder(context, enableFloatOutput, enableAudioOutputPlaybackParams).build()

    protected fun routedAudioSinkBuilder(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
    ): DefaultAudioSink.Builder = DefaultAudioSink.Builder(context)
        .setEnableFloatOutput(enableFloatOutput)
        .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
        .setAudioOutputProvider(RoutedAudioOutputProvider(context, ::onAudioRouteChanged))

    private fun onAudioRouteChanged(owner: Any, route: AudioOutputDeviceInfo?) {
        if (route != null || routedAudioOwner === owner) {
            routedAudioOwner = owner.takeIf { route != null }
            routedAudioProfileKey = route?.profileStorageKey()
        }
    }

    override fun buildVideoRenderers(
        context: Context,
        extensionRendererMode: Int,
        mediaCodecSelector: MediaCodecSelector,
        enableDecoderFallback: Boolean,
        eventHandler: Handler,
        eventListener: VideoRendererEventListener,
        allowedVideoJoiningTimeMs: Long,
        out: ArrayList<Renderer>,
    ) {
        val firstVideoRenderer = out.size
        super.buildVideoRenderers(
            context, extensionRendererMode, mediaCodecSelector, enableDecoderFallback,
            eventHandler, eventListener, allowedVideoJoiningTimeMs, out,
        )
        for (index in firstVideoRenderer until out.size) {
            out[index] = RouteSyncedVideoRenderer(out[index])
        }
    }

    override fun createSecondaryRenderer(
        renderer: Renderer,
        eventHandler: Handler,
        videoRendererEventListener: VideoRendererEventListener,
        audioRendererEventListener: AudioRendererEventListener,
        textRendererOutput: TextOutput,
        metadataRendererOutput: MetadataOutput,
    ): Renderer? {
        val videoRenderer = renderer as? RouteSyncedVideoRenderer
        val secondary = super.createSecondaryRenderer(
            videoRenderer?.delegate ?: renderer,
            eventHandler,
            videoRendererEventListener,
            audioRendererEventListener,
            textRendererOutput,
            metadataRendererOutput,
        )
        return if (videoRenderer != null && secondary != null) RouteSyncedVideoRenderer(secondary) else secondary
    }

    private inner class RouteSyncedVideoRenderer(val delegate: Renderer) : Renderer by delegate {
        private fun adjustedPositionUs(positionUs: Long): Long {
            val offset = routedAudioProfileKey?.let { cachedAudioSyncOffsets[it] } ?: 0
            return adjustVideoPresentationPositionUs(positionUs, offset)
        }

        // Keep lifecycle and seek positions untouched. Both scheduling calls see the same video offset.
        override fun render(positionUs: Long, elapsedRealtimeUs: Long) =
            delegate.render(adjustedPositionUs(positionUs), elapsedRealtimeUs)

        override fun getDurationToProgressUs(positionUs: Long, elapsedRealtimeUs: Long): Long =
            delegate.getDurationToProgressUs(adjustedPositionUs(positionUs), elapsedRealtimeUs)
    }

    override fun buildAudioRenderers(
        context: Context,
        extensionRendererMode: Int,
        mediaCodecSelector: MediaCodecSelector,
        enableDecoderFallback: Boolean,
        audioSink: AudioSink,
        eventHandler: Handler,
        eventListener: AudioRendererEventListener,
        out: ArrayList<Renderer>
    ) {
        val firstAudioRendererIndex = out.size
        super.buildAudioRenderers(
            context,
            extensionRendererMode,
            mediaCodecSelector,
            enableDecoderFallback,
            audioSink,
            eventHandler,
            eventListener,
            out
        )
        replaceWithHiResAudioRenderer(
            context = context,
            codecAdapterFactory = codecAdapterFactory,
            mediaCodecSelector = mediaCodecSelector,
            enableDecoderFallback = enableDecoderFallback,
            audioSink = audioSink,
            eventHandler = eventHandler,
            eventListener = eventListener,
            firstAudioRendererIndex = firstAudioRendererIndex,
            out = out,
        )
    }

    internal companion object {
        @Volatile
        private var cachedAudioSyncOffsets: Map<String, Int> = emptyMap()

        fun updateAudioSyncOffsets(offsets: Map<String, Int>) {
            cachedAudioSyncOffsets = offsets
        }
    }
}
