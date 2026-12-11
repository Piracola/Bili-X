package com.android.bilix.app.feature.dynamic.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZoomableImageScalePolicyTest {

    @Test
    fun fitImage_isCenteredInUntransformedViewport() {
        assertEquals(
            Rect(0f, 300f, 400f, 500f),
            resolveZoomableImageLocalDisplayRect(IntSize(1000, 500), IntSize(400, 800)),
        )
    }

    @Test
    fun zoomedImage_appliesOnlyItsOwnScaleAndPan() {
        assertEquals(
            Rect(-190f, 170f, 610f, 570f),
            resolveZoomableImageLocalDisplayRect(
                imageSize = IntSize(1000, 500),
                containerSize = IntSize(400, 800),
                scale = 2f,
                offsetX = 10f,
                offsetY = -30f,
            ),
        )
    }

    @Test
    fun localDisplayRect_waitsForValidImageAndViewportSizes() {
        assertNull(resolveZoomableImageLocalDisplayRect(IntSize.Zero, IntSize(400, 800)))
        assertNull(resolveZoomableImageLocalDisplayRect(IntSize(1000, 500), IntSize.Zero))
        assertNull(resolveZoomableImageLocalDisplayRect(IntSize(0, 500), IntSize(400, 800)))
    }

    @Test
    fun regularImage_keepsExistingZoomLevels() {
        // 1000x1000 放进 390x844 竖屏：Fit 后 390x390，纵向填满只要 844/390 = 2.16 倍，
        // 低于固定的 2.5 倍默认档，所以普通图片保持默认缩放级别。
        val limits = resolveZoomableImageScaleLimits(
            imageWidth = 1000,
            imageHeight = 1000,
            containerWidth = 390,
            containerHeight = 844
        )

        assertEquals(2.5f, limits.doubleTapScale)
        assertEquals(5f, limits.maxScale)
    }

    @Test
    fun landscapeImageInPortraitContainer_scalesUpToFillHeight() {
        // 1920x1080 放进 390x844 竖屏：Fit 后只有 390x219，纵向填满需要 844/219.375 = 3.85 倍，
        // 超过固定的 2.5 倍默认档，所以下限被抬到刚好填满视口高度。
        val limits = resolveZoomableImageScaleLimits(
            imageWidth = 1920,
            imageHeight = 1080,
            containerWidth = 390,
            containerHeight = 844
        )

        assertEquals(3.8472934f, limits.doubleTapScale, 0.00001f)
        assertEquals(7.6945868f, limits.maxScale, 0.00001f)
    }

    @Test
    fun tallImage_canFillViewportWidthAndZoomFurther() {
        val limits = resolveZoomableImageScaleLimits(
            imageWidth = 1000,
            imageHeight = 20_000,
            containerWidth = 390,
            containerHeight = 844
        )

        assertTrue(limits.doubleTapScale > 9f)
        assertTrue(limits.maxScale >= limits.doubleTapScale * 2f)
    }

    @Test
    fun wideImage_canFillViewportHeightAndZoomFurther() {
        val limits = resolveZoomableImageScaleLimits(
            imageWidth = 20_000,
            imageHeight = 1000,
            containerWidth = 844,
            containerHeight = 390
        )

        assertTrue(limits.doubleTapScale > 9f)
        assertTrue(limits.maxScale >= limits.doubleTapScale * 2f)
    }

    @Test
    fun extremeAspectRatio_detectsTallAndWideImages() {
        assertTrue(isExtremeAspectRatio(imageWidth = 1000, imageHeight = 4000))
        assertTrue(isExtremeAspectRatio(imageWidth = 4000, imageHeight = 1000))
        assertFalse(isExtremeAspectRatio(imageWidth = 1000, imageHeight = 3000))
    }
}
