package com.android.bilix.app.feature.video.state

import androidx.media3.common.Player
import androidx.media3.common.Format
import com.android.bilix.app.feature.video.ui.overlay.PlaybackDebugInfo
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackDebugInfoMapperTest {

    @Test
    fun applyVideoFormatDebugInfo_formatsResolutionCodecBitrateAndFrameRate() {
        val result = applyVideoFormatDebugInfo(
            current = PlaybackDebugInfo(),
            format = Format.Builder()
                .setWidth(1920)
                .setHeight(1080)
                .setSampleMimeType("video/hevc")
                .setPeakBitrate(8_400_000)
                .setFrameRate(59.94f)
                .build(),
            decoderName = "c2.qti.hevc.decoder"
        )

        assertEquals("1920 x 1080", result.resolution)
        assertEquals("8.4 Mbps", result.videoBitrate)
        assertEquals("HEVC", result.videoCodec)
        assertEquals("59.94 fps", result.frameRate)
        assertEquals("c2.qti.hevc.decoder", result.videoDecoder)
    }

    @Test
    fun applyAudioFormatDebugInfo_formatsCodecAndBitrate() {
        val result = applyAudioFormatDebugInfo(
            current = PlaybackDebugInfo(),
            format = Format.Builder()
                .setSampleMimeType("audio/mp4a-latm")
                .setPeakBitrate(192_000)
                .build(),
            decoderName = "c2.android.aac.decoder"
        )

        assertEquals("192 kbps", result.audioBitrate)
        assertEquals("AAC", result.audioCodec)
        assertEquals("c2.android.aac.decoder", result.audioDecoder)
    }

    @Test
    fun applyPlaybackStateDebugInfo_formatsStateFlags() {
        val result = applyPlaybackStateDebugInfo(
            current = PlaybackDebugInfo(),
            playbackState = Player.STATE_READY,
            playWhenReady = true,
            isPlaying = false
        )

        assertEquals("READY", result.playbackState)
        assertEquals("true", result.playWhenReady)
        assertEquals("false", result.isPlaying)
    }

    @Test
    fun applyRenderedFirstFrameDebugInfo_marksFirstFrameAndLastVideoEvent() {
        val result = applyRenderedFirstFrameDebugInfo(
            current = PlaybackDebugInfo()
        )

        assertEquals("rendered", result.firstFrame)
        assertEquals("first frame rendered", result.lastVideoEvent)
    }

    @Test
    fun applyMediaTransitionFirstFrameReset_clearsStaleFirstFrameFlag() {
        val rendered = applyRenderedFirstFrameDebugInfo(current = PlaybackDebugInfo())
        val reset = applyMediaTransitionFirstFrameReset(current = rendered)

        assertEquals("", reset.firstFrame)
        assertEquals("media transition", reset.lastVideoEvent)
        assertEquals("", applyMediaTransitionFirstFrameReset(current = PlaybackDebugInfo()).firstFrame)
    }

    @Test
    fun repeatMediaItemTransition_preservesRenderedFirstFrame() {
        assertEquals(
            false,
            shouldResetFirstFrameForMediaItemTransition(
                Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
            )
        )
        assertEquals(
            true,
            shouldResetFirstFrameForMediaItemTransition(
                Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            )
        )
    }

    @Test
    fun applyPlaybackLoadErrorDebugInfo_tracksAndTransitionClearsLatestError() {
        val failed = applyPlaybackLoadErrorDebugInfo(
            current = PlaybackDebugInfo(),
            errorCodeName = "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED",
            message = "timeout"
        )

        assertEquals(
            "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED: timeout",
            failed.lastLoadError
        )
        assertEquals("", applyMediaTransitionFirstFrameReset(failed).lastLoadError)
    }

    @Test
    fun applyDroppedVideoFramesDebugInfo_accumulatesFrameDrops() {
        val result = applyDroppedVideoFramesDebugInfo(
            current = PlaybackDebugInfo(droppedFrames = "5"),
            droppedFrameCount = 7
        )

        assertEquals("12", result.droppedFrames)
        assertEquals("dropped 7 frames", result.lastVideoEvent)
    }

    @Test
    fun applyBandwidthEstimateAndPlaybackEvents_formatReadableDiagnostics() {
        val withBandwidth = applyBandwidthEstimateDebugInfo(
            current = PlaybackDebugInfo(),
            bitrateEstimate = 8_600_000L
        )
        val withEvents = applyAudioEventDebugInfo(
            current = applyVideoEventDebugInfo(
                current = withBandwidth,
                eventSummary = "video decoder initialized"
            ),
            eventSummary = "audio sink recovered"
        )

        assertEquals("8.6 Mbps", withEvents.bandwidthEstimate)
        assertEquals("video decoder initialized", withEvents.lastVideoEvent)
        assertEquals("audio sink recovered", withEvents.lastAudioEvent)
    }

    @Test
    fun applyVideoFormatDebugInfo_blankFormatFieldsPreserveExistingValues() {
        val current = PlaybackDebugInfo(
            resolution = "1280 x 720",
            videoBitrate = "3.0 Mbps",
            videoCodec = "H.264",
            frameRate = "30 fps",
            videoDecoder = "c2.qti.avc.decoder"
        )

        // 没有新格式也没有新解码器名时，整份调试信息原样保留。
        assertEquals(current, applyVideoFormatDebugInfo(current = current, format = null, decoderName = null))
        assertEquals(current, applyVideoFormatDebugInfo(current = current, format = null, decoderName = "  "))

        // 只有尺寸有效时只更新尺寸，码率、编码、帧率与解码器回退到旧值。
        val resized = applyVideoFormatDebugInfo(
            current = current,
            format = Format.Builder().setWidth(640).setHeight(360).build(),
            decoderName = ""
        )
        assertEquals("640 x 360", resized.resolution)
        assertEquals("3.0 Mbps", resized.videoBitrate)
        assertEquals("H.264", resized.videoCodec)
        assertEquals("30 fps", resized.frameRate)
        assertEquals("c2.qti.avc.decoder", resized.videoDecoder)

        // 格式非空但宽高未上报（<=0）时，分辨率保留旧值，不被洗成空字符串。
        assertEquals(
            current,
            applyVideoFormatDebugInfo(
                current = current,
                format = Format.Builder().build(),
                decoderName = ""
            )
        )

        // 只给解码器名时，其余字段不变。
        val renamed = applyVideoFormatDebugInfo(current = current, format = null, decoderName = "c2.new.decoder")
        assertEquals("c2.new.decoder", renamed.videoDecoder)
        assertEquals("1280 x 720", renamed.resolution)
        assertEquals("H.264", renamed.videoCodec)
    }

    @Test
    fun applyAudioFormatDebugInfo_blankFormatFieldsPreserveExistingValues() {
        val current = PlaybackDebugInfo(
            audioBitrate = "192 kbps",
            audioCodec = "AAC",
            audioDecoder = "c2.android.aac.decoder"
        )

        // 没有新格式也没有新解码器名时，整份调试信息原样保留。
        assertEquals(current, applyAudioFormatDebugInfo(current = current, format = null, decoderName = null))
        assertEquals(current, applyAudioFormatDebugInfo(current = current, format = null, decoderName = " "))

        // 格式里没有任何可读字段时，码率、编码与解码器都回退到旧值。
        val updated = applyAudioFormatDebugInfo(
            current = current,
            format = Format.Builder().build(),
            decoderName = ""
        )
        assertEquals("192 kbps", updated.audioBitrate)
        assertEquals("AAC", updated.audioCodec)
        assertEquals("c2.android.aac.decoder", updated.audioDecoder)

        // 只给解码器名时，其余字段不变。
        val renamed = applyAudioFormatDebugInfo(current = current, format = null, decoderName = "c2.new.aac.decoder")
        assertEquals("c2.new.aac.decoder", renamed.audioDecoder)
        assertEquals("192 kbps", renamed.audioBitrate)
    }

    @Test
    fun applyPlaybackLoadErrorDebugInfo_blankSummaryPreservesExistingError() {
        val current = PlaybackDebugInfo(lastLoadError = "OLD_ERROR: timeout")

        // 错误码和消息都为空时不能把已有错误洗掉。
        assertEquals(
            current,
            applyPlaybackLoadErrorDebugInfo(current = current, errorCodeName = "  ", message = null)
        )
        // 只有错误码时只记错误码，不带尾随分隔符。
        assertEquals(
            "ERROR_CODE_X",
            applyPlaybackLoadErrorDebugInfo(current = current, errorCodeName = " ERROR_CODE_X ", message = " ").lastLoadError
        )
    }
}
