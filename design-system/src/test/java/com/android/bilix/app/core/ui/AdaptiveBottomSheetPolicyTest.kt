package com.android.bilix.app.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveBottomSheetPolicyTest {
    // 折叠后弹层规格只剩玻璃开关一条分叉，uiStyle 参数已不存在。
    @Test
    fun `sheet visual spec keeps material drag handle across glass modes`() {
        val nonGlass = resolveAdaptiveBottomSheetVisualSpec(miuixNonGlass = true)
        val glass = resolveAdaptiveBottomSheetVisualSpec(miuixNonGlass = false)

        assertTrue(nonGlass.useMaterialDragHandle)
        assertTrue(glass.useMaterialDragHandle)
        // 玻璃弹层使用胶囊档位 22dp；非玻璃沿用 Miuix 原生 sheet 圆角。
        assertEquals(22, glass.cornerRadiusDp)
        assertEquals(
            AppShapes.resolveContainerCornerDp(
                level = ContainerLevel.Sheet,
                liquidGlassEnabled = false,
            ).value.toInt(),
            nonGlass.cornerRadiusDp,
        )
    }

    @Test
    fun `default sheet motion keeps enter slower than exit`() {
        val spec = resolveAdaptiveBottomSheetMotionSpec()

        assertEquals(240, spec.scrimEnterDurationMillis)
        assertEquals(180, spec.scrimExitDurationMillis)
        assertEquals(240, spec.contentEnterFadeDurationMillis)
        assertEquals(180, spec.contentExitFadeDurationMillis)
    }

    @Test
    fun `reduced custom sheet motion uses brief consistent fades`() {
        val spec = resolveAdaptiveBottomSheetMotionSpec(reducedMotion = true)

        assertEquals(120, spec.scrimEnterDurationMillis)
        assertEquals(120, spec.contentEnterFadeDurationMillis)
        assertEquals(90, spec.scrimExitDurationMillis)
        assertEquals(90, spec.contentExitFadeDurationMillis)
    }

    @Test
    fun `non glass Miuix wide windows keep a compact centered sheet`() {
        val phone = resolveAppModalLayoutSpec(windowWidthDp = 412, miuixNonGlass = true)
        val tablet = resolveAppModalLayoutSpec(windowWidthDp = 840, miuixNonGlass = true)
        val glassTablet = resolveAppModalLayoutSpec(windowWidthDp = 840, miuixNonGlass = false)

        assertEquals(AppModalPresentation.BottomSheet, phone.presentation)
        assertEquals(AppModalPresentation.CenteredDialog, tablet.presentation)
        assertEquals(420, tablet.maxWidthDp)
        assertEquals(640, glassTablet.maxWidthDp)
    }

    @Test
    fun `window host is the only sheet host`() {
        assertEquals(BottomSheetHost.MIUIX_WINDOW, resolveBottomSheetHost())
    }

    @Test
    fun `overlay visual progress should scale scrim and disable blur when hidden`() {
        val hidden = resolveInteractiveOverlayProgressVisual(
            presentationProgress = 0f,
            surfaceType = InteractiveOverlaySurfaceType.BOTTOM_SHEET,
            blurActive = true,
            maxScrimAlpha = 0.5f
        )
        val half = resolveInteractiveOverlayProgressVisual(
            presentationProgress = 0.5f,
            surfaceType = InteractiveOverlaySurfaceType.BOTTOM_SHEET,
            blurActive = true,
            maxScrimAlpha = 0.5f
        )
        val shown = resolveInteractiveOverlayProgressVisual(
            presentationProgress = 1f,
            surfaceType = InteractiveOverlaySurfaceType.BOTTOM_SHEET,
            blurActive = true,
            maxScrimAlpha = 0.5f
        )

        assertEquals(0f, hidden.scrimAlpha, 0.001f)
        assertFalse(hidden.blurEnabled)
        assertTrue(hidden.forceLowBlurBudget)

        assertEquals(0.25f, half.scrimAlpha, 0.001f)
        assertTrue(half.blurEnabled)
        assertTrue(half.forceLowBlurBudget)
        assertTrue(half.surfaceAlphaMultiplier < shown.surfaceAlphaMultiplier)

        assertEquals(0.5f, shown.scrimAlpha, 0.001f)
        assertTrue(shown.blurEnabled)
        assertFalse(shown.forceLowBlurBudget)
        assertEquals(1f, shown.surfaceAlphaMultiplier, 0.001f)
    }

    @Test
    fun `sheet backdrop policy applies glass blur and subtle blur for non-glass miuix`() {
        val glass = resolveAppSheetBackdropSpec(
            popupGlassEnabled = true,
            sdkInt = 33,
            backgroundBlurBehind = false,
        )
        assertTrue(glass.blurBehind)
        assertEquals(APP_SHEET_GLASS_BLUR_RADIUS_DP, glass.blurRadiusDp)
        assertTrue(glass.useGlassPopupSurface)

        val collectionTimedSlide = resolveAppSheetBackdropSpec(
            popupGlassEnabled = true,
            sdkInt = 33,
            backgroundBlurBehind = false,
            useTimedSlideMotion = true,
        )
        assertFalse(collectionTimedSlide.blurBehind)
        assertTrue(collectionTimedSlide.useGlassPopupSurface)

        val pureMiuix = resolveAppSheetBackdropSpec(
            popupGlassEnabled = false,
            sdkInt = 33,
            backgroundBlurBehind = false,
        )
        assertTrue(pureMiuix.blurBehind)
        assertEquals(APP_SHEET_MIUIX_SUBTLE_BLUR_RADIUS_DP, pureMiuix.blurRadiusDp)
        assertFalse(pureMiuix.useGlassPopupSurface)

        val forceSharp = resolveAppSheetBackdropSpec(
            popupGlassEnabled = true,
            sdkInt = 33,
            backgroundBlurBehind = true,
            backdropPolicy = AppSheetBackdropPolicy.FORCE_SHARP,
        )
        assertFalse(forceSharp.blurBehind)
        assertEquals(0f, forceSharp.blurRadiusDp)
    }
}
