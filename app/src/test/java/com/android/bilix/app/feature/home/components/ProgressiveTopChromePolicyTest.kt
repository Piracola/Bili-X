package com.android.bilix.app.feature.home.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.android.bilix.app.core.ui.AppSurfaceTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProgressiveTopChromePolicyTest {
    @Test
    fun sharedProgressiveBlurUsesTheSoftTopEdgePreset() {
        assertEquals(10f, BILIPAI_PROGRESSIVE_TOP_BLUR_RADIUS_DP)
        assertEquals(0f, BILIPAI_PROGRESSIVE_TOP_BLUR_START_FRACTION)
        assertEquals(1.25f, BILIPAI_PROGRESSIVE_TOP_BLUR_FALLOFF_CURVE)
        assertEquals(0f, BILIPAI_PROGRESSIVE_TOP_BLUR_DEFAULT_GRADIENT.startFraction)
        assertEquals(1.25f, BILIPAI_PROGRESSIVE_TOP_BLUR_DEFAULT_GRADIENT.curve)
    }

    @Test
    fun progressiveBlurRequiresEnabledBackdropAndAndroid13() {
        assertTrue(shouldUseBiliPaiProgressiveTopBlur(true, true, sdkInt = 33))
        assertFalse(shouldUseBiliPaiProgressiveTopBlur(false, true, sdkInt = 33))
        assertFalse(shouldUseBiliPaiProgressiveTopBlur(true, false, sdkInt = 33))
        assertFalse(shouldUseBiliPaiProgressiveTopBlur(true, true, sdkInt = 32))
    }

    @Test
    fun progressiveBlurDoesNotNeedSamplingWithoutAValidRadius() {
        for (radius in listOf(0f, -1f, 0.001f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertFalse(
                shouldUseBiliPaiProgressiveTopBlur(true, true, sdkInt = 33, blurRadiusDp = radius),
                "Invalid radius must not request a backdrop: $radius",
            )
        }
        assertTrue(shouldUseBiliPaiProgressiveTopBlur(true, true, sdkInt = 33, blurRadiusDp = 0.01f))
        assertTrue(shouldUseBiliPaiProgressiveTopBlur(true, true, sdkInt = 33, blurRadiusDp = 40f))
    }

    @Test
    fun progressiveBlurExtendsBelowTheTopDock() {
        assertEquals(20.dp, resolveProgressiveTopBlurBottomExtension(true, 0f))
        assertEquals(41.dp, resolveProgressiveTopBlurBottomExtension(true, 0.75f))
        assertEquals(48.dp, resolveProgressiveTopBlurBottomExtension(true, 1f))
        assertEquals(0.dp, resolveProgressiveTopBlurBottomExtension(false, 1f))
    }

    @Test
    fun includedTabRowDoesNotLeaveProgressiveBlurExtensionBelowDock() {
        assertFalse(
            shouldExtendProgressiveTopBlurBelowTabs(
                progressiveBlurEnabled = true,
                tabRowIncludedInBlur = true,
            )
        )
        assertTrue(
            shouldExtendProgressiveTopBlurBelowTabs(
                progressiveBlurEnabled = true,
                tabRowIncludedInBlur = false,
            )
        )
    }

    @Test
    fun sharedTopChromeSlabUsesTheHomeFrostedRadius() {
        assertEquals(25f, BILIPAI_TOP_CHROME_BLUR_RADIUS_DP)
    }

    @Test
    fun topChromeSlabBlurNeedsASampledBackdropAndFullBlurBudget() {
        assertTrue(shouldUseBiliPaiTopChromeSlabBlur(hasBackdrop = true, lowBlurBudget = false, sdkInt = 33))
        assertFalse(shouldUseBiliPaiTopChromeSlabBlur(hasBackdrop = false, lowBlurBudget = false, sdkInt = 33))
        assertFalse(shouldUseBiliPaiTopChromeSlabBlur(hasBackdrop = true, lowBlurBudget = true, sdkInt = 33))
        assertFalse(shouldUseBiliPaiTopChromeSlabBlur(hasBackdrop = false, lowBlurBudget = true, sdkInt = 33))
    }

    @Test
    fun topChromeSlabBlurNeedsRenderEffectSupport() {
        // 与 RenderEffect 系 haze 同一门槛：API 31 以下不出模糊，衬底退成不透明，正文不透出。
        assertFalse(shouldUseBiliPaiTopChromeSlabBlur(hasBackdrop = true, lowBlurBudget = false, sdkInt = 30))
        assertTrue(shouldUseBiliPaiTopChromeSlabBlur(hasBackdrop = true, lowBlurBudget = false, sdkInt = 31))
        assertTrue(shouldUseBiliPaiTopChromeSlabBlur(hasBackdrop = true, lowBlurBudget = false, sdkInt = 36))
    }

    @Test
    fun topChromeSlabScrimsWithABackdropAndTurnsOpaqueWithoutOne() {
        val base = Color.White
        // sRGB 颜色按 8 位打包，alpha 会被量化；直接比颜色，不比浮点 alpha。
        assertEquals(
            base.copy(alpha = AppSurfaceTokens.FrostedScrimAlpha),
            resolveTopChromeSlabSurfaceColor(baseColor = base, blurAvailable = true)
        )
        assertEquals(
            base,
            resolveTopChromeSlabSurfaceColor(baseColor = base, blurAvailable = false)
        )
    }

    @Test
    fun topChromeSlabFillsATranslucentBaseWhenBlurIsUnavailable() {
        // 半透明底色（壁纸保护色、顶栏模糊透明度）在采不到背景时必须补满，否则正文仍会透出。
        val translucent = Color.White.copy(alpha = 0.24f)
        assertEquals(
            Color.White,
            resolveTopChromeSlabSurfaceColor(baseColor = translucent, blurAvailable = false)
        )
    }

    @Test
    fun topChromeSlabKeepsAnExplicitlyTransparentBaseUntouched() {
        // Color.Transparent 补 alpha 会变成黑条；调用方显式不要衬底时原样返回。
        assertEquals(
            Color.Transparent,
            resolveTopChromeSlabSurfaceColor(baseColor = Color.Transparent, blurAvailable = true)
        )
        assertEquals(
            Color.Transparent,
            resolveTopChromeSlabSurfaceColor(baseColor = Color.Transparent, blurAvailable = false)
        )
    }
}
