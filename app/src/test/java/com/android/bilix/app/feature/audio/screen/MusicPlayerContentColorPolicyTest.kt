package com.android.bilix.app.feature.audio.screen

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.android.bilix.app.core.theme.calculateContrastRatio
import com.android.bilix.app.feature.audio.lyrics.halcyon.AppleFlowHighlightKnee
import com.android.bilix.app.feature.audio.lyrics.halcyon.protectAppleFlowHighlights
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MusicPlayerContentColorPolicyTest {

    private val onLight = Color(0xFF1C1B1F) // typical MD3 onSurface
    private val onDark = Color(0xFFE6E1E5) // typical MD3 inverseOnSurface

    private fun linearChannel(value: Int): Double {
        val encoded = value / 255.0
        return if (encoded <= 0.04045) encoded / 12.92 else ((encoded + 0.055) / 1.055).pow(2.4)
    }

    /** 暗色流动帧真正绘制时用的亮部保护，输入输出都是 ARGB。 */
    private fun protect(argb: Long): Color = Color(protectAppleFlowHighlights(argb.toInt()))

    @Test
    fun lightPaletteUsesThemeOnSurfaceToken() {
        assertEquals(
            onLight,
            resolveMusicPlayerContentColor(
                backgroundColor = Color(0xFFF5F5F5),
                onLightBackground = onLight,
                onDarkBackground = onDark,
            )
        )
    }

    @Test
    fun darkPaletteUsesThemeInverseOnSurfaceToken() {
        assertEquals(
            onDark,
            resolveMusicPlayerContentColor(
                backgroundColor = Color(0xFF342B42),
                onLightBackground = onLight,
                onDarkBackground = onDark,
            )
        )
    }

    @Test
    fun borderlineLightBackgroundStillPrefersOnSurface() {
        assertEquals(
            onLight,
            resolveMusicPlayerContentColor(
                backgroundColor = Color(0xFFBDBDBD),
                onLightBackground = onLight,
                onDarkBackground = onDark,
            )
        )
    }

    @Test
    fun accentUsesTheReadableThemeVariantOnTheImmersiveFloor() {
        val primary = Color(0xFF503077)
        val inversePrimary = Color(0xFFD7C6F4)
        val accent = resolveMusicPlayerAccentColor(primary, inversePrimary)

        assertEquals(inversePrimary, accent)
        assertTrue(calculateContrastRatio(accent, Color(0xFF4D4D4D)) >= 4.5f)
    }

    @Test
    fun accentFallsBackToWhiteWhenBothThemeVariantsAreMuted() {
        assertEquals(
            Color.White,
            resolveMusicPlayerAccentColor(Color(0xFF777777), Color(0xFF888888)),
        )
    }

    @Test
    fun artworkScrimKeepsWhiteTextLegibleOverBrightArtwork() {
        val artwork = protect(0xFFFFFFFF) // 白底输入

        assertTrue(calculateContrastRatio(Color.White, artwork) >= 4.5f)
        assertTrue(calculateContrastRatio(Color.White.copy(alpha = 0.78f).compositeOver(artwork), artwork) >= 4.5f)
        assertTrue(calculateContrastRatio(Color.White.copy(alpha = 0.72f).compositeOver(artwork), artwork) >= 4.5f)
        // 只压高亮：压完的亮度仍不得掉进未受保护的区间。
        assertTrue(artwork.luminance() >= AppleFlowHighlightKnee)
    }

    @Test
    fun artworkHighlightProtectionLeavesDarkArtworkUntouched() {
        listOf(0xFF000000, 0xFF1A1A1A, 0xFF3A3A3A, 0xFF200814).forEach { dark ->
            assertEquals(dark.toInt(), protectAppleFlowHighlights(dark.toInt()))
        }
    }

    @Test
    fun artworkHighlightProtectionKeepsSaturatedArtworkHueAndAlpha() {
        listOf(0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFF00E5FF, 0x80FF2000).forEach { vivid ->
            val before = vivid.toInt()
            val after = protectAppleFlowHighlights(before)
            val artwork = Color(after).compositeOver(protect(0xFFFFFFFF))

            assertEquals(before ushr 24, after ushr 24) // 透明度不变
            val shifts = listOf(16, 8, 0)
            val strongest = shifts.maxBy { (before ushr it) and 0xff }
            val gain = linearChannel((after ushr strongest) and 0xff) /
                linearChannel((before ushr strongest) and 0xff)
            assertTrue(gain <= 1.0)
            for (shift in shifts) {
                val from = (before ushr shift) and 0xff
                val to = (after ushr shift) and 0xff
                if (from == 0) assertEquals(0, to)
                val expected = linearChannel(from) * gain
                val low = linearChannel((to - 1).coerceAtLeast(0))
                val high = linearChannel((to + 1).coerceAtMost(255))
                assertTrue(expected in low..high)
            }
            assertTrue(calculateContrastRatio(Color.White.copy(alpha = 0.72f).compositeOver(artwork), artwork) >= 4.5f)
        }
    }

    @Test
    fun darkBackgroundCanUseHighContrastWhite() {
        assertEquals(
            Color.White,
            resolveMusicPlayerContentColor(
                backgroundColor = Color(0xFF2A2A2A),
                onLightBackground = onLight,
                onDarkBackground = Color.White,
            )
        )
    }

    @Test
    fun immersivePanelKeepsArtworkHueOnADarkReadableFloor() {
        val artworkColor = Color(0xFF9CA9F5)
        val panelColor = resolveMusicImmersivePanelColor(artworkColor, Color.Black)

        assertTrue(panelColor.luminance() < 0.45f)
        assertEquals(
            Color.White,
            resolveMusicPlayerContentColor(
                backgroundColor = panelColor,
                onLightBackground = onLight,
                onDarkBackground = Color.White,
            ),
        )
    }

    @Test
    fun immersivePanelKeepsWhiteTextReadableForTheBrightestArtwork() {
        val panelColor = resolveMusicImmersivePanelColor(Color.White, Color.Black)

        assertTrue(calculateContrastRatio(Color.White, panelColor) >= 4.5f)
    }

    @Test
    fun themeContentColorsProvideReadableTextInBothLightAndDarkSchemes() {
        val lightScheme = androidx.compose.material3.lightColorScheme()
        val darkScheme = androidx.compose.material3.darkColorScheme()

        val (lightSchemeOnLight, lightSchemeOnDark) = resolveMusicPlayerThemeContentColors(lightScheme)
        val (darkSchemeOnLight, darkSchemeOnDark) = resolveMusicPlayerThemeContentColors(darkScheme)

        assertTrue(calculateContrastRatio(lightSchemeOnLight, Color(0xFFF5F5F5)) >= 4.5f)
        assertTrue(calculateContrastRatio(darkSchemeOnLight, Color(0xFFF5F5F5)) >= 4.5f)

        assertTrue(calculateContrastRatio(lightSchemeOnDark, Color(0xFF1C1B1F)) >= 4.5f)
        assertTrue(calculateContrastRatio(darkSchemeOnDark, Color(0xFF1C1B1F)) >= 4.5f)
    }

    @Test
    fun contrastProtectionPicksHigherContrastEvenWhenTokensAreSwapped() {
        val darkBackground = Color(0xFF221A2E)
        val lightForeground = Color(0xFFE6E1E5)
        val darkForeground = Color(0xFF1C1B1F)

        val result = resolveMusicPlayerContentColor(
            backgroundColor = darkBackground,
            onLightBackground = lightForeground,
            onDarkBackground = darkForeground,
        )
        assertEquals(lightForeground, result)
        assertTrue(calculateContrastRatio(result, darkBackground) >= 4.5f)
    }
}
