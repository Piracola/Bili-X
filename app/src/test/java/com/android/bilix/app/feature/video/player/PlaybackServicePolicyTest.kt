package com.android.bilix.app.feature.video.player

import com.android.bilix.app.R
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaybackServicePolicyTest {

    @Test
    fun `notification media control should promote foreground before handling playback`() {
        assertTrue(
            shouldRefreshPlaybackServiceForeground(
                action = PlaybackService.ACTION_MEDIA_CONTROL,
                isForegroundStarted = true
            )
        )
    }

    @Test
    fun `foreground service should refresh promotion even when already started`() {
        assertTrue(
            shouldRefreshPlaybackServiceForeground(
                action = PlaybackService.ACTION_START_FOREGROUND,
                isForegroundStarted = true
            )
        )
    }

    @Test
    fun `stop command should not stop service when newer start exists`() {
        assertFalse(
            shouldStopPlaybackServiceForStartId(
                stopActionStartId = 4,
                latestHandledStartId = 5
            )
        )
    }

    @Test
    fun `fallback foreground notification required when primary notification is null`() {
        assertTrue(shouldStartForegroundWithFallback(primaryNotification = null))
    }

    @Test
    fun `fallback foreground notification not required when primary notification exists`() {
        val placeholder = Any()
        assertFalse(shouldStartForegroundWithFallback(primaryNotification = placeholder))
    }

    @Test
    fun `fallback notification icon should follow selected app icon`() {
        // 通知 small icon 必须是单色透明底资源：自适应启动图标会被系统渲染成色块，
        // 所以 icon_3d 映射到单色 drawable 而不是 mipmap 启动图标。
        assertEquals(
            R.drawable.ic_launcher_play_window_monochrome,
            resolvePlaybackServiceFallbackIconRes("icon_3d")
        )
        assertEquals(
            R.mipmap.ic_launcher_blue_snow_maid_monochrome,
            resolvePlaybackServiceFallbackIconRes("unknown")
        )
    }
}
