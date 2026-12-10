package com.android.bilix.app.feature.dynamic.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImagePreviewVisualPolicyTest {

    @Test
    fun `disabled transition should keep content clear`() {
        val frame = resolveImagePreviewVisualFrame(
            visualProgress = 0.4f,
            transitionEnabled = false,
            maxBlurRadiusPx = 24f
        )

        assertEquals(1f, frame.contentAlpha)
        assertEquals(0f, frame.blurRadiusPx)
        assertEquals(0.4f, frame.backdropAlpha)
    }

    @Test
    fun `visual frame should clamp progress and reduce blur with progress`() {
        val start = resolveImagePreviewVisualFrame(
            visualProgress = -0.2f,
            transitionEnabled = true,
            maxBlurRadiusPx = 24f
        )
        val middle = resolveImagePreviewVisualFrame(
            visualProgress = 0.5f,
            transitionEnabled = true,
            maxBlurRadiusPx = 24f
        )
        val end = resolveImagePreviewVisualFrame(
            visualProgress = 1.2f,
            transitionEnabled = true,
            maxBlurRadiusPx = 24f
        )

        // 模糊随回位进度线性衰减并按 2px 量化，不再是二次方。
        assertEquals(24f, start.blurRadiusPx)
        assertEquals(12f, middle.blurRadiusPx)
        assertEquals(0f, end.blurRadiusPx)

        // 共享图全程不透明，只淡背景。
        assertEquals(1f, start.contentAlpha)
        assertEquals(1f, middle.contentAlpha)
        assertEquals(1f, end.contentAlpha)
        assertEquals(0f, start.backdropAlpha)
        assertEquals(0.5f, middle.backdropAlpha)
        assertEquals(1f, end.backdropAlpha)
    }

    @Test
    fun `return transition keeps preview content sharp`() {
        val frame = resolveImagePreviewVisualFrame(
            visualProgress = 0.45f,
            transitionEnabled = true,
            maxBlurRadiusPx = 24f,
            blurEnabled = false,
        )

        assertEquals(0f, frame.blurRadiusPx)
        // 返回过程中共享图不淡出，只淡背景，避免回位时发黑。
        assertEquals(1f, frame.contentAlpha)
        assertEquals(0.45f, frame.backdropAlpha)
    }

    @Test
    fun `shared image stays opaque while backdrop fades with progress`() {
        val progresses = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        val frames = progresses.map {
            resolveImagePreviewVisualFrame(
                visualProgress = it,
                transitionEnabled = true,
                maxBlurRadiusPx = 24f
            )
        }

        // 共享图全程不透明，避免打开瞬间发黑。
        assertTrue(frames.all { it.contentAlpha == 1f })
        assertEquals(progresses, frames.map { it.backdropAlpha })
        // 模糊按 IMAGE_PREVIEW_BLUR_QUANTUM_PX = 2px 量化线性衰减。
        assertEquals(listOf(24f, 18f, 12f, 6f, 0f), frames.map { it.blurRadiusPx })
    }

    @Test
    fun `caption visibility should be shown by default and hide after toggle`() {
        assertTrue(shouldShowImagePreviewText(hasText = true, textVisible = true))
        assertEquals(false, resolveImagePreviewTextVisibilityAfterToggle(currentVisible = true))
        assertEquals(true, resolveImagePreviewTextVisibilityAfterToggle(currentVisible = false))
        assertEquals(false, shouldShowImagePreviewText(hasText = true, textVisible = false))
        assertEquals(false, shouldShowImagePreviewText(hasText = false, textVisible = true))
    }

    @Test
    fun `initial caption visibility follows user default only when text exists`() {
        assertEquals(true, resolveImagePreviewInitialTextVisibility(hasText = true, defaultVisible = true))
        assertEquals(false, resolveImagePreviewInitialTextVisibility(hasText = true, defaultVisible = false))
        assertEquals(false, resolveImagePreviewInitialTextVisibility(hasText = false, defaultVisible = true))
    }

    @Test
    fun `comment preview page transform rotates around inner edges`() {
        val centered = resolveCommentImagePreviewPageTransform(pageOffsetFraction = 0f, containerWidthPx = 390f)
        val leftPanel = resolveCommentImagePreviewPageTransform(pageOffsetFraction = 1f, containerWidthPx = 390f)
        val rightPanel = resolveCommentImagePreviewPageTransform(pageOffsetFraction = -1f, containerWidthPx = 390f)

        assertEquals(0f, centered.rotationY, 0.001f)
        assertEquals(0.5f, centered.pivotFractionX, 0.001f)

        assertTrue(leftPanel.rotationY < -60f)
        assertEquals(1f, leftPanel.pivotFractionX, 0.001f)
        assertTrue(leftPanel.translationXPx < 0f)

        assertTrue(rightPanel.rotationY > 60f)
        assertEquals(0f, rightPanel.pivotFractionX, 0.001f)
        assertTrue(rightPanel.translationXPx > 0f)

        assertEquals(leftPanel.rotationY, -rightPanel.rotationY, 0.001f)
        assertEquals(leftPanel.alpha, rightPanel.alpha, 0.001f)
        assertTrue(leftPanel.scale < centered.scale)
    }

    @Test
    fun `optional gallery 3d transform is subtle and symmetric`() {
        val centered = resolveImagePreviewGalleryPageTransform(0f, 390f)
        val left = resolveImagePreviewGalleryPageTransform(1f, 390f)
        val right = resolveImagePreviewGalleryPageTransform(-1f, 390f)

        assertEquals(0f, centered.rotationY, 0.001f)
        assertEquals(1f, centered.scale, 0.001f)
        assertEquals(-48f, left.rotationY, 0.001f)
        assertEquals(48f, right.rotationY, 0.001f)
        assertEquals(left.translationXPx, -right.translationXPx, 0.001f)
        assertTrue(left.scale >= 0.94f)
        assertTrue(left.alpha >= 0.84f)
    }

    @Test
    fun `comment original image size label uses k and m units`() {
        assertEquals("查看原图", resolveCommentImageOriginalSizeLabel(null))
        assertEquals("查看原图 (369K)", resolveCommentImageOriginalSizeLabel(369f))
        assertEquals("查看原图 (1.1M)", resolveCommentImageOriginalSizeLabel(1126f))
    }
}
