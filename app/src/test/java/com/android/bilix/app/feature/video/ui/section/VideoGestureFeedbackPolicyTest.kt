package com.android.bilix.app.feature.video.ui.section

import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.automirrored.filled.VolumeDown
import com.android.bilix.app.core.ui.icons.automirrored.filled.VolumeMute
import com.android.bilix.app.core.ui.icons.automirrored.filled.VolumeOff
import com.android.bilix.app.core.ui.icons.automirrored.filled.VolumeUp
import com.android.bilix.app.core.ui.icons.filled.Brightness4
import com.android.bilix.app.core.ui.icons.filled.Brightness7
import com.android.bilix.app.core.ui.icons.filled.BrightnessHigh
import com.android.bilix.app.core.ui.icons.filled.BrightnessLow
import com.android.bilix.app.core.ui.icons.filled.BrightnessMedium
import androidx.compose.ui.graphics.Color
import com.android.bilix.app.feature.video.ui.components.GesturePercentTransitionDirection
import com.android.bilix.app.feature.video.ui.components.resolveGesturePercentTransitionDirection
import com.android.bilix.app.feature.video.ui.components.shouldTriggerGesturePercentHaptic
import com.android.bilix.app.feature.video.ui.gesture.GestureLevelKind
import com.android.bilix.app.feature.video.ui.gesture.GestureLevelOverlayStyle
import com.android.bilix.app.feature.video.ui.gesture.resolveGestureLevelIcon
import com.android.bilix.app.feature.video.ui.gesture.resolveGestureLevelKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VideoGestureFeedbackPolicyTest {

    @Test
    fun `resolveGestureIndicatorLabel returns brightness label`() {
        assertEquals("亮度", resolveGestureIndicatorLabel(VideoGestureMode.Brightness))
    }

    @Test
    fun `resolveGestureIndicatorLabel returns volume label`() {
        assertEquals("音量", resolveGestureIndicatorLabel(VideoGestureMode.Volume))
    }

    @Test
    fun `resolveGestureIndicatorLabel returns empty for non level mode`() {
        assertEquals("", resolveGestureIndicatorLabel(VideoGestureMode.Seek))
    }

    @Test
    fun `resolveGestureLevelIcon maps brightness level for md3`() {
        assertEquals(
            Icons.Filled.BrightnessLow,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Md3,
                kind = GestureLevelKind.Brightness,
                percent = 0.2f
            )
        )
        assertEquals(
            Icons.Filled.BrightnessMedium,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Md3,
                kind = GestureLevelKind.Brightness,
                percent = 0.52f
            )
        )
        assertEquals(
            Icons.Filled.BrightnessHigh,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Md3,
                kind = GestureLevelKind.Brightness,
                percent = 0.92f
            )
        )
    }

    @Test
    fun `resolveGestureLevelIcon maps volume level for md3`() {
        assertEquals(
            Icons.AutoMirrored.Filled.VolumeOff,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Md3,
                kind = GestureLevelKind.Volume,
                percent = 0f
            )
        )
        assertEquals(
            Icons.AutoMirrored.Filled.VolumeMute,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Md3,
                kind = GestureLevelKind.Volume,
                percent = 0.2f
            )
        )
        assertEquals(
            Icons.AutoMirrored.Filled.VolumeDown,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Md3,
                kind = GestureLevelKind.Volume,
                percent = 0.5f
            )
        )
        assertEquals(
            Icons.AutoMirrored.Filled.VolumeUp,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Md3,
                kind = GestureLevelKind.Volume,
                percent = 0.9f
            )
        )
    }

    @Test
    fun `resolveGestureLevelIcon maps miuix volume and brightness ladders`() {
        assertEquals(
            Icons.AutoMirrored.Filled.VolumeOff,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Miuix,
                kind = GestureLevelKind.Volume,
                percent = 0f
            )
        )
        assertEquals(
            Icons.AutoMirrored.Filled.VolumeUp,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Miuix,
                kind = GestureLevelKind.Volume,
                percent = 0.9f
            )
        )
        assertEquals(
            Icons.Filled.Brightness4,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Miuix,
                kind = GestureLevelKind.Brightness,
                percent = 0.1f
            )
        )
        assertEquals(
            Icons.Filled.Brightness7,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Miuix,
                kind = GestureLevelKind.Brightness,
                percent = 0.9f
            )
        )
    }

    @Test
    fun `only brightness and volume select a level overlay`() {
        assertNull(resolveGestureLevelKind(VideoGestureMode.Seek))
        assertEquals(GestureLevelKind.Brightness, resolveGestureLevelKind(VideoGestureMode.Brightness))
        assertEquals(GestureLevelKind.Volume, resolveGestureLevelKind(VideoGestureMode.Volume))
        assertEquals(
            Icons.Filled.BrightnessHigh,
            resolveGestureLevelIcon(
                style = GestureLevelOverlayStyle.Md3,
                kind = GestureLevelKind.Brightness,
                percent = 1f
            )
        )
    }

    @Test
    fun `shouldTriggerFullscreenBySwipe follows default direction`() {
        assertEquals(
            true,
            shouldTriggerFullscreenBySwipe(
                isFullscreen = false,
                reverseGesture = false,
                totalDragDistanceY = -80f,
                thresholdPx = 50f
            )
        )
        assertEquals(
            true,
            shouldTriggerFullscreenBySwipe(
                isFullscreen = true,
                reverseGesture = false,
                totalDragDistanceY = 80f,
                thresholdPx = 50f
            )
        )
    }

    @Test
    fun `shouldTriggerFullscreenBySwipe supports reverse direction`() {
        assertEquals(
            true,
            shouldTriggerFullscreenBySwipe(
                isFullscreen = false,
                reverseGesture = true,
                totalDragDistanceY = 80f,
                thresholdPx = 50f
            )
        )
        assertEquals(
            true,
            shouldTriggerFullscreenBySwipe(
                isFullscreen = true,
                reverseGesture = true,
                totalDragDistanceY = -80f,
                thresholdPx = 50f
            )
        )
    }

    @Test
    fun `resolveVerticalGestureMode uses portrait swipe setting for upward entry`() {
        assertEquals(
            VideoGestureMode.SwipeToFullscreen,
            resolveVerticalGestureMode(
                isFullscreen = false,
                isSwipeUp = true,
                startX = 500f,
                leftZoneEnd = 300f,
                rightZoneStart = 700f,
                portraitSwipeToFullscreenEnabled = true,
                centerSwipeToFullscreenEnabled = false
            )
        )
    }

    @Test
    fun `resolveVerticalGestureMode keeps edge volume brightness ahead of portrait fullscreen`() {
        assertEquals(
            VideoGestureMode.Brightness,
            resolveVerticalGestureMode(
                isFullscreen = false,
                isSwipeUp = true,
                startX = 120f,
                leftZoneEnd = 300f,
                rightZoneStart = 700f,
                portraitSwipeToFullscreenEnabled = true,
                centerSwipeToFullscreenEnabled = false
            )
        )
        assertEquals(
            VideoGestureMode.Volume,
            resolveVerticalGestureMode(
                isFullscreen = false,
                isSwipeUp = true,
                startX = 920f,
                leftZoneEnd = 300f,
                rightZoneStart = 700f,
                portraitSwipeToFullscreenEnabled = true,
                centerSwipeToFullscreenEnabled = false
            )
        )
    }

    @Test
    fun `resolveVerticalGestureMode uses center setting in fullscreen independently`() {
        assertEquals(
            VideoGestureMode.SwipeToFullscreen,
            resolveVerticalGestureMode(
                isFullscreen = true,
                isSwipeUp = false,
                startX = 500f,
                leftZoneEnd = 300f,
                rightZoneStart = 700f,
                portraitSwipeToFullscreenEnabled = false,
                centerSwipeToFullscreenEnabled = true
            )
        )
    }

    @Test
    fun `resolveVerticalGestureMode returns none when center swipe disabled`() {
        assertEquals(
            VideoGestureMode.None,
            resolveVerticalGestureMode(
                isFullscreen = true,
                isSwipeUp = false,
                startX = 500f,
                leftZoneEnd = 300f,
                rightZoneStart = 700f,
                portraitSwipeToFullscreenEnabled = false,
                centerSwipeToFullscreenEnabled = false
            )
        )
    }

    @Test
    fun `resolveVerticalGestureMode disables brightness volume when setting off`() {
        assertEquals(
            VideoGestureMode.None,
            resolveVerticalGestureMode(
                isFullscreen = true,
                isSwipeUp = false,
                startX = 120f,
                leftZoneEnd = 300f,
                rightZoneStart = 700f,
                portraitSwipeToFullscreenEnabled = false,
                centerSwipeToFullscreenEnabled = false,
                slideVolumeBrightnessEnabled = false
            )
        )
        assertEquals(
            VideoGestureMode.None,
            resolveVerticalGestureMode(
                isFullscreen = true,
                isSwipeUp = false,
                startX = 920f,
                leftZoneEnd = 300f,
                rightZoneStart = 700f,
                portraitSwipeToFullscreenEnabled = false,
                centerSwipeToFullscreenEnabled = false,
                slideVolumeBrightnessEnabled = false
            )
        )
    }

    @Test
    fun `shouldShowDanmakuLayers hides layers in pip and when danmaku disabled`() {
        assertEquals(
            false,
            shouldShowDanmakuLayers(
                isInPipMode = true,
                danmakuEnabled = true,
                isPortraitFullscreen = false,
                hostLifecycleStarted = true
            )
        )
        assertEquals(
            true,
            shouldShowDanmakuLayers(
                isInPipMode = false,
                danmakuEnabled = true,
                isPortraitFullscreen = false,
                hostLifecycleStarted = true
            )
        )
        assertEquals(
            false,
            shouldShowDanmakuLayers(
                isInPipMode = false,
                danmakuEnabled = false,
                isPortraitFullscreen = false,
                hostLifecycleStarted = true
            )
        )
    }

    @Test
    fun `resolveGesturePercentTransitionDirection follows value delta`() {
        assertEquals(
            GesturePercentTransitionDirection.Increase,
            resolveGesturePercentTransitionDirection(previousPercent = 40, currentPercent = 41)
        )
        assertEquals(
            GesturePercentTransitionDirection.Decrease,
            resolveGesturePercentTransitionDirection(previousPercent = 41, currentPercent = 40)
        )
        assertEquals(
            GesturePercentTransitionDirection.None,
            resolveGesturePercentTransitionDirection(previousPercent = 40, currentPercent = 40)
        )
    }

    @Test
    fun `shouldTriggerGesturePercentHaptic only ticks crossed steps and endpoints`() {
        assertFalse(shouldTriggerGesturePercentHaptic(previousPercent = 41, currentPercent = 42))
        assertTrue(shouldTriggerGesturePercentHaptic(previousPercent = 44, currentPercent = 45))
        assertTrue(shouldTriggerGesturePercentHaptic(previousPercent = 46, currentPercent = 45))
        assertTrue(shouldTriggerGesturePercentHaptic(previousPercent = 98, currentPercent = 100))
        assertTrue(shouldTriggerGesturePercentHaptic(previousPercent = 2, currentPercent = 0))
    }

    @Test
    fun `resolveGestureLevelOverlayVisualPolicy returns warm accent for brightness`() {
        val policy = resolveGestureLevelOverlayVisualPolicy(
            mode = VideoGestureMode.Brightness,
            percent = 0.3f
        )

        assertEquals(Color(0xFFFFD54F), policy.accentColor)
        // Scrim must stay opaque enough for white text over bright video frames.
        assertTrue(policy.containerAlpha >= 0.70f)
    }

    @Test
    fun `resolveGestureLevelOverlayVisualPolicy returns cool accent for volume`() {
        val policy = resolveGestureLevelOverlayVisualPolicy(
            mode = VideoGestureMode.Volume,
            percent = 0.8f
        )

        assertEquals(Color(0xFF80DEEA), policy.accentColor)
        assertTrue(policy.glowAlpha > 0.3f)
        assertTrue(policy.containerAlpha >= 0.70f)
    }

    @Test
    fun `resolveGestureRenderProgress clamps to safe range`() {
        assertEquals(0f, resolveGestureRenderProgress(-0.3f))
        assertEquals(0.6f, resolveGestureRenderProgress(0.6f))
        assertEquals(1f, resolveGestureRenderProgress(1.4f))
    }
}
