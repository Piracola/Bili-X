package com.android.bilix.app.core.player

import androidx.media3.common.MimeTypes
import kotlin.test.Test
import kotlin.test.assertEquals

class HiResCompatibleRenderersFactoryTest {

    // core-player 的常量是 internal，测试里固定住策略要求的最小输入缓冲（1 MiB）。
    private val flacMinInputSizeBytes = 1024 * 1024

    @Test
    fun `FLAC codec input buffer is raised above undersized platform default`() {
        assertEquals(
            flacMinInputSizeBytes,
            resolveHiResCodecMaxInputSize(
                defaultMaxInputSize = 32 * 1024,
                sampleMimeTypes = listOf(MimeTypes.AUDIO_FLAC)
            )
        )
    }

    @Test
    fun `larger FLAC codec input buffer is preserved`() {
        val existingSize = flacMinInputSizeBytes * 2

        assertEquals(
            existingSize,
            resolveHiResCodecMaxInputSize(
                defaultMaxInputSize = existingSize,
                sampleMimeTypes = listOf(MimeTypes.AUDIO_FLAC)
            )
        )
    }

    @Test
    fun `AAC codec input buffer remains unchanged`() {
        assertEquals(
            32 * 1024,
            resolveHiResCodecMaxInputSize(
                defaultMaxInputSize = 32 * 1024,
                sampleMimeTypes = listOf(MimeTypes.AUDIO_AAC)
            )
        )
    }
}
