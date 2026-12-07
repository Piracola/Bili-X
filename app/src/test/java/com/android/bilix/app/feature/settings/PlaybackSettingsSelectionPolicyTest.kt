package com.android.bilix.app.feature.settings

import com.android.bilix.app.core.ui.components.AppSegmentOption
import com.android.bilix.app.core.ui.components.AppSegmentedChrome
import com.android.bilix.app.core.ui.components.resolveAppSegmentedChrome
import com.android.bilix.app.core.ui.components.resolveAppSegmentedLabelFontSizeSp
import com.android.bilix.app.core.store.FullscreenAspectRatio
import com.android.bilix.app.core.store.FullscreenMode
import com.android.bilix.app.core.store.player.DEFAULT_AUDIO_QUALITY_FOLLOW_LAST
import com.android.bilix.app.core.store.PortraitPlayerCollapseMode
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSettingsSelectionPolicyTest {

    @Test
    fun `default audio quality options expose follow last and supported preferences`() {
        assertEquals(
            listOf(
                DEFAULT_AUDIO_QUALITY_FOLLOW_LAST,
                30251,
                30250,
                -1
            ),
            resolveDefaultAudioQualityOptions().map { it.value }
        )
        assertEquals(
            listOf("跟随上次", "Hi-Res 无损", "杜比全景声", "AAC"),
            resolveDefaultAudioQualityOptions().map { it.label }
        )
    }

    @Test
    fun `raw audio preferences retain exact track identity in default settings`() {
        for (id in listOf(30280, 30232, 30216, 30255, 30251, 100008, 100009, 100010)) {
            assertEquals(id, normalizeDefaultAudioQualityOption(id))
            assertEquals(1, resolveDefaultAudioQualityOptions(id).count { it.value == id })
        }
        assertEquals(-1, normalizeDefaultAudioQualityOption(0))
        assertEquals(-1, normalizeDefaultAudioQualityOption(-999))
        assertEquals(DEFAULT_AUDIO_QUALITY_FOLLOW_LAST, normalizeDefaultAudioQualityOption(DEFAULT_AUDIO_QUALITY_FOLLOW_LAST))
    }

    @Test
    fun `resolveSelectionIndex should return matched option index`() {
        val options = listOf(
            AppSegmentOption("avc1", "AVC"),
            AppSegmentOption("hev1", "HEVC"),
            AppSegmentOption("av01", "AV1")
        )

        assertEquals(1, resolveSelectionIndex(options, "hev1"))
    }

    @Test
    fun `resolveSelectionIndex should fallback to first option when value missing`() {
        val options = listOf(
            AppSegmentOption(116, "1080P60"),
            AppSegmentOption(80, "1080P"),
            AppSegmentOption(64, "720P")
        )

        assertEquals(0, resolveSelectionIndex(options, 32))
        assertEquals("720P", resolveSelectionLabel(options, 64, fallbackLabel = "默认"))
        assertEquals("默认", resolveSelectionLabel(options, 32, fallbackLabel = "默认"))
    }

    @Test
    fun `md3 segmented labels should shrink for crowded language options`() {
        assertEquals(
            12f,
            resolveAppSegmentedLabelFontSizeSp(
                optionCount = 4,
                longestLabelLength = "English".length
            ),
            0.001f
        )
        assertEquals(
            13f,
            resolveAppSegmentedLabelFontSizeSp(
                optionCount = 3,
                longestLabelLength = "HEVC".length
            ),
            0.001f
        )
    }

    @Test
    fun `ios liquid segmented control default label size matches tall indicator`() {

        assertEquals(
            12f,
            resolveAppSegmentedLabelFontSizeSp(
                optionCount = 5,
                longestLabelLength = "跟随系统".length
            ),
            0.001f
        )
    }

    @Test
    fun `android native liquid glass opt in makes shared ios segmented control use liquid indicator`() {
        assertEquals(
            AppSegmentedChrome.NATIVE,
            resolveAppSegmentedChrome(
                usesMaterialFallback = true,
                nativeLiquidGlassEnabled = false
            )
        )
        assertEquals(
            AppSegmentedChrome.LIQUID,
            resolveAppSegmentedChrome(
                usesMaterialFallback = true,
                nativeLiquidGlassEnabled = true
            )
        )
        assertEquals(
            AppSegmentedChrome.LIQUID,
            resolveAppSegmentedChrome(
                usesMaterialFallback = false,
                nativeLiquidGlassEnabled = false
            )
        )
    }

    @Test
    fun `resolveEffectiveMobileQuality should clamp to 480p when data saver active`() {
        assertEquals(32, resolveEffectiveMobileQuality(rawMobileQuality = 80, isDataSaverActive = true))
        assertEquals(16, resolveEffectiveMobileQuality(rawMobileQuality = 16, isDataSaverActive = true))
        assertEquals(80, resolveEffectiveMobileQuality(rawMobileQuality = 80, isDataSaverActive = false))
    }

    @Test
    fun `resolveDefaultPlaybackQualityOptions should only expose fixed quality tiers`() {
        val options = resolveDefaultPlaybackQualityOptions()

        assertEquals(listOf(126, 125, 120, 116, 112, 80, 64, 32, 16), options.map { it.value })
        assertEquals(
            listOf("杜比视界", "HDR", "4K", "1080P60", "1080P+", "1080P", "720P", "480P", "360P"),
            options.map { it.label }
        )
    }

    @Test
    fun `resolveDefaultQualitySubtitle should warn non vip users about automatic 1080p fallback`() {
        assertEquals(
            "非大会员将自动以 1080P 起播",
            resolveDefaultQualitySubtitle(
                rawQuality = 116,
                fallbackSubtitle = "仅 WiFi 环境生效",
                isLoggedIn = true,
                isVip = false
            )
        )
    }

    @Test
    fun `resolveDefaultQualitySubtitle should warn guests about automatic 720p fallback`() {
        assertEquals(
            "未登录时将自动以 720P 起播",
            resolveDefaultQualitySubtitle(
                rawQuality = 116,
                fallbackSubtitle = "仅 WiFi 环境生效",
                isLoggedIn = false,
                isVip = false
            )
        )
    }

    @Test
    fun `resolveDefaultQualitySubtitle should keep fallback subtitle for playable tiers`() {
        assertEquals(
            "仅 WiFi 环境生效",
            resolveDefaultQualitySubtitle(
                rawQuality = 80,
                fallbackSubtitle = "仅 WiFi 环境生效",
                isLoggedIn = true,
                isVip = false
            )
        )
    }

    @Test
    fun `resolveSegmentedSwipeTargetIndex should switch to adjacent option when drag exceeds threshold`() {
        assertEquals(
            3,
            resolveSegmentedSwipeTargetIndex(
                currentIndex = 2,
                totalDragPx = 42f,
                optionCount = 5,
                thresholdPx = 30f
            )
        )
        assertEquals(
            1,
            resolveSegmentedSwipeTargetIndex(
                currentIndex = 2,
                totalDragPx = -45f,
                optionCount = 5,
                thresholdPx = 30f
            )
        )
        assertEquals(
            2,
            resolveSegmentedSwipeTargetIndex(
                currentIndex = 2,
                totalDragPx = 10f,
                optionCount = 5,
                thresholdPx = 30f
            )
        )
    }

    @Test
    fun `resolveFullscreenModeSegmentOptions should expose only primary modes`() {
        val modes = resolveFullscreenModeSegmentOptions().map { it.value }
        assertEquals(
            listOf(
                FullscreenMode.AUTO,
                FullscreenMode.NONE,
                FullscreenMode.VERTICAL,
                FullscreenMode.HORIZONTAL
            ),
            modes
        )
    }

    @Test
    fun `resolveFullscreenAspectRatioSegmentOptions should expose fixed fullscreen ratios`() {
        val ratios = resolveFullscreenAspectRatioSegmentOptions().map { it.value }
        assertEquals(
            listOf(
                FullscreenAspectRatio.FIT,
                FullscreenAspectRatio.FILL,
                FullscreenAspectRatio.RATIO_16_9,
                FullscreenAspectRatio.RATIO_4_3,
                FullscreenAspectRatio.STRETCH
            ),
            ratios
        )
    }

    @Test
    fun `resolvePortraitPlayerCollapseModeSegmentOptions should expose orientation strategy modes`() {
        val modes = resolvePortraitPlayerCollapseModeSegmentOptions().map { it.value }
        assertEquals(
            listOf(
                PortraitPlayerCollapseMode.OFF,
                PortraitPlayerCollapseMode.INTRO_ONLY,
                PortraitPlayerCollapseMode.COMMENT_ONLY,
                PortraitPlayerCollapseMode.BOTH,
                PortraitPlayerCollapseMode.PAUSED_ONLY
            ),
            modes
        )
        assertEquals(
            listOf("关闭", "竖屏", "横屏", "全部", "暂停时"),
            resolvePortraitPlayerCollapseModeSegmentOptions().map { it.label }
        )
    }
}
